package com.example.zeroclient.module;

import com.example.zeroclient.config.ConfigManager;
import com.example.zeroclient.setting.Setting;
import com.example.zeroclient.util.Notifications;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;

import java.util.ArrayList;
import java.util.List;

public abstract class Module {
    protected static final Minecraft mc = Minecraft.getInstance();

    private final String name;
    private final Category category;
    private boolean enabled;
    private int keybind = -1;
    private final List<Setting> settings = new ArrayList<>();

    public Module(String name, Category category) {
        this.name = name;
        this.category = category;
    }

    protected <T extends Setting> T addSetting(T setting) {
        settings.add(setting);
        return setting;
    }

    public List<Setting> getSettings() { return settings; }
    public boolean hasSettings() { return !settings.isEmpty(); }
    public String getName() { return name; }
    public Category getCategory() { return category; }
    public boolean isEnabled() { return enabled; }
    public int getKeybind() { return keybind; }
    public void setKeybind(int keybind) { this.keybind = keybind; }

    public void toggle() { setEnabled(!enabled); }

    public void setEnabled(boolean state) {
        if (this.enabled == state) return;
        this.enabled = state;
        if (state) onEnable();
        else onDisable();

        if (!ConfigManager.isLoading && mc != null && mc.player != null && !name.equals("HUD")) {
            int acc = ModuleManager.HUD == null ? 0xFF00C896 : ModuleManager.HUD.getAccentColor();
            Notifications.push(name + (state ? " ON" : " OFF"), state ? acc : 0xFF888894);
        }
    }

    public void onEnable() {}
    public void onDisable() {}
    public void onTick() {}
    public boolean onSendPacket(Packet<?> packet) { return false; }
    public boolean onReceivePacket(Packet<?> packet) { return false; }
}
