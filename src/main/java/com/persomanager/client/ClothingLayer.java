package com.persomanager.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.persomanager.CharacterData;
import com.persomanager.CharacterStore;
import com.persomanager.PersoManager;
import com.persomanager.clothing.ClothingItem;
import com.persomanager.clothing.ClothingSlot;
import com.persomanager.clothing.Clothes;
import com.persomanager.clothing.Layers;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.EntityRenderersEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Dessine les vêtements portés comme une armure, sur les joueurs et sur toute entité au modèle humanoïde
 * (citoyens MineColonies, zombies…) : un modèle de joueur légèrement gonflé par emplacement, texturé au format skin 64x64
 * (textures/clothing/&lt;id&gt;.png, variante _slim pour les hauts sur bras fins), plus des volumes en relief
 * (visière, bord de chapeau, capuche, semelles…) et la poitrine pour les personnages féminins.
 */
public class ClothingLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    /** Gonflement par emplacement (HEAD, TOP, LEGS, FEET) : au-dessus de la couche "veste" du skin (0,25), sous l'armure (≥0,5). */
    private static final float[] INFLATE = {0.62f, 0.36f, 0.28f, 0.32f, 0.43f, 0.49f, 0.12f};
    private static final ResourceLocation FABRIC = new ResourceLocation(PersoManager.MODID, "textures/clothing/_fabric.png");

    /** Modèles : un par emplacement, puis le pull (4) et la doudoune (5), un peu plus gonflés que le t-shirt. */
    private static ClothingSlot slotOf(int i) { return i < 4 ? ClothingSlot.values()[i] : ClothingSlot.TOP; }

    private static ModelLayerLocation loc(int i, boolean slim) {
        return new ModelLayerLocation(new ResourceLocation(PersoManager.MODID, "clothing_" + slotOf(i).name().toLowerCase() + (i < 4 ? "" : "_" + i) + (slim ? "_slim" : "")), "main");
    }

    public static void registerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions e) {
        for (int i = 0; i < INFLATE.length; i++)
            for (boolean slim : new boolean[]{false, true}) {
                float f = INFLATE[i];
                int i2 = i;
                e.registerLayerDefinition(loc(i2, slim), () -> LayerDefinition.create(PlayerModel.createMesh(new CubeDeformation(f), slim), 64, 64));
            }
    }

    // ------------------------------------------------------------------ Volumes en relief

    private static final Map<String, List<ModelPart[]>> EXTRA_PARTS = new HashMap<>();

    /** Pour chaque volume : [support qui suit la partie du corps, boîte]. Construit une fois par vêtement. */
    private static List<ModelPart[]> extras(String id, float grow) {
        return EXTRA_PARTS.computeIfAbsent(id + "/" + grow, key -> {
            List<ModelPart[]> out = new ArrayList<>();
            for (Clothes.Extra x : Clothes.EXTRAS.getOrDefault(id, List.of())) {
                MeshDefinition mesh = new MeshDefinition();
                float[] b = x.box();
                mesh.getRoot().addOrReplaceChild("x", CubeListBuilder.create().texOffs(0, 0).addBox(b[0], b[1], b[2], b[3], b[4], b[5], new CubeDeformation(grow)),
                        PartPose.rotation((float) Math.toRadians(x.rot()[0]), (float) Math.toRadians(x.rot()[1]), (float) Math.toRadians(x.rot()[2])));
                out.add(new ModelPart[]{LayerDefinition.create(mesh, 64, 64).bakeRoot()});
            }
            return out;
        });
    }

    // ------------------------------------------------------------------ Capuche relevée

    private static ModelPart hood;
    private static final Map<String, Integer> HOOD_COLOR = new HashMap<>();

    static boolean hoodUp(LivingEntity e) { return ClothingItem.hooded(Clothes.worn(e, ClothingSlot.TOP)); }

    /** Capuche : dessus, arrière, côtés et rebord autour du visage, un peu plus large que la tête. */
    private static ModelPart hood() {
        if (hood == null) {
            MeshDefinition mesh = new MeshDefinition();
            CubeListBuilder c = CubeListBuilder.create().texOffs(0, 0)
                    .addBox(-5.2f, -9.2f, -5.0f, 10.4f, 1.0f, 10.6f)   // dessus
                    .addBox(-5.2f, -8.2f, 4.6f, 10.4f, 9.0f, 1.0f)     // arrière, tombe sur la nuque
                    .addBox(-5.2f, -8.2f, -5.0f, 0.8f, 8.6f, 9.6f)     // côté gauche
                    .addBox(4.4f, -8.2f, -5.0f, 0.8f, 8.6f, 9.6f)      // côté droit
                    .addBox(-4.4f, -8.2f, -5.2f, 8.8f, 0.7f, 0.8f)     // rebord du front
                    .addBox(-4.6f, -7.5f, -5.4f, 0.7f, 7.6f, 0.9f)     // rebords des joues
                    .addBox(3.9f, -7.5f, -5.4f, 0.7f, 7.6f, 0.9f);
            mesh.getRoot().addOrReplaceChild("x", c, PartPose.ZERO);
            hood = LayerDefinition.create(mesh, 64, 64).bakeRoot();
        }
        return hood;
    }

    /** Couleur du tissu : moyenne d'un coin du devant du sweat (hors logo et fermeture). */
    private static int hoodColor(String id) {
        if (Clothes.TINT.containsKey(id)) return Clothes.TINT.get(id);
        return HOOD_COLOR.computeIfAbsent(id, k -> {
            try (var in = net.minecraft.client.Minecraft.getInstance().getResourceManager()
                    .open(new ResourceLocation(PersoManager.MODID, "textures/clothing/" + k + ".png"));
                 var img = com.mojang.blaze3d.platform.NativeImage.read(in)) {
                float sc = img.getWidth() / 64f; long r = 0, g = 0, b = 0, n = 0;
                for (int y = (int) (26 * sc); y < (int) (29 * sc); y++) for (int x = (int) (20.5f * sc); x < (int) (22.5f * sc); x++) {
                    int p = img.getPixelRGBA(x, y); // ABGR
                    if ((p >>> 24) < 128) continue;
                    r += p & 255; g += (p >> 8) & 255; b += (p >> 16) & 255; n++;
                }
                return n == 0 ? 0x808080 : (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
            } catch (Exception e) { return 0x808080; }
        });
    }

    /** Texture qui porte le tissu d'un vêtement (calque teint pour une déclinaison de couleur). */
    static String fabricFile(String id) { String m = Clothes.MODEL.get(id); return m == null ? id : m + "_t"; }

    private static ModelPart partOf(HumanoidModel<?> m, String name) {
        return switch (name) {
            case "head" -> m.head;
            case "right_arm" -> m.rightArm;
            case "left_arm" -> m.leftArm;
            case "right_leg" -> m.rightLeg;
            case "left_leg" -> m.leftLeg;
            default -> m.body;
        };
    }

    // ------------------------------------------------------------------ Couche

    private final PlayerModel<T>[] models;
    private final boolean slim;

    @SuppressWarnings("unchecked")
    public ClothingLayer(RenderLayerParent<T, M> parent, net.minecraft.client.model.geom.EntityModelSet set, boolean slim) {
        super(parent);
        this.slim = slim;
        models = new PlayerModel[INFLATE.length];
        for (int i = 0; i < INFLATE.length; i++)
            models[i] = new PlayerModel<>(set.bakeLayer(loc(i, slim)), slim);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buffers, int light, T entity, float limbSwing,
                       float limbSwingAmount, float partial, float age, float headYaw, float headPitch) {
        if (entity.isInvisible()) return;
        // Dans l'éditeur, l'aperçu montre la tenue en cours de choix ; sinon, ce qui est dans les emplacements Curios.
        CharacterData preview = entity.getUUID().equals(CharacterStore.previewOwner) ? CharacterStore.preview : null;
        if (preview != null && preview.created) preview = null; // en modification, on montre les vrais vêtements
        CharacterData pd = CharacterStore.of(entity);
        boolean female = pd != null && pd.female();
        M parent = getParentModel();
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0f);
        String[] tops = tops(entity, pd);
        int last = tops[2].isEmpty() ? tops[1].isEmpty() ? 0 : 1 : 2; // les volumes en relief ne sont dessinés qu'au-dessus
        // de l'intérieur vers l'extérieur : sous-vêtements (haut, bas), t-shirt, bas, chaussures, tête, pull, doudoune
        for (int e : new int[]{7, 8, 1, 2, 3, 0, 4, 5}) {
            int k = e >= 7 ? 6 : e;
            ClothingSlot slot = slotOf(k);
            int level = k < 4 ? 0 : k - 3;
            boolean under = e >= 7;
            String id = under ? tops[e - 4] : slot == ClothingSlot.TOP ? tops[level] : wornId(entity, pd, slot);
            float margin = under ? 0.06f : 0.14f + 0.07f * level;
            if (id == null || id.isEmpty()) continue;
            if (slot == ClothingSlot.HEAD && ClothingItem.stowed(Clothes.worn(entity, slot))) continue; // rangé par la touche
            HumanoidModel<T> rig = SpaCompat.clothing(parent, slot, k, INFLATE[k]);
            HumanoidModel<T> m = rig != null ? rig : models[k];
            parent.copyPropertiesTo(m); // Smooth Player Animations : plie aussi le modèle du vêtement
            copyScale(parent.head, m.head);
            m.setAllVisible(false);
            switch (slot) {
                case HEAD -> m.head.visible = true;
                case TOP -> { m.body.visible = true; m.leftArm.visible = !under; m.rightArm.visible = !under; m.leftLeg.visible = e == 8; m.rightLeg.visible = e == 8; }
                case LEGS, FEET -> { m.leftLeg.visible = true; m.rightLeg.visible = true; }
            }
            boolean rev = slot == ClothingSlot.HEAD && ClothingItem.reversed(Clothes.worn(entity, slot)); // casquette tournée
            if (rev) { m.head.yRot += (float) Math.PI; m.head.xRot = -m.head.xRot; } // Rz·Ry(y+π)·Rx(-x) = Rz·Ry(y)·Rx(x)·Ry(π) : suit la tête
            String sfx = slot == ClothingSlot.TOP && slim && rig == null ? "_slim" : ""; // le maillage plié de SPA est à bras larges
            String mdl = Clothes.MODEL.get(id);
            if (mdl != null) { // déclinaison de couleur : tissu du modèle teint au rendu, puis ses détails tels quels
                int c = Clothes.TINT.get(id);
                VertexConsumer tv = buffers.getBuffer(RenderType.entityTranslucent(new ResourceLocation(PersoManager.MODID, "textures/clothing/" + mdl + "_t" + sfx + ".png")));
                float r = ((c >> 16) & 255) / 255f, g = ((c >> 8) & 255) / 255f, b = (c & 255) / 255f;
                m.renderToBuffer(ps, tv, light, overlay, r, g, b, 1f);
                if (slot == ClothingSlot.TOP && e != 8 && female && pd.bust > 0.1f) Bust.render(parent.body, pd.bust, margin, ps, tv, light, overlay, r, g, b);
            }
            ResourceLocation tex = new ResourceLocation(PersoManager.MODID, "textures/clothing/" + (mdl != null ? mdl + "_d" : id) + sfx + ".png");
            VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(tex));
            m.renderToBuffer(ps, vc, light, overlay, 1f, 1f, 1f, 1f);
            if (slot == ClothingSlot.TOP && e != 8 && female && pd.bust > 0.1f) { // collée à la poitrine (petite marge) : le haut et son logo suivent le relief
                Bust.render(parent.body, pd.bust, margin, ps, vc, light, overlay);
            }

            if (slot == ClothingSlot.TOP && ClothingItem.hasHood(id) && hoodUp(entity)) {
                int c = hoodColor(id);
                ps.pushPose();
                parent.head.translateAndRotate(ps);
                ModelPart h = hood();
                h.resetPose();
                h.render(ps, buffers.getBuffer(RenderType.entityCutoutNoCull(FABRIC)), light, overlay, ((c >> 16) & 255) / 255f * 0.95f, ((c >> 8) & 255) / 255f * 0.95f, (c & 255) / 255f * 0.95f, 1f);
                ps.popPose();
            }
            // Volumes en relief, teintés sur une texture de tissu neutre
            List<Clothes.Extra> defs = Clothes.EXTRAS.getOrDefault(id, List.of());
            // pull et doudoune sont plus gonflés qu'un t-shirt : leurs volumes aussi, pour ne pas s'y enfoncer
            List<ModelPart[]> parts = extras(id, level == 0 ? 0f : INFLATE[k] - INFLATE[ClothingSlot.TOP.ordinal()]);
            if (defs.isEmpty() || under || (slot == ClothingSlot.TOP && level != last)) continue;
            VertexConsumer fv = buffers.getBuffer(RenderType.entityCutoutNoCull(FABRIC));
            for (int i = 0; i < defs.size(); i++) {
                Clothes.Extra x = defs.get(i);
                ModelPart holder = parts.get(i)[0];
                ModelPart src = partOf(parent, x.part());
                // repère du membre appliqué à part, pose neutre : Smooth Player Animations prendrait sinon le volume pour une armure
                ps.pushPose();
                src.translateAndRotate(ps);
                if (rev) ps.mulPose(com.mojang.math.Axis.YP.rotation((float) Math.PI));
                holder.resetPose();
                int c = x.color();
                holder.render(ps, fv, light, overlay, ((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f, 1f);
                ps.popPose();
            }
        }
    }

    /**
     * Vêtement porté sur un emplacement : tenue en cours de choix dans l'éditeur (création), sinon l'objet Curios,
     * sinon (PNJ d'autres mods) la tenue enregistrée dans son apparence.
     */
    static String wornId(LivingEntity e, CharacterData pd, ClothingSlot slot) {
        CharacterData preview = e.getUUID().equals(CharacterStore.previewOwner) ? CharacterStore.preview : null;
        if (preview != null && !preview.created) return slot == ClothingSlot.TOP ? tops(e, pd)[0].isEmpty() ? preview.worn[1].split("\\+", -1)[0] : tops(e, pd)[0] : preview.worn[slot.ordinal()];
        if (Clothes.worn(e, slot).getItem() instanceof ClothingItem ci) return ci.id;
        if (!(e instanceof Player) && pd != null) return pd.worn[slot.ordinal()];
        return "";
    }

    /** Hauts à dessiner par niveau (t-shirt, pull, doudoune), "" = rien. */
    static String[] tops(LivingEntity e, CharacterData pd) {
        CharacterData preview = e.getUUID().equals(CharacterStore.previewOwner) ? CharacterStore.preview : null;
        ItemStack stack = Clothes.worn(e, ClothingSlot.TOP);
        if ((preview == null || preview.created) && stack.getItem() instanceof ClothingItem) return Layers.of(stack);
        String[] out = {"", "", "", "", ""};
        String s = preview != null && !preview.created ? preview.worn[1] : !(e instanceof Player) && pd != null ? pd.worn[1] : "";
        for (String id : s.split("\\+"))
            if (!id.isEmpty()) out[Layers.slot(id)] = id;
        if (preview != null && !preview.created) // sous-vêtements choisis à la création
            for (int i = 0; i < 2; i++) if (!preview.under[i].isEmpty()) out[Layers.UNDER_TOP + i] = preview.under[i];
        return out;
    }

    private static final Map<Integer, PlayerModel<LivingEntity>> ARM_MODELS = new HashMap<>();

    /** Vue à la 1re personne : la manche du haut porté, posée sur le bras déjà dessiné (manche longue jusqu'au poignet, courte en haut). */
    static void renderArm(PoseStack ps, MultiBufferSource buffers, int light, LivingEntity p, CharacterData d, boolean slim, ModelPart skinArm, boolean right) {
        String[] tops = tops(p, d);
        for (int level = 0; level < 3; level++) { // manches : le t-shirt, le pull, la doudoune
            if (!tops[level].isEmpty()) sleeve(ps, buffers, light, tops[level], level == 0 ? 1 : level + 3, slim, skinArm, right);
        }
    }

    private static void sleeve(PoseStack ps, MultiBufferSource buffers, int light, String id, int k, boolean slim, ModelPart skinArm, boolean right) {
        PlayerModel<LivingEntity> m = ARM_MODELS.computeIfAbsent(k * 2 + (slim ? 1 : 0), n -> new PlayerModel<>(net.minecraft.client.Minecraft.getInstance().getEntityModels().bakeLayer(loc(k, slim)), slim));
        ModelPart a = right ? m.rightArm : m.leftArm;
        a.copyFrom(skinArm);
        a.visible = true;
        String mdl = Clothes.MODEL.get(id), sfx = slim ? "_slim" : "";
        if (mdl != null) {
            int c = Clothes.TINT.get(id);
            ResourceLocation t = new ResourceLocation(PersoManager.MODID, "textures/clothing/" + mdl + "_t" + sfx + ".png");
            a.render(ps, buffers.getBuffer(RenderType.entityTranslucent(t)), light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, ((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f, 1f);
        }
        ResourceLocation tex = new ResourceLocation(PersoManager.MODID, "textures/clothing/" + (mdl != null ? mdl + "_d" : id) + sfx + ".png");
        a.render(ps, buffers.getBuffer(RenderType.entityTranslucent(tex)), light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
    }

    private static void copyScale(ModelPart from, ModelPart to) {
        to.xScale = from.xScale; to.yScale = from.yScale; to.zScale = from.zScale;
    }
}
