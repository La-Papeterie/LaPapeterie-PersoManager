package com.persomanager.wardrobe;

import com.persomanager.CharacterStore;
import com.persomanager.Network;
import com.persomanager.clothing.Clothes;
import com.persomanager.clothing.ClothingItem;
import com.persomanager.clothing.ClothingSlot;
import com.persomanager.clothing.Layers;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Serveur : collection de vêtements de chaque joueur (données persistantes, séparées du personnage),
 * tenues enregistrées, achats au dressing et actions faites depuis les menus.
 */
public final class Wardrobe {
    private Wardrobe() {}

    private static final String KEY = "persomanager_wardrobe";
    public static final int OUTFITS = 10;

    // ---- Collection ----

    private static CompoundTag data(Player p) {
        CompoundTag root = ((com.persomanager.PersistentData) p).persomanager$data();
        CompoundTag persisted = root.getCompound("PlayerPersisted");
        root.put("PlayerPersisted", persisted);
        CompoundTag w = persisted.getCompound(KEY);
        persisted.put(KEY, w);
        return w;
    }

    public static Set<String> owned(Player p) {
        Set<String> s = new LinkedHashSet<>();
        ListTag l = data(p).getList("owned", Tag.TAG_STRING);
        for (int i = 0; i < l.size(); i++) if (Clothes.BY_ID.containsKey(l.getString(i))) s.add(l.getString(i));
        return s;
    }

    /** @return false si le joueur l'avait déjà. */
    public static boolean give(Player p, String id) {
        if (!Clothes.BY_ID.containsKey(id) || owned(p).contains(id)) return false;
        CompoundTag w = data(p);
        ListTag l = w.getList("owned", Tag.TAG_STRING);
        l.add(StringTag.valueOf(id));
        w.put("owned", l);
        return true;
    }

    public static void giveWorn(ServerPlayer p) {
        for (ClothingSlot s : ClothingSlot.values())
            if (Clothes.worn(p, s).getItem() instanceof ClothingItem ci) give(p, ci.id);
        for (String id : Layers.of(Clothes.worn(p, ClothingSlot.TOP))) give(p, id);
    }

    /** Un personnage créé porte toujours des sous-vêtements (le haut pour un perso féminin) ; le reste se met par-dessus. */
    public static void dress(ServerPlayer p) {
        if (!CharacterStore.get(p).created) return;
        String[] tops = Layers.of(Clothes.worn(p, ClothingSlot.TOP));
        String[] def = Layers.defaultUnder(CharacterStore.get(p).sex);
        boolean change = false;
        if (tops[Layers.UNDER_BOTTOM].isEmpty()) { tops[Layers.UNDER_BOTTOM] = def[1]; change = true; }
        if (tops[Layers.UNDER_TOP].isEmpty() && !def[0].isEmpty()) { tops[Layers.UNDER_TOP] = def[0]; change = true; }
        if (!change) return;
        for (String id : tops) if (!id.isEmpty()) give(p, id);
        Layers.equip(p, tops);
    }

    /** Une seule fois : les vêtements portés, en inventaire et dans le coffre de l'Ender rejoignent la collection. */
    public static void migrate(ServerPlayer p) {
        CompoundTag w = data(p);
        if (w.getBoolean("migrated")) return;
        giveWorn(p);
        int n = absorb(p, p.getInventory()) + absorb(p, p.getEnderChestInventory());
        w.putBoolean("migrated", true);
        if (n > 0) p.sendSystemMessage(Component.translatable("msg.persomanager.migrated", n).withStyle(ChatFormatting.AQUA));
    }

    private static int absorb(ServerPlayer p, Container c) {
        int n = 0;
        for (int i = 0; i < c.getContainerSize(); i++) {
            if (c.getItem(i).getItem() instanceof ClothingItem ci) {
                give(p, ci.id);
                c.setItem(i, ItemStack.EMPTY);
                n++;
            }
        }
        return n;
    }

    // ---- Menus ----

    public static void open(ServerPlayer p, BlockPos pos) { send(p, pos, true); }

