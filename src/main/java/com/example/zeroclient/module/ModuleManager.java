package com.example.zeroclient.module;

import com.example.zeroclient.module.impl.AimAssist;
import com.example.zeroclient.module.impl.Fullbright;
import com.example.zeroclient.module.impl.HudModule;
import com.example.zeroclient.module.impl.PingModule;
import com.example.zeroclient.module.impl.TriggerBot;
import com.example.zeroclient.util.PingUtil;
import com.example.zeroclient.util.TpsTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;

import java.util.ArrayList;
import java.util.List;

public class ModuleManager {
    private static final List<Module> modules = new ArrayList<>();
    public static HudModule HUD;
    public static PingModule PING;
    public static AimAssist AIM_ASSIST;

    public static void init() {
        modules.clear();
        HUD = new HudModule();
        PING = new PingModule();
        AIM_ASSIST = new AimAssist();

        modules.add(AIM_ASSIST);
        modules.add(new TriggerBot());
        modules.add(HUD);
        modules.add(new Fullbright());
        modules.add(PING);
    }

    public static List<Module> getModules() { return modules; }

    public static Module getByName(String name) {
        for (Module m : modules) {
            if (m.getName().equalsIgnoreCase(name)) return m;
        }
        return null;
    }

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
        PingUtil.tick(mc);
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
        TpsTracker.onPacket(packet);
        boolean cancel = false;
        for (Module m : modules) {
            if (m.isEnabled() && m.onReceivePacket(packet)) cancel = true;
        }
        return cancel;
    }
}
