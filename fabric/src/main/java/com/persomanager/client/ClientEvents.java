package com.persomanager.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.persomanager.CharacterData;
import com.persomanager.CharacterStore;
import com.persomanager.PersoManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.Map;

public final class ClientEvents {
    private static boolean rendering;

    private ClientEvents() {}

    /** On annule le rendu vanilla et on le refait avec échelle + teinte appliquées. */
    /** true = rendu vanilla annulé (appelé par PlayerRendererMixin). */
    public static boolean onRenderPlayer(PlayerRenderer eRenderer, AbstractClientPlayer p, float pt, PoseStack ps, MultiBufferSource eBuf, int light) {
        if (rendering) return false;
        CharacterData d = CharacterStore.get(p);
        if (d == null || !d.hasVisualChanges()) return false;

        // Morphologie : femme = bras fins (modèle "slim"), homme/autre = modèle large
        boolean slim = d.female();
        PlayerRenderer renderer = eRenderer;
        var skins = Minecraft.getInstance().getEntityRenderDispatcher().playerRenderers;
        if (skins.get(slim ? "slim" : "default") instanceof PlayerRenderer r) renderer = r;
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();

        MultiBufferSource buffers = eBuf;
        ResourceLocation skin = p.getSkinTextureLocation();
        ResourceLocation tinted = SkinTinter.get(p.getUUID(), skin, SkinTinter.bare(p, d), slim);
        if (tinted != null) {
            buffers = new TintedBuffers(buffers, Map.of(
                    model.renderType(skin), model.renderType(tinted),
                    RenderType.itemEntityTranslucentCull(skin), RenderType.itemEntityTranslucentCull(tinted)));
        }

        ps.pushPose();
        ps.scale(d.width, d.height, d.width);
        scaleHead(model, d.head);
        rendering = true;
        try {
            float yaw = Mth.lerp(pt, p.yRotO, p.getYRot());
            renderer.render(p, yaw, pt, ps, buffers, light);
        } finally {
            rendering = false;
            scaleHead(model, 1f);
            ps.popPose();
        }
        return true;
    }

    /**
     * Un autre mod (MTR) remet l'échelle des parties à 1 pendant le rendu : la tête redimensionnée n'est donc pas
     * dessinée par le modèle (skipDraw) mais par {@link HeadLayer}, qui applique l'échelle juste avant de la dessiner.
     */
    static float headScale = 1f;

    /** Visibilité d'origine du calque chapeau, cachée avec la tête quand elle est redimensionnée. */
    static boolean hatShown = true;

    /** Appelé après setModelProperties : tête et chapeau cachés au modèle, HeadLayer les dessine à l'échelle. */
    public static void hideScaledHead(PlayerModel<?> m) {
        if (!rendering || !m.head.skipDraw) return;
        hatShown = m.hat.visible;
        m.head.visible = false;
        m.hat.visible = false;
    }

    private static void scaleHead(PlayerModel<?> m, float s) {
        headScale = s;
        boolean own = Math.abs(s - 1f) > 0.001f;
        for (ModelPart part : new ModelPart[]{m.head, m.hat}) {
            part.xScale = s; part.yScale = s; part.zScale = s;
            part.skipDraw = own;
        }
    }

    /** Main à la 1re personne : bras du skin créé (teint, sous-vêtements) et manche de la tenue portée. */
    /** true = bras vanilla annulé (appelé par PlayerRendererMixin). */
    public static boolean onRenderArm(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer p, boolean right) {
        CharacterData d = CharacterStore.get(p);
        if (d == null || !d.hasVisualChanges()) return false;
        boolean slim = d.female();
        if (!(Minecraft.getInstance().getEntityRenderDispatcher().playerRenderers.get(slim ? "slim" : "default") instanceof PlayerRenderer renderer)) return false;
        ResourceLocation tinted = SkinTinter.get(p.getUUID(), p.getSkinTextureLocation(), SkinTinter.bare(p, d), slim);
        if (tinted == null) return false;
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        ModelPart arm = right ? model.rightArm : model.leftArm, sleeve = right ? model.rightSleeve : model.leftSleeve;
        model.attackTime = 0f; model.crouching = false; model.swimAmount = 0f;
        model.setupAnim(p, 0f, 0f, 0f, 0f, 0f);
        arm.xRot = 0f; sleeve.xRot = 0f;
        arm.visible = true; sleeve.visible = true;
        int ov = net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;
        arm.render(ps, buf.getBuffer(RenderType.entitySolid(tinted)), light, ov);
        sleeve.render(ps, buf.getBuffer(RenderType.entityTranslucent(tinted)), light, ov);
        ClothingLayer.renderArm(ps, buf, light, p, d, slim, arm, right);
        return true;
    }

    public static void onLogout() { CharacterStore.clearClient(); SkinTinter.clear(); }
}
