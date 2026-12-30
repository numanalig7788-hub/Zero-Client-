package com.example.zeroclient;

import com.example.zeroclient.module.ModuleManager;
import com.example.zeroclient.ui.ClickGuiScreen;
import com.example.zeroclient.ui.HudRenderer;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class ZeroClient implements ClientModInitializer {
    public static final String MOD_ID = "zero-client";
    private static KeyMapping guiKey;

    @Override
    public void onInitializeClient() {
        ModuleManager.init();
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

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (guiKey.consumeClick()) {
                if (mc.screen == null) {
                    mc.setScreen(new ClickGuiScreen());
                }
            }
            ModuleManager.onTick(mc);
        });
    }
}
