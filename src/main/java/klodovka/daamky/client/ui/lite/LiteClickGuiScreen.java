package klodovka.daamky.client.ui.lite;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.animation.Animation;
import klodovka.daamky.client.animation.Easings;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.render.Radius;
import klodovka.daamky.client.render.RenderUtil;
import klodovka.daamky.client.render.ScissorStack;
import klodovka.daamky.client.render.font.Fonts;
import klodovka.daamky.client.render.font.MsdfFont;
import klodovka.daamky.client.render.texture.Icon;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.ButtonSetting;
import klodovka.daamky.client.setting.ColorSetting;
import klodovka.daamky.client.setting.DragSetting;
import klodovka.daamky.client.setting.GroupSetting;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.setting.MultiSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.setting.RangeSetting;
import klodovka.daamky.client.setting.Setting;
import klodovka.daamky.client.setting.TextSetting;
import klodovka.daamky.client.util.IMinecraft;
import klodovka.daamky.client.util.color.ColorUtil;
import klodovka.daamky.client.util.color.Theme;

/**
 * New ClickGUI ("Lite" style): top category bar, 3-column module cards, accent palette.
 * All layout is done in design units (panel PW x PH) and scaled to the screen by {@link #S}.
 */
public final class LiteClickGuiScreen extends Screen implements IMinecraft {
    private static LiteClickGuiScreen instance;
    private static final Set<String> FAVORITES = new HashSet<>();

    private static final float PW = 560.0F, PH = 348.0F;
    private static final float CARD_HEAD = 26.0F, CARD_DESC = 17.0F, GAP = 8.0F;
    private static final float CONTENT_TOP = 94.0F;

    // palette (accent comes from Theme)
    private static final int PANEL = 0xFF121116, CARD = 0xFF19181D, CARD_HI = 0xFF1F1E24, LINE = 0x1FFFFFFF;
    private static final int TEXT = 0xFFEDEBF2, MUTED = 0xFF8C8A94, DARK = 0xFF15131A, OFF = 0xFF2A2931;
    private static final int[] PRESETS = {0xFFFF7FB5, 0xFF8B7CFF, 0xFF5AA7FF, 0xFF4FD6C2, 0xFF6BDB6E, 0xFFFFC857, 0xFFFF8A4C, 0xFFFF5B5B};

    private enum Drag { NONE, SLIDER, RANGE_LO, RANGE_HI, SCROLL, PICK_SV, PICK_HUE }

    private static final class Row {
        final Setting<?> s; final int depth; final String opt; float y, h;
        float tx, tw; // slider track, filled while rendering
        Row(Setting<?> s, int depth, String opt) { this.s = s; this.depth = depth; this.opt = opt; }
    }

    private static final class Card {
        Feature f; float x, y, w, h; final List<Row> rows = new ArrayList<>(); boolean open;
    }

    private final Animation openAnim = new Animation();
    private final Map<Object, Animation> anims = new IdentityHashMap<>();
    private final List<Card> cards = new ArrayList<>();
    private final Set<Feature> expanded = new HashSet<>();

    private GuiGraphicsExtractor g;
    private float S = 1.0F, ox, oy, ga = 1.0F;

    private Category category = Category.COMBAT;
    private String search = "";
    private boolean searchFocus, favOnly;
    private int sortMode;
    private boolean sortOpen;
    private float scroll, scrollTarget, contentH;

    private Drag drag = Drag.NONE;
    private Row dragRow;
    private double lastDragY;

    private ModeSetting openMode;
    private float modeX, modeY, modeW;

    private boolean pickerOpen;
    private long openedAt;
    private ColorSetting pickTarget; // null = interface accent
    private float pickH, pickS = 1.0F, pickV = 1.0F;

    public LiteClickGuiScreen() { super(Component.literal("Daamky ClickGUI")); }

    public static LiteClickGuiScreen getInstance() {
        if (instance == null) instance = new LiteClickGuiScreen();
        return instance;
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        this.openAnim.setFromValue(0.0);
        this.openAnim.animate(1.0, 0.3F, Easings.QUART_OUT);
        this.openedAt = System.currentTimeMillis();
        this.drag = Drag.NONE; this.pickerOpen = false; this.openMode = null; this.sortOpen = false; this.searchFocus = false;
    }

    // ------------------------------------------------------------------ helpers
    private float X(float x) { return ox + x * S; }
    private float Y(float y) { return oy + y * S; }
    private int c(int color) { return ColorUtil.multiplyAlpha(color, ga); }
    private int accent() { return Theme.getAccent() | 0xFF000000; }
    private float dx(double mx) { return (float)((mx - ox) / S); }
    private float dy(double my) { return (float)((my - oy) / S); }
    private static boolean in(float px, float py, float x, float y, float w, float h) { return px >= x && px <= x + w && py >= y && py <= y + h; }

    private float anim(Object key, double target) {
        Animation a = this.anims.computeIfAbsent(key, k -> { Animation n = new Animation(); n.forceValue(target); return n; });
        a.update();
        a.animate(target, 0.18, Easings.QUAD_OUT);
        return (float)a.get();
    }

