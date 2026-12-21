package com.persomanager.clothing;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Couches du haut, de l'intérieur vers l'extérieur :
 * 3 = sous-vêtement haut, 4 = sous-vêtement bas (fixes : on les change, on ne les retire pas),
 * 0 = t-shirt, chemise, robe…, 1 = pull ou sweat, 2 = doudoune, veste ou manteau.
 * L'emplacement « haut » contient la première pièce portée ; les autres sont notées sur cet objet.
 */
public final class Layers {
    private Layers() {}

    public static final int COUNT = 5, UNDER_TOP = 3, UNDER_BOTTOM = 4;
    private static final String[] KEYS = {"", "Pull", "Manteau", "SousHaut", "SousBas"};

    /** Couche d'un vêtement. */
    public static int slot(String id) {
        if (id.matches("(soutien_gorge|brassiere|maillot_corps).*")) return UNDER_TOP;
        if (id.matches("(slip|boxer|calecon|culotte|shorty)_.*")) return UNDER_BOTTOM;
        if (id.matches("(doudoune|parka|manteau|impermeable|blazer|veste_costume|veste_cuir|veste_jean).*")) return 2;
        if (id.matches("(pull|sweat|cardigan|veste_tech|veste_adidos|veste_lezard|veste_volta|veste_survet).*")) return 1;
        return 0;
    }

    public static boolean isUnder(String id) { return slot(id) >= UNDER_TOP; }

    /** Vêtements portés par couche, "" = rien. */
    public static String[] of(ItemStack stack) {
        String[] out = new String[COUNT];
        java.util.Arrays.fill(out, "");
        if (!(stack.getItem() instanceof ClothingItem ci) || ci.slot != ClothingSlot.TOP) return out;
        out[slot(ci.id)] = ci.id;
        for (int i = 1; i < COUNT; i++)
            if (stack.hasTag() && Clothes.SLOT_OF.get(stack.getTag().getString(KEYS[i])) == ClothingSlot.TOP) out[i] = stack.getTag().getString(KEYS[i]);
        return out;
    }

    /** Pull ou sweat à capuche porté, "" sinon. */
    public static String hoodId(ItemStack stack) {
        for (String id : of(stack))
            if (ClothingItem.hasHood(id)) return id;
        return "";
    }

    /** Habille le haut. L'objet porté est la pièce la plus extérieure du t-shirt, sinon un sous-vêtement ; garde l'état de la capuche. */
    public static void equip(LivingEntity e, String[] tops) {
        ItemStack old = Clothes.worn(e, ClothingSlot.TOP);
        int carrier = -1;
        for (int i : new int[]{0, UNDER_TOP, UNDER_BOTTOM, 1, 2}) if (!tops[i].isEmpty()) { carrier = i; break; }
        if (carrier < 0) { Clothes.equip(e, ClothingSlot.TOP, ItemStack.EMPTY); return; }
        ItemStack s = Clothes.stack(tops[carrier]);
        CompoundTag t = new CompoundTag();
        if (old.hasTag() && old.getTag().getBoolean("Capuche")) t.putBoolean("Capuche", true);
        for (int i = 1; i < COUNT; i++) if (i != carrier && !tops[i].isEmpty()) t.putString(KEYS[i], tops[i]);
        if (!t.isEmpty()) s.setTag(t);
        Clothes.equip(e, ClothingSlot.TOP, s);
    }

    /** Choix {haut, bas} rendu conforme : pièce inconnue ou du mauvais type refusée, défaut là où une pièce est obligatoire (bas ; haut si F). */
    public static String[] fixUnder(String[] u, String sex) {
        String[] def = defaultUnder(sex);
        boolean top = isUnderPiece(u[0], UNDER_TOP), bottom = isUnderPiece(u[1], UNDER_BOTTOM);
        return new String[]{top ? u[0] : def[0], bottom ? u[1] : def[1]};
    }

    public static boolean isUnderPiece(String id, int layer) { return Clothes.UNDER.contains(id) && slot(id) == layer; }

    /** Sous-vêtement par défaut selon le sexe du personnage : {haut, bas}. */
    public static String[] defaultUnder(String sex) {
        return switch (sex) {
            case "F" -> new String[]{"soutien_gorge_blanc", "culotte_blanche"};
            case "M" -> new String[]{"", "boxer_gris"};
            default -> new String[]{"", "slip_blanc"};
        };
    }
}
