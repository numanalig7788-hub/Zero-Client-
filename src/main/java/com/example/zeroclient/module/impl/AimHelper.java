package com.example.zeroclient.module.impl;

import com.example.zeroclient.module.Category;
import com.example.zeroclient.module.Module;
import com.example.zeroclient.setting.BooleanSetting;
import com.example.zeroclient.setting.NumberSetting;
import com.example.zeroclient.util.FriendManager;
import com.example.zeroclient.util.RotationUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

public class AimHelper extends Module {
    private final NumberSetting friction = addSetting(new NumberSetting("Friction %", 45, 10, 80, 5));
    private final NumberSetting margin = addSetting(new NumberSetting("Margin Deg", 3.0, 0.5, 10.0, 0.5));
    private final NumberSetting range = addSetting(new NumberSetting("Range", 4.2, 2.5, 6.0, 0.1));
    private final BooleanSetting playersOnly = addSetting(new BooleanSetting("Players Only", true));
    private final BooleanSetting weaponOnly = addSetting(new BooleanSetting("Weapon Only", true));
    private final BooleanSetting losOnly = addSetting(new BooleanSetting("LOS Only", true));

    private float prevYaw = 0f, prevPitch = 0f;
    private boolean hasPrev = false;

    public AimHelper() {
        super("AimHelper", Category.COMBAT);
    }

    @Override
    public void onEnable() {
        hasPrev = false;
    }

    @Override
    public void onDisable() {
        hasPrev = false;
    }

    public void onRenderFrame() {
        if (!isEnabled() || mc.player == null || mc.level == null || !mc.player.isAlive()) {
            hasPrev = false;
            return;
        }

        float curYaw = mc.player.getYRot();
        float curPitch = mc.player.getXRot();

        if (!hasPrev || mc.screen != null || mc.player.isUsingItem()) {
            prevYaw = curYaw;
            prevPitch = curPitch;
            hasPrev = true;
            return;
        }

        float userDY = RotationUtil.wrapDegrees(curYaw - prevYaw);
        float userDP = curPitch - prevPitch;

        if (weaponOnly.get() && !RotationUtil.isHoldingWeapon(mc)) {
            prevYaw = curYaw; prevPitch = curPitch; return;
        }

        if (Math.hypot(userDY, userDP) < 0.02) {
            prevYaw = curYaw; prevPitch = curPitch; return;
        }

        double strength = getTargetProximityStrength();
        if (strength <= 0.0) {
            prevYaw = curYaw; prevPitch = curPitch; return;
        }

        // Gently dampen excess user turn speed while crossing over a target's hitbox
        double damp = (friction.get() / 100.0) * strength;
        float[] q = RotationUtil.quantizeMouseDelta(-userDY * damp, -userDP * damp * 0.8);

        float nextYaw = curYaw + q[0];
        float nextPitch = RotationUtil.clampPitch(curPitch + q[1]);
        mc.player.setYRot(nextYaw);
        mc.player.setXRot(nextPitch);
        prevYaw = nextYaw;
        prevPitch = nextPitch;
    }

    private double getTargetProximityStrength() {
        if (mc.hitResult instanceof EntityHitResult ehr && isValid(ehr.getEntity())) {
            return 1.0;
        }
        double maxAng = margin.get();
        double best = Double.MAX_VALUE;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!isValid(e)) continue;
            float[] ang = RotationUtil.getYawPitchTo(e.getBoundingBox().getCenter());
            double dy = Math.abs(RotationUtil.wrapDegrees(ang[0] - mc.player.getYRot()));
            double dp = Math.abs(ang[1] - mc.player.getXRot());
            double d = Math.hypot(dy, dp);
            if (d < best) best = d;
        }
        if (best > maxAng) return 0.0;
        return Math.max(0.15, 1.0 - (best / maxAng) * 0.75);
    }

    private boolean isValid(Entity e) {
        if (!(e instanceof LivingEntity le) || le == mc.player || !le.isAlive()) return false;
        if (playersOnly.get() && !(le instanceof Player)) return false;
        if (FriendManager.isFriend(le)) return false;
        if (le.isSpectator() || le.isInvisible()) return false;
        if (mc.player.distanceTo(le) > range.get()) return false;
        return !losOnly.get() || mc.player.hasLineOfSight(le);
    }
}
