package com.example.zeroclient.module.impl;

import com.example.zeroclient.module.Category;
import com.example.zeroclient.module.Module;
import com.example.zeroclient.setting.BooleanSetting;
import com.example.zeroclient.setting.NumberSetting;
import com.example.zeroclient.util.RotationUtil;

public class JumpReset extends Module {
    private final NumberSetting chance = addSetting(new NumberSetting("Chance %", 55, 5, 100, 5));
    private final NumberSetting reactMin = addSetting(new NumberSetting("React Min", 75, 20, 180, 5));
    private final NumberSetting reactMax = addSetting(new NumberSetting("React Max", 120, 20, 220, 5));
    private final BooleanSetting onlyMoving = addSetting(new BooleanSetting("Only Moving", false));

    private int prevHurtTime = 0;
    private long jumpAtMs = -1L;

    public JumpReset() {
        super("JumpReset", Category.COMBAT);
    }

    @Override
    public void onDisable() {
        prevHurtTime = 0;
        jumpAtMs = -1L;
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || !mc.player.isAlive()) return;

        int ht = mc.player.hurtTime;
        long now = System.currentTimeMillis();

        if (ht > prevHurtTime && mc.screen == null) {
            boolean movingOk = !onlyMoving.get() || mc.player.zza > 0.05f || mc.player.xxa != 0.0f;
            if (movingOk && mc.player.onGround() && !mc.player.isInWater() && !mc.player.isInLava()) {
                if (RotationUtil.nextDouble() <= chance.get() / 100.0) {
                    jumpAtMs = now + RotationUtil.sampleRangeMs(reactMin.get(), reactMax.get());
                }
            }
        }
        prevHurtTime = ht;

        if (jumpAtMs != -1L && now >= jumpAtMs) {
            if (mc.screen == null && mc.player.onGround() && !mc.player.isInWater() && !mc.player.isInLava()) {
                mc.player.jumpFromGround();
            }
            jumpAtMs = -1L;
        }
    }
}
