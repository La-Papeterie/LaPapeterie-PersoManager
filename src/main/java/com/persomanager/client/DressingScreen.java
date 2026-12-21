package com.persomanager.client;

import com.persomanager.CharacterData;
import com.persomanager.CharacterStore;
import com.persomanager.client.Ui.Btn;
import com.persomanager.client.Ui.Style;
import com.persomanager.clothing.Clothes;
import com.persomanager.clothing.ClothingSlot;
import com.persomanager.clothing.Layers;
import com.persomanager.wardrobe.Shop;
import com.persomanager.wardrobe.ShopData;
import com.persomanager.wardrobe.Wardrobe;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Menu de l'armoire (collection, tenues) et des dressings (boutique), avec aperçu du personnage. */
public class DressingScreen extends Screen {
    private static final int TILE = 22;

    private CompoundTag state;
    private final boolean dressing;
    /** Onglet de l'armoire : 0..3 = emplacement, 4 = tenues. */
    private int tab = ClothingSlot.TOP.ordinal();
    private static final int TAB_OUTFITS = 4, TAB_UNDER = 5;
    /** Filtre de catégorie d'un dressing « tout ». */
    private int filter;
    private String selected = "";
    private boolean editing;
    private int scroll, rows, maxRows;
    private float yaw = -20f;
    private boolean rotating;
    private int px, pw, cw, gridY;
    private final String[] names = new String[Wardrobe.OUTFITS];
    private String price;

    public DressingScreen(CompoundTag state) {
        super(Component.translatable(state.contains("slot") ? "gui.persomanager.dressing" : "gui.persomanager.armoire"));
        this.state = state;
        this.dressing = state.contains("slot");
    }

    public void update(CompoundTag state) {
        this.state = state;
        rebuildWidgets();
    }

    private static Component tr(String key, Object... args) { return Component.translatable("gui.persomanager." + key, args); }

    private static String s(String key, Object... args) { return tr(key, args).getString(); }

    private Set<String> owned() {
        Set<String> set = new HashSet<>();
        ListTag l = state.getList("owned", Tag.TAG_STRING);
        for (int i = 0; i < l.size(); i++) set.add(l.getString(i));
        return set;
    }

    private String worn(ClothingSlot slot) { return state.getCompound("worn").getString(slot.name()); }

    private String top(int level) { return state.getCompound("worn").getString(new String[]{"TOP", "MID", "OUTER", "SOUSH", "SOUSB"}[level]); }

    private boolean isWorn(ClothingSlot slot, String id) {
        return id.equals(slot == ClothingSlot.TOP ? top(Layers.slot(id)) : worn(slot));
    }

    private void send(String type, String id, java.util.function.Consumer<CompoundTag> more) {
        CompoundTag a = new CompoundTag();
        a.putLong("pos", state.getLong("pos"));
        a.putString("type", type);
        a.putString("id", id);
        more.accept(a);
        com.persomanager.Network.CHANNEL.sendToServer(new com.persomanager.Network.MenuAction(a));
    }

    private void send(String type, String id) { send(type, id, a -> {}); }

    // ================================================================ Mise en page

    @Override
    protected void init() {
        pw = Mth.clamp((int) (width * 0.3f), 90, 190);
        px = width - 6 - pw;
        cw = px - 16;
        if (dressing) shop(); else wardrobe();
        preview();
    }

    private void button(int x, int y, int w, Component label, Style style, boolean active, java.util.function.BooleanSupplier sel, Runnable run) {
        Btn b = new Btn(x, y, w, 16, Ui.fit(font, label.getString(), w - 4), style, sel, run);
        b.active = active;
        addRenderableWidget(b);
    }

    private void tabs(int y, String[] labels, int current, java.util.function.IntConsumer pick) {
        int bw = (cw + 2) / labels.length - 2;
        for (int i = 0; i < labels.length; i++) {
            int k = i;
            button(8 + i * (bw + 2), y, bw, Component.literal(labels[i]), Style.CHIP, true, () -> current == k, () -> {
                pick.accept(k);
                scroll = 0;
                rebuildWidgets();
            });
        }
    }

    /** Grille de vêtements défilante entre gridY et bottom. */
    private void grid(List<String> ids, int bottom, java.util.function.Predicate<String> isSelected, java.util.function.Predicate<String> dim,
                      java.util.function.Consumer<String> click) {
        int cols = Math.max(1, (cw + 2) / (TILE + 2));
        rows = Math.max(1, (bottom - gridY) / (TILE + 2));
        maxRows = Math.max(0, (ids.size() + cols - 1) / cols - rows);
        scroll = Mth.clamp(scroll, 0, maxRows);
        for (int k = scroll * cols; k < ids.size() && k < (scroll + rows) * cols; k++) {
            String id = ids.get(k);
            int r = k / cols - scroll;
            addRenderableWidget(new Cell(8 + (k % cols) * (TILE + 2), gridY + r * (TILE + 2), TILE, id,
                    () -> isSelected.test(id), dim.test(id), () -> click.accept(id)));
        }
    }

