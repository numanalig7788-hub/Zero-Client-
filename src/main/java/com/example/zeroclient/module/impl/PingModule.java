package com.example.zeroclient.module.impl;

import com.example.zeroclient.module.Category;
import com.example.zeroclient.module.Module;
import com.example.zeroclient.setting.ModeSetting;
import com.example.zeroclient.setting.NumberSetting;

public class PingModule extends Module {
    public final ModeSetting mode = addSetting(new ModeSetting("Mode", "Auto", "Auto", "Manual"));
    public final NumberSetting manualPing = addSetting(new NumberSetting("Manual ms", 150, 0, 400, 10));

    public PingModule() {
        super("PingSync", Category.MISC);
        setEnabled(true);
    }
}
