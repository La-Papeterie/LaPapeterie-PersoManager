package com.persomanager.client;

import com.persomanager.clothing.ClothingSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;

import java.lang.reflect.Constructor;

/**
 * Smooth Player Animations remplace le modèle du joueur par un maillage qui se plie (coudes, genoux, buste) ; seuls ses
 * propres modèles d'armure (RigArmorModel) suivent ce pliage. Les vêtements utilisent donc un RigArmorModel quand le
 * modèle parent est celui de SPA, sinon le modèle classique.
 */
final class SpaCompat {
    private SpaCompat() {}

    private static final String RIG_PLAYER = "com.huaxiaosheng.spapacks.client.RigPlayerModel";
    private static final String RIG_ARMOR = "com.huaxiaosheng.spapacks.client.RigArmorModel";
    private static final String[] SLOT_FIELD = {"HEAD", "CHEST", "LEGS", "FEET"}; // même ordre que ClothingSlot
    private static boolean broken;
    private static Constructor<?> ctor;
    private static boolean[][] slots;
    private static final HumanoidModel<?>[] MODELS = new HumanoidModel<?>[ClothingSlot.values().length + 3];

    /** Modèle plié pour ce vêtement, ou null sans SPA (ou si SPA a changé et que la réflexion échoue). */
    @SuppressWarnings("unchecked")
    static <T extends net.minecraft.world.entity.LivingEntity> HumanoidModel<T> clothing(HumanoidModel<?> parent, ClothingSlot slot, int i, float inflate) {
        if (broken || !parent.getClass().getName().equals(RIG_PLAYER)) return null;
        if (MODELS[i] == null) {
            try {
                if (ctor == null) {
                    Class<?> c = Class.forName(RIG_ARMOR);
                    ctor = c.getConstructor(ModelPart.class, float.class, boolean[].class);
                    slots = new boolean[SLOT_FIELD.length][];
                    for (int k = 0; k < SLOT_FIELD.length; k++) slots[k] = (boolean[]) c.getField(SLOT_FIELD[k]).get(null);
                }
                ModelPart root = LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, false), 64, 64).bakeRoot();
                MODELS[i] = (HumanoidModel<?>) ctor.newInstance(root, inflate, slots[slot.ordinal()]);
            } catch (Throwable t) {
                broken = true;
                com.mojang.logging.LogUtils.getLogger().warn("Smooth Player Animations : vêtements non pliés ({})", t.toString());
                return null;
            }
        }
        return (HumanoidModel<T>) MODELS[i];
    }
}
