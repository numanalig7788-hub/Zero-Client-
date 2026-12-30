package com.example.zeroclient.util;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;

public class TpsTracker {
    private static long lastTimeNs = -1L;
    private static float tps = 20.0f;

    public static void onPacket(Packet<?> packet) {
        if (!(packet instanceof ClientboundSetTimePacket)) return;
        long now = System.nanoTime();
        if (lastTimeNs != -1L) {
            double elapsedSec = (now - lastTimeNs) / 1_000_000_000.0;
            if (elapsedSec > 0.05 && elapsedSec < 30.0) {
                float instant = (float) Math.max(0.0, Math.min(20.0, 20.0 / elapsedSec));
                tps = tps * 0.7f + instant * 0.3f;
            }
        }
        lastTimeNs = now;
    }

    public static void reset() {
        lastTimeNs = -1L;
        tps = 20.0f;
    }

    public static float getTps() {
        return Math.round(tps * 10.0f) / 10.0f;
    }
}