    /** Envoie l'état du menu ; {@code open} = l'ouvrir, sinon seulement le rafraîchir. */
    private static void send(ServerPlayer p, BlockPos pos, boolean open) {
        if (!(p.level().getBlockState(pos).getBlock() instanceof ClothesBlock block)) return;
        giveWorn(p);
        CompoundTag t = new CompoundTag();
        t.putBoolean("open", open);
        t.putLong("pos", pos.asLong());
        ListTag own = new ListTag();
        owned(p).forEach(id -> own.add(StringTag.valueOf(id)));
        t.put("owned", own);
        CompoundTag worn = new CompoundTag();
        for (ClothingSlot s : ClothingSlot.values())
            if (Clothes.worn(p, s).getItem() instanceof ClothingItem ci) worn.putString(s.name(), ci.id);
        String[] tops = Layers.of(Clothes.worn(p, ClothingSlot.TOP));
        String[] wk = {"TOP", "MID", "OUTER", "SOUSH", "SOUSB"};
        for (int i = 0; i < wk.length; i++) worn.putString(wk[i], tops[i]);
        t.putBoolean("female", CharacterStore.get(p).female());
        t.put("worn", worn);
        t.putBoolean("hoodable", !Layers.hoodId(Clothes.worn(p, ClothingSlot.TOP)).isEmpty());
        if (block.slot == null) {
            t.put("outfits", data(p).getCompound("outfits").copy());
        } else {
            t.putString("slot", block.slot.name());
            t.putInt("cat", p.level().getBlockState(pos).getValue(ClothesBlock.CATEGORY));
            t.put("shop", ShopData.get(p.server).save(new CompoundTag()));
            t.putBoolean("admin", p.hasPermissions(2));
            t.putLong("balance", Money.balance(p));
        }
        Network.sendMenu(p, t);
    }

    /** Action envoyée par un menu : tout est revérifié ici. */
    public static void action(ServerPlayer p, CompoundTag a) {
        BlockPos pos = BlockPos.of(a.getLong("pos"));
        if (p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64 || !p.level().isLoaded(pos)) return;
        if (!(p.level().getBlockState(pos).getBlock() instanceof ClothesBlock block)) return;
        String type = a.getString("type"), id = a.getString("id");
        if (block.slot == null) wardrobe(p, type, id, a);
        else dressing(p, block.slot, pos, type, id, a);
        dress(p);
        send(p, pos, false);
    }

    private static void wardrobe(ServerPlayer p, String type, String id, CompoundTag a) {
        switch (type) {
            case "wear" -> {
                ClothingSlot s = Clothes.SLOT_OF.get(id);
                if (s != null && owned(p).contains(id)) { wear(p, s, id); sound(p, 1f); }
            }
            case "off" -> {
                ClothingSlot s = slot(a.getString("slot"));
                if (s == ClothingSlot.TOP) {
                    // on retire le haut, le pull ou la veste ; le sous-vêtement du haut seulement pour un perso non féminin ; jamais le bas
                    int layer = a.getInt("layer");
                    String[] tops = Layers.of(Clothes.worn(p, s));
                    if (layer >= 0 && layer < Layers.UNDER_BOTTOM && (layer != Layers.UNDER_TOP || !CharacterStore.get(p).female())) {
                        tops[layer] = "";
                        Layers.equip(p, tops);
                        sound(p, 0.8f);
                    }
                } else if (s != null) { Clothes.equip(p, s, ItemStack.EMPTY); sound(p, 0.8f); }
            }
            case "hood" -> ClothingItem.toggle(p, ClothingSlot.TOP, "Capuche");
            case "visor" -> ClothingItem.toggle(p, ClothingSlot.HEAD, "Envers");
            case "save", "apply", "delete" -> outfit(p, type, a.getInt("index"), a.getString("name"));
            default -> {}
        }
    }

