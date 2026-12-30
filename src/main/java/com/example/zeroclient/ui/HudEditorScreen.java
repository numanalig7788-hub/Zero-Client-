package com.example.zeroclient.ui;

import com.example.zeroclient.config.ConfigManager;
import com.example.zeroclient.module.ModuleManager;
import com.example.zeroclient.module.impl.HudModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class HudEditorScreen extends Screen {
    private enum DragTarget { NONE, INFO, COORDS, ARRAY, TOAST }

    private DragTarget dragging = DragTarget.NONE;
    private double grabDx, grabDy;
    private int btnMobX, btnPcX, btnDoneX, btnY;

    public HudEditorScreen() {
        super(Component.literal("HUD Editor"));
    }

    private int accent() {
        return ModuleManager.HUD == null ? 0xFF00C896 : ModuleManager.HUD.getAccentColor();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Minecraft mc = Minecraft.getInstance();
        int accent = accent();

        // Dark overlay + faint center crosshair guides for clean alignment
        g.fill(0, 0, this.width, this.height, 0x77000000);
        g.fill(this.width / 2, 0, this.width / 2 + 1, this.height, 0x22FFFFFF);
        g.fill(0, this.height / 2, this.width, this.height / 2 + 1, 0x22FFFFFF);

        // Draw live preview HUD elements
        HudRenderer.renderElements(g, mc, true);

        // Draw selection outline around each draggable box
        HudModule hud = ModuleManager.HUD;
        int[] ib = infoBox(mc, hud);
        int[] cb = coordsBox(mc, hud);
        int[] ab = arrayBox(mc);
        int[] tb = toastBox(mc);
        drawOutline(g, ib, dragging == DragTarget.INFO ? 0xFFFFFFFF : accent);
        drawOutline(g, cb, dragging == DragTarget.COORDS ? 0xFFFFFFFF : accent);
        drawOutline(g, ab, dragging == DragTarget.ARRAY ? 0xFFFFFFFF : accent);
        drawOutline(g, tb, dragging == DragTarget.TOAST ? 0xFFFFFFFF : accent);

        // Top-center compact toolbar: [Mobile] [PC] [Done]
        btnY = 6;
        int totalW = 46 + 4 + 28 + 4 + 40;
        btnMobX = (this.width - totalW) / 2;
        btnPcX = btnMobX + 50;
        btnDoneX = btnPcX + 32;
        drawBtn(g, btnMobX, btnY, 46, "Mobile", 0xFF1E1E26, 0xFFECECF2);
        drawBtn(g, btnPcX, btnY, 28, "PC", 0xFF1E1E26, 0xFFECECF2);
        drawBtn(g, btnDoneX, btnY, 40, "Done", accent, 0xFF0E1412);

        String hint = "Drag any box to move";
        g.drawString(this.font, hint, (this.width - this.font.width(hint)) / 2, this.height - 14, 0xCCECECF2, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);
        double mx = event.x();
        double my = event.y();

        if (inRect(mx, my, btnMobX, btnY, 46, 16)) {
            HudLayout.resetMobile();
            if (ModuleManager.HUD != null) ModuleManager.HUD.layout.set("Mobile");
            ConfigManager.save();
            return true;
        }
        if (inRect(mx, my, btnPcX, btnY, 28, 16)) {
            HudLayout.resetPC();
            if (ModuleManager.HUD != null) ModuleManager.HUD.layout.set("PC");
            ConfigManager.save();
            return true;
        }
        if (inRect(mx, my, btnDoneX, btnY, 40, 16)) {
            this.onClose();
            return true;
        }

        Minecraft mc = Minecraft.getInstance();
        HudModule hud = ModuleManager.HUD;
        int[] ib = infoBox(mc, hud);
        int[] cb = coordsBox(mc, hud);
        int[] ab = arrayBox(mc);
        int[] tb = toastBox(mc);

        if (inBox(mx, my, ib)) { dragging = DragTarget.INFO; grabDx = mx - ib[0]; grabDy = my - ib[1]; return true; }
        if (inBox(mx, my, cb)) { dragging = DragTarget.COORDS; grabDx = mx - cb[0]; grabDy = my - cb[1]; return true; }
        if (inBox(mx, my, ab)) { dragging = DragTarget.ARRAY; grabDx = mx - (ab[0] + ab[2]); grabDy = my - ab[1]; return true; }
        if (inBox(mx, my, tb)) { dragging = DragTarget.TOAST; grabDx = 0; grabDy = my - tb[1]; return true; }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == DragTarget.NONE) return super.mouseDragged(event, dx, dy);
        double mx = event.x();
        double my = event.y();

        switch (dragging) {
            case INFO -> {
                HudLayout.infoX = HudLayout.clamp((mx - grabDx) / this.width);
                HudLayout.infoY = HudLayout.clamp((my - grabDy) / this.height);
            }
            case COORDS -> {
                HudLayout.coordsX = HudLayout.clamp((mx - grabDx) / this.width);
                HudLayout.coordsY = HudLayout.clamp((my - grabDy) / this.height);
            }
            case ARRAY -> {
                HudLayout.arrayRightX = HudLayout.clamp((mx - grabDx) / this.width);
                HudLayout.arrayY = HudLayout.clamp((my - grabDy) / this.height);
            }
            case TOAST -> HudLayout.toastY = HudLayout.clamp((my - grabDy) / this.height);
            default -> {}
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging != DragTarget.NONE) {
            dragging = DragTarget.NONE;
            ConfigManager.save();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE || event.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        ConfigManager.save();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private int[] infoBox(Minecraft mc, HudModule hud) {
        String s = HudRenderer.buildInfo(mc, hud, true);
        return new int[]{(int) (HudLayout.infoX * this.width) - 1, (int) (HudLayout.infoY * this.height) - 1, mc.font.width(s) + 12, 14};
    }

    private int[] coordsBox(Minecraft mc, HudModule hud) {
        String s = HudRenderer.buildCoords(mc, hud, true);
        return new int[]{(int) (HudLayout.coordsX * this.width) - 1, (int) (HudLayout.coordsY * this.height) - 1, mc.font.width(s) + 10, 14};
    }

    private int[] arrayBox(Minecraft mc) {
        List<String> names = HudRenderer.getArrayNames(mc, true);
        int maxW = 40;
        for (String n : names) maxW = Math.max(maxW, mc.font.width(n) + 7);
        int rx = (int) (HudLayout.arrayRightX * this.width);
        int ay = (int) (HudLayout.arrayY * this.height);
        return new int[]{rx - maxW - 1, ay - 1, maxW + 2, Math.max(14, names.size() * 12 + 1)};
    }

    private int[] toastBox(Minecraft mc) {
        int tw = mc.font.width("Notification Toast") + 14;
        return new int[]{(this.width - tw) / 2, (int) (HudLayout.toastY * this.height) - 1, tw, 14};
    }

    private void drawOutline(GuiGraphics g, int[] b, int col) {
        g.fill(b[0], b[1], b[0] + b[2], b[1] + 1, col);
        g.fill(b[0], b[1] + b[3] - 1, b[0] + b[2], b[1] + b[3], col);
        g.fill(b[0], b[1], b[0] + 1, b[1] + b[3], col);
        g.fill(b[0] + b[2] - 1, b[1], b[0] + b[2], b[1] + b[3], col);
    }

    private void drawBtn(GuiGraphics g, int x, int y, int w, String label, int bg, int fg) {
        g.fill(x, y, x + w, y + 16, bg);
        g.drawString(this.font, label, x + (w - this.font.width(label)) / 2, y + 4, fg, false);
    }

    private boolean inBox(double mx, double my, int[] b) {
        return inRect(mx, my, b[0], b[1], b[2], b[3]);
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}
