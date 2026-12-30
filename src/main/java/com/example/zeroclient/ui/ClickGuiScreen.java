package com.example.zeroclient.ui;

import com.example.zeroclient.config.ConfigManager;
import com.example.zeroclient.module.Category;
import com.example.zeroclient.module.Module;
import com.example.zeroclient.module.ModuleManager;
import com.example.zeroclient.setting.BooleanSetting;
import com.example.zeroclient.setting.ModeSetting;
import com.example.zeroclient.setting.NumberSetting;
import com.example.zeroclient.setting.Setting;
import com.example.zeroclient.util.Notifications;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class ClickGuiScreen extends Screen {
    private static final int COL_OVERLAY   = 0x66000000;
    private static final int COL_PANEL     = 0xF0161619;
    private static final int COL_HEADER    = 0xF0111114;
    private static final int COL_BORDER    = 0xFF28282E;
    private static final int COL_DIVIDER   = 0xFF222228;
    private static final int COL_ROW_HOVER = 0xFF202026;
    private static final int COL_TEXT      = 0xFFECECF2;
    private static final int COL_TEXT_DIM  = 0xFF9A9AA6;
    private static final int COL_TRACK     = 0xFF2A2A32;

    private static final int HEADER_H = 26;
    private static final int ROW_H = 21;
    private static final int SET_H = 30;
    private static final int GAP = 8;

    private static Category selectedCategory = Category.COMBAT;
    private Module editingModule = null;

    private int sideX, sideY, sideW, sideH;
    private int mainX, mainY, mainW, mainH;

    private double sideScroll = 0, mainScroll = 0;
    private double pressY, lastDragY;
    private boolean pointerDown = false, scrollingSide = false, scrollingMain = false, didScrollDrag = false;
    private NumberSetting activeSlider = null;
    private int sliderTrackX = 0, sliderTrackW = 1;
    private long saveFlashUntil = 0;

    public ClickGuiScreen() {
        super(Component.literal("Zero Client"));
    }

    private int accent() {
        return ModuleManager.HUD == null ? 0xFF00C896 : ModuleManager.HUD.getAccentColor();
    }

    private int accentSoft() {
        int a = accent();
        return 0x33000000 | (a & 0x00FFFFFF);
    }

    private int accentDim() {
        int a = accent();
        int r = ((a >> 16) & 0xFF) / 2;
        int g = ((a >> 8) & 0xFF) / 2;
        int b = (a & 0xFF) / 2;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private void computeLayout() {
        int safeL = Math.max(8, (int) (this.width * 0.11));
        int safeR = Math.max(8, (int) (this.width * 0.11));
        int safeT = Math.max(8, (int) (this.height * 0.17));
        int safeB = Math.max(8, (int) (this.height * 0.11));

        int availW = Math.max(240, this.width - safeL - safeR);
        int availH = Math.max(120, this.height - safeT - safeB);

        int totalW = Math.min(324, availW);
        sideW = Math.max(106, Math.min(130, (int) (totalW * 0.40)));
        mainW = totalW - sideW - GAP;

        int totalH = Math.min(200, availH);
        sideH = totalH;
        mainH = totalH;

        int startX = safeL + (availW - totalW) / 2;
        int startY = safeT + (availH - totalH) / 2;
        sideX = startX; sideY = startY;
        mainX = startX + sideW + GAP; mainY = startY;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        computeLayout();
        g.fill(0, 0, this.width, this.height, COL_OVERLAY);
        drawPanel(g, sideX, sideY, sideW, sideH);
        drawSidebar(g, mouseX, mouseY);
        drawPanel(g, mainX, mainY, mainW, mainH);
        drawMainPanel(g, mouseX, mouseY);
    }

    private void drawSidebar(GuiGraphics g, int mx, int my) {
        int acc = accent();
        g.fill(sideX + 1, sideY + 1, sideX + sideW - 1, sideY + HEADER_H, COL_HEADER);
        g.fill(sideX + 1, sideY + HEADER_H, sideX + sideW - 1, sideY + HEADER_H + 1, COL_DIVIDER);

        g.drawString(this.font, "ZERO", sideX + 8, sideY + 9, COL_TEXT, false);
        drawBadge(g, sideX + 36, sideY + 8, 17, 10, "v1", acc);

        int closeX = sideX + sideW - 22;
        boolean hoverClose = inRect(mx, my, closeX, sideY, 22, HEADER_H);
        g.drawString(this.font, "x", closeX + 8, sideY + 8, hoverClose ? acc : COL_TEXT_DIM, false);

        int listTop = sideY + HEADER_H + 2;
        int listBot = sideY + sideH - 2;
        Category[] cats = Category.values();
        int contentH = cats.length * ROW_H + 18 + 3 * ROW_H + 6;
        sideScroll = clampScroll(sideScroll, contentH, listBot - listTop);

        g.enableScissor(sideX + 1, listTop, sideX + sideW - 1, listBot);
        int y = (int) (listTop - sideScroll);

        for (Category cat : cats) {
            boolean selected = (cat == selectedCategory && editingModule == null);
            boolean hovered = inRect(mx, my, sideX, Math.max(y, listTop), sideW, ROW_H) && my < listBot;
            if (selected) {
                g.fill(sideX + 1, y, sideX + sideW - 1, y + ROW_H, accentSoft());
                g.fill(sideX + 1, y + 4, sideX + 3, y + ROW_H - 4, acc);
            } else if (hovered) {
                g.fill(sideX + 1, y, sideX + sideW - 1, y + ROW_H, COL_ROW_HOVER);
            }
            drawCatIcon(g, cat, sideX + 9, y + 7, selected ? acc : COL_TEXT_DIM);
            g.drawString(this.font, cat.label, sideX + 23, y + 7, selected ? acc : COL_TEXT, false);
            g.drawString(this.font, ">", sideX + sideW - 11, y + 7, selected ? acc : COL_TEXT_DIM, false);
            y += ROW_H;
        }

        y += 3;
        g.fill(sideX + 6, y, sideX + sideW - 6, y + 1, COL_DIVIDER);
        y += 4;
        g.drawString(this.font, "MISC", sideX + 9, y, 0xFF6A6A76, false);
        y += 11;

        // Edit HUD button
        if (inRect(mx, my, sideX, Math.max(y, listTop), sideW, ROW_H) && my < listBot)
            g.fill(sideX + 1, y, sideX + sideW - 1, y + ROW_H, COL_ROW_HOVER);
        g.drawString(this.font, "Edit HUD", sideX + 9, y + 7, COL_TEXT_DIM, false);
        g.drawString(this.font, ">", sideX + sideW - 11, y + 7, COL_TEXT_DIM, false);
        y += ROW_H;

        // Profile cycler badge
        if (inRect(mx, my, sideX, Math.max(y, listTop), sideW, ROW_H) && my < listBot)
            g.fill(sideX + 1, y, sideX + sideW - 1, y + ROW_H, COL_ROW_HOVER);
        g.drawString(this.font, "Profile", sideX + 9, y + 7, COL_TEXT_DIM, false);
        String prof = ConfigManager.getProfile();
        int pw = this.font.width(prof) + 8;
        drawBadge(g, sideX + sideW - 6 - pw, y + 5, pw, 11, prof, acc);
        y += ROW_H;

        // Save Config
        boolean flashing = System.currentTimeMillis() < saveFlashUntil;
        if (inRect(mx, my, sideX, Math.max(y, listTop), sideW, ROW_H) && my < listBot)
            g.fill(sideX + 1, y, sideX + sideW - 1, y + ROW_H, COL_ROW_HOVER);
        g.drawString(this.font, flashing ? "Saved!" : "Save Config", sideX + 9, y + 7, flashing ? acc : COL_TEXT_DIM, false);
        g.drawString(this.font, ">", sideX + sideW - 11, y + 7, flashing ? acc : COL_TEXT_DIM, false);

        g.disableScissor();
    }

    private void drawMainPanel(GuiGraphics g, int mx, int my) {
        int acc = accent();
        g.fill(mainX + 1, mainY + 1, mainX + mainW - 1, mainY + HEADER_H, COL_HEADER);
        g.fill(mainX + 1, mainY + HEADER_H, mainX + mainW - 1, mainY + HEADER_H + 1, COL_DIVIDER);

        if (editingModule != null) {
            drawSettingsView(g, mx, my);
            return;
        }

        drawCatIcon(g, selectedCategory, mainX + 10, mainY + 9, acc);
        g.drawString(this.font, selectedCategory.label, mainX + 24, mainY + 9, COL_TEXT, false);

        List<Module> mods = ModuleManager.getByCategory(selectedCategory);
        int listTop = mainY + HEADER_H + 2;
        int listBot = mainY + mainH - 2;
        mainScroll = clampScroll(mainScroll, Math.max(ROW_H, mods.size() * ROW_H), listBot - listTop);

        g.enableScissor(mainX + 1, listTop, mainX + mainW - 1, listBot);
        if (mods.isEmpty()) {
            g.drawString(this.font, "No modules yet", mainX + 12, listTop + 10, COL_TEXT_DIM, false);
        } else {
            int y = (int) (listTop - mainScroll);
            for (Module m : mods) {
                boolean enabled = m.isEnabled();
                int dotsX = mainX + mainW - 28;
                boolean rowHover = inRect(mx, my, mainX, Math.max(y, listTop), mainW, ROW_H) && my < listBot;
                boolean dotsHover = inRect(mx, my, dotsX, Math.max(y, listTop), 28, ROW_H) && my < listBot;
                if (enabled) {
                    g.fill(mainX + 1, y, mainX + mainW - 1, y + ROW_H, accentSoft());
                    g.fill(mainX + 1, y + 4, mainX + 3, y + ROW_H - 4, acc);
                } else if (rowHover) {
                    g.fill(mainX + 1, y, mainX + mainW - 1, y + ROW_H, COL_ROW_HOVER);
                }
                g.drawString(this.font, m.getName(), mainX + 10, y + 7, enabled ? acc : COL_TEXT, false);
                g.fill(dotsX, y + 5, dotsX + 1, y + ROW_H - 5, COL_DIVIDER);
                drawThreeDots(g, dotsX + 13, y + 5, m.hasSettings() ? (dotsHover ? acc : COL_TEXT_DIM) : 0xFF3E3E48);
                y += ROW_H;
            }
        }
        drawScrollBar(g, mainX + mainW - 3, listTop, listBot, Math.max(ROW_H, mods.size() * ROW_H), mainScroll, acc);
        g.disableScissor();
    }

    private void drawSettingsView(GuiGraphics g, int mx, int my) {
        int acc = accent();
        Module m = editingModule;
        g.drawString(this.font, "<", mainX + 10, mainY + 9, inRect(mx, my, mainX, mainY, 32, HEADER_H) ? acc : COL_TEXT_DIM, false);
        g.drawString(this.font, m.getName(), mainX + 22, mainY + 9, COL_TEXT, false);
        drawToggleSwitch(g, mainX + mainW - 34, mainY + 7, m.isEnabled());

        int listTop = mainY + HEADER_H + 2;
        int listBot = mainY + mainH - 2;
        List<Setting> settings = m.getSettings();
        mainScroll = clampScroll(mainScroll, Math.max(ROW_H, settings.size() * SET_H), listBot - listTop);

        g.enableScissor(mainX + 1, listTop, mainX + mainW - 1, listBot);
        if (settings.isEmpty()) {
            g.drawString(this.font, "No settings", mainX + 12, listTop + 10, COL_TEXT_DIM, false);
        } else {
            int y = (int) (listTop - mainScroll);
            for (Setting s : settings) {
                g.fill(mainX + 8, y + SET_H - 1, mainX + mainW - 8, y + SET_H, COL_DIVIDER);
                if (s instanceof BooleanSetting b) {
                    g.drawString(this.font, b.getName(), mainX + 10, y + 11, COL_TEXT, false);
                    drawToggleSwitch(g, mainX + mainW - 34, y + 9, b.get());
                } else if (s instanceof NumberSetting n) {
                    String valStr = formatNum(n.get());
                    g.drawString(this.font, n.getName(), mainX + 10, y + 5, COL_TEXT, false);
                    g.drawString(this.font, valStr, mainX + mainW - 10 - this.font.width(valStr), y + 5, acc, false);
                    int tx = mainX + 10, tw = mainW - 20, ty = y + 19;
                    g.fill(tx, ty, tx + tw, ty + 4, COL_TRACK);
                    int fillW = (int) Math.round(tw * n.getProgress());
                    if (fillW > 0) g.fill(tx, ty, tx + fillW, ty + 4, acc);
                    int knobX = Math.max(tx, Math.min(tx + tw - 6, tx + fillW - 3));
                    g.fill(knobX, ty - 2, knobX + 6, ty + 6, COL_TEXT);
                } else if (s instanceof ModeSetting md) {
                    g.drawString(this.font, md.getName(), mainX + 10, y + 11, COL_TEXT, false);
                    String mv = md.get();
                    int bw = this.font.width(mv) + 10;
                    drawBadge(g, mainX + mainW - 10 - bw, y + 8, bw, 14, mv, acc);
                }
                y += SET_H;
            }
        }
        drawScrollBar(g, mainX + mainW - 3, listTop, listBot, Math.max(ROW_H, settings.size() * SET_H), mainScroll, acc);
        g.disableScissor();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);
        computeLayout();
        double mx = event.x(), my = event.y();
        pointerDown = true; didScrollDrag = false; pressY = my; lastDragY = my;
        scrollingSide = false; scrollingMain = false; activeSlider = null;

        if (editingModule != null) {
            int listTop = mainY + HEADER_H + 2, listBot = mainY + mainH - 2;
            if (inRect(mx, my, mainX, listTop, mainW, listBot - listTop)) {
                int y = (int) (listTop - mainScroll);
                for (Setting s : editingModule.getSettings()) {
                    if (s instanceof NumberSetting n && inRect(mx, my, mainX + 4, y + 10, mainW - 8, 20)) {
                        activeSlider = n; sliderTrackX = mainX + 10; sliderTrackW = Math.max(10, mainW - 20);
                        updateSlider(n, mx);
                        return true;
                    }
                    y += SET_H;
                }
            }
        }
        if (inRect(mx, my, sideX, sideY + HEADER_H, sideW, sideH - HEADER_H)) { scrollingSide = true; return true; }
        if (inRect(mx, my, mainX, mainY + HEADER_H, mainW, mainH - HEADER_H)) { scrollingMain = true; return true; }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!pointerDown) return super.mouseDragged(event, dx, dy);
        double mx = event.x(), my = event.y();
        if (activeSlider != null) { updateSlider(activeSlider, mx); didScrollDrag = true; return true; }
        if (Math.abs(my - pressY) > 4.0) didScrollDrag = true;
        if (didScrollDrag) {
            if (scrollingSide) sideScroll -= (my - lastDragY);
            else if (scrollingMain) mainScroll -= (my - lastDragY);
        }
        lastDragY = my;
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (!pointerDown) return super.mouseReleased(event);
        pointerDown = false;
        if (activeSlider != null) { activeSlider = null; ConfigManager.save(); return true; }
        scrollingSide = false; scrollingMain = false;
        if (!didScrollDrag) handleTap(event.x(), event.y());
        return true;
    }

    private void handleTap(double mx, double my) {
        if (inRect(mx, my, sideX + sideW - 22, sideY, 22, HEADER_H)) { this.onClose(); return; }

        int sTop = sideY + HEADER_H + 2, sBot = sideY + sideH - 2;
        if (inRect(mx, my, sideX, sTop, sideW, sBot - sTop)) {
            int y = (int) (sTop - sideScroll);
            for (Category cat : Category.values()) {
                if (inRect(mx, my, sideX, y, sideW, ROW_H)) { selectedCategory = cat; editingModule = null; mainScroll = 0; return; }
                y += ROW_H;
            }
            y += 18;
            if (inRect(mx, my, sideX, y, sideW, ROW_H)) {
                ConfigManager.save();
                this.minecraft.setScreen(new HudEditorScreen());
                return;
            }
            y += ROW_H;
            if (inRect(mx, my, sideX, y, sideW, ROW_H)) {
                String p = ConfigManager.cycleProfile();
                Notifications.push("Profile: " + p, accent());
                return;
            }
            y += ROW_H;
            if (inRect(mx, my, sideX, y, sideW, ROW_H)) {
                ConfigManager.save();
                saveFlashUntil = System.currentTimeMillis() + 1200;
                Notifications.push("Saved: " + ConfigManager.getProfile(), accent());
            }
            return;
        }

        if (editingModule != null && inRect(mx, my, mainX, mainY, mainW, HEADER_H)) {
            if (mx < mainX + 34) { editingModule = null; mainScroll = 0; }
            else if (mx >= mainX + mainW - 42) { editingModule.toggle(); ConfigManager.save(); }
            return;
        }

        int mTop = mainY + HEADER_H + 2, mBot = mainY + mainH - 2;
        if (!inRect(mx, my, mainX, mTop, mainW, mBot - mTop)) return;

        if (editingModule != null) {
            int y = (int) (mTop - mainScroll);
            for (Setting s : editingModule.getSettings()) {
                if (inRect(mx, my, mainX, y, mainW, SET_H)) {
                    if (s instanceof BooleanSetting b) { b.toggle(); ConfigManager.save(); }
                    else if (s instanceof ModeSetting md) { md.cycle(); ConfigManager.save(); }
                    return;
                }
                y += SET_H;
            }
            return;
        }

        int y = (int) (mTop - mainScroll);
        for (Module m : ModuleManager.getByCategory(selectedCategory)) {
            if (inRect(mx, my, mainX, y, mainW, ROW_H)) {
                if (mx >= mainX + mainW - 28) { if (m.hasSettings()) { editingModule = m; mainScroll = 0; } }
                else { m.toggle(); ConfigManager.save(); }
                return;
            }
            y += ROW_H;
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        computeLayout();
        if (inRect(mx, my, sideX, sideY, sideW, sideH)) { sideScroll -= scrollY * 14.0; return true; }
        if (inRect(mx, my, mainX, mainY, mainW, mainH)) { mainScroll -= scrollY * 14.0; return true; }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE || event.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            if (event.key() == GLFW.GLFW_KEY_ESCAPE && editingModule != null) { editingModule = null; mainScroll = 0; return true; }
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() { ConfigManager.save(); super.onClose(); }

    @Override
    public boolean isPauseScreen() { return false; }

    private void updateSlider(NumberSetting n, double mx) {
        double pct = Math.max(0.0, Math.min(1.0, (mx - sliderTrackX) / (double) sliderTrackW));
        n.set(n.getMin() + pct * (n.getMax() - n.getMin()));
    }

    private double clampScroll(double cur, int contentH, int viewH) {
        return Math.max(0, Math.min(Math.max(0, contentH - viewH), cur));
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private String formatNum(double v) {
        if (Math.abs(v - Math.round(v)) < 0.001) return String.valueOf(Math.round(v));
        return String.format(java.util.Locale.US, "%.2f", v).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    private void drawPanel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x + 1, y, x + w - 1, y + h, COL_BORDER);
        g.fill(x, y + 1, x + w, y + h - 1, COL_BORDER);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, COL_PANEL);
    }

    private void drawBadge(GuiGraphics g, int x, int y, int w, int h, String txt, int accent) {
        g.fill(x, y, x + w, y + h, accent);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, COL_HEADER);
        g.drawString(this.font, txt, x + (w - this.font.width(txt)) / 2, y + (h - 7) / 2, accent, false);
    }

    private void drawToggleSwitch(GuiGraphics g, int x, int y, boolean on) {
        int bg = on ? accentDim() : COL_TRACK;
        g.fill(x, y + 1, x + 24, y + 11, bg);
        g.fill(x + 1, y, x + 23, y + 12, bg);
        int knobX = on ? x + 13 : x + 2;
        g.fill(knobX, y + 2, knobX + 9, y + 10, on ? accent() : COL_TEXT_DIM);
    }

    private void drawThreeDots(GuiGraphics g, int x, int y, int col) {
        g.fill(x, y, x + 2, y + 2, col);
        g.fill(x, y + 5, x + 2, y + 7, col);
        g.fill(x, y + 10, x + 2, y + 12, col);
    }

    private void drawScrollBar(GuiGraphics g, int x, int top, int bot, int contentH, double scroll, int acc) {
        int viewH = bot - top;
        if (contentH <= viewH || viewH <= 4) return;
        int thumbH = Math.max(14, (int) Math.round(viewH * (viewH / (double) contentH)));
        double maxScroll = contentH - viewH;
        int ty = top + (int) Math.round((viewH - thumbH) * (scroll / maxScroll));
        g.fill(x, top, x + 2, bot, 0xFF222228);
        g.fill(x, ty, x + 2, ty + thumbH, acc);
    }

    private void drawCatIcon(GuiGraphics g, Category cat, int x, int y, int col) {
        switch (cat) {
            case COMBAT -> { g.fill(x+6,y,x+8,y+2,col); g.fill(x+4,y+2,x+6,y+4,col); g.fill(x+2,y+4,x+4,y+6,col); g.fill(x,y+5,x+3,y+8,col); }
            case MOVEMENT -> { g.fill(x,y+3,x+7,y+5,col); g.fill(x+4,y+1,x+6,y+3,col); g.fill(x+4,y+5,x+6,y+7,col); }
            case RENDER -> { g.fill(x+1,y+2,x+7,y+6,col); g.fill(x,y+3,x+8,y+5,col); g.fill(x+3,y+3,x+5,y+5,COL_PANEL); }
            case PLAYER -> { g.fill(x+2,y,x+6,y+3,col); g.fill(x+1,y+4,x+7,y+8,col); }
            case MISC -> { g.fill(x,y,x+3,y+3,col); g.fill(x+5,y,x+8,y+3,col); g.fill(x,y+5,x+3,y+8,col); g.fill(x+5,y+5,x+8,y+8,col); }
        }
    }
}
