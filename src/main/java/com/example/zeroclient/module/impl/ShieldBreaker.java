package com.example.zeroclient.module.impl;

import com.example.zeroclient.module.Category;
import com.example.zeroclient.module.Module;
import com.example.zeroclient.module.ModuleManager;
import com.example.zeroclient.setting.BooleanSetting;
import com.example.zeroclient.setting.NumberSetting;
import com.example.zeroclient.util.FriendManager;
import com.example.zeroclient.util.RotationUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.phys.EntityHitResult;

public class ShieldBreaker extends Module {
    private enum State { IDLE, WAIT_HIT, WAIT_BACK }

    private final NumberSetting reactMin = addSetting(new NumberSetting("React Min", 80, 30, 200, 5));
    private final NumberSetting reactMax = addSetting(new NumberSetting("React Max", 120, 30, 250, 5));
    private final NumberSetting backMin = addSetting(new NumberSetting("Back Min", 110, 40, 250, 10));
    private final NumberSetting backMax = addSetting(new NumberSetting("Back Max", 170, 40, 300, 10));
    private final NumberSetting range = addSetting(new NumberSetting("Range", 3.0, 2.5, 3.0, 0.05));
    private final BooleanSetting autoTrigger = addSetting(new BooleanSetting("Auto Break", true));
    private final BooleanSetting playersOnly = addSetting(new BooleanSetting("Players Only", true));

    private State state = State.IDLE;
    private int savedSlot = -1;
    private long nextActionMs = 0L;

    public ShieldBreaker() {
        super("ShieldBreaker", Category.COMBAT);
    }

    public static boolean isBusy() {
        ShieldBreaker mod = ModuleManager.SHIELD_BREAKER;
        return mod != null && mod.isEnabled() && mod.state != State.IDLE;
    }

    @Override
    public void onDisable() {
        restoreSlot();
        state = State.IDLE;
    }

    public static void onManualAttack(Entity target) {
        ShieldBreaker mod = ModuleManager.SHIELD_BREAKER;
        if (mod == null || !mod.isEnabled() || mod.state != State.IDLE) return;
        mod.tryStartBreak(target);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.gameMode == null || !mc.player.isAlive()) return;
        if (mc.screen != null || mc.player.isUsingItem()) {
            if (state != State.IDLE) { restoreSlot(); state = State.IDLE; }
            return;
        }

        long now = System.currentTimeMillis();

        switch (state) {
            case IDLE -> {
                if (autoTrigger.get() && mc.hitResult instanceof EntityHitResult ehr) {
                    tryStartBreak(ehr.getEntity());
                }
            }
            case WAIT_HIT -> {
                if (now < nextActionMs) return;
                if (mc.hitResult instanceof EntityHitResult ehr && isBlockingTarget(ehr.getEntity())) {
                    if (mc.player.getMainHandItem().getItem() instanceof AxeItem) {
                        mc.gameMode.attack(mc.player, ehr.getEntity());
                        mc.player.swing(InteractionHand.MAIN_HAND);
                    }
                }
                state = State.WAIT_BACK;
                nextActionMs = now + RotationUtil.sampleRangeMs(backMin.get(), backMax.get());
            }
            case WAIT_BACK -> {
                if (now >= nextActionMs) {
                    restoreSlot();
                    state = State.IDLE;
                }
            }
        }
    }

    private void tryStartBreak(Entity target) {
        if (mc.player == null || !isBlockingTarget(target)) return;
        if (mc.player.getMainHandItem().getItem() instanceof AxeItem) return;
        int axeSlot = findHotbarAxe();
        if (axeSlot == -1) return;

        savedSlot = mc.player.getInventory().getSelectedSlot();
        mc.player.getInventory().setSelectedSlot(axeSlot);
        state = State.WAIT_HIT;
        nextActionMs = System.currentTimeMillis() + RotationUtil.sampleRangeMs(reactMin.get(), reactMax.get());
    }

    private boolean isBlockingTarget(Entity e) {
        if (!(e instanceof LivingEntity le) || le == mc.player || !le.isAlive()) return false;
        if (playersOnly.get() && !(le instanceof Player)) return false;
        if (FriendManager.isFriend(le)) return false;
        if (mc.player.distanceTo(le) > range.get()) return false;
        return le.isBlocking();
    }

    private int findHotbarAxe() {
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getItem(i).getItem() instanceof AxeItem) return i;
        }
        return -1;
    }

    private void restoreSlot() {
        if (savedSlot >= 0 && savedSlot < 9 && mc.player != null) {
            mc.player.getInventory().setSelectedSlot(savedSlot);
        }
        savedSlot = -1;
    }
}
