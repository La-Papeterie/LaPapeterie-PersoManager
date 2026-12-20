package com.persomanager.wardrobe;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

/** Réglages des dressings faits par les admins (seuls les articles modifiés sont enregistrés). */
public final class ShopData extends SavedData {
    public record Entry(long price, int category, boolean sold) {}

    private final Map<String, Entry> entries = new HashMap<>();

    public static ShopData get(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(ShopData::load, ShopData::new, "persomanager_shop");
    }

    public Entry entry(String family) { return orDefault(entries.get(family), family); }

    private static Entry orDefault(Entry e, String family) {
        return e != null ? e : new Entry(Shop.defaultPrice(family), Shop.defaultCategory(family), true);
    }

    /** Côté client : lit un article dans la sauvegarde reçue. */
    public static Entry entry(CompoundTag saved, String family) {
        return orDefault(saved.contains(family) ? decode(saved.getCompound(family)) : null, family);
    }

    public void set(String family, Entry e) {
        entries.put(family, e);
        setDirty();
    }

    private static Entry decode(CompoundTag t) { return new Entry(t.getLong("price"), t.getInt("category"), t.getBoolean("sold")); }

    private static ShopData load(CompoundTag t) {
        ShopData d = new ShopData();
        for (String k : t.getAllKeys()) d.entries.put(k, decode(t.getCompound(k)));
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        entries.forEach((k, e) -> {
            CompoundTag c = new CompoundTag();
            c.putLong("price", e.price());
            c.putInt("category", e.category());
            c.putBoolean("sold", e.sold());
            t.put(k, c);
        });
        return t;
    }
}
