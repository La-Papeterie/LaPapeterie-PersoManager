package com.persomanager.wardrobe;

import com.persomanager.clothing.Clothes;
import com.persomanager.clothing.ClothingSlot;
import com.persomanager.clothing.Layers;

/** Catalogue des dressings, commun au client et au serveur : familles (modèle + couleurs), catégories, prix par défaut. */
public final class Shop {
    private Shop() {}

    /** 0 = tout (seulement pour un dressing). */
    public static final String[] CATEGORIES = {"all", "city", "sport", "chic", "summer", "winter"};

    /** Un modèle et toutes ses couleurs partagent prix, catégorie et mise en vente. */
    public static String family(String id) { return Clothes.MODEL.getOrDefault(id, id); }

    /** Prix en centimes. */
    public static long defaultPrice(String family) {
        if (Layers.isUnder(family)) return 800;
        ClothingSlot s = Clothes.SLOT_OF.get(family);
        long euros = s == ClothingSlot.HEAD ? 15 : s == ClothingSlot.TOP ? 35 : s == ClothingSlot.LEGS ? 30 : 40;
        return euros * (Clothes.BRAND.containsKey(family) ? 200 : 100);
    }

    public static int defaultCategory(String id) {
        if (id.matches(".*(jogging|survet|veste_tech|veste_adidos|veste_lezard|veste_volta|short_volta|legging|baskets|volta).*")) return 2;
        if (id.matches(".*(costume|blazer|manteau|talons|chaussures_cuir|chaussures_ville|mocassins|robe_noire|robe_rouge|chemise_blanche|feutre|beret).*")) return 3;
        if (id.matches(".*(short|jupe|robe|debardeur|crop|hawai|sandales|tongs|paille|bob_|tournesol|lin_).*")) return 4;
        if (id.matches(".*(doudoune|parka|pull|bonnet|bottes|col_roule|noel|impermeable|nordik).*")) return 5;
        return 1;
    }

    public static String money(long cents) { return String.format("%d,%02d €", cents / 100, cents % 100); }
}
