package com.example.zeroclient.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public class RotationUtil {
    public static float[] getYawPitchTo(Vec3 target) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return new float[]{0f, 0f};
        Vec3 eye = mc.player.getEyePosition();
        double dx = target.x - eye.x;
        double dy = target.y - eye.y;
        double dz = target.z - eye.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horiz)));
        return new float[]{wrapDegrees(yaw), Math.max(-90f, Math.min(90f, pitch))};
    }

    public static float wrapDegrees(float deg) {
        deg %= 360.0f;
        if (deg >= 180.0f) deg -= 360.0f;
        if (deg < -180.0f) deg += 360.0f;
        return deg;
    }

    public static float smoothStep(float current, float target, float speed) {
        float diff = wrapDegrees(target - current);
        if (Math.abs(diff) <= speed) return target;
        return current + Math.copySign(speed, diff);
    }
}