    // ---- Armoire ----

    private void wardrobe() {
        String[] labels = new String[6];
        for (ClothingSlot sl : ClothingSlot.values()) labels[sl.ordinal()] = s("slot." + sl.name().toLowerCase());
        labels[TAB_OUTFITS] = s("outfits");
        labels[TAB_UNDER] = s("under");
        tabs(22, labels, tab, k -> tab = k);
        if (tab == TAB_OUTFITS) {
            outfits();
            return;
        }
        if (tab == TAB_UNDER) {
            // on change de sous-vêtement, on ne l'enlève pas (sauf le haut d'un perso non féminin)
            button(8, 42, 90, tr("remove_3"), Style.GHOST, !top(Layers.UNDER_TOP).isEmpty() && !state.getBoolean("female"), null,
                    () -> send("off", "", a -> { a.putString("slot", ClothingSlot.TOP.name()); a.putInt("layer", Layers.UNDER_TOP); }));
            gridY = 62;
            Set<String> have = owned();
            List<String> pieces = new ArrayList<>(Clothes.UNDER);
            pieces.removeIf(id -> !have.contains(id));
            grid(pieces, height - 8, id -> id.equals(top(Layers.slot(id))), id -> false, id -> send("wear", id));
            return;
        }
        ClothingSlot slot = ClothingSlot.values()[tab];
        String current = worn(slot);
        int w = Math.min(70, (cw - 6) / 4);
        if (slot != ClothingSlot.TOP)
            button(8, 42, 70, tr("remove"), Style.GHOST, !current.isEmpty(), null, () -> send("off", "", a -> a.putString("slot", slot.name())));
        if (slot == ClothingSlot.TOP) {
                        for (int layer = 0; layer < 3; layer++) {
                int k = layer;
                button(8 + layer * (w + 2), 42, w, tr("remove_" + layer), Style.GHOST, !top(layer).isEmpty(), null,
                        () -> send("off", "", a -> { a.putString("slot", slot.name()); a.putInt("layer", k); }));
            }
            button(8 + 3 * (w + 2), 42, w, tr("hood"), Style.NORMAL, state.getBoolean("hoodable"), null, () -> send("hood", ""));
        }
        if (slot == ClothingSlot.HEAD) button(82, 42, 80, tr("visor"), Style.NORMAL, current.startsWith("casquette"), null, () -> send("visor", ""));
        gridY = 62;
        Set<String> own = owned();
        List<String> ids = new ArrayList<>(Clothes.BY_SLOT.get(slot));
        ids.removeIf(id -> !own.contains(id));
        grid(ids, height - 8, id -> isWorn(slot, id), id -> false, id -> send("wear", id));
    }

    private void outfits() {
        CompoundTag all = state.getCompound("outfits");
        int step = Mth.clamp((height - 46) / Wardrobe.OUTFITS, 17, 22);
        rows = Math.max(1, (height - 46) / step);
        maxRows = Math.max(0, Wardrobe.OUTFITS - rows);
        scroll = Mth.clamp(scroll, 0, maxRows);
        int bw = Mth.clamp((cw - 80) / 3, 34, 64);
        for (int i = scroll; i < Wardrobe.OUTFITS && i < scroll + rows; i++) {
            int k = i, y = 42 + (i - scroll) * step;
            boolean used = all.contains(Integer.toString(i));
            if (names[i] == null || names[i].isEmpty()) names[i] = all.getCompound(Integer.toString(i)).getString("name");
            EditBox box = new EditBox(font, 9, y + 1, cw - 3 * (bw + 2) - 2, 14, tr("outfit_name"));
            box.setMaxLength(24);
            box.setValue(names[i]);
            box.setHint(tr("outfit_n", i + 1));
            box.setResponder(v -> names[k] = v);
            addRenderableWidget(box);
            int x = 8 + cw - 3 * (bw + 2) + 2;
            button(x, y, bw, tr("save"), Style.NORMAL, true, null, () -> send("save", "", a -> {
                a.putInt("index", k);
                a.putString("name", names[k].isBlank() ? s("outfit_n", k + 1) : names[k]);
            }));
            button(x + bw + 2, y, bw, tr("wear"), Style.ACCENT, used, null, () -> send("apply", "", a -> a.putInt("index", k)));
            button(x + 2 * (bw + 2), y, bw, tr("delete"), Style.GHOST, used, null, () -> {
                names[k] = "";
                send("delete", "", a -> a.putInt("index", k));
            });
        }
    }

    // ---- Dressing ----

