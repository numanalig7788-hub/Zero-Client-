package com.example.zeroclient.module.impl;

import com.example.zeroclient.module.Category;
import com.example.zeroclient.module.Module;
import com.example.zeroclient.setting.BooleanSetting;
import com.example.zeroclient.setting.ModeSetting;
import com.example.zeroclient.setting.NumberSetting;
import com.example.zeroclient.util.FriendManager;
import com.example.zeroclient.util.PingUtil;
import com.example.zeroclient.util.RotationUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class AimAssist extends Module {
    private final NumberSetting hSpeed = addSetting(new NumberSetting("H-Speed", 3.5, 0.5, 10.0, 0.25));
    private final NumberSetting vSpeed = addSetting(new NumberSetting("V-Speed", 2.2, 0.0, 8.0, 0.25));
    private final NumberSetting fov = addSetting(new NumberSetting("FOV", 60, 15, 180, 5));
    private final NumberSetting range = addSetting(new NumberSetting("Range", 4.2, 2.5, 6.0, 0.1));
    private final NumberSetting smooth = addSetting(new NumberSetting("Smooth", 0.65, 0.2, 0.95, 0.05));
    private final NumberSetting deadzone = addSetting(new NumberSetting("Deadzone", 1.2, 0.0, 5.0, 0.2));
    private final NumberSetting reactMin = addSetting(new NumberSetting("React Min", 80, 0, 300, 5));
    private final NumberSetting reactMax = addSetting(new NumberSetting("React Max", 120, 0, 300, 5));
    private final ModeSetting aimPoint = addSetting(new ModeSetting("Aim Point", "Smart", "Smart", "Chest", "Upper"));
    private final BooleanSetting onlyMoving = addSetting(new BooleanSetting("Only Moving", true));
    private final BooleanSetting playersOnly = addSetting(new BooleanSetting("Players Only", true));
    private final BooleanSetting weaponOnly = addSetting(new BooleanSetting("Weapon Only", true));
    private final BooleanSetting requireAttack = addSetting(new BooleanSetting("Hold Attack", false));
    private final BooleanSetting losOnly = addSetting(new BooleanSetting("LOS Only", true));

    private Entity lastTarget = null;
    private int lastYawSign = 0;
    private long pauseUntilMs = 0L;
    private double driftPhase = 0.0;
    private long lastFrameNs = -1L;
    private float lastAppliedYaw = 0f, lastAppliedPitch = 0f;
    private boolean hasApplied = false;
    private long lastUserMoveMs = 0L;

    public AimAssist() {
        super("AimAssist", Category.COMBAT);
    }

    @Override
    public void onEnable() {
        lastFrameNs = -1L;
        hasApplied = false;
    }

    @Override
    public void onDisable() {
        lastTarget = null;
        lastYawSign = 0;
        lastFrameNs = -1L;
        hasApplied = false;
        RotationUtil.resetAccumulator();
    }

    public void onRenderFrame() {
        if (!isEnabled()) return;
        long nowNs = System.nanoTime();
        double deltaSec = (lastFrameNs == -1L) ? 0.016 : Math.max(0.001, Math.min(0.05, (nowNs - lastFrameNs) / 1_000_000_000.0));
        lastFrameNs = nowNs;

        if (mc.player == null || mc.level == null || !mc.player.isAlive()) return;
        float curYaw = mc.player.getYRot();
        float curPitch = mc.player.getXRot();
        long now = System.currentTimeMillis();

        // Detect actual player camera input vs our own applied steps
        if (!hasApplied) {
            lastAppliedYaw = curYaw;
            lastAppliedPitch = curPitch;
            hasApplied = true;
        } else if (Math.abs(RotationUtil.wrapDegrees(curYaw - lastAppliedYaw)) > 0.02f
                || Math.abs(curPitch - lastAppliedPitch) > 0.02f) {
            lastUserMoveMs = now;
        }

        if (mc.screen != null || mc.player.isUsingItem()) {
            lastAppliedYaw = curYaw; lastAppliedPitch = curPitch; return;
        }
        if (weaponOnly.get() && !RotationUtil.isHoldingWeapon(mc)) {
            lastAppliedYaw = curYaw; lastAppliedPitch = curPitch; return;
        }
        if (requireAttack.get() && !mc.options.keyAttack.isDown()) {
            lastAppliedYaw = curYaw; lastAppliedPitch = curPitch; return;
        }
        if (onlyMoving.get() && now - lastUserMoveMs > 240L) {
            lastAppliedYaw = curYaw; lastAppliedPitch = curPitch; return;
        }

        LivingEntity target = findTarget();
        if (target == null) {
            lastTarget = null; lastYawSign = 0;
            lastAppliedYaw = curYaw; lastAppliedPitch = curPitch;
            return;
        }

        if (target != lastTarget) {
            lastTarget = target;
            lastYawSign = 0;
            pauseUntilMs = now + RotationUtil.sampleRangeMs(reactMin.get(), reactMax.get());
            RotationUtil.resetAccumulator();
        }
        if (now < pauseUntilMs) {
            lastAppliedYaw = curYaw; lastAppliedPitch = curPitch; return;
        }

        Vec3 pt = computeAimPoint(target, deltaSec);
        float[] desired = RotationUtil.getYawPitchTo(pt);
        float yawDiff = RotationUtil.wrapDegrees(desired[0] - curYaw);
        float pitchDiff = desired[1] - curPitch;

        int sign = yawDiff > 1.2f ? 1 : (yawDiff < -1.2f ? -1 : 0);
        if (sign != 0 && lastYawSign != 0 && sign != lastYawSign && Math.abs(yawDiff) > 6.0f) {
            if (reactMax.get() > 0) {
                pauseUntilMs = now + RotationUtil.sampleRangeMs(reactMin.get() * 0.75, reactMax.get() * 0.75);
                lastYawSign = sign;
                lastAppliedYaw = curYaw; lastAppliedPitch = curPitch;
                return;
            }
        }
        if (sign != 0) lastYawSign = sign;

        double distAngle = Math.hypot(yawDiff, pitchDiff);
        if (distAngle < deadzone.get()) {
            lastAppliedYaw = curYaw; lastAppliedPitch = curPitch; return;
        }

        // Scale smoothly to frame deltaTime (reference = 20 TPS)
        double frameScale = deltaSec * 20.0;
        double curve = Math.min(1.0, (distAngle - deadzone.get()) / 20.0);
        double ease = 0.22 + 0.78 * (curve * curve * (3.0 - 2.0 * curve));
        double pingScale = 1.0 + Math.min(0.14, PingUtil.getEffectivePingMs() / 1600.0);

        double maxH = hSpeed.get() * ease * pingScale * (1.0 - smooth.get() * 0.55) * frameScale;
        double maxV = vSpeed.get() * ease * pingScale * (1.0 - smooth.get() * 0.60) * frameScale;

        double noiseY = RotationUtil.nextGaussian() * 0.08 * frameScale;
        double noiseP = RotationUtil.nextGaussian() * 0.06 * frameScale;

        double rawDY = clampAbs(yawDiff * (1.0 - smooth.get() * 0.45) * frameScale, maxH) + noiseY;
        double rawDP = 0.0;
        if (vSpeed.get() > 0.01 && Math.abs(pitchDiff) > Math.max(0.5, deadzone.get() * 0.5)) {
            rawDP = clampAbs(pitchDiff * (1.0 - smooth.get() * 0.55) * frameScale, maxV) + noiseP;
        } else if (vSpeed.get() > 0.01 && Math.abs(yawDiff) > 2.5f) {
            rawDP = noiseP * 0.6;
        }

        float[] q = RotationUtil.quantizeMouseDelta(rawDY, rawDP);
        if (q[0] == 0.0f && q[1] == 0.0f) {
            lastAppliedYaw = curYaw; lastAppliedPitch = curPitch; return;
        }

        float nextYaw = curYaw + q[0];
        float nextPitch = RotationUtil.clampPitch(curPitch + q[1]);
        mc.player.setYRot(nextYaw);
        mc.player.setXRot(nextPitch);
        lastAppliedYaw = nextYaw;
        lastAppliedPitch = nextPitch;
    }

    private Vec3 computeAimPoint(LivingEntity target, double deltaSec) {
        AABB b = target.getBoundingBox();
        double h = b.maxY - b.minY;
        driftPhase += (2.1 + Math.abs(RotationUtil.nextGaussian()) * 0.5) * deltaSec;

        double heightFrac = switch (aimPoint.get()) {
            case "Upper" -> 0.78 + Math.sin(driftPhase * 0.7) * 0.06;
            case "Chest" -> 0.56 + Math.sin(driftPhase * 0.5) * 0.05;
            default -> 0.62 + Math.sin(driftPhase * 0.6) * 0.12;
        };
        double sideDrift = Math.sin(driftPhase * 0.9) * (b.maxX - b.minX) * 0.16;
        double zDrift = Math.cos(driftPhase * 0.7) * (b.maxZ - b.minZ) * 0.16;
        return new Vec3(b.getCenter().x + sideDrift, b.minY + h * Math.max(0.25, Math.min(0.88, heightFrac)), b.getCenter().z + zDrift);
    }

    private LivingEntity findTarget() {
        double maxR = range.get(), maxFov = fov.get() * 0.5;
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity le) || le == mc.player || !le.isAlive()) continue;
            if (playersOnly.get() && !(le instanceof Player)) continue;
            if (FriendManager.isFriend(le)) continue;
            if (le.isSpectator() || le.isInvisible()) continue;
            double dist = mc.player.distanceTo(le);
            if (dist > maxR) continue;
            if (losOnly.get() && !mc.player.hasLineOfSight(le)) continue;
            float[] ang = RotationUtil.getYawPitchTo(le.getBoundingBox().getCenter());
            double fovDist = Math.hypot(Math.abs(RotationUtil.wrapDegrees(ang[0] - mc.player.getYRot())), Math.abs(ang[1] - mc.player.getXRot()));
            if (fovDist > maxFov) continue;
            double score = (fovDist * 1.6 + dist * 4.0) * (le == lastTarget ? 0.78 : 1.0);
            if (score < bestScore) { bestScore = score; best = le; }
        }
        return best;
    }

    private double clampAbs(double v, double max) { return Math.max(-max, Math.min(max, v)); }
}
