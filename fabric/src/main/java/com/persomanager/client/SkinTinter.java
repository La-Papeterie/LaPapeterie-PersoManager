package com.persomanager.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.persomanager.CharacterData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Génère le skin final du personnage : tête de son skin (recolorée) ou visage entièrement personnalisé,
 * puis corps de la couleur de peau avec sous-vêtements. Une texture par joueur, recréée quand l'apparence change.
 */
public final class SkinTinter {
    private record Entry(String key, ResourceLocation tinted) {}

    static final int DEFAULT_TONE = 0xE0AC8A;
    private static final Map<UUID, Entry> CACHE = new HashMap<>();
    private static int counter;

    private SkinTinter() {}

    /**
     * Quand le joueur porte de vrais sous-vêtements, on ne peint plus ceux du corps généré : ils dépasseraient
     * sous une pièce plus petite. Sans sous-vêtement porté, ceux du corps restent (jamais de corps nu).
     */
    public static CharacterData bare(net.minecraft.world.entity.player.Player p, CharacterData d) {
        if (d.base != 1 || com.persomanager.clothing.Layers.of(com.persomanager.clothing.Clothes.worn(p, com.persomanager.clothing.ClothingSlot.TOP))[com.persomanager.clothing.Layers.UNDER_BOTTOM].isEmpty()) return d;
        CharacterData c = d.copy();
        c.base = 2;
        return c;
    }

    /** @return la texture générée, ou null si le skin d'origine n'est pas encore lisible. */
    public static ResourceLocation get(UUID player, ResourceLocation skin, CharacterData d, boolean slim) {
        String key = (d.headMode == 0 ? skin.toString() : "") + "|" + d.looksKey() + "|" + slim;
        Entry e = CACHE.get(player);
        if (e != null && e.key.equals(key)) return e.tinted;

        NativeImage img;
        if (d.headMode == 0) {
            NativeImage src = download(skin);
            if (src == null) return null;
            img = to64(src);
            if (d.hairColor != -1) recolorHair(img, d.hairColor);
            BodyBase.apply(img, d.base == 1, d.female(), slim, -1);
            if (d.skinColor != 0xFFFFFF) recolor(img, d.skinColor);
        } else {
            img = new NativeImage(64, 64, true);
            img.fillRect(0, 0, 64, 64, 0);
            int tone = d.skinColor == 0xFFFFFF ? DEFAULT_TONE : d.skinColor;
            FaceBuilder.paint(img, d, tone);
            BodyBase.UNDERWEAR = BodyBase.BRA = d.underwearColor >= 0 ? d.underwearColor : BodyBase.DEFAULT_UW;
            BodyBase.apply(img, d.base == 1, d.female(), slim, tone);
            if (!d.bodyTex.isEmpty()) pasteBody(img, d.bodyTex, tone);
            NativeImage hd = FaceHD.upscale(img, d, tone); // tête redessinée en 256x256
            img.close();
            img = hd;
            BodyBase.UNDERWEAR = BodyBase.BRA = BodyBase.DEFAULT_UW;
        }

        Minecraft mc = Minecraft.getInstance();
        if (e != null) mc.getTextureManager().release(e.tinted);
        ResourceLocation rl = new ResourceLocation("persomanager", "tinted_skin/" + (counter++));
        mc.getTextureManager().register(rl, new DynamicTexture(img));
        CACHE.put(player, new Entry(key, rl));
        return rl;
    }

    public static void clear() {
        Minecraft mc = Minecraft.getInstance();
        for (Entry e : CACHE.values()) mc.getTextureManager().release(e.tinted);
        CACHE.clear();
    }

    /** Reprend tout le corps (tronc, bras, jambes et leurs couches) d'une texture 64x64, la peau visible passée au teint du visage. */
    private static void pasteBody(NativeImage img, String tex, int tone) {
        try (var in = Minecraft.getInstance().getResourceManager().open(new ResourceLocation(tex));
             NativeImage src = NativeImage.read(in)) {
            if (src.getWidth() != 64 || src.getHeight() != 64) return;
            float tr = ((tone >> 16) & 255) / 255f, tg = ((tone >> 8) & 255) / 255f, tb = (tone & 255) / 255f;
            float ref = 0.62f;
            for (int y = 16; y < 64; y++) for (int x = 0; x < 64; x++) {
                int c = src.getPixelRGBA(x, y);
                float r = (c & 255) / 255f, g = ((c >> 8) & 255) / 255f, b = ((c >> 16) & 255) / 255f;
                if ((c >>> 24) > 16 && isSkin(r, g, b)) {
                    float k = lum(r, g, b) / ref;
                    c = (c & 0xFF000000) | (clamp(tb * k) << 16) | (clamp(tg * k) << 8) | clamp(tr * k);
                }
                img.setPixelRGBA(x, y, c);
            }
        } catch (Exception ignored) {
            // texture absente : on garde le corps généré
        }
    }

