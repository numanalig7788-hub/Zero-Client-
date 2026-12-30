package com.example.zeroclient.setting;

public class ModeSetting extends Setting {
    private final String[] modes;
    private int index;

    public ModeSetting(String name, String defaultMode, String... modes) {
        super(name);
        this.modes = modes;
        this.index = 0;
        set(defaultMode);
    }

    public String get() { return modes[index]; }
    public String[] getModes() { return modes; }

    public void set(String mode) {
        for (int i = 0; i < modes.length; i++) {
            if (modes[i].equalsIgnoreCase(mode)) {
                index = i;
                return;
            }
        }
    }

    public void cycle() {
        index = (index + 1) % modes.length;
    }
}