    private void rect(float x, float y, float w, float h, int color, float r) {
        new RenderUtil(this.g, X(x), Y(y), w * S, h * S).rect(c(color), Radius.all(r * S));
    }

    private void outline(float x, float y, float w, float h, int color, float r) {
        new RenderUtil(this.g, X(x), Y(y), w * S, h * S).outline(1.0F, c(color), Radius.all(r * S));
    }

    private void text(MsdfFont font, String s, float x, float y, float h, int color, float size) {
        new RenderUtil(this.g, X(x), Y(y), 1.0F, h * S).textMiddleLeft(font, s, 0.0F, 0.0F, c(color), size * S);
    }

    private void textC(MsdfFont font, String s, float x, float y, float w, float h, int color, float size) {
        new RenderUtil(this.g, X(x), Y(y), w * S, h * S).textCenter(font, s, 0.0F, 0.0F, c(color), size * S);
    }

    private void textR(MsdfFont font, String s, float right, float y, float h, int color, float size) {
        float tw = font.getWidth(s, size * S) / S;
        text(font, s, right - tw, y, h, color, size);
    }

    private void icon(Icon icon, float x, float y, float size, int color) {
        new RenderUtil(this.g, X(x), Y(y), size * S, size * S).icon(icon, 0.0F, 0.0F, size * S, c(color));
    }

    private static String fit(MsdfFont font, String s, float size, float maxW) {
        if (font.getWidth(s, size) <= maxW) return s;
        String t = s;
        while (t.length() > 1 && font.getWidth(t + "...", size) > maxW) t = t.substring(0, t.length() - 1);
        return t + "...";
    }

    private static String cap(String s) { return s == null || s.isEmpty() ? "" : Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    // ------------------------------------------------------------------ data
    private List<Feature> visibleFeatures() {
        List<Feature> src = new ArrayList<>();
        boolean global = !this.search.isEmpty() || this.favOnly;
        for (Category cat : Category.values()) {
            if (!global && cat != this.category) continue;
            for (Feature f : Daamky.getInstance().getFeatureManager().getByCategory(cat)) {
                if (f.isHidden() || !f.isAccessible()) continue;
                if (this.favOnly && !FAVORITES.contains(f.getName())) continue;
                if (!this.search.isEmpty() && !f.getDisplayName().toLowerCase(Locale.ROOT).contains(this.search.toLowerCase(Locale.ROOT))) continue;
                src.add(f);
            }
        }
        if (this.sortMode == 1) src.sort(Comparator.comparing(f -> f.getDisplayName().toLowerCase(Locale.ROOT)));
        else if (this.sortMode == 2) src.sort(Comparator.comparing((Feature f) -> !f.isEnabled()));
        return src;
    }

    private void collectChildren(GroupSetting group, Set<Setting<?>> out) {
        for (Setting<?> child : group.getChildList()) {
            out.add(child);
            if (child instanceof GroupSetting inner) collectChildren(inner, out);
        }
    }

    private void addRows(Feature f, List<Setting<?>> list, int depth, Set<Setting<?>> nested, List<Row> out, boolean top) {
        for (Setting<?> s : list) {
            if (s instanceof DragSetting || !f.isSettingVisible(s) || !s.isVisible()) continue;
            if (top && nested.contains(s)) continue;
            out.add(new Row(s, depth, null));
            if (s instanceof MultiSetting ms) {
                for (String name : ms.getOptionNames()) out.add(new Row(s, depth + 1, name));
            } else if (s instanceof GroupSetting gs && gs.isEnabled()) {
                addRows(f, gs.getChildList(), depth + 1, nested, out, false);
            }
        }
    }

    private static float rowHeight(Row r) {
        Setting<?> s = r.s;
        if (r.opt != null) return 15.0F;
        if (s instanceof NumberSetting || s instanceof RangeSetting) return 26.0F;
        if (s instanceof ModeSetting) return 20.0F;
        if (s instanceof ButtonSetting) return 20.0F;
        return 18.0F;
    }

    private void layout() {
        this.cards.clear();
        List<Feature> list = visibleFeatures();
        float colW = (PW - 24.0F - GAP * 2) / 3.0F;
        float[] colY = {0.0F, 0.0F, 0.0F};
        for (Feature f : list) {
            Card card = new Card();
            card.f = f; card.w = colW; card.open = this.expanded.contains(f);
            float h = CARD_HEAD + CARD_DESC;
            if (card.open) {
                Set<Setting<?>> nested = new HashSet<>();
                for (Setting<?> s : f.getSettings()) if (s instanceof GroupSetting gs) collectChildren(gs, nested);
                addRowsInto(card, f, nested);
                float ry = h + 4.0F;
                for (Row r : card.rows) { r.y = ry; r.h = rowHeight(r); ry += r.h; }
                h = ry + 6.0F;
            }
            card.h = h;
            int col = 0;
            for (int i = 1; i < 3; i++) if (colY[i] < colY[col]) col = i;
            card.x = 12.0F + col * (colW + GAP);
            card.y = colY[col];
            colY[col] += h + GAP;
            this.cards.add(card);
        }
        this.contentH = Math.max(colY[0], Math.max(colY[1], colY[2]));
        float view = PH - CONTENT_TOP - 8.0F;
        float max = Math.max(0.0F, this.contentH - view);
        this.scrollTarget = Mth.clamp(this.scrollTarget, 0.0F, max);
        this.scroll = Mth.clamp(this.scroll, 0.0F, max + 40.0F);
    }

    private void addRowsInto(Card card, Feature f, Set<Setting<?>> nested) {
        addRows(f, f.getSettings(), 0, nested, card.rows, true);
    }

    // ------------------------------------------------------------------ render
    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
        this.g = ctx;
        this.openAnim.update();
        this.ga = Mth.clamp((float)this.openAnim.get(), 0.0F, 1.0F);
        this.S = Mth.clamp(Math.min(this.width * 0.97F / PW, this.height * 0.95F / PH), 0.45F, 1.8F);
        this.ox = (this.width - PW * S) / 2.0F;
        this.oy = (this.height - PH * S) / 2.0F + (1.0F - this.ga) * 10.0F;
        this.scroll += (this.scrollTarget - this.scroll) * 0.3F;
        layout();

        float mx = dx(mouseX), my = dy(mouseY);
        new RenderUtil(ctx, 0.0F, 0.0F, this.width, this.height).rect(c(0x99070609));
        rect(0, 0, PW, PH, PANEL, 12.0F);
        outline(0, 0, PW, PH, LINE, 12.0F);

        renderTopBar(mx, my);
        renderHeader(mx, my);
        renderCards(mx, my);
        if (this.sortOpen) renderSortList(mx, my);
        if (this.openMode != null) renderModeList(mx, my);
        if (this.pickerOpen) renderPicker(mx, my);
    }

