package com.example.zeroclient.module.impl;

import com.example.zeroclient.module.Category;
import com.example.zeroclient.module.Module;
import com.example.zeroclient.setting.BooleanSetting;
import com.example.zeroclient.setting.ModeSetting;
import com.example.zeroclient.setting.NumberSetting;
import com.example.zeroclient.util.FriendManager;
import com.example.zeroclient.util.PingUtil;
import com.example.zeroclient.util.RotationUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.phys.EntityHitResult;

public class TriggerBot extends Module {
    private final NumberSetting cooldown = addSetting(new NumberSetting("Cooldown", 0.94, 0.80, 1.00, 0.01));
    private final NumberSetting reactMin = addSetting(new NumberSetting("React Min", 80, 0, 300, 5));
    private final NumberSetting reactMax = addSetting(new NumberSetting("React Max", 120, 0, 300, 5));
    private final NumberSetting outlierPct = addSetting(new NumberSetting("Outlier %", 10, 0, 30, 2));
    private final NumberSetting missChance = addSetting(new NumberSetting("Miss %", 7, 0, 25, 1));
    private final NumberSetting innerBox = addSetting(new NumberSetting("Inner Box", 0.85, 0.50, 1.00, 0.05));
    private final NumberSetting maxTurn = addSetting(new NumberSetting("Max Turn", 28, 8, 60, 2));
    private final NumberSetting range = addSetting(new NumberSetting("Range", 3.0, 2.5, 3.0, 0.05));
    private final ModeSetting shieldMode = addSetting(new ModeSetting("Shield", "AxeOnly", "AxeOnly", "Pause", "Ignore"));
    private final BooleanSetting weaponAware = addSetting(new BooleanSetting("Weapon Sync", true));
    private final BooleanSetting postExitWhiff = addSetting(new BooleanSetting("Exit Whiff", true));
    private final BooleanSetting weaponOnly = addSetting(new BooleanSetting("Weapon Only", true));
    private final BooleanSetting playersOnly = addSetting(new BooleanSetting("Players Only", true));
    private final BooleanSetting critsOnly = addSetting(new BooleanSetting("Crits Only", false));
    private final BooleanSetting pauseOnUse = addSetting(new BooleanSetting("Pause On Use", true));
    private final BooleanSetting holdClick = addSetting(new BooleanSetting("Hold Click", false));

    private Entity currentTarget = null;
    private long acquireReadyAtMs = 0L;
    private long lastTargetSeenMs = 0L;
    private boolean pendingWhiff = false;
    private boolean lastHitWasWhiff = false;
    private float nextCooldownTarget = 0.95f;
    private int lastSlot = -1;
    private long swapReadyAtMs = 0L;
    private float prevYaw = 0f, prevPitch = 0f;
    private boolean hasPrevRot = false;

    public TriggerBot() {
        super("TriggerBot", Category.COMBAT);
    }

    @Override
    public void onDisable() {
        currentTarget = null;
        pendingWhiff = false;
        lastHitWasWhiff = false;
        hasPrevRot = false;
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.gameMode == null || !mc.player.isAlive()) return;
        long now = System.currentTimeMillis();

        float curYaw = mc.player.getYRot(), curPitch = mc.player.getXRot();
        double turnSpeed = hasPrevRot ? Math.hypot(RotationUtil.wrapDegrees(curYaw - prevYaw), curPitch - prevPitch) : 0.0;
        prevYaw = curYaw; prevPitch = curPitch; hasPrevRot = true;

        int slot = mc.player.getInventory().getSelectedSlot();
        if (slot != lastSlot) {
            lastSlot = slot;
            swapReadyAtMs = now + rollReactionDelay();
            rollNextCooldown();
        }

        if (mc.screen != null || ShieldBreaker.isBusy()) return;
        if (pauseOnUse.get() && mc.player.isUsingItem()) return;
        if (holdClick.get() && !mc.options.keyAttack.isDown()) return;
        if (weaponOnly.get() && !RotationUtil.isHoldingWeapon(mc)) return;
        if (now < swapReadyAtMs) return;

        LivingEntity aimed = getValidCrosshairTarget();

