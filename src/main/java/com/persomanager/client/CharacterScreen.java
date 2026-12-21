package com.persomanager.client;

import com.persomanager.CharacterData;
import com.persomanager.CharacterStore;
import com.persomanager.Network;
import com.persomanager.clothing.Clothes;
import com.persomanager.clothing.ClothingSlot;
import com.persomanager.clothing.Layers;
import com.persomanager.client.Ui.Btn;
import com.persomanager.client.Ui.Slider;
import com.persomanager.client.Ui.Style;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * Éditeur de personnage par catégories (Infos / Morphologie / Visage / Peau et corps / Tenue) avec aperçu 3D.
 * Mise en page adaptative : barre latérale ou onglets en haut selon la place, contenu qui défile à la molette,
 * textes raccourcis quand ils ne rentrent pas.
 */
public class CharacterScreen extends Screen {
    private enum Page {
        INFOS("Tes informations", "Infos", "Identité et état civil"),
        MORPHO("Morphologie", "Corps", "Taille, carrure et proportions"),
        VISAGE("Visage", "Visage", "Coiffure, yeux, bouche et barbe"),
        PEAU("Peau et corps", "Peau", "Couleur de peau et sous-vêtements"),
        TENUE("Tenue", "Tenue", "Choisis chaque pièce");

        final String title, shortTitle, subtitle;

        Page(String title, String shortTitle, String subtitle) { this.title = title; this.shortTitle = shortTitle; this.subtitle = subtitle; }
    }

    private static final int[] SKIN = {0xFFFFFF, 0xFFE3D0, 0xF3C9A8, 0xE8B894, 0xD9A07A, 0xC68A5C,
            0xA86F45, 0x8D5A3B, 0x6E4430, 0x5A3825, 0x3F271A, 0xB5D6FF};
    private static final int[] HAIR = {0x1C1A1A, 0x3B2A20, 0x6A4A32, 0x8C5A35, 0x93391F, 0xC2502A,
            0xA8834F, 0xE0C27A, 0xEDE3C8, 0x9A9A9A, 0xF0F0F0, 0x3A6FD8, 0xD85AA0, 0x46A86A, 0x6E2618, 0xF4EAC8, 0x8C8478, 0x2A2440};
    private static final int[] EYES = {0x2A1A12, 0x5A3A22, 0x8A6A2A, 0x3E7D3A, 0x4A7BB5, 0x8EC5E8, 0x8A939B, 0x7A4A9A, 0x7A6030, 0xB0782A, 0x6A8A6E, 0x1E2E5A};

    private final CharacterData data;
    private final boolean firstTime;
    /** Mode PNJ : entité éditée et retour de l'apparence au mod qui l'a demandée (null = joueur). */
    private final net.minecraft.world.entity.LivingEntity npc;
    private final Consumer<net.minecraft.nbt.CompoundTag> onSave;
    private Page page = Page.INFOS;
    private String error = "";
    private float yaw = -25f;
    /** Zoom de l'aperçu (molette dessus) ; null = automatique (gros plan sur la page Visage). */
    private Float zoom;
    private boolean rotating;
    private Slider red, green, blue;
    private String pass2 = "";
    /** Catégories de la Tenue : les 4 emplacements, puis les sous-vêtements (haut, bas). */
    private static final String[] OUTFIT_SUBS = {"Tête", "Haut", "Bas", "Pieds", "Sous-haut", "Sous-bas"};
    /** Catégorie ouverte dans la Tenue (-1 = liste des catégories). */
    private int open = -1;
    /** Sous-catégorie du Visage, choisie dans la barre du haut. */
    private static final String[] FACE_SUBS = {"Cheveux", "Yeux", "Sourcils", "Nez", "Bouche", "Barbe", "Signes"};
    private int sub;

    // Mise en page
    private boolean compact;
    private int side, cx, cw, px, pw, top, bottom, viewTop, viewBottom, scroll, contentHeight;
    private int y; // curseur de mise en page (coordonnées écran, défilement compris)
    private final List<AbstractWidget> content = new ArrayList<>();
    private final List<Consumer<GuiGraphics>> deco = new ArrayList<>();

    public CharacterScreen(CharacterData current, boolean firstTime) {
        super(Component.literal(firstTime ? "Création du personnage" : "Modifier le personnage"));
        this.data = current.copy();
        if (this.data.base == 0) this.data.base = 1;
        this.firstTime = firstTime;
        this.npc = null;
        this.onSave = null;
        if (firstTime) this.data.under = Layers.fixUnder(this.data.under, this.data.sex);
    }

    /** Éditeur pour un PNJ d'un autre mod. */
    public CharacterScreen(CharacterData current, net.minecraft.world.entity.LivingEntity npc, Consumer<net.minecraft.nbt.CompoundTag> onSave) {
        super(Component.literal("Apparence du PNJ"));
        this.data = current.copy();
        this.data.created = true;
        if (this.data.base == 0) this.data.base = 1;
        if (this.data.sex.isEmpty()) this.data.sex = "F";
        this.firstTime = false;
        this.npc = npc;
        this.onSave = onSave;
    }

    private static boolean phone() { return net.minecraftforge.fml.ModList.get().isLoaded("minephone"); }

    // ================================================================ Mise en page