    private void shop() {
        ClothingSlot slot = ClothingSlot.valueOf(state.getString("slot"));
        CompoundTag saved = state.getCompound("shop");
        int blockCat = state.getInt("cat");
        boolean admin = state.getBoolean("admin");
        int y = 22;
        if (blockCat == 0) {
            String[] labels = new String[Shop.CATEGORIES.length];
            for (int i = 0; i < labels.length; i++) labels[i] = s("category." + Shop.CATEGORIES[i]);
            tabs(y, labels, filter, k -> filter = k);
            y += 20;
        }
        gridY = y;
        int cat = blockCat != 0 ? blockCat : filter;

        List<String> families = new ArrayList<>();
        for (String id : Clothes.shopList(slot)) {
            if (!Shop.family(id).equals(id)) continue;
            ShopData.Entry e = ShopData.entry(saved, id);
            // l'admin qui règle le dressing voit aussi les articles retirés de la vente
            if ((editing || e.sold()) && (cat == 0 || e.category() == cat)) families.add(id);
        }
        if (selected.isEmpty() || !families.contains(Shop.family(selected))) {
            selected = families.isEmpty() ? "" : families.get(0);
            price = null;
        }
        String family = selected.isEmpty() ? "" : Shop.family(selected);

        List<String> colors = new ArrayList<>();
        for (String id : Clothes.shopList(slot)) if (Shop.family(id).equals(family)) colors.add(id);
        int cols = Math.max(1, (cw + 2) / 20), colorRows = (colors.size() + cols - 1) / cols;
        int foot = 24 + colorRows * 20 + (admin ? 18 : 0) + (editing ? 36 : 0);
        int footY = height - 6 - foot;

        Set<String> own = owned();
        grid(families, footY - 4, id -> id.equals(family), id -> !ShopData.entry(saved, id).sold(), id -> {
            selected = id;
            price = null;
            rebuildWidgets();
        });

        for (int i = 0; i < colors.size(); i++) {
            String id = colors.get(i);
            addRenderableWidget(new Cell(8 + (i % cols) * 20, footY + (i / cols) * 20, 18, id, () -> id.equals(selected), false, () -> {
                selected = id;
                rebuildWidgets();
            }));
        }
        int by = footY + colorRows * 20 + 4;
        if (!selected.isEmpty()) {
            ShopData.Entry e = ShopData.entry(saved, family);
            long balance = state.getLong("balance");
            boolean has = own.contains(selected);
            Component label = has ? tr("owned") : !e.sold() ? tr("not_sold") : balance < 0 ? tr("take") : tr("buy", Shop.money(e.price()));
            String id = selected;
            button(8 + cw - 100, by, 100, label, Style.ACCENT, !has && e.sold() && (balance < 0 || balance >= e.price()), null, () -> send("buy", id));
        }
        by += 20;
        if (admin) {
            button(8, by - 2, 90, tr(editing ? "done" : "settings"), Style.CHIP, true, () -> editing, () -> {
                editing = !editing;
                rebuildWidgets();
            });
            button(100, by - 2, Math.min(130, cw - 92), tr("block_category", s("category." + Shop.CATEGORIES[blockCat])), Style.NORMAL, true, null,
                    () -> send("admin_block", "", a -> a.putInt("category", (blockCat + 1) % Shop.CATEGORIES.length)));
            by += 18;
        }
        if (editing && !selected.isEmpty()) {
            ShopData.Entry e = ShopData.entry(saved, family);
            if (price == null) price = String.valueOf(e.price() / 100);
            EditBox box = new EditBox(font, 9, by + 1, 50, 14, tr("price"));
            box.setMaxLength(7);
            box.setFilter(v -> v.matches("\\d*"));
            box.setValue(price);
            box.setResponder(v -> price = v);
            addRenderableWidget(box);
            button(62, by, 56, tr("set_price"), Style.NORMAL, true, null,
                    () -> admin(e, price.isEmpty() ? e.price() : Long.parseLong(price) * 100, e.category(), e.sold()));
            // la catégorie d'un article ne peut pas être « tout »
            int next = e.category() % (Shop.CATEGORIES.length - 1) + 1;
            button(8, by + 18, 110, tr("item_category", s("category." + Shop.CATEGORIES[e.category()])), Style.NORMAL, true, null,
                    () -> admin(e, e.price(), next, e.sold()));
            button(122, by + 18, 90, tr(e.sold() ? "on_sale" : "not_sold"), Style.CHIP, true, e::sold,
                    () -> admin(e, e.price(), e.category(), !e.sold()));
        }
    }

    private void admin(ShopData.Entry old, long newPrice, int category, boolean sold) {
        send("admin_item", selected, a -> {
            a.putLong("price", newPrice);
            a.putInt("category", category);
            a.putBoolean("sold", sold);
        });
    }

