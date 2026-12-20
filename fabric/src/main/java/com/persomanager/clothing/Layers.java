package com.persomanager.clothing;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Hauts superposés : 0 = t-shirt (ou chemise, polo, robe…), 1 = pull ou sweat, 2 = doudoune, veste ou manteau.
 * L'emplacement « haut » contient le t-shirt ; le pull et la doudoune sont notés sur cet objet.
 */
public final class Layers {
    private Layers() {}

    public static final String DEFAULT_BASE = "tshirt_blanc";
    private static final String[] KEYS = {"", "Pull", "Manteau"};

    public static int level(String id) {
        if (id.matches("(doudoune|parka|manteau|impermeable|blazer|veste_costume|veste_cuir|veste_jean).*")) return 2;
        if (id.matches("(pull|sweat|cardigan|veste_tech|veste_adidos|veste_lezard|veste_volta|veste_survet).*")) return 1;
        return 0;
    }

    /** Hauts portés par niveau, "" = rien. */
    public static String[] of(ItemStack stack) {
        String[] out = {"", "", ""};
        if (!(stack.getItem() instanceof ClothingItem ci) || ci.slot != ClothingSlot.TOP) return out;
        out[level(ci.id)] = ci.id;
        for (int i = 1; i < 3; i++)
            if (stack.hasTag() && Clothes.SLOT_OF.get(stack.getTag().getString(KEYS[i])) == ClothingSlot.TOP) out[i] = stack.getTag().getString(KEYS[i]);
        return out;
    }

    /** Pull ou sweat à capuche porté, "" sinon. */
    public static String hoodId(ItemStack stack) {
        for (String id : of(stack))
            if (ClothingItem.hasHood(id)) return id;
        return "";
    }

    /** Habille le haut : sans t-shirt, on met le t-shirt blanc. Garde l'état de la capuche. */
    public static void equip(LivingEntity e, String[] tops) {
        ItemStack old = Clothes.worn(e, ClothingSlot.TOP);
        ItemStack s = Clothes.stack(tops[0].isEmpty() ? DEFAULT_BASE : tops[0]);
        CompoundTag t = new CompoundTag();
        if (old.hasTag() && old.getTag().getBoolean("Capuche")) t.putBoolean("Capuche", true);
        for (int i = 1; i < 3; i++) if (!tops[i].isEmpty()) t.putString(KEYS[i], tops[i]);
        if (!t.isEmpty()) s.setTag(t);
        Clothes.equip(e, ClothingSlot.TOP, s);
    }
}
