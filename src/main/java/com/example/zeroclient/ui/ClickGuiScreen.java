package com.example.zeroclient.ui;

import com.example.zeroclient.module.Category;
import com.example.zeroclient.module.Module;
import com.example.zeroclient.module.ModuleManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class ClickGuiScreen extends Screen {
    private static final int PANEL_W = 100;
    private static final int ROW_H = 16;
    private static final int START_X = 20;
    private static final int START_Y = 25;
    private static final int GAP = 10;

    public ClickGuiScreen() {
        super(Component.literal("Zero Client ClickGUI"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0x88000000);

        Category[] cats = Category.values();
        for (int i = 0; i < cats.length; i++) {
            int px = START_X + i * (PANEL_W + GAP);
            int py = START_Y;

            graphics.fill(px, py, px + PANEL_W, py + ROW_H, 0xFF1F1F2E);
            graphics.drawString(this.font, cats[i].label, px + 6, py + 4, 0xFF00FFAA, true);

            List<Module> mods = ModuleManager.getByCategory(cats[i]);
            for (int j = 0; j < mods.size(); j++) {
                Module m = mods.get(j);
                int my = py + (j + 1) * ROW_H;
                boolean hovered = mouseX >= px && mouseX <= px + PANEL_W
                        && mouseY >= my && mouseY <= my + ROW_H;

                int bg = m.isEnabled()
                        ? (hovered ? 0xFF008866 : 0xFF00664D)
                        : (hovered ? 0xFF333344 : 0xDD181822);

                graphics.fill(px, my, px + PANEL_W, my + ROW_H, bg);
                graphics.drawString(this.font, m.getName(), px + 6, my + 4, 0xFFFFFFFF, true);
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            double mx = event.x();
            double my = event.y();

            Category[] cats = Category.values();
            for (int i = 0; i < cats.length; i++) {
                int px = START_X + i * (PANEL_W + GAP);
                int py = START_Y;
                List<Module> mods = ModuleManager.getByCategory(cats[i]);

                for (int j = 0; j < mods.size(); j++) {
                    int rowY = py + (j + 1) * ROW_H;
                    if (mx >= px && mx <= px + PANEL_W && my >= rowY && my <= rowY + ROW_H) {
                        mods.get(j).toggle();
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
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
    public boolean isPauseScreen() {
        return false;
    }
}