        if (aimed == null) {
            if (postExitWhiff.get() && pendingWhiff && currentTarget != null && !lastHitWasWhiff) {
                long whiffWindow = 75L + PingUtil.getActionBufferMs();
                if (now >= acquireReadyAtMs && now - lastTargetSeenMs <= whiffWindow && turnSpeed <= maxTurn.get() * 1.15) {
                    if (isChargeReady() && RotationUtil.nextDouble() < 0.38) {
                        doEmptySwing();
                        lastHitWasWhiff = true;
                    }
                }
            }
            if (now - lastTargetSeenMs > 90L + PingUtil.getActionBufferMs()) {
                currentTarget = null;
                pendingWhiff = false;
            }
            return;
        }

        lastTargetSeenMs = now;

        if (aimed != currentTarget) {
            currentTarget = aimed;
            acquireReadyAtMs = now + rollReactionDelay();
            pendingWhiff = true;
            rollNextCooldown();
            return;
        }

        if (now < acquireReadyAtMs || turnSpeed > maxTurn.get() || !isChargeReady()) return;

        if (aimed.isBlocking()) {
            String sm = shieldMode.get();
            if (sm.equals("Pause")) return;
            if (sm.equals("AxeOnly") && !isHoldingAxe()) return;
        }

        // Uses deltaMovement.y because client fallDistance stays 0 in 1.21.4+ multiplayer
        if (critsOnly.get()) {
            boolean falling = mc.player.getDeltaMovement().y < -0.04
                    && !mc.player.onGround()
                    && !mc.player.onClimbable()
                    && !mc.player.isInWater();
            if (!falling) return;
        }

        boolean inInner = RotationUtil.rayHitsInnerBox(mc, aimed, innerBox.get(), range.get());
        double missRoll = missChance.get() / 100.0;
        if (!inInner) {
            if (RotationUtil.nextDouble() < Math.max(0.45, missRoll * 2.0)) {
                if (!lastHitWasWhiff && RotationUtil.nextDouble() < 0.25) {
                    doEmptySwing();
                    lastHitWasWhiff = true;
                }
                rollNextCooldown();
                return;
            }
        } else if (!lastHitWasWhiff && missRoll > 0.0 && RotationUtil.nextDouble() < missRoll) {
            doEmptySwing();
            lastHitWasWhiff = true;
            rollNextCooldown();
            return;
        }

        mc.gameMode.attack(mc.player, aimed);
        mc.player.swing(InteractionHand.MAIN_HAND);
        pendingWhiff = false;
        lastHitWasWhiff = false;
        rollNextCooldown();

        if (RotationUtil.nextDouble() < 0.22) {
            acquireReadyAtMs = now + RotationUtil.sampleRangeMs(reactMin.get() * 0.5, reactMax.get() * 0.65);
        }
    }

    private long rollReactionDelay() {
        double lo = reactMin.get(), hi = reactMax.get();
        if (outlierPct.get() > 0 && RotationUtil.nextDouble() < (outlierPct.get() / 100.0)) {
            double baseHi = Math.max(lo, hi);
            return RotationUtil.sampleRangeMs(baseHi + 25.0, baseHi + 85.0);
        }
        return RotationUtil.sampleRangeMs(lo, hi);
    }

    private LivingEntity getValidCrosshairTarget() {
        if (!(mc.hitResult instanceof EntityHitResult ehr)) return null;
        Entity e = ehr.getEntity();
        if (!(e instanceof LivingEntity le) || le == mc.player || !le.isAlive()) return null;
        if (playersOnly.get() && !(le instanceof Player)) return null;
        if (FriendManager.isFriend(le)) return null;
        if (le.isSpectator()) return null;
        if (mc.player.distanceTo(le) > range.get() + 0.35) return null;
        return le;
    }

    private boolean isHoldingAxe() {
        return mc.player != null && mc.player.getMainHandItem().getItem() instanceof AxeItem;
    }

    private boolean isChargeReady() {
        return mc.player.getAttackStrengthScale(0.5f) >= nextCooldownTarget;
    }

    private void doEmptySwing() {
        mc.player.swing(InteractionHand.MAIN_HAND);
        mc.player.resetAttackStrengthTicker();
    }

    private void rollNextCooldown() {
        double base = cooldown.get();
        if (weaponAware.get() && mc.player != null) {
            Item item = mc.player.getMainHandItem().getItem();
            if (item instanceof AxeItem || item instanceof MaceItem) {
                base = Math.max(base, 0.96);
            }
        }
        double jitter = Math.abs(RotationUtil.nextGaussian()) * 0.04;
        nextCooldownTarget = (float) Math.max(base, Math.min(1.0, base + jitter));
    }
}
