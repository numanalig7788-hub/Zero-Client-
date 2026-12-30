package com.example.zeroclient.module.impl;

import com.example.zeroclient.module.Category;
import com.example.zeroclient.module.Module;
import com.example.zeroclient.module.ModuleManager;
import com.example.zeroclient.setting.BooleanSetting;
import com.example.zeroclient.setting.NumberSetting;
import com.example.zeroclient.util.PingUtil;
import com.example.zeroclient.util.RotationUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class SprintReset extends Module {
    private final NumberSetting chance = addSetting(new NumberSetting("Chance %", 85, 10, 100, 5));
    private final NumberSetting holdMin = addSetting(new NumberSetting("Hold Min", 1, 1, 4, 1));
    private final NumberSetting holdMax = addSetting(new NumberSetting("Hold Max", 2, 1, 5, 1));
    private final BooleanSetting pingSync = addSetting(new BooleanSetting("Ping Sync", true));
    private final BooleanSetting playersOnly = addSetting(new BooleanSetting("Players Only", true));

    private int dropTicks = 0;

    public SprintReset() {
        super("SprintReset", Category.COMBAT);
    }

    @Override
    public void onDisable() {
        dropTicks = 0;
    }

    public static void onAttack(Entity target) {
        SprintReset mod = ModuleManager.SPRINT_RESET;
        if (mod == null || !mod.isEnabled() || mc.player == null) return;
        if (mod.playersOnly.get() && !(target instanceof Player)) return;
        if (!mc.player.isSprinting()) return;
        if (RotationUtil.nextDouble() > mod.chance.get() / 100.0) return;

        int lo = (int) Math.round(Math.min(mod.holdMin.get(), mod.holdMax.get()));
        int hi = (int) Math.round(Math.max(mod.holdMin.get(), mod.holdMax.get()));
        int ticks = lo + (hi > lo ? (int) Math.floor(RotationUtil.nextDouble() * (hi - lo + 1)) : 0);

        if (mod.pingSync.get() && PingUtil.getEffectivePingMs() >= 140 && RotationUtil.nextDouble() < 0.4) {
            ticks = Math.min(5, ticks + 1);
        }
        mod.dropTicks = Math.max(1, ticks);
    }

    @Override
    public void onTick() {
        if (mc.player == null || !mc.player.isAlive()) return;
        if (dropTicks > 0) {
            mc.player.setSprinting(false);
            dropTicks--;
            if (dropTicks == 0) {
                boolean canSprint = !mc.player.isShiftKeyDown()
                        && !mc.player.isUsingItem()
                        && mc.player.getFoodData().getFoodLevel() > 6
                        && (mc.options.keyUp.isDown() || mc.player.zza > 0.1f);
                if (canSprint) mc.player.setSprinting(true);
            }
        }
    }
}
