package com.example.zeroclient.module;

import com.example.zeroclient.module.impl.AimAssist;
import com.example.zeroclient.module.impl.AimHelper;
import com.example.zeroclient.module.impl.Fullbright;
import com.example.zeroclient.module.impl.HudModule;
import com.example.zeroclient.module.impl.JumpReset;
import com.example.zeroclient.module.impl.PingModule;
import com.example.zeroclient.module.impl.PracticeDummy;
import com.example.zeroclient.module.impl.ShieldBreaker;
import com.example.zeroclient.module.impl.SprintReset;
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
    public static AimHelper AIM_HELPER;
    public static SprintReset SPRINT_RESET;
    public static ShieldBreaker SHIELD_BREAKER;
    public static PracticeDummy PRACTICE_DUMMY;

    public static void init() {
        modules.clear();
        HUD = new HudModule();
        PING = new PingModule();
        AIM_ASSIST = new AimAssist();
        AIM_HELPER = new AimHelper();
        SPRINT_RESET = new SprintReset();
        SHIELD_BREAKER = new ShieldBreaker();
        PRACTICE_DUMMY = new PracticeDummy();

        modules.add(AIM_ASSIST);
        modules.add(AIM_HELPER);
        modules.add(new TriggerBot());
        modules.add(SPRINT_RESET);
        modules.add(new JumpReset());
        modules.add(SHIELD_BREAKER);

        modules.add(HUD);
        modules.add(new Fullbright());
        modules.add(PING);
        modules.add(PRACTICE_DUMMY);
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
