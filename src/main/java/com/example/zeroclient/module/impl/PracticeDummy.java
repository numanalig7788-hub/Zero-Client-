package com.example.zeroclient.module.impl;

import com.example.zeroclient.module.Category;
import com.example.zeroclient.module.Module;
import com.example.zeroclient.module.ModuleManager;
import com.example.zeroclient.setting.BooleanSetting;
import com.example.zeroclient.setting.ModeSetting;
import com.example.zeroclient.setting.NumberSetting;
import com.example.zeroclient.util.RotationUtil;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class PracticeDummy extends Module {
    private static final int DUMMY_ID = -1337;

    private final ModeSetting motion = addSetting(new ModeSetting("Motion", "Strafe", "Strafe", "Circle", "Still"));
    private final NumberSetting speed = addSetting(new NumberSetting("Speed", 2.2, 0.5, 5.0, 0.25));
    private final NumberSetting distance = addSetting(new NumberSetting("Distance", 3.0, 2.0, 5.0, 0.25));
    private final BooleanSetting showKb = addSetting(new BooleanSetting("Knockback", true));

    private RemotePlayer dummy = null;
    private double anchorX, anchorY, anchorZ;
    private double phase = 0.0;
    private double kbX = 0.0, kbY = 0.0, kbZ = 0.0;

    public PracticeDummy() {
        super("PracticeDummy", Category.MISC);
    }

    @Override
    public void onEnable() {
        spawnDummy();
    }

    @Override
    public void onDisable() {
        despawnDummy();
    }

    public static boolean handleAttack(Entity target) {
        PracticeDummy mod = ModuleManager.PRACTICE_DUMMY;
        if (mod == null || mod.dummy == null || target != mod.dummy || mc.player == null) return false;

        mod.dummy.hurtTime = 10;
        mod.dummy.hurtDuration = 10;
        mc.player.playSound(SoundEvents.PLAYER_HURT, 0.85f, 1.0f);
        mc.player.resetAttackStrengthTicker();

        if (mod.showKb.get()) {
            Vec3 away = mod.dummy.position().subtract(mc.player.position());
            Vec3 horiz = new Vec3(away.x, 0, away.z);
            Vec3 dir = horiz.lengthSqr() > 0.0001 ? horiz.normalize() : mc.player.getViewVector(1.0f);
            mod.kbX = dir.x * 0.45;
            mod.kbY = 0.34;
            mod.kbZ = dir.z * 0.45;
        }
        return true;
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null) {
            dummy = null;
            return;
        }
        if (dummy == null || dummy.isRemoved()) {
            spawnDummy();
            if (dummy == null) return;
        }

        if (dummy.hurtTime > 0) dummy.hurtTime--;

        // Decay knockback impulse cleanly back toward anchor
        kbX *= 0.80;
        kbZ *= 0.80;
        if (kbY > 0.0 || dummy.getY() > anchorY) {
            kbY -= 0.07;
        }

        phase += speed.get() * 0.06;
        double tx = anchorX;
        double tz = anchorZ;
        String mode = motion.get();

        if (mode.equals("Strafe")) {
            double yawRad = Math.toRadians(mc.player.getYRot());
            double rightX = Math.cos(yawRad);
            double rightZ = Math.sin(yawRad);
            double offset = Math.sin(phase) * 1.65;
            tx += rightX * offset;
            tz += rightZ * offset;
        } else if (mode.equals("Circle")) {
            double r = distance.get();
            tx = mc.player.getX() + Math.cos(phase) * r;
            tz = mc.player.getZ() + Math.sin(phase) * r;
        }

        double curY = Math.max(anchorY, dummy.getY() + kbY);
        if (curY <= anchorY) {
            curY = anchorY;
            if (kbY < 0) kbY = 0;
        }

        double nextX = tx + kbX;
        double nextZ = tz + kbZ;
        dummy.setPos(nextX, curY, nextZ);

        // Face the real player smoothly
        double dx = mc.player.getX() - nextX;
        double dy = mc.player.getEyeY() - dummy.getEyeY();
        double dz = mc.player.getZ() - nextZ;
        float faceYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float facePitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
        dummy.setYRot(RotationUtil.wrapDegrees(faceYaw));
        dummy.setYHeadRot(faceYaw);
        dummy.setYBodyRot(faceYaw);
        dummy.setXRot(RotationUtil.clampPitch(facePitch));
    }

    private void spawnDummy() {
        if (mc.player == null || mc.level == null) return;
        despawnDummy();

        UUID id = UUID.nameUUIDFromBytes("ZeroPracticeDummy".getBytes(StandardCharsets.UTF_8));
        dummy = new RemotePlayer(mc.level, new GameProfile(id, "ZeroDummy"));
        dummy.setId(DUMMY_ID);

        Vec3 look = mc.player.getViewVector(1.0f);
        Vec3 flat = new Vec3(look.x, 0, look.z);
        Vec3 dir = flat.lengthSqr() > 0.001 ? flat.normalize() : new Vec3(0, 0, 1);

        anchorX = mc.player.getX() + dir.x * distance.get();
        anchorY = mc.player.getY();
        anchorZ = mc.player.getZ() + dir.z * distance.get();
        phase = 0.0;
        kbX = 0; kbY = 0; kbZ = 0;

        dummy.setPos(anchorX, anchorY, anchorZ);
        mc.level.addEntity(dummy);
    }

    private void despawnDummy() {
        if (mc.level != null) {
            mc.level.removeEntity(DUMMY_ID, Entity.RemovalReason.DISCARDED);
        }
        dummy = null;
    }
}
