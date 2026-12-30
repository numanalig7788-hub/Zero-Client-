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

    public static double getMouseTurnMult() {
        Minecraft mc = Minecraft.getInstance();
        double sens = mc.options.sensitivity().get();
        double f = sens * 0.6 + 0.2;
        return f * f * f * 8.0;
    }

    // Applies exact integer mouse pixel steps through Entity.turn() (bit-identical to physical mouse)
    public static boolean applyMouseTurn(Minecraft mc, double deltaYaw, double deltaPitch) {
        if (mc.player == null) return false;
        double mult = getMouseTurnMult();
        double gcd = mult * 0.15;
        if (gcd <= 0.00001) return false;

        remYaw += deltaYaw;
        remPitch += deltaPitch;

        long pxY = Math.round(remYaw / gcd);
        long pxP = Math.round(remPitch / gcd);

        remYaw -= pxY * gcd;
        remPitch -= pxP * gcd;
        remYaw = Math.max(-gcd, Math.min(gcd, remYaw));
        remPitch = Math.max(-gcd, Math.min(gcd, remPitch));

        if (pxY == 0L && pxP == 0L) return false;
        mc.player.turn(pxY * mult, pxP * mult);
        return true;
    }

    public static void resetAccumulator() {
        remYaw = 0.0;
        remPitch = 0.0;
    }

    public static long sampleRangeMs(double minMs, double maxMs) {
        double lo = Math.max(0.0, Math.min(minMs, maxMs));
        double hi = Math.max(lo, Math.max(minMs, maxMs));
        if (hi - lo < 0.5) return Math.round(lo);
        double mid = (lo + hi) * 0.5;
        double std = (hi - lo) / 4.0;
        double val = mid + RNG.nextGaussian() * std;
        return Math.round(Math.max(lo, Math.min(hi, val)));
    }

    public static double nextGaussian() { return RNG.nextGaussian(); }
    public static double nextDouble() { return RNG.nextDouble(); }

    public static boolean isHoldingWeapon(Minecraft mc) {
        if (mc.player == null) return false;
        ItemStack s = mc.player.getMainHandItem();
        if (s.isEmpty()) return false;
        return s.has(DataComponents.WEAPON)
                || s.getItem() instanceof MaceItem
                || s.getItem() instanceof TridentItem;
    }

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
