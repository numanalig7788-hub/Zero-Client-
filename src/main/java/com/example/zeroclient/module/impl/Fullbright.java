package com.example.zeroclient.module.impl;

import com.example.zeroclient.module.Category;
import com.example.zeroclient.module.Module;

public class Fullbright extends Module {
    private double oldGamma = 1.0;

    public Fullbright() {
        super("Fullbright", Category.RENDER);
    }

    @Override
    public void onEnable() {
        if (mc.options != null) {
            oldGamma = mc.options.gamma().get();
        }
    }

    @Override
    public void onDisable() {
        if (mc.options != null) {
            mc.options.gamma().set(oldGamma);
        }
    }

    @Override
    public void onTick() {
        if (mc.options != null) {
            mc.options.gamma().set(1.0);
        }
    }
}