    @Override
    protected void init() {
        Minecraft mc = Minecraft.getInstance();
        if (npc != null) {
            com.persomanager.api.PersoApi.editing = npc;
            com.persomanager.api.PersoApi.editingData = data;
        } else if (mc.player != null) {
            CharacterStore.previewOwner = mc.player.getUUID();
            CharacterStore.preview = data;
        }
        content.clear();
        deco.clear();
        int m = width < 360 ? 4 : 10;
        compact = width < 470 || height < 250;
        top = m;
        bottom = height - m;
        pw = Mth.clamp((int) (width * (compact ? 0.3f : 0.27f)), 84, 200);
        px = width - m - pw;

        if (compact) {
            // Onglets en haut, sur toute la largeur hors aperçu
            side = 0;
            cx = m + 6;
            cw = px - 6 - cx - 6;
            Page[] ps = Page.values();
            int tw = (px - 4 - m) / ps.length;
            for (int i = 0; i < ps.length; i++) {
                Page p = ps[i];
                String label = font.width(p.title) + 8 <= tw ? p.title : p.shortTitle;
                addRenderableWidget(new Btn(m + i * tw, top, tw - 2, 16, label, Style.CHIP, () -> page == p, () -> switchPage(p)));
            }
            viewTop = top + 20 + (height >= 200 ? 22 : 0);
            // Boutons d'action sous l'aperçu
            int by = bottom - 20;
            addRenderableWidget(new Btn(px + 4, by, pw - 8, 16, firstTime ? "Créer" : "Enregistrer", Style.ACCENT, null, this::trySave));
            if (!firstTime) addRenderableWidget(new Btn(px + 4, by - 19, pw - 8, 16, "Annuler", Style.GHOST, null, this::onClose));
        } else {
            side = Mth.clamp(width / 5, 96, 130);
            cx = m + side + 10 + 8;
            cw = px - 10 - 8 - cx;
            int ty = top + 44;
            for (Page p : Page.values()) {
                addRenderableWidget(new Btn(m, ty, side, 20, p.title, Style.TAB, () -> page == p, () -> switchPage(p)));
                ty += 22;
            }
            int by = bottom - 24;
            addRenderableWidget(new Btn(m + 8, by, side - 16, 20, firstTime ? "Créer" : "Enregistrer", Style.ACCENT, null, this::trySave));
            if (!firstTime) addRenderableWidget(new Btn(m + 8, by - 24, side - 16, 20, "Annuler", Style.GHOST, null, this::onClose));
            viewTop = top + 46;
        }
        // Sélecteur de catégorie en haut du contenu (Visage : cheveux, yeux… ; Tenue : tête, haut…)
        String[] subs = page == Page.VISAGE ? FACE_SUBS : page == Page.TENUE && firstTime ? OUTFIT_SUBS : null;
        if (subs != null) {
            int n = subs.length, gap = 2, bw = (cw + gap) / n - gap, sy = viewTop;
            for (int i = 0; i < n; i++) {
                int k = i;
                String label = Ui.fit(font, subs[i], bw - 4);
                if (page == Page.VISAGE) addRenderableWidget(new Btn(cx + i * (bw + gap), sy, bw, 16, label, Style.CHIP, () -> sub == k, () -> { sub = k; scroll = 0; rebuildWidgets(); }));
                else addRenderableWidget(new Btn(cx + i * (bw + gap), sy, bw, 16, label, Style.CHIP, () -> open == k, () -> { open = k; scroll = 0; rebuildWidgets(); }));
            }
            viewTop += 20;
        }
        viewBottom = bottom - 16;

        y = viewTop + 4 - scroll;
        int start = y;
        switch (page) {
            case INFOS -> pageInfos();
            case MORPHO -> pageMorpho();
            case VISAGE -> pageVisage();
            case PEAU -> pagePeau();
            case TENUE -> pageTenue();
        }
        contentHeight = y - start + 8;
        int max = Math.max(0, contentHeight - (viewBottom - viewTop));
        if (scroll > max) { scroll = max; rebuildWidgets(); }
    }

    private void switchPage(Page p) {
        page = p;
        error = "";
        scroll = 0;
        open = -1;
        rebuildWidgets();
    }

    private <W extends AbstractWidget> W add(W w) {
        content.add(w);
        addWidget(w);
        return w;
    }

    // --- briques de mise en page (toutes avancent le curseur y)

    private void section(String title) {
        y += 4;
        int yy = y;
        deco.add(g -> Ui.label(g, Ui.fit(font, title.toUpperCase(), cw), cx, yy));
        y += 12;
    }

    private void text(String s, int color) {
        for (FormattedCharSequence line : font.split(Component.literal(s), cw)) {
            int yy = y;
            deco.add(g -> g.drawString(font, line, cx, yy, color, false));
            y += 10;
        }
    }

    private EditBox field(int x, int yy, int w, String hint, String value, int max, Consumer<String> onChange) {
        EditBox b = new EditBox(font, x + 6, yy + 6, w - 12, 10, Component.literal(hint));
        b.setBordered(false);
        b.setMaxLength(max);
        b.setHint(Component.literal(hint).withStyle(s -> s.withColor(0x5C6372)));
        b.setValue(value);
        if (onChange != null) b.setResponder(onChange);
        b.setTextColor(0xF2F2F2);
        deco.add(g -> Ui.frame(g, x, yy, w, 20, 0xFF101319, b.isFocused() ? Ui.ACCENT : Ui.BORDER));
        return add(b);
    }

