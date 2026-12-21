package com.persomanager.clothing;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.persomanager.PersoManager;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.persomanager.reg.DeferredRegister;
import com.persomanager.reg.RegistryObject;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Catalogue des vêtements, lu depuis persomanager_clothes.json (généré par tools/gen_clothes.py avec les textures).
 * Chaque vêtement est un objet qui se porte dans un emplacement Curios dédié (clothing_head/top/legs/feet).
 */
public final class Clothes {
    private Clothes() {}

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(net.minecraft.core.registries.BuiltInRegistries.ITEM, PersoManager.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(net.minecraft.core.registries.Registries.CREATIVE_MODE_TAB, PersoManager.MODID);

    public static final Map<String, RegistryObject<Item>> BY_ID = new LinkedHashMap<>();
    public static final Map<String, ClothingSlot> SLOT_OF = new LinkedHashMap<>();
    public static final Map<String, String> NAME_OF = new LinkedHashMap<>();
    /** Déclinaisons de couleur : modèle dont elles reprennent les calques (_t teinté, _d détails) et couleur RVB. */
    public static final Map<String, String> MODEL = new LinkedHashMap<>();
    public static final Map<String, Integer> TINT = new LinkedHashMap<>();
    /** Sous-vêtements : pièces à part (couche de base), absentes des listes de vêtements classiques. */
    public static final List<String> UNDER = new ArrayList<>();
    public static final Map<ClothingSlot, List<String>> BY_SLOT = new EnumMap<>(ClothingSlot.class);
    /** Volumes en plus (visière, bord de chapeau, capuche, semelles…) : boîtes colorées attachées à une partie du corps. */
    public static final Map<String, List<Extra>> EXTRAS = new LinkedHashMap<>();
    /** "F" = plutôt féminin, "M" = plutôt masculin, "" = mixte (sert au tirage aléatoire). */
    public static final Map<String, String> GENDER = new LinkedHashMap<>();
    public static final Map<String, String> BRAND = new LinkedHashMap<>();

    /** part : head, body, right_arm, left_arm, right_leg, left_leg ; box = x, y, z, l, h, p ; rot en degrés. */
    public record Extra(String part, float[] box, int color, float[] rot) {}

    static {
        for (ClothingSlot s : ClothingSlot.values()) BY_SLOT.put(s, new ArrayList<>());
        try (var in = Clothes.class.getResourceAsStream("/persomanager_clothes.json")) {
            JsonArray arr = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray();
            for (JsonElement el : arr) {
                JsonObject o = el.getAsJsonObject();
                String id = o.get("id").getAsString();
                ClothingSlot slot = ClothingSlot.valueOf(o.get("slot").getAsString());
                SLOT_OF.put(id, slot);
                NAME_OF.put(id, o.get("name").getAsString());
                if (o.has("under")) UNDER.add(id); else BY_SLOT.get(slot).add(id);
                GENDER.put(id, o.has("gender") ? o.get("gender").getAsString() : "");
                if (o.has("brand")) BRAND.put(id, o.get("brand").getAsString());
                if (o.has("tint")) { MODEL.put(id, o.get("model").getAsString()); TINT.put(id, Integer.parseInt(o.get("tint").getAsString(), 16)); }
                List<Extra> ex = new ArrayList<>();
                if (o.has("extras")) for (JsonElement x : o.getAsJsonArray("extras")) {
                    JsonObject xo = x.getAsJsonObject();
                    ex.add(new Extra(xo.get("part").getAsString(), floats(xo.getAsJsonArray("box")), Integer.parseInt(xo.get("color").getAsString(), 16),
                            xo.has("rot") ? floats(xo.getAsJsonArray("rot")) : new float[3]));
                }
                EXTRAS.put(id, ex);
                BY_ID.put(id, ITEMS.register(id, () -> new ClothingItem(slot, id, new Item.Properties().stacksTo(1))));
            }
        } catch (Exception e) {
            throw new IllegalStateException("persomanager_clothes.json illisible", e);
        }
    }

    private static float[] floats(JsonArray a) {
        float[] f = new float[a.size()];
        for (int i = 0; i < f.length; i++) f[i] = a.get(i).getAsFloat();
        return f;
    }

    /** Dressing qui vend ce vêtement : les sous-vêtements du bas vont avec les bas. */
    public static ClothingSlot shopSlot(String id) {
        return com.persomanager.clothing.Layers.slot(id) == com.persomanager.clothing.Layers.UNDER_BOTTOM ? ClothingSlot.LEGS : SLOT_OF.get(id);
    }

    /** Vêtements d'un dressing. */
    public static List<String> shopList(ClothingSlot slot) {
        List<String> l = new ArrayList<>(BY_SLOT.get(slot));
        for (String id : UNDER) if (shopSlot(id) == slot) l.add(id);
        return l;
    }

    public static boolean valid(String id, ClothingSlot slot) { return id.isEmpty() || SLOT_OF.get(id) == slot; }

    public static String name(String id) { return id.isEmpty() ? "Aucun" : NAME_OF.getOrDefault(id, id); }

    public static ItemStack stack(String id) {
        RegistryObject<Item> o = BY_ID.get(id);
        return o == null ? ItemStack.EMPTY : new ItemStack(o.get());
    }

    /** Pièce voisine dans le catalogue d'un emplacement ("" = rien porté fait partie du cycle). */
    public static String cycle(ClothingSlot slot, String cur, int dir) {
        List<String> l = new ArrayList<>(BY_SLOT.get(slot));
        l.add(0, "");
        int i = Math.max(0, l.indexOf(cur));
        return l.get(Math.floorMod(i + dir, l.size()));
    }

    /** Tenue au hasard : une pièce par emplacement (chapeau une fois sur deux), adaptée au sexe ("F", "M" ou autre). */
    public static String[] random(Random r) { return random(r, ""); }

    public static String[] random(Random r, String sex) {
        String[] out = new String[4];
        String avoid = "F".equals(sex) ? "M" : "M".equals(sex) ? "F" : "";
        for (ClothingSlot s : ClothingSlot.values()) {
            List<String> l = new ArrayList<>(BY_SLOT.get(s));
            if (!avoid.isEmpty()) l.removeIf(id -> avoid.equals(GENDER.get(id)));
            out[s.ordinal()] = (s == ClothingSlot.HEAD && r.nextBoolean()) || l.isEmpty() ? "" : l.get(r.nextInt(l.size()));
        }
        // une robe va avec une jupe
        return out;
    }

    /** Inventaire Trinkets du vêtement (null si l'entité n'a pas cet emplacement). */
    private static net.minecraft.world.Container inv(LivingEntity e, ClothingSlot slot) {
        return dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(e)
                .map(c -> c.getInventory().getOrDefault(slot.curiosId, java.util.Map.of()).get("clothing"))
                .orElse(null);
    }

    public static boolean hasSlots(LivingEntity e) { return inv(e, ClothingSlot.TOP) != null; }

    /** Vêtement porté dans un emplacement ("" si rien). Fonctionne côté client pour tous les joueurs visibles. */
    public static ItemStack worn(LivingEntity e, ClothingSlot slot) {
        var c = inv(e, slot);
        return c == null || c.getContainerSize() == 0 ? ItemStack.EMPTY : c.getItem(0);
    }

    public static void equip(LivingEntity e, ClothingSlot slot, ItemStack stack) {
        var c = inv(e, slot);
        if (c != null && c.getContainerSize() > 0) c.setItem(0, stack);
    }

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("vetements", () -> net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup.builder()
            .title(Component.literal("Vêtements"))
            .icon(() -> BY_ID.isEmpty() ? ItemStack.EMPTY : new ItemStack(BY_ID.values().iterator().next().get()))
            .displayItems((params, out) -> {
                com.persomanager.wardrobe.Furniture.ALL.forEach(o -> out.accept(o.get()));
                BY_ID.values().forEach(o -> out.accept(o.get()));
            })
            .build());

    public static void register() {
        ITEMS.register();
        TABS.register();
    }
}
