package com.persomanager.client;

import com.persomanager.CharacterData;
import com.persomanager.api.PersoApi;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/** Côté client de {@link PersoApi} : la texture générée d'un PNJ (null = garder la sienne). */
public final class PersoClientApi {
    private PersoClientApi() {}

    /**
     * Ouvre l'éditeur de personnage sur un PNJ (prénom/nom, sexe, morphologie, visage, peau, tenue ; sans état civil ni mail).
     * {@code onSave} reçoit l'apparence au format {@link CharacterData} ; au mod appelant de l'envoyer à son serveur.
     */
    public static void openEditor(LivingEntity e, java.util.function.Consumer<net.minecraft.nbt.CompoundTag> onSave) {
        CharacterData d = PersoApi.lookOf(e);
        if (d == null) { d = new CharacterData(); d.created = true; d.sex = "F"; }
        net.minecraft.client.Minecraft.getInstance().setScreen(new CharacterScreen(d, e, onSave));
    }

    /**
     * Photo d'identité : la tête du personnage (coiffure comprise), centrée en (cx, cy) sur {@code width} pixels de large.
     * false si l'apparence de ce joueur n'est pas connue du client (l'appelant garde alors sa propre image).
     */
    public static boolean portrait(net.minecraft.client.gui.GuiGraphics g, java.util.UUID owner, float cx, float cy, float width) {
        CharacterData d = com.persomanager.CharacterStore.getClient(owner);
        if (d == null || !d.created) return false;
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        ResourceLocation base = DefaultPlayerSkin.getDefaultSkin(owner);
        if (mc.getConnection() != null) {
            var info = mc.getConnection().getPlayerInfo(owner);
            if (info != null) base = info.getSkinLocation();
        }
        ResourceLocation tex = SkinTinter.get(owner, base, d, d.female());
        if (tex == null) return false;
        return HeadPreview.draw(g, cx, cy, width * 2, d, tex, 0, 0); // la tête mesure un demi-bloc
    }

    public static ResourceLocation skin(LivingEntity e, boolean slim) {
        CharacterData d = PersoApi.lookOf(e);
        if (d == null) return null;
        return SkinTinter.get(e.getUUID(), DefaultPlayerSkin.getDefaultSkin(), d, slim);
    }
}