    /** Deux champs côte à côte si la place le permet, sinon l'un sous l'autre. Renvoie les deux champs. */
    private EditBox[] fieldPair(String l1, String h1, String v1, int m1, Consumer<String> c1,
                                String l2, String h2, String v2, int m2, Consumer<String> c2) {
        if (cw >= 220) {
            int half = (cw - 8) / 2, yy = y;
            deco.add(g -> { Ui.label(g, Ui.fit(font, l1.toUpperCase(), half), cx, yy); Ui.label(g, Ui.fit(font, l2.toUpperCase(), half), cx + half + 8, yy); });
            EditBox a = field(cx, y + 11, half, h1, v1, m1, c1);
            EditBox b = field(cx + half + 8, y + 11, half, h2, v2, m2, c2);
            y += 38;
            return new EditBox[]{a, b};
        }
        section(l1);
        EditBox a = field(cx, y - 1, cw, h1, v1, m1, c1);
        y += 24;
        section(l2);
        EditBox b = field(cx, y - 1, cw, h2, v2, m2, c2);
        y += 24;
        return new EditBox[]{a, b};
    }

    /** Puces à choix unique, qui passent à la ligne quand la place manque. */
    private void chips(String[] labels, IntSupplier sel, IntConsumer set) {
        int minW = 0;
        for (String l : labels) minW = Math.max(minW, font.width(l) + 12);
        minW = Math.min(Math.max(minW, 44), cw);
        int per = Math.max(1, Math.min(labels.length, (cw + 6) / (minW + 6)));
        int w = (cw - (per - 1) * 6) / per;
        for (int i = 0; i < labels.length; i++) {
            int v = i;
            add(new Btn(cx + (i % per) * (w + 6), y + (i / per) * 22, w, 18, labels[i], Style.CHIP, () -> sel.getAsInt() == v, () -> set.accept(v)));
        }
        y += ((labels.length + per - 1) / per) * 22;
    }

    /** Pastilles de couleur ; -1 = « d'origine ». */
    private void swatches(int[] colors, IntSupplier cur, IntConsumer set) {
        int s = 18, per = Math.max(1, (cw + 4) / (s + 4));
        for (int i = 0; i < colors.length; i++) {
            int c = colors[i];
            add(new Swatch(cx + (i % per) * (s + 4), y + (i / per) * (s + 4), s, c, () -> cur.getAsInt() == c, () -> set.accept(c)));
        }
        y += ((colors.length + per - 1) / per) * (s + 4);
    }

    private Slider slider(String label, float min, float max, float value, Consumer<Float> onChange, java.util.function.Function<Float, String> fmt) {
        Slider s = add(new Slider(cx, y, cw, label, min, max, value, onChange, fmt));
        y += 28;
        return s;
    }

    // ================================================================ Pages