    private void renderTopBar(float mx, float my) {
        int acc = accent();
        rect(12, 12, 26, 26, acc, 8.0F);
        icon(Icon.STAR, 18, 18, 14, DARK);

        Category[] cats = Category.values();
        float[] widths = new float[cats.length];
        float total = 8.0F;
        for (int i = 0; i < cats.length; i++) {
            widths[i] = 12.0F + 9.0F + 5.0F + Fonts.INTER_MEDIUM.getWidth(cats[i].getDisplayName(), 6.0F * S) / S + 12.0F;
            total += widths[i] + 2.0F;
        }
        float bx = (PW - total) / 2.0F;
        rect(bx, 12, total, 26, CARD, 9.0F);
        float px = bx + 4.0F;
        for (int i = 0; i < cats.length; i++) {
            boolean sel = cats[i] == this.category && this.search.isEmpty() && !this.favOnly;
            float a = anim(cats[i], sel ? 1.0 : 0.0);
            if (a > 0.01F) rect(px, 15, widths[i], 20, ColorUtil.multiplyAlpha(acc, a), 7.0F);
            int col = ColorUtil.interpolate(MUTED, DARK, a);
            icon(cats[i].getIcon(), px + 8, 20, 9, col);
            text(Fonts.INTER_MEDIUM, cats[i].getDisplayName(), px + 22, 15, 20, col, 6.0F);
            px += widths[i] + 2.0F;
        }

        float rx = PW - 12.0F - 24.0F;
        iconButton(rx, 13, Icon.PALETTE, true, mx, my);
        rx -= 28.0F; iconButton(rx, 13, Icon.SEARCH, false, mx, my);
        rx -= 28.0F; iconButton(rx, 13, Icon.LAYOUT_DASHBOARD, false, mx, my);
        rx -= 28.0F; iconButton(rx, 13, Icon.STAR, this.favOnly, mx, my);
        rect(12, 46, PW - 24, 1, LINE, 0.0F);
    }

    private void iconButton(float x, float y, Icon icon, boolean active, float mx, float my) {
        boolean hov = in(mx, my, x, y, 24, 24);
        float h = anim(icon, hov ? 1.0 : 0.0);
        int bg = active ? accent() : ColorUtil.interpolate(CARD, CARD_HI, h);
        rect(x, y, 24, 24, bg, 8.0F);
        icon(icon, x + 6, y + 6, 12, active ? DARK : ColorUtil.interpolate(MUTED, TEXT, h));
    }

