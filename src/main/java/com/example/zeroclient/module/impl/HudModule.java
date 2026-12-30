package com.example.zeroclient.module.impl;

import com.example.zeroclient.module.Category;
import com.example.zeroclient.module.Module;
import com.example.zeroclient.setting.BooleanSetting;
import com.example.zeroclient.setting.ModeSetting;

public class HudModule extends Module {
    public final ModeSetting layout = addSetting(new ModeSetting("Layout", "Mobile", "Mobile", "PC"));
    public final ModeSetting accent = addSetting(new ModeSetting("Accent", "Emerald", "Emerald", "Ice", "Violet", "Crimson"));
    public final BooleanSetting watermark = addSetting(new BooleanSetting("Watermark", true));
    public final BooleanSetting arrayList = addSetting(new BooleanSetting("ArrayList", true));
    public final BooleanSetting fps = addSetting(new BooleanSetting("FPS", true));
    public final BooleanSetting ping = addSetting(new BooleanSetting("Ping", true));
    public final BooleanSetting tps = addSetting(new BooleanSetting("TPS", true));
    public final BooleanSetting coords = addSetting(new BooleanSetting("Coords", true));
    public final BooleanSetting netherCoords = addSetting(new BooleanSetting("Nether Coords", true));
    public final BooleanSetting facing = addSetting(new BooleanSetting("Facing", true));
    public final BooleanSetting toasts = addSetting(new BooleanSetting("Toasts", true));

    public HudModule() {
        super("HUD", Category.RENDER);
        setEnabled(true);
    }

    public int getAccentColor() {
        return switch (accent.get()) {
            case "Ice" -> 0xFF38BDF8;
            case "Violet" -> 0xFFA78BFA;
            case "Crimson" -> 0xFFF43F5E;
            default -> 0xFF00C896;
        };
    }

    public boolean isMobile() {
        return layout.get().equalsIgnoreCase("Mobile");
    }
}
