package com.example.zeroclient.module;

import com.example.zeroclient.module.impl.Fullbright;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;

import java.util.ArrayList;
import java.util.List;

public class ModuleManager {
    private static final List<Module> modules = new ArrayList<>();

    public static void init() {
        modules.clear();
        // Register new modules here:
        modules.add(new Fullbright());
    }

    public static List<Module> getModules() { return modules; }

    public static List<Module> getByCategory(Category category) {
        List<Module> list = new ArrayList<>();
        for (Module m : modules) {
            if (m.getCategory() == category) list.add(m);
        }
        return list;
    }

    public static List<Module> getEnabled() {
        List<Module> list = new ArrayList<>();
        for (Module m : modules) {
            if (m.isEnabled()) list.add(m);
        }
        return list;
    }

    public static void onTick(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        for (Module m : modules) {
            if (m.isEnabled()) m.onTick();
        }
    }

    public static boolean onSendPacket(Packet<?> packet) {
        boolean cancel = false;
        for (Module m : modules) {
            if (m.isEnabled() && m.onSendPacket(packet)) cancel = true;
        }
        return cancel;
    }

    public static boolean onReceivePacket(Packet<?> packet) {
        boolean cancel = false;
        for (Module m : modules) {
            if (m.isEnabled() && m.onReceivePacket(packet)) cancel = true;
        }
        return cancel;
    }
}