    private void renderHeader(float mx, float my) {
        int acc = accent();
        List<Card> list = this.cards;
        int active = 0;
        for (Card cd : list) if (cd.f.isEnabled()) active++;
        String title = !this.search.isEmpty() ? "Search" : this.favOnly ? "Favorites" : this.category.getDisplayName();
        rect(14, 56, 16, 16, acc, 8.0F);
        text(Fonts.INTER_SEMIBOLD, title, 38, 54, 14, TEXT, 8.0F);
        float tw = Fonts.INTER_SEMIBOLD.getWidth(title, 8.0F * S) / S;
        float cx = 38.0F + tw + 8.0F;
        String a = active + " Active", t = list.size() + " Total";
        float aw = Fonts.INTER_MEDIUM.getWidth(a, 5.0F * S) / S + 10.0F, tw2 = Fonts.INTER_MEDIUM.getWidth(t, 5.0F * S) / S + 10.0F;
        rect(cx, 57, aw, 11, ColorUtil.multiplyAlpha(acc, 0.18F), 4.0F);
        textC(Fonts.INTER_MEDIUM, a, cx, 57, aw, 11, acc, 5.0F);
        rect(cx + aw + 4, 57, tw2, 11, OFF, 4.0F);
        textC(Fonts.INTER_MEDIUM, t, cx + aw + 4, 57, tw2, 11, MUTED, 5.0F);
        String desc = this.search.isEmpty() && !this.favOnly ? this.category.getDescription() : "All categories";
        text(Fonts.INTER_REGULAR, fit(Fonts.INTER_REGULAR, desc, 5.0F * S, 250.0F * S), 38, 69, 12, MUTED, 5.0F);

        // sort box + search box (right side)
        float sx = PW - 12 - 130 - 6 - 78;
        rect(sx, 56, 78, 20, CARD, 7.0F);
        outline(sx, 56, 78, 20, LINE, 7.0F);
        String[] sorts = {"Default order", "A - Z", "Enabled first"};
        text(Fonts.INTER_MEDIUM, sorts[this.sortMode], sx + 8, 56, 20, TEXT, 5.4F);
        icon(Icon.SORT, sx + 78 - 15, 62, 8, MUTED);

        float fx = PW - 12 - 130;
        rect(fx, 56, 130, 20, CARD, 7.0F);
        outline(fx, 56, 130, 20, this.searchFocus ? acc : LINE, 7.0F);
        boolean empty = this.search.isEmpty();
        String shown = empty && !this.searchFocus ? "Search for modules..." : this.search + (this.searchFocus && (System.currentTimeMillis() / 500) % 2 == 0 ? "|" : "");
        text(Fonts.INTER_REGULAR, fit(Fonts.INTER_REGULAR, shown, 5.4F * S, 100.0F * S), fx + 8, 56, 20, empty ? MUTED : TEXT, 5.4F);
        icon(Icon.SEARCH, fx + 130 - 16, 62, 8, MUTED);
    }

    private void renderCards(float mx, float my) {
        float top = CONTENT_TOP, view = PH - CONTENT_TOP - 8.0F;
        boolean clip = ScissorStack.push(this.g, X(12), Y(top), (PW - 24) * S, view * S);
        boolean blocked = this.pickerOpen || this.openMode != null || this.sortOpen;
        for (Card card : this.cards) {
            float cy = top + card.y - this.scroll;
            if (cy > top + view || cy + card.h < top) continue;
            renderCard(card, 12.0F + (card.x - 12.0F), cy, blocked ? -1000 : mx, blocked ? -1000 : my);
        }
        if (clip) ScissorStack.pop(this.g);
        // scrollbar
        if (this.contentH > view) {
            float th = Math.max(20.0F, view * view / this.contentH);
            float ty = top + (view - th) * (this.scroll / (this.contentH - view));
            rect(PW - 9, ty, 2, th, 0x33FFFFFF, 1.0F);
        }
    }

    private void renderCard(Card card, float cx, float cy, float mx, float my) {
        Feature f = card.f;
        boolean on = f.isEnabled();
        float en = anim(f, on ? 1.0 : 0.0);
        boolean hov = in(mx, my, cx, cy, card.w, CARD_HEAD);
        rect(cx, cy, card.w, card.h, ColorUtil.interpolate(CARD, CARD_HI, hov ? 0.5F : 0.0F), 8.0F);
        outline(cx, cy, card.w, card.h, ColorUtil.interpolate(LINE, ColorUtil.multiplyAlpha(accent(), 0.35F), en), 8.0F);

        boolean fav = FAVORITES.contains(f.getName());
        icon(Icon.STAR, cx + 8, cy + 9, 8, fav ? accent() : 0xFF55535C);
        text(Fonts.INTER_SEMIBOLD, fit(Fonts.INTER_SEMIBOLD, f.getDisplayName(), 6.5F * S, (card.w - 80.0F) * S), cx + 22, cy, CARD_HEAD, TEXT, 6.5F);
        icon(Icon.SETTINGS, cx + card.w - 8 - 22 - 14, cy + 9, 8, card.open ? accent() : MUTED);
        switchWidget(cx + card.w - 8 - 20, cy + 8, en);
        String desc = f.getLocalizedDescription();
        if (desc != null) text(Fonts.INTER_REGULAR, fit(Fonts.INTER_REGULAR, desc, 5.0F * S, (card.w - 16.0F) * S), cx + 8, cy + CARD_HEAD - 2, CARD_DESC - 2, MUTED, 5.0F);

        if (card.open) {
            rect(cx + 8, cy + CARD_HEAD + CARD_DESC - 2, card.w - 16, 1, LINE, 0.0F);
            for (Row r : card.rows) renderRow(card, r, cx, cy + r.y, mx, my);
        }
    }

    private void switchWidget(float x, float y, float on) {
        rect(x, y, 20, 10, ColorUtil.interpolate(OFF, accent(), on), 5.0F);
        rect(x + 1.5F + on * 10.0F, y + 1.5F, 7, 7, ColorUtil.interpolate(0xFF8C8A94, DARK, on), 3.5F);
    }

