package com.example.zeroclient.util;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

public class RotationUtil {
    private static final Random RNG = new Random();
    private static double remYaw = 0.0;
    private static double remPitch = 0.0;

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
        return new float[]{wrapDegrees(yaw), clampPitch(pitch)};
    }

    public static float wrapDegrees(float deg) {
        deg %= 360.0f;
        if (deg >= 180.0f) deg -= 360.0f;
        if (deg < -180.0f) deg += 360.0f;
        return deg;
    }

    public static float clampPitch(float pitch) {
        return Math.max(-90.0f, Math.min(90.0f, pitch));
    }

    public static float smoothStep(float current, float target, float speed) {
        float diff = wrapDegrees(target - current);
        if (Math.abs(diff) <= speed) return target;
        return current + Math.copySign(speed, diff);
    }

    // Exact Minecraft mouse sensitivity rotation quantum (degrees per raw pixel)
    public static double getGcdStep() {
        Minecraft mc = Minecraft.getInstance();
        double sens = mc.options.sensitivity().get();
        double f = sens * 0.6 + 0.2;
        return f * f * f * 8.0 * 0.15;
    }

    // Converts float rotation deltas into exact discrete mouse steps while keeping remainder
    public static float[] quantizeMouseDelta(double deltaYaw, double deltaPitch) {
        double gcd = getGcdStep();
        if (gcd <= 0.00001) return new float[]{(float) deltaYaw, (float) deltaPitch};

        remYaw += deltaYaw;
        remPitch += deltaPitch;

        long stepsY = Math.round(remYaw / gcd);
        long stepsP = Math.round(remPitch / gcd);

        double outY = stepsY * gcd;
        double outP = stepsP * gcd;

        remYaw -= outY;
        remPitch -= outP;

        // Prevent stale accumulator drift
        remYaw = Math.max(-gcd, Math.min(gcd, remYaw));
        remPitch = Math.max(-gcd, Math.min(gcd, remPitch));

        return new float[]{(float) outY, (float) outP};
    }

    public static void resetAccumulator() {
        remYaw = 0.0;
        remPitch = 0.0;
    }

    // Skewed human-like delay (heavier tail on slower side, never flat uniform)
    public static long sampleHumanDelayMs(double meanMs, double spreadRatio) {
        if (meanMs <= 0.0) return 0L;
        double g = RNG.nextGaussian();
        // Right-skewed log-normal-like shaping
        double factor = Math.exp(g * spreadRatio);
        double val = meanMs * factor;
        double min = meanMs * 0.55;
        double max = meanMs * 2.15;
        return Math.round(Math.max(min, Math.min(max, val)));
    }

    public static double nextGaussian() {
        return RNG.nextGaussian();
    }

    public static double nextDouble() {
        return RNG.nextDouble();
    }

    public static boolean isHoldingWeapon(Minecraft mc) {
        if (mc.player == null) return false;
        ItemStack s = mc.player.getMainHandItem();
        if (s.isEmpty()) return false;
        return s.has(DataComponents.WEAPON)
                || s.getItem() instanceof MaceItem
                || s.getItem() instanceof TridentItem;
    }

    // Checks if player's current look ray hits the shrunken inner hitbox (ignores edge grazes)
    public static boolean rayHitsInnerBox(Minecraft mc, Entity target, double scale, double maxDist) {
        if (mc.player == null || target == null) return false;
        if (scale >= 0.999) return true;

        AABB box = target.getBoundingBox();
        double halfX = (box.maxX - box.minX) * 0.5;
        double halfY = (box.maxY - box.minY) * 0.5;
        double halfZ = (box.maxZ - box.minZ) * 0.5;
        Vec3 c = box.getCenter();

        AABB inner = new AABB(
                c.x - halfX * scale, c.y - halfY * scale, c.z - halfZ * scale,
                c.x + halfX * scale, c.y + halfY * scale, c.z + halfZ * scale
        );
        Vec3 start = mc.player.getEyePosition();
        Vec3 end = start.add(mc.player.getViewVector(1.0f).scale(maxDist + 0.5));
        return inner.contains(start) || inner.clip(start, end).isPresent();
    }
}
