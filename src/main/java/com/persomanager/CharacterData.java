package com.persomanager;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;

/** Apparence d'un personnage + droits de modification. */
public class CharacterData {
    public static final float MIN_HEIGHT = 0.7f, MAX_HEIGHT = 1.3f;
    public static final float MIN_WIDTH = 0.8f, MAX_WIDTH = 1.25f;
    public static final float MIN_HEAD = 0.8f, MAX_HEAD = 1.3f;

    public boolean created = false;
    public boolean editAllowed = false;
    public float height = 1f;
    public float width = 1f;
    public float head = 1f;
    /** Taille de la poitrine (silhouette féminine), 0..1. */
    public float bust = 0.5f;
    public int skinColor = 0xFFFFFF;
    /** -1 = cheveux d'origine du skin (seulement en mode "tête de mon skin"). */
    public int hairColor = 0x3B2A20;
    /** Tête : 0 = celle de mon skin (recolorée), 1 = visage entièrement personnalisé. */
    public int headMode = 1;
    /** Visage personnalisé. */
    public int hairStyle = 1, eyeColor = 0x4A7BB5, eyeY = 4, eyeGap = 2, brows = 0, mouth = 0, beard = 0, marks = 0, eyeShape = 0, eyeSize = 2, nose = 1, noseY = 3, mouthSize = 2;
    /** Hauteur de la bouche, indépendante des yeux : centre à 5 + 0,5 × mouthY pixels du haut du visage (0..5). */
    public int mouthY = 3;
    public static final int HAIR_STYLES = 24, BROWS = 5, MOUTHS = 11, EYE_SHAPES = 9, NOSES = 6, BEARDS = 6, MARKS = 5;
    public String firstName = "";
    public String lastName = "";
    /** État civil (rempli à la création, sert à la carte d'identité MinePhone). */
    public String birth = "", place = "", sex = "";
    /** Mot de passe de la boîte mail : seulement transmis à la création, jamais enregistré. */
    public String mailPass = "";
    /** Corps sous les vêtements : 0 = skin d'origine, 1 = sous-vêtements, 2 = nu. */
    public int base = 1;
    /** Tenue choisie à la création : id par emplacement (HEAD, TOP, LEGS, FEET), "" = rien. Le serveur la met dans les emplacements Curios. */
    public String[] worn = {"", "", "", ""};
    /** Sous-vêtements choisis à la création : {haut, bas}, "" = rien. Vidé par le serveur une fois portés, comme worn. */
    public String[] under = {"", ""};
    /** PNJ d'autres mods : texture dont on reprend le corps (tenue de travail), "" = corps généré. */
    public String bodyTex = "";
    /** Couleur des sous-vêtements générés (-1 = par défaut). */
    public int underwearColor = -1;

    public CharacterData copy() {
        CharacterData d = new CharacterData();
        d.created = created; d.editAllowed = editAllowed;
        d.height = height; d.width = width; d.head = head; d.bust = bust;
        d.skinColor = skinColor; d.hairColor = hairColor; d.headMode = headMode;
        d.hairStyle = hairStyle; d.eyeColor = eyeColor; d.eyeY = eyeY; d.eyeGap = eyeGap; d.brows = brows; d.mouth = mouth; d.beard = beard; d.marks = marks; d.mouthY = mouthY; d.eyeShape = eyeShape; d.eyeSize = eyeSize; d.nose = nose; d.noseY = noseY; d.mouthSize = mouthSize; d.firstName = firstName; d.lastName = lastName;
        d.birth = birth; d.place = place; d.sex = sex; d.mailPass = mailPass;
        d.base = base; d.worn = worn.clone(); d.under = under.clone();
        return d;
    }

    public void clamp() {
        height = Mth.clamp(height, MIN_HEIGHT, MAX_HEIGHT);
        width = Mth.clamp(width, MIN_WIDTH, MAX_WIDTH);
        head = Mth.clamp(head, MIN_HEAD, MAX_HEAD);
        bust = Mth.clamp(bust, 0f, 1f);
        skinColor &= 0xFFFFFF;
        headMode = 1; // seulement des visages personnalisés (plus de "tête de mon skin")
        if (hairColor != -1 || headMode == 1) hairColor = hairColor == -1 ? 0x3B2A20 : hairColor & 0xFFFFFF;
        eyeColor &= 0xFFFFFF;
        hairStyle = Mth.clamp(hairStyle, 0, HAIR_STYLES - 1); eyeY = Mth.clamp(eyeY, 0, 8); eyeGap = Mth.clamp(eyeGap, 0, 6); eyeShape = Mth.clamp(eyeShape, 0, EYE_SHAPES - 1); eyeSize = Mth.clamp(eyeSize, 0, 4); nose = Mth.clamp(nose, 0, NOSES - 1); noseY = Mth.clamp(noseY, 0, 6); mouthSize = Mth.clamp(mouthSize, 0, 4);
        brows = Mth.clamp(brows, 0, BROWS - 1); mouth = Mth.clamp(mouth, 0, MOUTHS - 1); beard = Mth.clamp(beard, 0, BEARDS - 1); marks = Mth.clamp(marks, 0, MARKS - 1); mouthY = Mth.clamp(mouthY, 0, 5);
        firstName = cleanName(firstName);
        lastName = cleanName(lastName);
        place = cleanName(place);
        if (!birth.matches("\\d{2}/\\d{2}/\\d{4}")) birth = "";
        if (!sex.equals("M") && !sex.equals("F") && !sex.equals("X")) sex = "";
        if (mailPass.length() > 30) mailPass = mailPass.substring(0, 30);
        base = 1; // toujours en sous-vêtements (ni skin d'origine, ni nu)
        for (com.persomanager.clothing.ClothingSlot sl : com.persomanager.clothing.ClothingSlot.values())
            if (!com.persomanager.clothing.Clothes.valid(worn[sl.ordinal()], sl)) worn[sl.ordinal()] = "";
        if (com.persomanager.clothing.Clothes.UNDER.contains(worn[1])) worn[1] = "";
        for (int i = 0; i < 2; i++)
            if (!com.persomanager.clothing.Layers.isUnderPiece(under[i], com.persomanager.clothing.Layers.UNDER_TOP + i)) under[i] = "";
    }