    private void renderRow(Card card, Row r, float cx, float ry, float mx, float my) {
        Setting<?> s = r.s;
        float xl = cx + 8.0F + r.depth * 6.0F, xr = cx + card.w - 8.0F;
        float h = r.h;
        int acc = accent();
        if (r.opt != null) { // MultiSetting option
            MultiSetting ms = (MultiSetting)s;
            boolean sel = ms.isSelected(r.opt);
            checkbox(xr - 9, ry + 3, sel);
            text(Fonts.INTER_REGULAR, cap(r.opt), xl, ry, h, sel ? TEXT : MUTED, 5.4F);
            return;
        }
        String name = s.getDisplayName();
        if (s instanceof NumberSetting ns) {
            text(Fonts.INTER_MEDIUM, name, xl, ry, 13, TEXT, 5.6F);
            textR(Fonts.INTER_MEDIUM, ns.getFormattedValue(), xr, ry, 13, MUTED, 5.4F);
            r.tx = xl; r.tw = xr - xl;
            float t = (ns.getValue() - ns.getMin()) / Math.max(1.0E-6F, ns.getMax() - ns.getMin());
            rect(xl, ry + 18, r.tw, 3, OFF, 1.5F);
            rect(xl, ry + 18, r.tw * Mth.clamp(t, 0.0F, 1.0F), 3, acc, 1.5F);
            rect(xl + r.tw * Mth.clamp(t, 0.0F, 1.0F) - 3, ry + 16.5F, 6, 6, TEXT, 3.0F);
        } else if (s instanceof RangeSetting rs) {
            text(Fonts.INTER_MEDIUM, name, xl, ry, 13, TEXT, 5.6F);
            textR(Fonts.INTER_MEDIUM, rs.getDisplayValue(), xr, ry, 13, MUTED, 5.4F);
            r.tx = xl; r.tw = xr - xl;
            float span = Math.max(1.0E-6F, rs.getMax() - rs.getMin());
            float lo = (rs.getLow() - rs.getMin()) / span, hi = (rs.getHigh() - rs.getMin()) / span;
            rect(xl, ry + 18, r.tw, 3, OFF, 1.5F);
            rect(xl + r.tw * lo, ry + 18, r.tw * (hi - lo), 3, acc, 1.5F);
            rect(xl + r.tw * lo - 3, ry + 16.5F, 6, 6, TEXT, 3.0F);
            rect(xl + r.tw * hi - 3, ry + 16.5F, 6, 6, TEXT, 3.0F);
        } else if (s instanceof ModeSetting ms) {
            text(Fonts.INTER_MEDIUM, name, xl, ry, h, TEXT, 5.6F);
            float bw = 62.0F, bx = xr - bw;
            rect(bx, ry + 3, bw, 14, OFF, 5.0F);
            text(Fonts.INTER_MEDIUM, fit(Fonts.INTER_MEDIUM, cap(ms.getValue()), 5.2F * S, (bw - 16.0F) * S), bx + 6, ry + 3, 14, TEXT, 5.2F);
            icon(Icon.CHEVRON_RIGHT, bx + bw - 10, ry + 6, 7, MUTED);
        } else if (s instanceof ColorSetting cs) {
            text(Fonts.INTER_MEDIUM, name, xl, ry, h, TEXT, 5.6F);
            rect(xr - 14, ry + 3, 14, 12, cs.getValue() | 0xFF000000, 4.0F);
            outline(xr - 14, ry + 3, 14, 12, LINE, 4.0F);
        } else if (s instanceof GroupSetting gs) {
            text(Fonts.INTER_SEMIBOLD, name, xl, ry, h, TEXT, 5.8F);
            switchWidget(xr - 20, ry + 4, anim(gs, gs.isEnabled() ? 1.0 : 0.0));
        } else if (s instanceof BooleanSetting bs) {
            text(Fonts.INTER_MEDIUM, name, xl, ry, h, TEXT, 5.6F);
            checkbox(xr - 9, ry + 4.5F, bs.isEnabled());
        } else if (s instanceof ButtonSetting) {
            float bw = Fonts.INTER_MEDIUM.getWidth(name, 5.4F * S) / S + 16.0F;
            boolean hov = in(mx, my, xl, ry + 2, bw, 16);
            rect(xl, ry + 2, bw, 16, hov ? CARD_HI : OFF, 5.0F);
            textC(Fonts.INTER_MEDIUM, name, xl, ry + 2, bw, 16, TEXT, 5.4F);
        } else if (s instanceof TextSetting) {
            text(Fonts.INTER_MEDIUM, name, xl, ry, h, TEXT, 5.6F);
            Object v = s.getValue();
            textR(Fonts.INTER_REGULAR, fit(Fonts.INTER_REGULAR, String.valueOf(v), 5.2F * S, 70.0F * S), xr, ry, h, MUTED, 5.2F);
        } else {
            text(Fonts.INTER_MEDIUM, name, xl, ry, h, MUTED, 5.6F);
        }
    }

    private void checkbox(float x, float y, boolean on) {
        rect(x, y, 9, 9, ColorUtil.interpolate(OFF, accent(), on ? 1.0F : 0.0F), 3.0F);
        if (on) icon(Icon.CHECK, x + 1.5F, y + 1.5F, 6, DARK);
    }