    // ================================================================ Aperçu et dessin

    /** Le personnage porte ce qu'il a sur lui, plus la pièce essayée au dressing. */
    private void preview() {
        if (minecraft == null || minecraft.player == null) return;
        clearPreview();
        CharacterData d = CharacterStore.get(minecraft.player);
        if (d == null) return;
        d = d.copy();
        d.created = false;
        for (ClothingSlot sl : ClothingSlot.values()) d.worn[sl.ordinal()] = worn(sl);
        String[] tops = {top(0), top(1), top(2), top(3), top(4)};
        if (dressing && !selected.isEmpty()) {
            ClothingSlot sl = Clothes.SLOT_OF.get(selected);
            if (sl == ClothingSlot.TOP) tops[Layers.slot(selected)] = selected;
            else d.worn[sl.ordinal()] = selected;
        }
        d.worn[ClothingSlot.TOP.ordinal()] = String.join("+", tops);
        CharacterStore.previewOwner = minecraft.player.getUUID();
        CharacterStore.preview = d;
    }

    private static void clearPreview() {
        CharacterStore.preview = null;
        CharacterStore.previewOwner = null;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        Ui.frame(g, 4, 4, px - 8, height - 8, Ui.BG, Ui.BORDER);
        Ui.frame(g, px, 4, pw, height - 8, Ui.PANEL, Ui.BORDER);
        String head = title.getString();
        if (dressing) head += " · " + s("slot." + state.getString("slot").toLowerCase());
        g.drawString(font, Ui.fit(font, head, cw), 8, 10, Ui.ACCENT, false);
        if (dressing && state.getLong("balance") >= 0) {
            String bal = Shop.money(state.getLong("balance"));
            g.drawString(font, bal, 8 + cw - font.width(bal), 10, Ui.TEXT, false);
        }
        if (dressing && !selected.isEmpty()) g.drawString(font, Ui.fit(font, Clothes.name(selected), pw - 8), px + 4, 10, Ui.TEXT, false);
        avatar(g);
        super.render(g, mx, my, pt);
    }

    private void avatar(GuiGraphics g) {
        var p = minecraft == null ? null : minecraft.player;
        if (p == null) return;
        int floor = height - 16;
        int scale = Mth.clamp((int) Math.min((floor - 30) / 2.1f, pw / 1.4f), 12, 90);
        float body = p.yBodyRot, yRot = p.getYRot(), xRot = p.getXRot(), headO = p.yHeadRotO, head = p.yHeadRot;
        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf cam = new Quaternionf().rotateX((float) Math.toRadians(-8));
        pose.mul(cam);
        p.yBodyRot = 180f + yaw;
        p.setYRot(180f + yaw);
        p.setXRot(0);
        p.yHeadRot = p.getYRot();
        p.yHeadRotO = p.getYRot();
        g.enableScissor(px + 1, 22, px + pw - 1, height - 6);
        InventoryScreen.renderEntityInInventory(g, px + pw / 2, floor, scale, pose, cam, p);
        g.disableScissor();
        p.yBodyRot = body; p.setYRot(yRot); p.setXRot(xRot); p.yHeadRotO = headO; p.yHeadRot = head;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (mx >= px) {
            rotating = true;
            return true;
        }
        return super.mouseClicked(mx, my, button);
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
    public boolean mouseScrolled(double mx, double my, double delta) {
        int ns = Mth.clamp(scroll - (int) Math.signum(delta), 0, maxRows);
        if (ns != scroll) {
            scroll = ns;
            rebuildWidgets();
        }
        return true;
    }

    @Override
    public void removed() { clearPreview(); }

    @Override
    public boolean isPauseScreen() { return false; }

    /** Case d'un vêtement. */
    private static class Cell extends AbstractButton {
        private final ItemStack stack;
        private final java.util.function.BooleanSupplier selected;
        private final boolean dim;
        private final Runnable action;

        Cell(int x, int y, int size, String id, java.util.function.BooleanSupplier selected, boolean dim, Runnable action) {
            super(x, y, size, size, Component.literal(Clothes.name(id)));
            this.stack = Clothes.stack(id);
            this.selected = selected;
            this.dim = dim;
            this.action = action;
            setTooltip(Tooltip.create(getMessage()));
        }

        @Override public void onPress() { action.run(); }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            boolean sel = selected.getAsBoolean(), hov = isHoveredOrFocused();
            Ui.frame(g, getX(), getY(), width, height, sel ? 0x50E3AE4F : hov ? 0xFF2A2F3A : dim ? 0xFF3A2024 : Ui.CARD,
                    sel ? Ui.ACCENT : hov ? Ui.MUTED : Ui.BORDER);
            g.renderItem(stack, getX() + (width - 16) / 2, getY() + (height - 16) / 2);
        }

        @Override protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
    }
}
