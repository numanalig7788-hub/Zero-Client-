package com.example.zeroclient.module.impl;

import com.example.zeroclient.module.Category;
import com.example.zeroclient.module.Module;
import com.example.zeroclient.setting.BooleanSetting;
import com.example.zeroclient.setting.ModeSetting;
import com.example.zeroclient.setting.NumberSetting;
import com.example.zeroclient.util.PingUtil;
import com.example.zeroclient.util.RotationUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class AimAssist extends Module {
    private final NumberSetting speed = addSetting(new NumberSetting("Speed", 3.5, 0.5, 10.0, 0.25));
    private final NumberSetting fov = addSetting(new NumberSetting("FOV", 60, 15, 180, 5));
    private final NumberSetting range = addSetting(new NumberSetting("Range", 4.2, 2.5, 6.0, 0.1));
    private final NumberSetting smooth = addSetting(new NumberSetting("Smooth", 0.65, 0.2, 0.95, 0.05));
    private final NumberSetting reactionMs = addSetting(new NumberSetting("Reaction ms", 130, 0, 300, 10));
    private final ModeSetting aimPoint = addSetting(new ModeSetting("Aim Point", "Smart", "Smart", "Chest", "Upper"));
    private final BooleanSetting playersOnly = addSetting(new BooleanSetting("Players Only", true));
    private final BooleanSetting weaponOnly = addSetting(new BooleanSetting("Weapon Only", true));
    private final BooleanSetting requireAttack = addSetting(new BooleanSetting("Hold Attack", false));
    private final BooleanSetting losOnly = addSetting(new BooleanSetting("LOS Only", true));
    private final BooleanSetting vertical = addSetting(new BooleanSetting("Vertical", true));

    private Entity lastTarget = null;
    private int lastYawSign = 0;
    private long pauseUntilMs = 0L;
    private double driftPhase = 0.0;

    public AimAssist() {
        super("AimAssist", Category.COMBAT);
    }

    @Override
    public void onDisable() {
        lastTarget = null;
        lastYawSign = 0;
        RotationUtil.resetAccumulator();
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || !mc.player.isAlive()) return;
        if (mc.screen != null || mc.player.isUsingItem()) return;
        if (weaponOnly.get() && !RotationUtil.isHoldingWeapon(mc)) return;
        if (requireAttack.get() && !mc.options.keyAttack.isDown()) return;

        LivingEntity target = findTarget();
        if (target == null) {
            lastTarget = null;
            lastYawSign = 0;
            return;
        }

        long now = System.currentTimeMillis();

        // Natural human reaction pause on target switch
        if (target != lastTarget) {
            lastTarget = target;
            lastYawSign = 0;
            if (reactionMs.get() > 0) {
                long pingBonus = Math.min(40L, PingUtil.getEffectivePingMs() / 8L);
                pauseUntilMs = now + RotationUtil.sampleHumanDelayMs(reactionMs.get() + pingBonus, 0.25);
            }
            RotationUtil.resetAccumulator();
        }
        if (now < pauseUntilMs) return;

        // Pick dynamic target point inside hitbox (never dead-center static pixel)
        Vec3 pt = computeAimPoint(target);
        float[] desired = RotationUtil.getYawPitchTo(pt);

        float curYaw = mc.player.getYRot();
        float curPitch = mc.player.getXRot();
        float yawDiff = RotationUtil.wrapDegrees(desired[0] - curYaw);
        float pitchDiff = desired[1] - curPitch;

        // Natural pause when target suddenly reverses strafe direction
        int sign = yawDiff > 1.2f ? 1 : (yawDiff < -1.2f ? -1 : 0);
        if (sign != 0 && lastYawSign != 0 && sign != lastYawSign && Math.abs(yawDiff) > 6.0f) {
            if (reactionMs.get() > 0) {
                pauseUntilMs = now + RotationUtil.sampleHumanDelayMs(reactionMs.get() * 0.75, 0.22);
                lastYawSign = sign;
                return;
            }
        }
        if (sign != 0) lastYawSign = sign;

        double distAngle = Math.hypot(yawDiff, pitchDiff);
        if (distAngle < 0.75) return; // Soft deadzone inside hitbox avoids robotic locking

        // S-curve speed scaling (slow near center, gentle peak in mid range)
        double curve = Math.min(1.0, distAngle / 20.0);
        double ease = 0.25 + 0.75 * (curve * curve * (3.0 - 2.0 * curve));

        // Tiny ping-aware responsiveness boost (capped strictly)
        double pingScale = 1.0 + Math.min(0.14, PingUtil.getEffectivePingMs() / 1600.0);
        double maxStep = speed.get() * ease * pingScale * (1.0 - smooth.get() * 0.55);

        // Subtle Gaussian micro-noise so consecutive deltas never look identical
        double noiseY = RotationUtil.nextGaussian() * 0.14;
        double noiseP = RotationUtil.nextGaussian() * 0.10;

        double rawDY = clampAbs(yawDiff * (1.0 - smooth.get() * 0.45), maxStep) + noiseY;
        double rawDP = 0.0;
        if (vertical.get() && Math.abs(pitchDiff) > 0.6f) {
            rawDP = clampAbs(pitchDiff * (1.0 - smooth.get() * 0.55), maxStep * 0.65) + noiseP;
        } else if (vertical.get() && Math.abs(yawDiff) > 2.5f) {
            // Avoid robotic pitch-frozen axis lock while turning horizontally
            rawDP = noiseP * 0.6;
        }

        // Exact Minecraft sensitivity GCD quantization
        float[] q = RotationUtil.quantizeMouseDelta(rawDY, rawDP);
        if (q[0] == 0.0f && q[1] == 0.0f) return;

        mc.player.setYRot(curYaw + q[0]);
        mc.player.setXRot(RotationUtil.clampPitch(curPitch + q[1]));
    }

    private Vec3 computeAimPoint(LivingEntity target) {
        AABB b = target.getBoundingBox();
        double h = b.maxY - b.minY;
        driftPhase += 0.11 + Math.abs(RotationUtil.nextGaussian()) * 0.03;

        double heightFrac = switch (aimPoint.get()) {
            case "Upper" -> 0.78 + Math.sin(driftPhase * 0.7) * 0.06;
            case "Chest" -> 0.56 + Math.sin(driftPhase * 0.5) * 0.05;
            default -> 0.62 + Math.sin(driftPhase * 0.6) * 0.12;
        };
        double sideDrift = Math.sin(driftPhase * 0.9) * (b.maxX - b.minX) * 0.16;
        double zDrift = Math.cos(driftPhase * 0.7) * (b.maxZ - b.minZ) * 0.16;

        double y = b.minY + h * Math.max(0.25, Math.min(0.88, heightFrac));
        return new Vec3(b.getCenter().x + sideDrift, y, b.getCenter().z + zDrift);
    }

    private LivingEntity findTarget() {
        double maxR = range.get();
        double maxFov = fov.get() * 0.5;
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;

        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity le) || le == mc.player || !le.isAlive()) continue;
            if (playersOnly.get() && !(le instanceof Player)) continue;
            if (le.isSpectator() || le.isInvisible()) continue;

            double dist = mc.player.distanceTo(le);
            if (dist > maxR) continue;
            if (losOnly.get() && !mc.player.hasLineOfSight(le)) continue;

            float[] ang = RotationUtil.getYawPitchTo(le.getBoundingBox().getCenter());
            float dy = Math.abs(RotationUtil.wrapDegrees(ang[0] - mc.player.getYRot()));
            float dp = Math.abs(ang[1] - mc.player.getXRot());
            double fovDist = Math.hypot(dy, dp);
            if (fovDist > maxFov) continue;

            // Slight hysteresis keeps focus on the current target instead of flickering
            double sticky = (le == lastTarget) ? 0.78 : 1.0;
            double score = (fovDist * 1.6 + dist * 4.0) * sticky;
            if (score < bestScore) {
                bestScore = score;
                best = le;
            }
        }
        return best;
    }

    private double clampAbs(double v, double max) {
        return Math.max(-max, Math.min(max, v));
    }
}