    private void renderSortList(float mx, float my) {
        float sx = PW - 12 - 130 - 6 - 78;
        String[] sorts = {"Default order", "A - Z", "Enabled first"};
        rect(sx, 78, 78, 6 + sorts.length * 16, CARD_HI, 7.0F);
        outline(sx, 78, 78, 6 + sorts.length * 16, LINE, 7.0F);
        for (int i = 0; i < sorts.length; i++) {
            float y = 81 + i * 16;
            boolean hov = in(mx, my, sx + 3, y, 72, 16);
            if (hov || i == this.sortMode) rect(sx + 3, y, 72, 16, hov ? OFF : ColorUtil.multiplyAlpha(accent(), 0.2F), 5.0F);
            text(Fonts.INTER_MEDIUM, sorts[i], sx + 9, y, 16, i == this.sortMode ? accent() : TEXT, 5.4F);
        }
    }

    private void renderModeList(float mx, float my) {
        List<String> modes = this.openMode.getModes();
        float hgt = 6 + modes.size() * 15;
        float y0 = Math.min(this.modeY + 16, PH - hgt - 4);
        rect(this.modeX, y0, this.modeW, hgt, CARD_HI, 6.0F);
        outline(this.modeX, y0, this.modeW, hgt, LINE, 6.0F);
        for (int i = 0; i < modes.size(); i++) {
            float y = y0 + 3 + i * 15;
            boolean sel = modes.get(i).equals(this.openMode.getValue());
            boolean hov = in(mx, my, this.modeX + 3, y, this.modeW - 6, 15);
            if (hov || sel) rect(this.modeX + 3, y, this.modeW - 6, 15, hov ? OFF : ColorUtil.multiplyAlpha(accent(), 0.2F), 4.0F);
            text(Fonts.INTER_MEDIUM, fit(Fonts.INTER_MEDIUM, cap(modes.get(i)), 5.2F * S, (this.modeW - 14) * S), this.modeX + 8, y, 15, sel ? accent() : TEXT, 5.2F);
        }
    }

    // ---- color picker (interface accent or a ColorSetting)
    private static final float PK_X = 392, PK_Y = 92, PK_W = 156, PK_H = 150, SV_X = 8, SV_Y = 26, SV_W = 140, SV_H = 80, HUE_Y = 114;

    private void openPicker(ColorSetting target) {
        this.pickTarget = target;
        int color = target == null ? accent() : target.getValue();
        float[] hsb = ColorUtil.toHsb(color);
        this.pickH = hsb[0]; this.pickS = hsb[1]; this.pickV = hsb[2];
        this.pickerOpen = true;
    }

    private void applyPicker() {
        if (this.pickTarget == null) {
            Theme.setAccent(ColorUtil.fromHsb(this.pickH, this.pickS, this.pickV) | 0xFF000000);
        } else {
            this.pickTarget.setValue(ColorUtil.fromHsba(this.pickH, this.pickS, this.pickV, this.pickTarget.getAlphaFloat()));
        }
    }

    private void renderPicker(float mx, float my) {
        rect(PK_X, PK_Y, PK_W, PK_H, CARD_HI, 10.0F);
        outline(PK_X, PK_Y, PK_W, PK_H, LINE, 10.0F);
        text(Fonts.INTER_SEMIBOLD, this.pickTarget == null ? "Palette" : this.pickTarget.getDisplayName(), PK_X + 10, PK_Y + 4, 16, TEXT, 6.2F);
        float x0 = PK_X + SV_X, y0 = PK_Y + SV_Y;
        int cols = 28, rows = 16;
        float cw = SV_W / cols, ch = SV_H / rows;
        for (int i = 0; i < cols; i++) {
            for (int j = 0; j < rows; j++) {
                int col = ColorUtil.fromHsb(this.pickH, i / (float)(cols - 1), 1.0F - j / (float)(rows - 1)) | 0xFF000000;
                rect(x0 + i * cw, y0 + j * ch, cw + 0.4F, ch + 0.4F, col, 0.0F);
            }
        }
        float kx = x0 + this.pickS * SV_W, ky = y0 + (1.0F - this.pickV) * SV_H;
        outline(kx - 3.5F, ky - 3.5F, 7, 7, 0xFFFFFFFF, 3.5F);
        float hy = PK_Y + HUE_Y;
        int strips = 48;
        float sw = SV_W / strips;
        for (int i = 0; i < strips; i++) rect(x0 + i * sw, hy, sw + 0.4F, 8, ColorUtil.fromHsb(i / (float)strips, 1.0F, 1.0F) | 0xFF000000, 0.0F);
        outline(x0 + this.pickH * SV_W - 2, hy - 2, 4, 12, 0xFFFFFFFF, 2.0F);
        if (this.pickTarget == null) {
            float px = x0;
            for (int color : PRESETS) {
                rect(px, PK_Y + 130, 14, 12, color, 4.0F);
                px += 17.5F;
            }
        }
    }

