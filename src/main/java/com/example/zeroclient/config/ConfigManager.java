package com.example.zeroclient.config;

import com.example.zeroclient.module.Module;
import com.example.zeroclient.module.ModuleManager;
import com.example.zeroclient.setting.BooleanSetting;
import com.example.zeroclient.setting.ModeSetting;
import com.example.zeroclient.setting.NumberSetting;
import com.example.zeroclient.setting.Setting;
import com.example.zeroclient.ui.HudLayout;
import com.example.zeroclient.util.FriendManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_DIR = FabricLoader.getInstance()
            .getConfigDir().resolve("zero-client");
    private static final String[] PRESETS = {"default", "pvp", "travel"};
    private static String currentProfile = "default";
    public static boolean isLoading = false;

    public static String getProfile() { return currentProfile; }

    public static String cycleProfile() {
        save(currentProfile);
        int idx = 0;
        for (int i = 0; i < PRESETS.length; i++) {
            if (PRESETS[i].equalsIgnoreCase(currentProfile)) {
                idx = (i + 1) % PRESETS.length;
                break;
            }
        }
        String next = PRESETS[idx];
        load(next);
        save(next);
        return next;
    }

    private static Path fileFor(String profile) {
        String safe = profile.toLowerCase().replaceAll("[^a-z0-9_-]", "");
        if (safe.isEmpty()) safe = "default";
        return CONFIG_DIR.resolve(safe + ".json");
    }

    public static void save() { save(currentProfile); }

    public static void save(String profile) {
        currentProfile = profile;
        try {
            JsonObject root = new JsonObject();
            JsonObject hud = new JsonObject();
            hud.addProperty("infoX", HudLayout.infoX);
            hud.addProperty("infoY", HudLayout.infoY);
            hud.addProperty("coordsX", HudLayout.coordsX);
            hud.addProperty("coordsY", HudLayout.coordsY);
            hud.addProperty("arrayRightX", HudLayout.arrayRightX);
            hud.addProperty("arrayY", HudLayout.arrayY);
            hud.addProperty("toastY", HudLayout.toastY);
            root.add("hudLayout", hud);

            JsonArray fr = new JsonArray();
            for (String f : FriendManager.getAll()) fr.add(f);
            root.add("friends", fr);

            JsonObject mods = new JsonObject();
            for (Module m : ModuleManager.getModules()) {
                JsonObject obj = new JsonObject();
                obj.addProperty("enabled", m.isEnabled());
                obj.addProperty("keybind", m.getKeybind());
                JsonObject sets = new JsonObject();
                for (Setting s : m.getSettings()) {
                    if (s instanceof BooleanSetting b) sets.addProperty(s.getName(), b.get());
                    else if (s instanceof NumberSetting n) sets.addProperty(s.getName(), n.get());
                    else if (s instanceof ModeSetting md) sets.addProperty(s.getName(), md.get());
                }
                obj.add("settings", sets);
                mods.add(m.getName(), obj);
            }
            root.add("modules", mods);
            Files.createDirectories(CONFIG_DIR);
            Files.writeString(fileFor(profile), GSON.toJson(root));
        } catch (Exception ignored) {
        }
    }

    public static void load() { load(currentProfile); }

    public static void load(String profile) {
        currentProfile = profile;
        isLoading = true;
        try {
            Path p = fileFor(profile);
            if (!Files.exists(p)) return;
            JsonObject root = JsonParser.parseString(Files.readString(p)).getAsJsonObject();

            if (root.has("hudLayout")) {
                JsonObject h = root.getAsJsonObject("hudLayout");
                if (h.has("infoX")) HudLayout.infoX = HudLayout.clamp(h.get("infoX").getAsDouble());
                if (h.has("infoY")) HudLayout.infoY = HudLayout.clamp(h.get("infoY").getAsDouble());
                if (h.has("coordsX")) HudLayout.coordsX = HudLayout.clamp(h.get("coordsX").getAsDouble());
                if (h.has("coordsY")) HudLayout.coordsY = HudLayout.clamp(h.get("coordsY").getAsDouble());
                if (h.has("arrayRightX")) HudLayout.arrayRightX = HudLayout.clamp(h.get("arrayRightX").getAsDouble());
                if (h.has("arrayY")) HudLayout.arrayY = HudLayout.clamp(h.get("arrayY").getAsDouble());
                if (h.has("toastY")) HudLayout.toastY = HudLayout.clamp(h.get("toastY").getAsDouble());
            }

            if (root.has("friends")) {
                List<String> fl = new ArrayList<>();
                for (JsonElement el : root.getAsJsonArray("friends")) fl.add(el.getAsString());
                FriendManager.setAll(fl);
            }

            if (root.has("modules")) {
                JsonObject mods = root.getAsJsonObject("modules");
                for (Module m : ModuleManager.getModules()) {
                    if (!mods.has(m.getName())) continue;
                    JsonObject obj = mods.getAsJsonObject(m.getName());
                    if (obj.has("enabled")) m.setEnabled(obj.get("enabled").getAsBoolean());
                    if (obj.has("keybind")) m.setKeybind(obj.get("keybind").getAsInt());
                    if (obj.has("settings")) {
                        JsonObject sets = obj.getAsJsonObject("settings");
                        for (Setting s : m.getSettings()) {
                            if (!sets.has(s.getName())) continue;
                            JsonElement el = sets.get(s.getName());
                            if (s instanceof BooleanSetting b) b.set(el.getAsBoolean());
                            else if (s instanceof NumberSetting n) n.set(el.getAsDouble());
                            else if (s instanceof ModeSetting md) md.set(el.getAsString());
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        } finally {
            isLoading = false;
        }
    }
}
