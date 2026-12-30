package com.example.zeroclient.command;

import com.example.zeroclient.ZeroClient;
import com.example.zeroclient.config.ConfigManager;
import com.example.zeroclient.module.Module;
import com.example.zeroclient.module.ModuleManager;
import com.example.zeroclient.util.ChatUtil;
import com.example.zeroclient.util.FriendManager;
import com.example.zeroclient.util.Notifications;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class CommandManager {
    public static boolean handle(String message) {
        if (!message.startsWith(".") || message.length() < 2) return false;
        String[] parts = message.substring(1).trim().split("\\s+");
        if (parts.length == 0) return false;
        String cmd = parts[0].toLowerCase();

        switch (cmd) {
            case "help" -> {
                ChatUtil.send(".t <mod> - Toggle module");
                ChatUtil.send(".bind <mod> <key|none> - Set keybind");
                ChatUtil.send(".friend add|del|list|clear <name>");
                ChatUtil.send(".p <name> - Switch/load profile");
                ChatUtil.send(".save - Save current profile");
                ChatUtil.send(".hud - Open drag-and-drop HUD Editor");
                ChatUtil.send(".pos - Print Overworld/Nether coords");
            }
            case "t", "toggle" -> {
                if (parts.length < 2) { ChatUtil.send("Usage: .t <module>"); return true; }
                Module m = ModuleManager.getByName(parts[1]);
                if (m == null) { ChatUtil.send("Unknown module: " + parts[1]); return true; }
                m.toggle();
                ConfigManager.save();
                ChatUtil.send(m.getName() + " is now " + (m.isEnabled() ? "ON" : "OFF"));
            }
            case "friend", "f" -> {
                if (parts.length < 2) { ChatUtil.send("Usage: .friend add|del|list|clear <name>"); return true; }
                String sub = parts[1].toLowerCase();
                if (sub.equals("list")) {
                    List<String> all = FriendManager.getAll();
                    ChatUtil.send(all.isEmpty() ? "No friends added." : "Friends: " + String.join(", ", all));
                } else if (sub.equals("clear")) {
                    FriendManager.clear();
                    ConfigManager.save();
                    ChatUtil.send("Cleared friends list.");
                } else if ((sub.equals("add") || sub.equals("del") || sub.equals("remove")) && parts.length >= 3) {
                    if (sub.equals("add")) {
                        FriendManager.add(parts[2]);
                        ChatUtil.send("Added friend: " + parts[2]);
                    } else {
                        FriendManager.remove(parts[2]);
                        ChatUtil.send("Removed friend: " + parts[2]);
                    }
                    ConfigManager.save();
                } else {
                    ChatUtil.send("Usage: .friend add|del|list|clear <name>");
                }
            }
            case "bind" -> {
                if (parts.length < 3) { ChatUtil.send("Usage: .bind <module> <key|none>"); return true; }
                Module m = ModuleManager.getByName(parts[1]);
                if (m == null) { ChatUtil.send("Unknown module: " + parts[1]); return true; }
                int code = parseKey(parts[2]);
                if (code == -2) { ChatUtil.send("Unknown key: " + parts[2]); return true; }
                m.setKeybind(code);
                ConfigManager.save();
                ChatUtil.send(m.getName() + " bound to " + parts[2].toUpperCase());
            }
            case "p", "profile" -> {
                if (parts.length < 2) { ChatUtil.send("Active profile: " + ConfigManager.getProfile()); return true; }
                ConfigManager.save();
                ConfigManager.load(parts[1]);
                ConfigManager.save(parts[1]);
                Notifications.push("Profile: " + ConfigManager.getProfile(), 0xFF00C896);
                ChatUtil.send("Switched profile to " + ConfigManager.getProfile());
            }
            case "save" -> {
                ConfigManager.save();
                Notifications.push("Saved: " + ConfigManager.getProfile(), 0xFF00C896);
                ChatUtil.send("Saved profile " + ConfigManager.getProfile());
            }
            case "hud" -> ZeroClient.requestHudEditor();
            case "pos" -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player == null) return true;
                int x = (int) Math.floor(mc.player.getX());
                int y = (int) Math.floor(mc.player.getY());
                int z = (int) Math.floor(mc.player.getZ());
                boolean nether = mc.level != null && mc.level.dimension() == Level.NETHER;
                int ox = nether ? x * 8 : x / 8;
                int oz = nether ? z * 8 : z / 8;
                ChatUtil.send(x + ", " + y + ", " + z + (nether ? " [OW " : " [N ") + ox + ", " + oz + "]");
            }
            default -> ChatUtil.send("Unknown command. Type .help");
        }
        return true;
    }

    private static int parseKey(String k) {
        k = k.toLowerCase();
        if (k.equals("none") || k.equals("clear")) return -1;
        if (k.length() == 1) {
            char c = k.charAt(0);
            if (c >= 'a' && c <= 'z') return GLFW.GLFW_KEY_A + (c - 'a');
            if (c >= '0' && c <= '9') return GLFW.GLFW_KEY_0 + (c - '0');
        }
        return switch (k) {
            case "rshift" -> GLFW.GLFW_KEY_RIGHT_SHIFT;
            case "lshift" -> GLFW.GLFW_KEY_LEFT_SHIFT;
            case "rctrl" -> GLFW.GLFW_KEY_RIGHT_CONTROL;
            case "lctrl" -> GLFW.GLFW_KEY_LEFT_CONTROL;
            case "ralt" -> GLFW.GLFW_KEY_RIGHT_ALT;
            case "lalt" -> GLFW.GLFW_KEY_LEFT_ALT;
            case "space" -> GLFW.GLFW_KEY_SPACE;
            case "tab" -> GLFW.GLFW_KEY_TAB;
            default -> -2;
        };
    }
}