    // ------------------------------------------------------------------ input
    private Card cardAt(float mx, float my) {
        if (!in(mx, my, 12, CONTENT_TOP, PW - 24, PH - CONTENT_TOP - 8)) return null;
        for (Card cd : this.cards) {
            float cy = CONTENT_TOP + cd.y - this.scroll;
            if (in(mx, my, cd.x, cy, cd.w, cd.h)) return cd;
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean flag) {
        layout();
        float mx = dx(click.x()), my = dy(click.y());
        int button = click.button();

        if (this.pickerOpen) {
            if (in(mx, my, PK_X, PK_Y, PK_W, PK_H)) {
                float x0 = PK_X + SV_X;
                if (in(mx, my, x0, PK_Y + SV_Y, SV_W, SV_H)) { this.drag = Drag.PICK_SV; updatePick(mx, my); }
                else if (in(mx, my, x0, PK_Y + HUE_Y - 3, SV_W, 14)) { this.drag = Drag.PICK_HUE; updatePick(mx, my); }
                else if (this.pickTarget == null && in(mx, my, x0, PK_Y + 130, 17.5F * PRESETS.length, 12)) {
                    int idx = (int)((mx - x0) / 17.5F);
                    if (idx >= 0 && idx < PRESETS.length) {
                        float[] hsb = ColorUtil.toHsb(PRESETS[idx]);
                        this.pickH = hsb[0]; this.pickS = hsb[1]; this.pickV = hsb[2];
                        applyPicker();
                    }
                }
                return true;
            }
            this.pickerOpen = false;
            // fallthrough: allow clicking the palette button again to re-open
        }
        if (this.openMode != null) {
            List<String> modes = this.openMode.getModes();
            float hgt = 6 + modes.size() * 15, y0 = Math.min(this.modeY + 16, PH - hgt - 4);
            if (in(mx, my, this.modeX, y0, this.modeW, hgt)) {
                int idx = (int)((my - y0 - 3) / 15);
                if (idx >= 0 && idx < modes.size()) this.openMode.setValue(modes.get(idx));
            }
            this.openMode = null;
            return true;
        }
        if (this.sortOpen) {
            float sx = PW - 12 - 130 - 6 - 78;
            if (in(mx, my, sx, 78, 78, 6 + 3 * 16)) {
                int idx = (int)((my - 81) / 16);
                if (idx >= 0 && idx < 3) this.sortMode = idx;
            }
            this.sortOpen = false;
            return true;
        }

        if (!in(mx, my, 0, 0, PW, PH)) { this.onClose(); return true; }

        // top bar
        float rx = PW - 12.0F - 24.0F;
        if (in(mx, my, rx, 13, 24, 24)) { if (this.pickerOpen) this.pickerOpen = false; else openPicker(null); return true; }
        rx -= 28.0F; if (in(mx, my, rx, 13, 24, 24)) { this.searchFocus = true; return true; }
        rx -= 28.0F; if (in(mx, my, rx, 13, 24, 24)) { if (this.expanded.isEmpty()) for (Card cd : this.cards) this.expanded.add(cd.f); else this.expanded.clear(); return true; }
        rx -= 28.0F; if (in(mx, my, rx, 13, 24, 24)) { this.favOnly = !this.favOnly; this.scrollTarget = 0; return true; }

        Category[] cats = Category.values();
        float total = 8.0F; float[] widths = new float[cats.length];
        for (int i = 0; i < cats.length; i++) { widths[i] = 12.0F + 9.0F + 5.0F + Fonts.INTER_MEDIUM.getWidth(cats[i].getDisplayName(), 6.0F * S) / S + 12.0F; total += widths[i] + 2.0F; }
        float px = (PW - total) / 2.0F + 4.0F;
        for (int i = 0; i < cats.length; i++) {
            if (in(mx, my, px, 15, widths[i], 20)) { this.category = cats[i]; this.search = ""; this.favOnly = false; this.scrollTarget = 0; this.scroll = 0; return true; }
            px += widths[i] + 2.0F;
        }

        // header: sort + search
        float sx = PW - 12 - 130 - 6 - 78, fx = PW - 12 - 130;
        if (in(mx, my, sx, 56, 78, 20)) { this.sortOpen = true; this.searchFocus = false; return true; }
        this.searchFocus = in(mx, my, fx, 56, 130, 20);
        if (this.searchFocus) return true;

        Card card = cardAt(mx, my);
        if (card == null) { this.drag = Drag.SCROLL; this.lastDragY = click.y(); return true; }
        float cy = CONTENT_TOP + card.y - this.scroll;
        float ly = my - cy;
        if (ly <= CARD_HEAD + CARD_DESC) {
            if (button == 1) { toggleExpand(card.f); return true; }
            if (mx >= card.x + 4 && mx <= card.x + 18 && ly <= CARD_HEAD) { String n = card.f.getName(); if (!FAVORITES.add(n)) FAVORITES.remove(n); return true; }
            if (mx >= card.x + card.w - 8 - 22 - 16 && mx <= card.x + card.w - 8 - 22 + 4 && ly <= CARD_HEAD) { toggleExpand(card.f); return true; }
            if (ly <= CARD_HEAD) { card.f.toggle(); return true; }
            toggleExpand(card.f); return true;
        }
        if (card.open) for (Row r : card.rows) {
            if (ly >= r.y && ly <= r.y + r.h) { clickRow(card, r, mx, my, cy + r.y); return true; }
        }
        this.drag = Drag.SCROLL; this.lastDragY = click.y();
        return true;
    }

    private void toggleExpand(Feature f) { if (!this.expanded.add(f)) this.expanded.remove(f); }

    private void clickRow(Card card, Row r, float mx, float my, float ry) {
        Setting<?> s = r.s;
        float xr = card.x + card.w - 8.0F;
        if (r.opt != null) { BooleanSetting o = ((MultiSetting)s).getOption(r.opt); if (o != null) o.toggle(); return; }
        if (s instanceof NumberSetting ns) { this.drag = Drag.SLIDER; this.dragRow = r; setSlider(ns, mx, r); }
        else if (s instanceof RangeSetting rs) {
            float span = rs.getMax() - rs.getMin();
            float v = rs.getMin() + Mth.clamp((mx - r.tx) / Math.max(1.0F, r.tw), 0.0F, 1.0F) * span;
            this.drag = Math.abs(v - rs.getLow()) <= Math.abs(v - rs.getHigh()) ? Drag.RANGE_LO : Drag.RANGE_HI;
            this.dragRow = r; setRange(rs, mx, r);
        }
        else if (s instanceof ModeSetting ms) { this.openMode = ms; this.modeW = 62.0F; this.modeX = xr - 62.0F; this.modeY = ry + 3.0F; }
        else if (s instanceof ColorSetting cs) { openPicker(cs); }
        else if (s instanceof GroupSetting gs) { gs.toggle(); }
        else if (s instanceof BooleanSetting bs) { bs.toggle(); }
        else if (s instanceof ButtonSetting) { Object v = s.getValue(); if (v instanceof Runnable run) run.run(); }
    }

    private void setSlider(NumberSetting ns, float mx, Row r) {
        float t = Mth.clamp((mx - r.tx) / Math.max(1.0F, r.tw), 0.0F, 1.0F);
        ns.setValue(ns.getMin() + t * (ns.getMax() - ns.getMin()));
    }

    private void setRange(RangeSetting rs, float mx, Row r) {
        float t = Mth.clamp((mx - r.tx) / Math.max(1.0F, r.tw), 0.0F, 1.0F);
        float v = rs.getMin() + t * (rs.getMax() - rs.getMin());
        float lo = rs.getLow(), hi = rs.getHigh();
        if (this.drag == Drag.RANGE_LO) lo = Math.min(v, hi); else hi = Math.max(v, lo);
        rs.setValue(new float[]{lo, hi});
    }

    private void updatePick(float mx, float my) {
        float x0 = PK_X + SV_X;
        if (this.drag == Drag.PICK_SV) {
            this.pickS = Mth.clamp((mx - x0) / SV_W, 0.0F, 1.0F);
            this.pickV = 1.0F - Mth.clamp((my - (PK_Y + SV_Y)) / SV_H, 0.0F, 1.0F);
        } else if (this.drag == Drag.PICK_HUE) {
            this.pickH = Mth.clamp((mx - x0) / SV_W, 0.0F, 0.999F);
        }
        applyPicker();
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double dxRaw, double dyRaw) {
        float mx = dx(click.x());
        switch (this.drag) {
            case SLIDER -> { if (this.dragRow != null && this.dragRow.s instanceof NumberSetting ns) setSlider(ns, mx, this.dragRow); }
            case RANGE_LO, RANGE_HI -> { if (this.dragRow != null && this.dragRow.s instanceof RangeSetting rs) setRange(rs, mx, this.dragRow); }
            case PICK_SV, PICK_HUE -> updatePick(mx, dy(click.y()));
            case SCROLL -> { this.scrollTarget -= (float)((click.y() - this.lastDragY) / S); this.scroll = this.scrollTarget; this.lastDragY = click.y(); }
            default -> { return false; }
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        this.drag = Drag.NONE; this.dragRow = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        this.scrollTarget -= (float)(scrollY * 26.0);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent keyInput) {
        int key = keyInput.key();
        if (this.searchFocus) {
            if (key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_RETURN) { this.searchFocus = false; return true; }
            if (key == InputConstants.KEY_BACKSPACE) { if (!this.search.isEmpty()) this.search = this.search.substring(0, this.search.length() - 1); this.scrollTarget = 0; return true; }
            return true;
        }
        if (key == InputConstants.KEY_ESCAPE || (key == InputConstants.KEY_RSHIFT && System.currentTimeMillis() - this.openedAt > 300L)) { this.onClose(); return true; }
        return super.keyPressed(keyInput);
    }

    @Override
    public boolean charTyped(CharacterEvent charInput) {
        if (!this.searchFocus) return false;
        int cp = charInput.codepoint();
        if (cp >= 32 && Character.isValidCodePoint(cp) && this.search.length() < 24) { this.search += new String(Character.toChars(cp)); this.scrollTarget = 0; }
        return true;
    }

    @Override
    public void onClose() { mc.gui.setScreen(null); }
}