    private static void outfit(ServerPlayer p, String type, int index, String name) {
        if (index < 0 || index >= OUTFITS) return;
        CompoundTag w = data(p), all = w.getCompound("outfits");
        w.put("outfits", all);
        String k = Integer.toString(index);
        switch (type) {
            case "save" -> {
                CompoundTag o = new CompoundTag();
                name = name.strip();
                o.putString("name", name.length() > 24 ? name.substring(0, 24) : name);
                for (ClothingSlot s : ClothingSlot.values())
                    if (Clothes.worn(p, s).getItem() instanceof ClothingItem ci) o.putString(s.name(), ci.id);
                String[] tops = Layers.of(Clothes.worn(p, ClothingSlot.TOP));
                String[] ok = {"TOP", "MID", "OUTER", "SOUSH", "SOUSB"};
                for (int i = 0; i < ok.length; i++) o.putString(ok[i], tops[i]);
                all.put(k, o);
            }
            case "apply" -> {
                if (!all.contains(k)) return;
                CompoundTag o = all.getCompound(k);
                Set<String> own = owned(p);
                for (ClothingSlot s : ClothingSlot.values()) {
                    String id = o.getString(s.name());
                    if (s == ClothingSlot.TOP) { applyTops(p, o, own); continue; }
                    Clothes.equip(p, s, own.contains(id) ? Clothes.stack(id) : ItemStack.EMPTY);
                }
                sound(p, 1f);
            }
            default -> all.remove(k);
        }
    }

    private static void wear(ServerPlayer p, ClothingSlot s, String id) {
        if (s != ClothingSlot.TOP) { Clothes.equip(p, s, Clothes.stack(id)); return; }
        String[] tops = Layers.of(Clothes.worn(p, s));
        tops[Layers.slot(id)] = id;
        Layers.equip(p, tops);
    }

    /** Tenue enregistrée : une ancienne tenue peut n'avoir qu'un pull ou une doudoune en « haut ». */
    private static void applyTops(ServerPlayer p, CompoundTag o, Set<String> own) {
        String[] now = Layers.of(Clothes.worn(p, ClothingSlot.TOP));
        String[] tops = {"", "", "", now[3], now[4]}; // les sous-vêtements d'une ancienne tenue qui n'en note pas restent
        boolean unders = o.contains("SOUSB");
        if (unders) tops[3] = "";
        for (String key : new String[]{"TOP", "MID", "OUTER", "SOUSH", "SOUSB"}) {
            String id = o.getString(key);
            if (own.contains(id)) tops[Layers.slot(id)] = id;
        }
        if (tops[Layers.UNDER_BOTTOM].isEmpty()) tops[Layers.UNDER_BOTTOM] = now[Layers.UNDER_BOTTOM];
        if (!o.contains("TOP") && now[0].length() > 0 && tops[0].isEmpty()) tops[0] = now[0];
        Layers.equip(p, tops);
    }

    private static void dressing(ServerPlayer p, ClothingSlot slot, BlockPos pos, String type, String id, CompoundTag a) {
        ShopData shop = ShopData.get(p.server);
        switch (type) {
            case "buy" -> {
                int cat = p.level().getBlockState(pos).getValue(ClothesBlock.CATEGORY);
                if (Layers.isUnder(id) || Clothes.shopSlot(id) != slot || owned(p).contains(id)) return;
                ShopData.Entry e = shop.entry(Shop.family(id));
                if (!e.sold() || (cat != 0 && e.category() != cat)) return;
                if (!Money.pay(p, e.price(), "Dressing : " + Clothes.name(id))) {
                    p.displayClientMessage(Component.translatable("msg.persomanager.no_money", Shop.money(e.price())).withStyle(ChatFormatting.RED), true);
                    return;
                }
                give(p, id);
                p.displayClientMessage(Component.translatable("msg.persomanager.bought", Clothes.name(id)).withStyle(ChatFormatting.GREEN), true);
                p.level().playSound(null, p.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1f);
            }
            case "admin_item" -> {
                if (!p.hasPermissions(2) || Layers.isUnder(id) || Clothes.shopSlot(id) != slot) return;
                shop.set(Shop.family(id), new ShopData.Entry(Math.max(0, a.getLong("price")),
                        Math.floorMod(a.getInt("category"), Shop.CATEGORIES.length), a.getBoolean("sold")));
            }
            case "admin_block" -> {
                if (p.hasPermissions(2)) ClothesBlock.setCategory(p.level(), pos, Math.floorMod(a.getInt("category"), Shop.CATEGORIES.length));
            }
            default -> {}
        }
    }

    private static ClothingSlot slot(String name) {
        for (ClothingSlot s : ClothingSlot.values()) if (s.name().equals(name)) return s;
        return null;
    }

    private static void sound(ServerPlayer p, float pitch) {
        p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 0.6f, pitch);
    }
}