    /** Garde 8 chiffres max et place les « / » tout seuls : 01022000 -> 01/02/2000. */
    private static String dateMask(String t) {
        String d = t.replaceAll("[^0-9]", "");
        if (d.length() > 8) d = d.substring(0, 8);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < d.length(); i++) {
            if (i == 2 || i == 4) b.append('/');
            b.append(d.charAt(i));
        }
        return b.toString();
    }

    private void pageInfos() {
        fieldPair("Prénom", "Prénom", data.firstName, 16, s -> data.firstName = s,
                "Nom", "Nom", data.lastName, 16, s -> data.lastName = s);
        if (npc != null) {
            section("Sexe");
            String[] codes = {"M", "F"};
            chips(new String[]{"Homme", "Femme"}, () -> java.util.Arrays.asList(codes).indexOf(data.sex), i -> data.sex = codes[i]);
            y += 4;
            text("Le prénom et le nom deviennent le nom affiché du PNJ.", Ui.MUTED);
        } else if (firstTime) {
            EditBox[] f = fieldPair("Date de naissance", "JJ/MM/AAAA", data.birth, 10, null,
                    "Lieu de naissance", "Ville", data.place, 16, s -> data.place = s);
            EditBox bd = f[0];
            bd.setFilter(t -> t.matches("[0-9/]*"));
            bd.setResponder(t -> {
                String fm = dateMask(t);
                if (!fm.equals(t)) bd.setValue(fm); else data.birth = fm;
            });
            section("Sexe");
            String[] codes = {"M", "F", "X"};
            chips(new String[]{"Homme", "Femme", "Autre"}, () -> java.util.Arrays.asList(codes).indexOf(data.sex), i -> {
                if (!codes[i].equals(data.sex)) data.under = Layers.defaultUnder(codes[i]); // l'ensemble de départ suit le sexe
                data.sex = codes[i];
            });
            y += 4;
            if (phone()) {
                EditBox[] p = fieldPair("Mot de passe mail", "Mot de passe", data.mailPass, 30, s -> data.mailPass = s,
                        "Confirmation", "Confirmation", pass2, 30, s -> pass2 = s);
                for (EditBox b : p)
                    b.setFormatter((s, i) -> FormattedCharSequence.forward("•".repeat(s.length()), net.minecraft.network.chat.Style.EMPTY));
                int yy = y;
                deco.add(g -> g.drawString(font, Ui.fit(font, "Adresse : " + mailPreview(), cw), cx, yy, 0xFFE3C98F, false));
                y += 12;
                text("Ta carte d'identité te sera remise.", Ui.MUTED);
            }
        } else {
            y += 4;
            int yy = y, h = 58;
            deco.add(g -> {
                Ui.frame(g, cx, yy, cw, h, 0xFF101319, Ui.BORDER);
                Ui.label(g, Ui.fit(font, "ÉTAT CIVIL (VERROUILLÉ)", cw - 16), cx + 8, yy + 7);
                g.drawString(font, Ui.fit(font, "Né(e) le " + orDash(data.birth) + " à " + orDash(data.place), cw - 16), cx + 8, yy + 22, Ui.TEXT, false);
                g.drawString(font, "Sexe : " + switch (data.sex) { case "M" -> "Homme"; case "F" -> "Femme"; case "X" -> "Autre"; default -> "—"; },
                        cx + 8, yy + 36, Ui.TEXT, false);
            });
            y += h + 4;
        }
    }

    private void pageMorpho() {
        slider("Taille", CharacterData.MIN_HEIGHT, CharacterData.MAX_HEIGHT, data.height,
                v -> data.height = v, v -> String.format("%.2f m", 1.8f * v).replace('.', ','));
        slider("Carrure", CharacterData.MIN_WIDTH, CharacterData.MAX_WIDTH, data.width, v -> data.width = v, v -> Math.round(v * 100) + " %");
        slider("Tête", CharacterData.MIN_HEAD, CharacterData.MAX_HEAD, data.head, v -> data.head = v, v -> Math.round(v * 100) + " %");
        if (data.female()) slider("Poitrine", 0f, 1f, data.bust, v -> data.bust = v, v -> Math.round(v * 100) + " %");
        section("Gabarits rapides");
        String[] names = {"Petit gabarit", "Moyen", "Costaud", "Grand"};
        float[][] presets = {{0.85f, 0.9f, 1.05f}, {1f, 1f, 1f}, {1.02f, 1.2f, 1f}, {1.15f, 1.05f, 0.97f}};
        chips(names, () -> -1, i -> {
            data.height = presets[i][0]; data.width = presets[i][1]; data.head = presets[i][2];
            rebuildWidgets();
        });
        y += 2;
        text("Petit gabarit : passe sous 1 bloc accroupi.", Ui.MUTED);
        text(data.female() ? "Silhouette féminine : bras fins et poitrine." : "Silhouette masculine (choisis « Femme » dans tes informations pour la silhouette féminine).", Ui.MUTED);
    }

    private void pageVisage() {
        switch (sub) {
            case 0 -> { section("Coiffure"); hairTiles(); section("Couleur des cheveux"); swatches(HAIR, () -> data.hairColor, c -> data.hairColor = c); }
            case 1 -> visageEyes();
            case 2 -> { section("Sourcils"); lookTiles(FaceBuilder.BROW_NAMES, 3, () -> data.brows, i -> data.brows = i, (d, i) -> d.brows = i, 0f, 2.6f, 1); }
            case 3 -> { section("Nez"); lookTiles(FaceBuilder.NOSE_NAMES, 6, () -> data.nose, i -> data.nose = i, (d, i) -> d.nose = i, 0f, 2.6f, 3);
                slider("Hauteur du nez", 0, 6, data.noseY, v -> data.noseY = (int) Math.round(v), v -> Math.round(v) + 1 + " / 7"); }
            case 4 -> visageMouth();
            case 5 -> { section("Barbe"); lookTiles(FaceBuilder.BEARD_NAMES, 4, () -> data.beard, i -> data.beard = i, (d, i) -> d.beard = i, 20f, 1f, 0); }
            default -> { section("Signes particuliers"); chips(FaceBuilder.MARK_NAMES, () -> data.marks, i -> data.marks = i); }
        }
    }

    private void visageEyes() {
        section("Yeux");
        lookTiles(FaceBuilder.EYE_NAMES, 1, () -> data.eyeShape, i -> data.eyeShape = i, (d, i) -> d.eyeShape = i, 0f, 2.6f, 1);
        lookTiles(new String[]{"Très petits", "Petits", "Normaux", "Grands", "Très grands"}, 5, () -> data.eyeSize, i -> data.eyeSize = i, (d, i) -> d.eyeSize = i, 0f, 2.6f, 1);
        swatches(EYES, () -> data.eyeColor, c -> data.eyeColor = c);
        y += 2;
        slider("Hauteur des yeux", 0, 8, data.eyeY, v -> data.eyeY = Math.round(v), v -> Math.round(v) + 1 + " / 9");
        slider("Écart des yeux", 0, 6, data.eyeGap, v -> data.eyeGap = Math.round(v), v -> Math.round(v) + 1 + " / 7");
    }

    private void visageMouth() {
        section("Bouche");
        lookTiles(FaceBuilder.MOUTH_NAMES, 2, () -> data.mouth, i -> data.mouth = i, (d, i) -> d.mouth = i, 0f, 2.6f, 2);
        slider("Hauteur", 0, 5, data.mouthY, v -> data.mouthY = (int) Math.round(v), v -> new String[]{"Très haute", "Haute", "Assez haute", "Normale", "Basse", "Très basse"}[(int) Math.round(v)]);
        slider("Taille de la bouche", 0, 4, data.mouthSize, v -> data.mouthSize = (int) Math.round(v), v -> new String[]{"Très petite", "Petite", "Normale", "Grande", "Très grande"}[(int) Math.round(v)]);
    }

    private void pagePeau() {
        section("Couleur de peau");
        swatches(SKIN, () -> data.skinColor, this::setColor);
        y += 4;
        red = slider("Rouge", 0, 255, (data.skinColor >> 16) & 255, v -> setChannel(16, v), v -> String.valueOf(Math.round(v)));
        green = slider("Vert", 0, 255, (data.skinColor >> 8) & 255, v -> setChannel(8, v), v -> String.valueOf(Math.round(v)));
        blue = slider("Bleu", 0, 255, data.skinColor & 255, v -> setChannel(0, v), v -> String.valueOf(Math.round(v)));
    }

    /** Pièce choisie dans une catégorie de la Tenue (0 à 3 : vêtements, 4 et 5 : sous-vêtements). */
    private String piece(int i) { return i < 4 ? data.worn[i] : data.under[i - 4]; }

    private void setPiece(int i, String id) { if (i < 4) data.worn[i] = id; else data.under[i - 4] = id; }

    private static String pieceLabel(int i) { return i < 4 ? ClothingSlot.values()[i].label : i == 4 ? "Sous-vêtement haut" : "Sous-vêtement bas"; }

    /** Choix d'une catégorie ; "Aucun" absent pour une pièce obligatoire (bas pour tous, haut pour un personnage féminin). */
    private List<String> pieces(int i) {
        List<String> ids = new ArrayList<>();
        if (i < 4 || i == 4 && !data.female()) ids.add("");
        if (i < 4) ids.addAll(Clothes.BY_SLOT.get(ClothingSlot.values()[i]));
        else for (String id : Clothes.UNDER) if (Layers.slot(id) == Layers.UNDER_TOP + i - 4) ids.add(id);
        return ids;
    }

    private void pageTenue() {
        if (!firstTime) {
            int yy = y;
            deco.add(g -> Ui.frame(g, cx, yy, cw, contentFrameH, 0xFF101319, Ui.BORDER));
            int x0 = cx;
            cx += 8; cw -= 16; y += 8;
            text("Tes vêtements se changent à l'armoire : tête, haut, bas et chaussures.", Ui.TEXT);
            y += 4;
            text("Pour ajouter un vêtement que tu as acheté : clic droit sur une armoire, le vêtement en main.", Ui.MUTED);
            y += 8;
            contentFrameH = y - yy;
            cx = x0; cw += 16;
            return;
        }
        if (open >= 0) {
            int i = open;
            add(new Btn(cx, y, 64, 18, "‹ Retour", Style.GHOST, null, () -> { open = -1; scroll = 0; rebuildWidgets(); }));
            int yy = y;
            deco.add(g -> g.drawString(font, Ui.fit(font, pieceLabel(i) + " : " + Clothes.name(piece(i)), cw - 72), cx + 72, yy + 5, Ui.ACCENT, false));
            y += 24;
            List<String> ids = pieces(i);
            int t = 26, cols = Math.max(1, (cw + 4) / (t + 4));
            for (int k = 0; k < ids.size(); k++) {
                String id = ids.get(k);
                add(new Tile(cx + (k % cols) * (t + 4), y + (k / cols) * (t + 4), t, t, Clothes.stack(id),
                        id.isEmpty() ? "Aucun" : Clothes.name(id), () -> id.equals(piece(i)),
                        () -> { setPiece(i, id); open = -1; scroll = 0; rebuildWidgets(); }));
            }
            y += ((ids.size() + cols - 1) / cols) * (t + 4);
            return;
        }
        for (int k = 0; k < OUTFIT_SUBS.length; k++) {
            int ry = y;
            int i = k;
            deco.add(g -> {
                Ui.frame(g, cx, ry, cw, 26, 0xFF101319, Ui.BORDER);
                g.fill(cx + 3, ry + 3, cx + 23, ry + 23, Ui.CARD);
                Ui.label(g, Ui.fit(font, pieceLabel(i).toUpperCase(), cw - 46), cx + 30, ry + 4);
                String id = piece(i);
                g.drawString(font, Ui.fit(font, Clothes.name(id), cw - 46), cx + 30, ry + 15, id.isEmpty() ? Ui.MUTED : Ui.TEXT, false);
                g.drawString(font, "›", cx + cw - 12, ry + 9, Ui.ACCENT, false);
            });
            add(new Tile(cx, ry, cw, 26, Clothes.stack(piece(i)), null, () -> false, () -> { open = i; scroll = 0; rebuildWidgets(); }));
            y += 30;
        }
        y += 4;
        if (cw >= 200) {
            int bw = (cw - 8) / 2;
            add(new Btn(cx, y, bw, 20, "⚄ Aléatoire", Style.NORMAL, null, () -> data.worn = Clothes.random(new Random(), data.sex)));
            add(new Btn(cx + bw + 8, y, bw, 20, "Tout retirer", Style.GHOST, null, () -> data.worn = new String[]{"", "", "", ""}));
            y += 24;
        } else {
            add(new Btn(cx, y, cw, 20, "⚄ Aléatoire", Style.NORMAL, null, () -> data.worn = Clothes.random(new Random(), data.sex)));
            y += 24;
            add(new Btn(cx, y, cw, 20, "Tout retirer", Style.GHOST, null, () -> data.worn = new String[]{"", "", "", ""}));
            y += 24;
        }
    }

    private int contentFrameH = 60;

    // ================================================================ Actions

    private void setChannel(int shift, float v) {
        data.skinColor = (data.skinColor & ~(255 << shift)) | (Math.round(v) << shift);
    }

    private void setColor(int c) {
        data.skinColor = c;
        if (red != null) {
            red.set((c >> 16) & 255);
            green.set((c >> 8) & 255);
            blue.set(c & 255);
        }
    }

    private void trySave() {
        Page bad = null;
        if (npc != null) {
            data.clamp();
            data.mailPass = "";
            onSave.accept(data.save());
            clearPreview();
            Minecraft.getInstance().setScreen(null);
            return;
        }
        if (data.firstName.isBlank() || data.lastName.isBlank()) { error = "Prénom et nom obligatoires"; bad = Page.INFOS; }
        else if (firstTime && !data.birth.matches("\\d{2}/\\d{2}/\\d{4}")) { error = "Date de naissance : JJ/MM/AAAA"; bad = Page.INFOS; }
        else if (firstTime && data.place.isBlank()) { error = "Lieu de naissance obligatoire"; bad = Page.INFOS; }
        else if (firstTime && data.sex.isEmpty()) { error = "Choisis ton sexe"; bad = Page.INFOS; }
        else if (firstTime && phone() && data.mailPass.length() < 4) { error = "Mot de passe mail : 4 caractères minimum"; bad = Page.INFOS; }
        else if (firstTime && phone() && !data.mailPass.equals(pass2)) { error = "Les mots de passe ne correspondent pas"; bad = Page.INFOS; }
        if (bad != null) {
            String e = error;
            switchPage(bad);
            error = e;
            return;
        }
        data.clamp();
        Network.CHANNEL.sendToServer(new Network.SaveCharacter(data));
        clearPreview();
        Minecraft.getInstance().setScreen(null);
    }

    // ================================================================ Rendu

    private boolean inView(double my) { return my >= viewTop && my < viewBottom; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        g.fillGradient(0, 0, width, height, 0xF0141821, 0xF0090A0E);
        int m = top;

        if (!compact) {
            Ui.frame(g, m, top, side, bottom - top, Ui.PANEL, Ui.BORDER);
            Ui.title(g, firstTime ? "NOUVEAU" : "MODIFIER", m + 10, top + 10, 1f, Ui.ACCENT);
            Ui.title(g, Ui.fit(font, "Personnage", (int) ((side - 20) / 1.25f)), m + 10, top + 22, 1.25f, Ui.TEXT);
            g.fill(m + 10, top + 38, m + side - 10, top + 39, Ui.BORDER);
        }

        // Panneau de contenu
        int panelTop = compact ? top + 18 : top;
        Ui.frame(g, cx - 8, panelTop, cw + 16, bottom - panelTop, Ui.PANEL, Ui.BORDER);
        if (!compact) {
            float ts = cw >= 180 ? 1.5f : 1.2f;
            Ui.title(g, Ui.fit(font, page.title, (int) (cw / ts)), cx, top + 10, ts, Ui.TEXT);
            g.drawString(font, Ui.fit(font, page.subtitle, cw), cx, top + 26, Ui.MUTED, false);
            g.fill(cx, top + 38, cx + cw, top + 39, Ui.BORDER);
        } else if (height >= 200) {
            Ui.title(g, Ui.fit(font, page.title, (int) (cw / 1.2f)), cx, top + 24, 1.2f, Ui.TEXT);
            g.fill(cx, top + 37, cx + cw, top + 38, Ui.BORDER);
        }

        // Contenu défilant, découpé à la zone visible
        int cmx = inView(my) ? mx : -1000, cmy = inView(my) ? my : -1000;
        g.enableScissor(cx - 6, viewTop, cx + cw + 6, viewBottom);
        for (Consumer<GuiGraphics> d : deco) d.accept(g);
        for (AbstractWidget w : content) w.render(g, cmx, cmy, pt);
        g.disableScissor();

        // Barre de défilement
        int vh = viewBottom - viewTop;
        if (contentHeight > vh) {
            int bx = cx + cw + 4, th = Math.max(16, vh * vh / contentHeight);
            int ty = viewTop + (int) ((vh - th) * (scroll / (float) (contentHeight - vh)));
            g.fill(bx, viewTop, bx + 2, viewBottom, 0x40FFFFFF);
            g.fill(bx, ty, bx + 2, ty + th, Ui.ACCENT);
            if (scroll < contentHeight - vh) g.fillGradient(cx - 6, viewBottom - 10, cx + cw + 4, viewBottom, 0x00181B22, 0xC0181B22);
        }

        super.render(g, mx, my, pt);

        if (!error.isEmpty()) g.drawCenteredString(font, Ui.fit(font, error, cw), cx + cw / 2, bottom - 12, Ui.ERROR);

        renderPreview(g);

        for (AbstractWidget w : content)
            if (w instanceof Tile t && t.tip != null && t.isHovered() && inView(my))
                g.renderTooltip(font, Component.literal(t.tip), mx, my);
    }

    private void renderPreview(GuiGraphics g) {
        Ui.frame(g, px, top, pw, bottom - top, Ui.PANEL, Ui.BORDER);
        int midX = px + pw / 2;
        int footer = compact ? (firstTime ? 26 : 46) : 40;
        int floorY = bottom - footer - 6;
        g.fillGradient(px + 1, top + 1, px + pw - 1, floorY, 0x00000000, 0x30E3AE4F);
        g.fill(midX - pw / 3, floorY, midX + pw / 3, floorY + 2, 0x60E3AE4F);

        String name = npc != null ? data.rpName() : data.rpName().isEmpty() ? (minecraft.player != null ? minecraft.player.getGameProfile().getName() : "") : data.rpName();
        g.drawCenteredString(font, Ui.fit(font, name, pw - 8), midX, top + 8, Ui.TEXT);
        g.drawCenteredString(font, String.format("%.2f m", 1.8f * data.height).replace('.', ','), midX, top + 19, Ui.MUTED);

        net.minecraft.world.entity.LivingEntity p = npc != null ? npc : minecraft.player;
        if (p != null) {
            int avail = floorY - top - 34;
            int scale = (int) Mth.clamp(avail / (1.95f * Math.max(0.9f, data.height)), 12, 80);
            scale = Math.min(scale, (int) (pw / 1.4f));
            float z = zoom != null ? zoom : page == Page.VISAGE ? 3.2f : 1f;
            // on garde le haut de la tête au même endroit : le corps descend sous le cadre
            int feet = floorY + Math.round((z - 1) * scale * 1.85f * data.height);
            scale = Math.round(scale * z);
            float bodyRot = p.yBodyRot, yRot = p.getYRot(), xRot = p.getXRot(), headO = p.yHeadRotO, head = p.yHeadRot;
            Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
            Quaternionf cam = new Quaternionf().rotateX((float) Math.toRadians(-8));
            pose.mul(cam);
            p.yBodyRot = 180f + yaw;
            p.setYRot(180f + yaw);
            p.setXRot(0);
            p.yHeadRot = p.getYRot();
            p.yHeadRotO = p.getYRot();
            g.enableScissor(px + 1, top + 30, px + pw - 1, floorY + 4);
            InventoryScreen.renderEntityInInventory(g, midX, feet, scale, pose, cam, p);
            g.disableScissor();
            p.yBodyRot = bodyRot; p.setYRot(yRot); p.setXRot(xRot); p.yHeadRotO = headO; p.yHeadRot = head;
        }
        if (!compact) {
            g.drawCenteredString(font, Ui.fit(font, "glisse : tourner · molette : zoom", pw - 8), midX, bottom - 30, 0xFF5C6372);
            if (firstTime) g.drawCenteredString(font, Ui.fit(font, "Modifiable ensuite par un admin", pw - 8), midX, bottom - 16, 0xFF5C6372);
        }
    }

    // ================================================================ Souris

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        boolean vis = inView(my);
        for (AbstractWidget w : content) w.visible = vis;
        boolean r;
        try {
            r = super.mouseClicked(mx, my, button);
        } finally {
            for (AbstractWidget w : content) w.visible = true;
        }
        if (r) return true;
        if (mx >= px && mx < px + pw && my >= top && my < bottom) {
            rotating = true;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (mx >= px && mx < px + pw && my >= top && my < bottom) {
            float z = zoom != null ? zoom : page == Page.VISAGE ? 3.2f : 1f;
            zoom = Mth.clamp(z + (float) delta * 0.25f, 1f, 4f);
            return true;
        }
        if (mx >= cx - 8 && mx < cx + cw + 8 && my >= viewTop && my < bottom) {
            int max = Math.max(0, contentHeight - (viewBottom - viewTop));
            int ns = Mth.clamp(scroll - (int) (delta * 18), 0, max);
            if (ns != scroll) {
                scroll = ns;
                rebuildWidgets();
            }
            return true;
        }
        return super.mouseScrolled(mx, my, delta);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (rotating) {
            yaw += (float) dx * 2.2f;
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        rotating = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public void resize(Minecraft mc, int w, int h) {
        scroll = 0;
        super.resize(mc, w, h);
    }

    private static String orDash(String s) { return s == null || s.isEmpty() ? "—" : s; }

    private String mailPreview() {
        String f = java.text.Normalizer.normalize(data.firstName.toLowerCase().trim(), java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .replaceAll("[^a-z0-9]+", "-");
        String l = java.text.Normalizer.normalize(data.lastName.toLowerCase().trim(), java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .replaceAll("[^a-z0-9]+", "-");
        return f + "." + l + "@minemail.fr";
    }

    @Override
    public void renderBackground(GuiGraphics g) {}

    @Override
    public boolean shouldCloseOnEsc() { return !firstTime; }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void removed() { clearPreview(); }

    private static void clearPreview() {
        CharacterStore.preview = null;
        CharacterStore.previewOwner = null;
        com.persomanager.api.PersoApi.editing = null;
        com.persomanager.api.PersoApi.editingData = null;
    }

    // ================================================================ Widgets

    /** Case cliquable : ligne de catégorie (tip == null, icône à gauche) ou vêtement de la grille. */
    private static class Tile extends AbstractButton {
        final ItemStack stack;
        final String tip;
        private final BooleanSupplier selected;
        private final Runnable action;

        Tile(int x, int y, int w, int h, ItemStack stack, String tip, BooleanSupplier selected, Runnable action) {
            super(x, y, w, h, Component.literal(tip == null ? "" : tip));
            this.stack = stack; this.tip = tip; this.selected = selected; this.action = action;
        }

        @Override public void onPress() { action.run(); }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            int x = getX(), y = getY();
            if (tip == null) { // ligne de catégorie
                if (!stack.isEmpty()) g.renderItem(stack, x + 5, y + 5);
                if (isHoveredOrFocused()) Ui.frame(g, x, y, width, height, 0x18FFFFFF, Ui.ACCENT);
                return;
            }
            boolean sel = selected.getAsBoolean(), hov = isHoveredOrFocused();
            Ui.frame(g, x, y, width, height, sel ? 0x50E3AE4F : hov ? 0xFF2A2F3A : Ui.CARD, sel ? Ui.ACCENT : hov ? Ui.MUTED : Ui.BORDER);
            if (stack.isEmpty()) g.drawCenteredString(Minecraft.getInstance().font, "∅", x + width / 2, y + (height - 8) / 2, Ui.MUTED);
            else g.renderItem(stack, x + (width - 16) / 2, y + (height - 16) / 2);
        }

        @Override protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
    }

    /** Pastille de couleur (-1 = couleur d'origine). */
    /** Grille de vignettes : la tête du perso avec chaque coupe, comme un menu de création d'avatar. */
    private void hairTiles() {
        lookTiles(FaceBuilder.HAIR_NAMES, 0, () -> data.hairStyle, i -> data.hairStyle = i, (d, i) -> d.hairStyle = i, 25f, 1f, 0);
    }

    /**
     * Vignettes : la tête du perso avec chaque variante appliquée. {@code kind} sépare les textures en cache,
     * {@code focus} : 0 tête entière, 1 yeux, 2 bouche.
     */
    private void lookTiles(String[] names, int kind, IntSupplier sel, IntConsumer set,
                           java.util.function.ObjIntConsumer<CharacterData> apply, float yaw, float zoom, int focus) {
        int s = 46, per = Math.max(1, (cw + 4) / (s + 4));
        for (int i = 0; i < names.length; i++) {
            int v = i;
            add(new LookTile(cx + (i % per) * (s + 4), y + (i / per) * (s + 4), s, names[i], () -> {
                CharacterData d = data.copy();
                apply.accept(d, v);
                return d;
            }, kind * 64L + v, yaw, zoom, focus, () -> sel.getAsInt() == v, () -> set.accept(v)));
        }
        y += ((names.length + per - 1) / per) * (s + 4) + 2;
    }

    private static class LookTile extends AbstractButton {
        private final java.util.function.Supplier<CharacterData> look;
        private final long slot;
        private final float yaw, zoom;
        private final int focus;
        private final BooleanSupplier selected;
        private final Runnable action;

        LookTile(int x, int y, int s, String name, java.util.function.Supplier<CharacterData> look, long slot, float yaw, float zoom, int focus,
                 BooleanSupplier selected, Runnable action) {
            super(x, y, s, s, Component.literal(name));
            this.look = look; this.slot = slot; this.yaw = yaw; this.zoom = zoom; this.focus = focus;
            this.selected = selected; this.action = action;
            setTooltip(net.minecraft.client.gui.components.Tooltip.create(getMessage()));
        }

        @Override public void onPress() { action.run(); }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            int x = getX(), y = getY(), s = width;
            boolean sel = selected.getAsBoolean(), hov = isHoveredOrFocused();
            Ui.frame(g, x, y, s, s, Ui.CARD, sel ? Ui.ACCENT : hov ? Ui.MUTED : Ui.BORDER);
            if (sel) Ui.frame(g, x + 1, y + 1, s - 2, s - 2, 0, Ui.ACCENT);
            g.enableScissor(x + 2, y + 2, x + s - 2, y + s - 2);
            HeadPreview.render(g, x + s / 2f, y + s / 2f, s * 0.62f * zoom, look.get(), slot, yaw, focus);
            g.disableScissor();
        }

        @Override protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
    }

    private static class Swatch extends AbstractButton {
        private final int color;
        private final BooleanSupplier selected;
        private final Runnable action;

        Swatch(int x, int y, int s, int color, BooleanSupplier selected, Runnable action) {
            super(x, y, s, s, Component.empty());
            this.color = color; this.selected = selected; this.action = action;
        }

        @Override public void onPress() { action.run(); }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            int x = getX(), y = getY(), s = width;
            boolean sel = selected.getAsBoolean(), hov = isHoveredOrFocused();
            Ui.frame(g, x, y, s, s, Ui.CARD, sel ? Ui.ACCENT : hov ? Ui.MUTED : Ui.BORDER);
            if (sel) Ui.frame(g, x + 1, y + 1, s - 2, s - 2, 0, Ui.ACCENT);
            if (color < 0) {
                g.drawCenteredString(Minecraft.getInstance().font, "∅", x + s / 2, y + (s - 8) / 2, Ui.MUTED);
                return;
            }
            g.fill(x + 3, y + 3, x + s - 3, y + s - 3, 0xFF000000 | color);
        }

        @Override protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
    }
}
