package com.example.zeroclient.config;

import com.example.zeroclient.module.Module;
import com.example.zeroclient.module.ModuleManager;
import com.example.zeroclient.setting.BooleanSetting;
import com.example.zeroclient.setting.ModeSetting;
import com.example.zeroclient.setting.NumberSetting;
import com.example.zeroclient.setting.Setting;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_FILE = FabricLoader.getInstance()
            .getConfigDir().resolve("zero-client.json");

    public static void save() {
        try {
            JsonObject root = new JsonObject();
            JsonObject mods = new JsonObject();

            for (Module m : ModuleManager.getModules()) {
                JsonObject obj = new JsonObject();
                obj.addProperty("enabled", m.isEnabled());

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
            Files.createDirectories(CONFIG_FILE.getParent());
            Files.writeString(CONFIG_FILE, GSON.toJson(root));
        } catch (Exception ignored) {
        }
    }

    public static void load() {
        try {
            if (!Files.exists(CONFIG_FILE)) return;
            JsonObject root = JsonParser.parseString(Files.readString(CONFIG_FILE)).getAsJsonObject();
            if (!root.has("modules")) return;

            JsonObject mods = root.getAsJsonObject("modules");
            for (Module m : ModuleManager.getModules()) {
                if (!mods.has(m.getName())) continue;
                JsonObject obj = mods.getAsJsonObject(m.getName());

                if (obj.has("enabled")) m.setEnabled(obj.get("enabled").getAsBoolean());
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
        } catch (Exception ignored) {
        }
    }
}
