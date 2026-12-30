package com.example.zeroclient.module.impl;

import com.example.zeroclient.module.Category;
import com.example.zeroclient.module.Module;
import com.example.zeroclient.setting.BooleanSetting;
import com.example.zeroclient.setting.NumberSetting;

public class Fullbright extends Module {
    private final NumberSetting level = addSetting(new NumberSetting("Brightness", 1.0, 0.2, 1.0, 0.1));
    private final BooleanSetting restore = addSetting(new BooleanSetting("Restore On Off", true));
    private double oldGamma = 1.0;

    public Fullbright() {
        super("Fullbright", Category.RENDER);
    }

    @Override
    public void onEnable() {
        if (mc.options != null) oldGamma = mc.options.gamma().get();
    }

    @Override
    public void onDisable() {
        if (restore.get() && mc.options != null) mc.options.gamma().set(oldGamma);
    }

    @Override
    public void onTick() {
        if (mc.options != null) mc.options.gamma().set(level.get());
    }
}
