package com.example.zeroclient.ui;

import com.example.zeroclient.ZeroClient;
import com.example.zeroclient.module.Module;
import com.example.zeroclient.module.ModuleManager;
import com.example.zeroclient.module.impl.HudModule;
import com.example.zeroclient.util.Notifications;
import com.example.zeroclient.util.TpsTracker;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class HudRenderer {
    public static final int BG = 0xAA121216;
    public static final int TEXT = 0xFFECECF2;
    public static final int DIM = 0xFF9A9AA6;

    public static void init() {
        HudElementRegistry.addLast(
            Identifier.fromNamespaceAndPath(ZeroClient.MOD_ID, "hud"),
            HudRenderer::render
        );
    }

    private static void render(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.screen == null) { if (ModuleManager.AIM_HELPER != null) ModuleManager.AIM_HELPER.onRenderFrame(); if (ModuleManager.AIM_ASSIST != null) ModuleManager.AIM_ASSIST.onRenderFrame(); }
        if (mc.player == null || mc.options.hideGui || mc.screen instanceof HudEditorScreen) return;
        renderElements(g, mc, false);
    }

    public static void renderElements(GuiGraphics g, Minecraft mc, boolean preview) {
        HudModule hud = ModuleManager.HUD;
        if (!preview && (hud == null || !hud.isEnabled())) return;

        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        int accent = hud == null ? 0xFF00C896 : hud.getAccentColor();

        String info = buildInfo(mc, hud, preview);
        if (!info.isEmpty()) {
            int ix = (int) (HudLayout.infoX * w);
            int iy = (int) (HudLayout.infoY * h);
            drawPill(g, mc, info, ix, iy, accent, true);
        }

        String coords = buildCoords(mc, hud, preview);
        if (!coords.isEmpty()) {
            int cx = (int) (HudLayout.coordsX * w);
            int cy = (int) (HudLayout.coordsY * h);
            drawPill(g, mc, coords, cx, cy, accent, false);
        }

        if (preview || (hud != null && hud.arrayList.get())) {
            List<String> names = getArrayNames(mc, preview);
            int rx = (int) (HudLayout.arrayRightX * w);
            int ay = (int) (HudLayout.arrayY * h);
            for (String name : names) {
                int tw = mc.font.width(name);
                int lx = rx - tw - 7;
                g.fill(lx, ay, rx, ay + 11, BG);
                g.fill(rx - 2, ay, rx, ay + 11, accent);
                g.drawString(mc.font, name, lx + 3, ay + 2, TEXT, false);
                ay += 12;
            }
        }

        if (preview) {
            String sample = "Notification Toast";
            int tw = mc.font.width(sample) + 12;
            int tx = (w - tw) / 2;
            int ty = (int) (HudLayout.toastY * h);
            g.fill(tx, ty, tx + tw, ty + 12, BG);
            g.fill(tx, ty, tx + 2, ty + 12, accent);
            g.drawString(mc.font, sample, tx + 6, ty + 2, TEXT, false);
        } else if (hud != null && hud.toasts.get()) {
            List<Notifications.Toast> toasts = Notifications.getActive();
            int ty = (int) (HudLayout.toastY * h);
            for (int i = toasts.size() - 1; i >= 0; i--) {
                Notifications.Toast t = toasts.get(i);
                int tw = mc.font.width(t.text()) + 12;
                int tx = (w - tw) / 2;
                g.fill(tx, ty, tx + tw, ty + 12, BG);
                g.fill(tx, ty, tx + 2, ty + 12, t.accent());
                g.drawString(mc.font, t.text(), tx + 6, ty + 2, TEXT, false);
                ty -= 14;
            }
        }
    }

    public static String buildInfo(Minecraft mc, HudModule hud, boolean preview) {
        if (preview && hud == null) return "ZERO v1 | 60 FPS | 20ms | 20.0 TPS";
        StringBuilder sb = new StringBuilder();
        if (hud.watermark.get()) sb.append("ZERO v1");
        if (hud.fps.get()) appendSep(sb, mc.getFps() + " FPS");
        if (hud.ping.get()) appendSep(sb, getPing(mc) + "ms");
        if (hud.tps.get()) appendSep(sb, TpsTracker.getTps() + " TPS");
        return preview && sb.length() == 0 ? "ZERO v1 | Info" : sb.toString();
    }

    public static String buildCoords(Minecraft mc, HudModule hud, boolean preview) {
        if (mc.player == null) return preview ? "0, 64, 0 [N 0, 0] | N" : "";
        StringBuilder sb = new StringBuilder();
        if (hud.coords.get()) {
            int px = (int) Math.floor(mc.player.getX());
            int py = (int) Math.floor(mc.player.getY());
            int pz = (int) Math.floor(mc.player.getZ());
            sb.append(px).append(", ").append(py).append(", ").append(pz);
            if (hud.netherCoords.get()) {
                boolean inNether = mc.level != null && mc.level.dimension() == Level.NETHER;
                int ox = inNether ? px * 8 : px / 8;
                int oz = inNether ? pz * 8 : pz / 8;
                sb.append(inNether ? " [OW " : " [N ").append(ox).append(", ").append(oz).append("]");
            }
        }
        if (hud.facing.get()) appendSep(sb, shortDir(mc));
        return preview && sb.length() == 0 ? "Coords Pill" : sb.toString();
    }

    public static List<String> getArrayNames(Minecraft mc, boolean preview) {
        List<String> names = new ArrayList<>();
        for (Module m : ModuleManager.getEnabled()) {
            if (!m.getName().equals("HUD")) names.add(m.getName());
        }
        if (preview && names.isEmpty()) {
            names.add("Fullbright");
            names.add("AutoSprint");
        }
        names.sort(Comparator.comparingInt((String s) -> mc.font.width(s)).reversed());
        return names;
    }

    private static void drawPill(GuiGraphics g, Minecraft mc, String text, int x, int y, int accent, boolean bar) {
        int tw = mc.font.width(text);
        int padL = bar ? 6 : 4;
        g.fill(x, y, x + tw + padL + 4, y + 12, BG);
        if (bar) g.fill(x, y, x + 2, y + 12, accent);
        g.drawString(mc.font, text, x + padL, y + 2, bar ? TEXT : DIM, false);
    }

    private static void appendSep(StringBuilder sb, String part) {
        if (sb.length() > 0) sb.append(" | ");
        sb.append(part);
    }

    private static int getPing(Minecraft mc) {
        if (mc.getConnection() == null || mc.player == null) return 0;
        PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
        return info == null ? 0 : info.getLatency();
    }

    private static String shortDir(Minecraft mc) {
        return switch (mc.player.getDirection()) {
            case NORTH -> "N";
            case SOUTH -> "S";
            case EAST -> "E";
            case WEST -> "W";
            default -> "?";
        };
    }
}
