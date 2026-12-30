package com.example.zeroclient.ui;

import com.example.zeroclient.ZeroClient;
import com.example.zeroclient.module.Module;
import com.example.zeroclient.module.ModuleManager;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

import java.util.List;

public class HudRenderer {
    public static void init() {
        HudElementRegistry.addLast(
            Identifier.fromNamespaceAndPath(ZeroClient.MOD_ID, "hud"),
            HudRenderer::render
        );
    }

    private static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        graphics.drawString(mc.font, "Zero Client 1.21.11", 6, 6, 0xFF00FFAA, true);

        int y = 20;
        List<Module> enabled = ModuleManager.getEnabled();
        for (Module m : enabled) {
            graphics.drawString(mc.font, m.getName(), 6, y, 0xFFFFFFFF, true);
            y += 11;
        }
    }
}
