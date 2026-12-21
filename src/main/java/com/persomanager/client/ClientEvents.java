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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;

@Mod.EventBusSubscriber(modid = PersoManager.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientEvents {
    private static boolean rendering;

    private ClientEvents() {}

    @SubscribeEvent
    public static void onTick(net.minecraftforge.event.TickEvent.ClientTickEvent e) {
        if (e.phase != net.minecraftforge.event.TickEvent.Phase.END || Minecraft.getInstance().player == null) return;
        while (ClientModEvents.HOOD.consumeClick()) com.persomanager.Network.CHANNEL.sendToServer(new com.persomanager.Network.ToggleWorn(0));
        while (ClientModEvents.CAP.consumeClick()) com.persomanager.Network.CHANNEL.sendToServer(new com.persomanager.Network.ToggleWorn(1));
    }

    /** On annule le rendu vanilla et on le refait avec échelle + teinte appliquées. */
    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre e) {
        if (rendering || !(e.getEntity() instanceof AbstractClientPlayer p)) return;
        CharacterData d = CharacterStore.get(p);
        if (d == null || !d.hasVisualChanges()) return;

        e.setCanceled(true);
        // Morphologie : femme = bras fins (modèle "slim"), homme/autre = modèle large
        boolean slim = d.female();
        PlayerRenderer renderer = e.getRenderer();
        var skins = Minecraft.getInstance().getEntityRenderDispatcher().getSkinMap();
        if (skins.get(slim ? "slim" : "default") instanceof PlayerRenderer r) renderer = r;
        PoseStack ps = e.getPoseStack();
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();

        MultiBufferSource buffers = e.getMultiBufferSource();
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
            float yaw = Mth.lerp(e.getPartialTick(), p.yRotO, p.getYRot());
            renderer.render(p, yaw, e.getPartialTick(), ps, buffers, e.getPackedLight());
        } finally {
            rendering = false;
            scaleHead(model, 1f);
            ps.popPose();
        }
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
    @SubscribeEvent
    public static void onRenderArm(net.minecraftforge.client.event.RenderArmEvent e) {
        AbstractClientPlayer p = e.getPlayer();
        CharacterData d = CharacterStore.get(p);
        if (d == null || !d.hasVisualChanges()) return;
        boolean slim = d.female();
        if (!(Minecraft.getInstance().getEntityRenderDispatcher().getSkinMap().get(slim ? "slim" : "default") instanceof PlayerRenderer renderer)) return;
        ResourceLocation tinted = SkinTinter.get(p.getUUID(), p.getSkinTextureLocation(), SkinTinter.bare(p, d), slim);
        if (tinted == null) return;
        e.setCanceled(true);
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        boolean right = e.getArm() == net.minecraft.world.entity.HumanoidArm.RIGHT;
        ModelPart arm = right ? model.rightArm : model.leftArm, sleeve = right ? model.rightSleeve : model.leftSleeve;
        model.attackTime = 0f; model.crouching = false; model.swimAmount = 0f;
        model.setupAnim(p, 0f, 0f, 0f, 0f, 0f);
        arm.xRot = 0f; sleeve.xRot = 0f;
        arm.visible = true; sleeve.visible = true;
        PoseStack ps = e.getPoseStack();
        int light = e.getPackedLight(), ov = net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;
        arm.render(ps, e.getMultiBufferSource().getBuffer(RenderType.entitySolid(tinted)), light, ov);
        sleeve.render(ps, e.getMultiBufferSource().getBuffer(RenderType.entityTranslucent(tinted)), light, ov);
        ClothingLayer.renderArm(ps, e.getMultiBufferSource(), light, p, d, slim, arm, right);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) { CharacterStore.clearClient(); SkinTinter.clear(); }
}
