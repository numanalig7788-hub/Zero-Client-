package com.example.zeroclient.util;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class ChatUtil {
    public static void send(String msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal("\u00a78[\u00a7bZERO\u00a78] \u00a77" + msg), false);
        }
    }

    public static void actionBar(String msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal("\u00a7bZERO \u00a78\u00bb \u00a7f" + msg), true);
        }
    }
}