    /** Anciens skins 64x32 : on recopie dans une texture 64x64. */
    private static NativeImage to64(NativeImage src) {
        if (src.getHeight() * 2 != src.getWidth()) return src;
        NativeImage n = new NativeImage(src.getWidth(), src.getWidth(), true);
        n.fillRect(0, 0, n.getWidth(), n.getHeight(), 0);
        for (int y = 0; y < src.getHeight(); y++) for (int x = 0; x < src.getWidth(); x++) n.setPixelRGBA(x, y, src.getPixelRGBA(x, y));
        src.close();
        return n;
    }

    private static NativeImage download(ResourceLocation skin) {
        AbstractTexture tex = Minecraft.getInstance().getTextureManager().getTexture(skin, null);
        if (tex == null) return null;
        RenderSystem.bindTexture(tex.getId());
        int w = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
        int h = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        if (w <= 0 || h <= 0) return null;
        NativeImage img = new NativeImage(w, h, false);
        img.downloadTexture(0, false);
        return img;
    }

    /** Détecte les pixels de peau (teintes chair) et les remplace par la couleur choisie en gardant les ombres. */
    private static void recolor(NativeImage img, int color) {
        float tr = ((color >> 16) & 255) / 255f, tg = ((color >> 8) & 255) / 255f, tb = (color & 255) / 255f;
        int w = img.getWidth(), h = img.getHeight();
        boolean[] skin = new boolean[w * h];
        double lumSum = 0;
        int n = 0;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int c = img.getPixelRGBA(x, y); // ABGR
            if ((c >>> 24) < 16) continue;
            float r = (c & 255) / 255f, g = ((c >> 8) & 255) / 255f, b = ((c >> 16) & 255) / 255f;
            if (isSkin(r, g, b)) {
                skin[y * w + x] = true;
                lumSum += lum(r, g, b);
                n++;
            }
        }
        if (n == 0) return;
        float ref = (float) (lumSum / n);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            if (!skin[y * w + x]) continue;
            int c = img.getPixelRGBA(x, y);
            float r = (c & 255) / 255f, g = ((c >> 8) & 255) / 255f, b = ((c >> 16) & 255) / 255f;
            float k = lum(r, g, b) / ref; // garde le relief/ombrage du skin d'origine
            int nr = clamp(tr * k), ng = clamp(tg * k), nb = clamp(tb * k);
            img.setPixelRGBA(x, y, (c & 0xFF000000) | (nb << 16) | (ng << 8) | nr);
        }
    }

    /**
     * Cheveux = pixels non "chair" du dessus et du haut de la tête (dos complet, côtés sur 4 rangées,
     * front sur 2) et de toute la couche chapeau. Recolorés en gardant les mèches et ombres.
     */
    private static void recolorHair(NativeImage img, int color) {
        int s = img.getWidth() / 64;
        int[][] zones = {{8, 0, 8, 8}, {24, 8, 8, 8}, {0, 8, 8, 4}, {16, 8, 8, 4}, {8, 8, 8, 2}, {32, 0, 32, 16}};
        List<int[]> px = new ArrayList<>();
        double lumSum = 0;
        for (int[] z : zones)
            for (int y = z[1] * s; y < (z[1] + z[3]) * s; y++) for (int x = z[0] * s; x < (z[0] + z[2]) * s; x++) {
                int c = img.getPixelRGBA(x, y);
                if ((c >>> 24) < 16) continue;
                float r = (c & 255) / 255f, g = ((c >> 8) & 255) / 255f, b = ((c >> 16) & 255) / 255f;
                if (isSkin(r, g, b)) continue;
                px.add(new int[]{x, y});
                lumSum += lum(r, g, b);
            }
        if (px.isEmpty()) return;
        float ref = Math.max(0.05f, (float) (lumSum / px.size()));
        float tr = ((color >> 16) & 255) / 255f, tg = ((color >> 8) & 255) / 255f, tb = (color & 255) / 255f;
        for (int[] p : px) {
            int c = img.getPixelRGBA(p[0], p[1]);
            float r = (c & 255) / 255f, g = ((c >> 8) & 255) / 255f, b = ((c >> 16) & 255) / 255f;
            float k = 0.55f + 0.45f * Math.min(1.8f, lum(r, g, b) / ref); // relief adouci
            img.setPixelRGBA(p[0], p[1], (c & 0xFF000000) | (clamp(tb * k) << 16) | (clamp(tg * k) << 8) | clamp(tr * k));
        }
    }

    static boolean isSkin(float r, float g, float b) {
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        if (max < 0.2f || max != r) return false;       // trop sombre, ou rouge pas dominant
        float sat = (max - min) / max;
        if (sat < 0.12f || sat > 0.75f) return false;    // gris ou couleurs vives (vêtements)
        float hue = 60f * (g - b) / (max - min);          // rouge dominant -> -60..60
        return hue >= 8f && hue <= 50f && g >= b;        // orangé/chair
    }

    private static float lum(float r, float g, float b) { return 0.299f * r + 0.587f * g + 0.114f * b; }
    private static int clamp(float v) { return Math.max(0, Math.min(255, Math.round(v * 255))); }
}
