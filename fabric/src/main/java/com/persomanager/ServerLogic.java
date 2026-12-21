package com.persomanager;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class ServerLogic {
    private ServerLogic() {}

    public static boolean canEdit(CharacterData d) { return !d.created || d.editAllowed; }

    public static void applyFromClient(ServerPlayer p, CharacterData incoming) {
        CharacterData cur = CharacterStore.get(p);
        if (!canEdit(cur)) {
            p.sendSystemMessage(Component.literal("Tu n'as pas l'autorisation de modifier ton personnage. Demande à un admin.").withStyle(ChatFormatting.RED));
            Network.syncAround(p);
            return;
        }
        CharacterData d = incoming.copy();
        d.clamp();
        boolean first = !cur.created;
        String pass = d.mailPass;
        d.mailPass = "";
        if (!first) {
            // l'état civil ne change pas après la création
            d.birth = cur.birth;
            d.place = cur.place;
            d.sex = cur.sex;
        }
        String[] outfit = d.worn.clone(); // déjà validé par clamp()
        d.worn = new String[]{"", "", "", ""};
        String[] under = com.persomanager.clothing.Layers.fixUnder(d.under, d.sex);
        d.under = new String[]{"", ""};
        d.created = true;
        d.editAllowed = false; // l'autorisation est à usage unique
        CharacterStore.save(p, d);
        refresh(p);
        p.sendSystemMessage(Component.literal("Personnage enregistré !").withStyle(ChatFormatting.GREEN));
        if (first) {
            // Ce qui était déjà porté (personnage réinitialisé) rejoint la collection, puis la tenue choisie est portée telle quelle
            com.persomanager.wardrobe.Wardrobe.giveWorn(p);
            for (com.persomanager.clothing.ClothingSlot sl : com.persomanager.clothing.ClothingSlot.values())
                if (sl != com.persomanager.clothing.ClothingSlot.TOP)
                    com.persomanager.clothing.Clothes.equip(p, sl, com.persomanager.clothing.Clothes.stack(outfit[sl.ordinal()]));
            String[] tops = {"", "", "", under[0], under[1]};
            String top = outfit[com.persomanager.clothing.ClothingSlot.TOP.ordinal()];
            if (!top.isEmpty()) tops[com.persomanager.clothing.Layers.slot(top)] = top;
            com.persomanager.clothing.Layers.equip(p, tops);
            com.persomanager.wardrobe.Wardrobe.giveWorn(p);
            createPapers(p, d, pass);
        }
        else if (!d.firstName.equals(cur.firstName) || !d.lastName.equals(cur.lastName))
            renamePapers(p, cur.firstName, cur.lastName, d.firstName, d.lastName);
    }

    /**
     * Avec MinePhone : changement de nom → nouvelle adresse mail perso (prenom.nom@…) partout (comptes MineChats,
     * MineGram, messages…), carte d'identité refaite au nouveau nom.
     */
    private static void renamePapers(ServerPlayer p, String oldFirst, String oldLast, String first, String last) {
        if (!com.persomanager.Plat.loaded("minephone") || first.isEmpty() || last.isEmpty()) return;
        try {
            Object email = Class.forName("com.minephone.server.People").getMethod("rename", ServerPlayer.class,
                    String.class, String.class, String.class, String.class).invoke(null, p, oldFirst, oldLast, first, last);
            if (email != null && !email.toString().isEmpty())
                p.sendSystemMessage(Component.literal("Nouvelle adresse mail : " + email).withStyle(ChatFormatting.AQUA));
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().warn("Changement de nom MinePhone impossible : {}", e.toString());
        }
    }

    /** Identité révoquée (MinePhone) : le personnage est effacé, le joueur doit en créer un nouveau. */
    public static void resetCharacter(ServerPlayer p) {
        CharacterStore.save(p, new CharacterData());
        refresh(p);
        p.sendSystemMessage(Component.literal("Ton identité a été révoquée : crée un nouveau personnage.").withStyle(ChatFormatting.RED));
        openEditor(p);
    }

    /** À la connexion : révocation faite pendant l'absence du joueur. */
    public static void checkRevoked(ServerPlayer p) {
        if (!com.persomanager.Plat.loaded("minephone")) return;
        try {
            Object r = Class.forName("com.minephone.server.People").getMethod("consumePendingReset", ServerPlayer.class).invoke(null, p);
            if (Boolean.TRUE.equals(r)) resetCharacter(p);
        } catch (Exception ignored) {
            // MinePhone trop ancien
        }
    }

    /** Avec MinePhone : boîte mail particulière + carte d'identité (Info.gouv / ANTS + carte physique). */
    private static void createPapers(ServerPlayer p, CharacterData d, String pass) {
        if (!com.persomanager.Plat.loaded("minephone") || d.firstName.isEmpty() || d.lastName.isEmpty()) return;
        try {
            Class<?> api = Class.forName("com.minephone.api.Identity");
            int cm = Math.round(180 * d.height);
            Object email = api.getMethod("createCharacter", ServerPlayer.class, String.class, String.class, String.class, String.class,
                    String.class, int.class, String.class).invoke(null, p, d.firstName, d.lastName,
                    d.birth.isEmpty() ? "01/01/2000" : d.birth, d.place.isEmpty() ? "Inconnu" : d.place,
                    d.sex.isEmpty() ? "X" : d.sex, cm, pass);
            p.sendSystemMessage(Component.literal("Carte d'identité créée et remise.").withStyle(ChatFormatting.AQUA));
            if (email != null && !email.toString().isEmpty())
                p.sendSystemMessage(Component.literal("Ta boîte mail : " + email).withStyle(ChatFormatting.AQUA));
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().warn("Création des papiers MinePhone impossible : {}", e.toString());
        }
    }

    /** Recalcule hitbox + nom affiché et diffuse la nouvelle apparence. */
    public static void refresh(ServerPlayer p) {
        p.refreshDimensions();
        p.server.getPlayerList().broadcastAll(new net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket(net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action.UPDATE_DISPLAY_NAME, p));
        Network.syncAround(p);
    }

    public static void openEditor(ServerPlayer p) {
        CharacterData d = CharacterStore.get(p);
        Network.sendTo(p, new Network.OpenEditor(d, !d.created));
    }
}