    private static String cleanName(String s) {
        if (s == null) return "";
        s = s.replaceAll("[^\\p{L}\\p{N} '\\-]", "").trim();
        return s.length() > 16 ? s.substring(0, 16) : s;
    }

    public boolean hasVisualChanges() {
        return true; // le corps est toujours généré (plus d'option "mon skin")
    }

    public boolean female() { return "F".equals(sex); }

    /** Clé de cache de la texture générée. */
    public String looksKey() {
        return skinColor + ":" + hairColor + ":" + headMode + ":" + hairStyle + ":" + eyeColor + ":" + eyeY + ":" + eyeGap + ":" + brows + ":"
                + mouth + ":" + mouthY + ":" + beard + ":" + marks + ":" + base + ":" + sex + ":" + bodyTex + ":" + underwearColor + ":" + eyeShape + ":" + eyeSize + ":" + nose + ":" + noseY + ":" + mouthSize;
    }

    public String rpName() {
        return (firstName + " " + lastName).trim();
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putBoolean("created", created);
        t.putBoolean("editAllowed", editAllowed);
        t.putFloat("height", height);
        t.putFloat("width", width);
        t.putFloat("head", head);
        t.putFloat("bust", bust);
        t.putInt("skinColor", skinColor);
        t.putInt("hairColor", hairColor);
        t.putInt("headMode", headMode);
        t.putIntArray("face", new int[]{hairStyle, eyeColor, eyeY, eyeGap, brows, mouth, beard, marks, mouthY, 2, eyeShape, eyeSize, nose, noseY, mouthSize});
        t.putString("firstName", firstName);
        t.putString("lastName", lastName);
        t.putString("birth", birth);
        t.putString("place", place);
        t.putString("sex", sex);
        if (!mailPass.isEmpty()) t.putString("mailPass", mailPass);
        t.putInt("base", base);
        for (int i = 0; i < 4; i++) t.putString("worn" + i, worn[i]);
        for (int i = 0; i < 2; i++) if (!under[i].isEmpty()) t.putString("under" + i, under[i]);
        if (!bodyTex.isEmpty()) t.putString("bodyTex", bodyTex);
        if (underwearColor >= 0) t.putInt("underwearColor", underwearColor);
        return t;
    }

    public static CharacterData load(CompoundTag t) {
        CharacterData d = new CharacterData();
        if (t == null || t.isEmpty()) return d;
        d.created = t.getBoolean("created");
        d.editAllowed = t.getBoolean("editAllowed");
        d.height = t.contains("height") ? t.getFloat("height") : 1f;
        d.width = t.contains("width") ? t.getFloat("width") : 1f;
        d.head = t.contains("head") ? t.getFloat("head") : 1f;
        d.bust = t.contains("bust") ? t.getFloat("bust") : 0.5f;
        d.skinColor = t.contains("skinColor") ? t.getInt("skinColor") : 0xFFFFFF;
        d.hairColor = t.contains("hairColor") ? t.getInt("hairColor") : -1;
        d.headMode = t.contains("headMode") ? t.getInt("headMode") : 0; // anciens persos : tête de leur skin
        int[] f = t.getIntArray("face");
        if (f.length >= 8) { d.hairStyle = f[0]; d.eyeColor = f[1]; d.eyeY = f[2]; d.eyeGap = f[3]; d.brows = f[4]; d.mouth = f[5]; d.beard = f[6]; d.marks = f[7]; }
        d.mouthY = f.length >= 9 ? f[8] : 1 + 2 * d.eyeY; // anciens persos : la bouche était 2 rangées sous les yeux
        d.eyeShape = f.length >= 11 ? f[10] : 0;
        d.eyeSize = f.length >= 12 ? f[11] : 2;
        d.nose = f.length >= 13 ? f[12] : 1;
        d.noseY = f.length >= 14 ? f[13] : 3;
        d.mouthSize = f.length >= 15 ? f[14] : 2;
        if (f.length < 10 && f.length >= 8) { d.eyeY *= 4; d.eyeGap = 2 + 2 * d.eyeGap; } // avant 1.7 : 3 hauteurs et 2 écarts
        d.firstName = t.getString("firstName");
        d.lastName = t.getString("lastName");
        d.birth = t.getString("birth");
        d.place = t.getString("place");
        d.sex = t.getString("sex");
        d.mailPass = t.getString("mailPass");
        d.base = t.contains("base") ? t.getInt("base") : 1;
        for (int i = 0; i < 4; i++) d.worn[i] = t.getString("worn" + i);
        for (int i = 0; i < 2; i++) d.under[i] = t.getString("under" + i);
        d.bodyTex = t.getString("bodyTex");
        d.underwearColor = t.contains("underwearColor") ? t.getInt("underwearColor") : -1;
        d.clamp();
        return d;
    }

    public void write(FriendlyByteBuf b) { b.writeNbt(save()); }
    public static CharacterData read(FriendlyByteBuf b) { return load(b.readNbt()); }
}
