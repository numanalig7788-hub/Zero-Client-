package com.example.zeroclient;

import com.example.zeroclient.config.ConfigManager;
import com.example.zeroclient.module.Module;
import com.example.zeroclient.module.ModuleManager;
import com.example.zeroclient.ui.ClickGuiScreen;
import com.example.zeroclient.ui.HudEditorScreen;
import com.example.zeroclient.ui.HudRenderer;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

public class ZeroClient implements ClientModInitializer {
    public static final String MOD_ID = "zero-client";
    private static KeyMapping guiKey;
    private static boolean openHudNextTick = false;
    private static final Map<Module, Boolean> keyStates = new HashMap<>();

    public static void requestHudEditor() { openHudNextTick = true; }

    @Override
    public void onInitializeClient() {
        ModuleManager.init();
        ConfigManager.load();
        HudRenderer.init();

        KeyMapping.Category keyCat = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(MOD_ID, "main")
        );

        guiKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "key.zero-client.clickgui",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_SHIFT,
            keyCat
        ));

        // START_CLIENT_TICK runs BEFORE movement packets & physics (prevents POST order anomalies)
        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            if (openHudNextTick) {
                openHudNextTick = false;
                mc.setScreen(new HudEditorScreen());
                return;
            }
            while (guiKey.consumeClick()) {
                if (mc.screen == null) mc.setScreen(new ClickGuiScreen());
            }
            if (mc.screen == null && mc.player != null) {
                for (Module m : ModuleManager.getModules()) {
                    int k = m.getKeybind();
                    if (k <= 0) continue;
                    boolean down = InputConstants.isKeyDown(mc.getWindow(), k);
                    boolean wasDown = keyStates.getOrDefault(m, false);
                    if (down && !wasDown) m.toggle();
                    keyStates.put(m, down);
                }
            }
            ModuleManager.onTick(mc);
        });
    }
}
