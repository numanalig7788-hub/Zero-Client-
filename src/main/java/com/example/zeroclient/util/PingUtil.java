package com.example.zeroclient.util;

import com.example.zeroclient.module.ModuleManager;
import com.example.zeroclient.module.impl.PingModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

public class PingUtil {
    private static double smoothedRawPing = 50.0;
    private static boolean initialized = false;

    public static void tick(Minecraft mc) {
        if (mc.player == null || mc.getConnection() == null) {
            initialized = false;
            return;
        }
        PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
        if (info == null) return;
        double live = Math.max(0.0, info.getLatency());
        if (!initialized) {
            smoothedRawPing = live;
            initialized = true;
        } else {
            // Smooth out sudden tab-list spikes
            smoothedRawPing = smoothedRawPing * 0.85 + live * 0.15;
        }
    }

    public static int getRawPingMs() {
        return (int) Math.round(smoothedRawPing);
    }

    public static int getEffectivePingMs() {
        PingModule mod = ModuleManager.PING;
        if (mod != null && mod.isEnabled() && mod.mode.get().equalsIgnoreCase("Manual")) {
            return (int) Math.round(mod.manualPing.get());
        }
        return getRawPingMs();
    }

    // Small RTT-aware timing buffer capped safely for modules
    public static long getActionBufferMs() {
        int ping = getEffectivePingMs();
        return Math.min(180L, Math.max(0L, ping / 3L));
    }
}
