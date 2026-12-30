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
    private static final int BG = 0xAA121216;
    private static final int TEXT = 0xFFECECF2;
    private static final int DIM = 0xFF9A9AA6;

    public static void init() {
        HudElementRegistry.addLast(
            Identifier.fromNamespaceAndPath(ZeroClient.MOD_ID, "hud"),
            HudRenderer::render
        );
    }

    private static void render(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        HudModule hud = ModuleManager.HUD;
        if (hud == null || !hud.isEnabled()) return;

        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        int accent = hud.getAccentColor();
        boolean mobile = hud.isMobile();

        // Build Info Line: ZERO v1 | FPS | Ping | TPS
        StringBuilder info = new StringBuilder();
        if (hud.watermark.get()) info.append("ZERO v1");
        if (hud.fps.get()) appendSep(info, mc.getFps() + " FPS");
        if (hud.ping.get()) appendSep(info, getPing(mc) + "ms");
        if (hud.tps.get()) appendSep(info, TpsTracker.getTps() + " TPS");

        if (info.length() > 0) {
            int ix = mobile ? (int) (w * 0.255) : 6;
            int iy = mobile ? Math.max(25, (int) (h * 0.098)) : 6;
            drawPill(g, mc, info.toString(), ix, iy, accent, true);
        }

        // Coords + Nether/Overworld 8:1 + Facing
        if (hud.coords.get() || hud.facing.get()) {
            StringBuilder c = new StringBuilder();
            if (hud.coords.get()) {
                int px = (int) Math.floor(mc.player.getX());
                int py = (int) Math.floor(mc.player.getY());
                int pz = (int) Math.floor(mc.player.getZ());
                c.append(px).append(", ").append(py).append(", ").append(pz);

                if (hud.netherCoords.get()) {
                    boolean inNether = mc.level != null && mc.level.dimension() == Level.NETHER;
                    int ox = inNether ? px * 8 : px / 8;
                    int oz = inNether ? pz * 8 : pz / 8;
                    c.append(inNether ? " [OW " : " [N ").append(ox).append(", ").append(oz).append("]");
                }
            }
            if (hud.facing.get()) {
                appendSep(c, shortDir(mc));
            }
            int cx = mobile ? (int) (w * 0.255) : 6;
            int cy = mobile ? Math.max(39, (int) (h * 0.098) + 14) : h - 18;
            drawPill(g, mc, c.toString(), cx, cy, accent, false);
        }

        // Sorted Active Modules ArrayList
        if (hud.arrayList.get()) {
            List<Module> active = new ArrayList<>();
            for (Module m : ModuleManager.getEnabled()) {
                if (!m.getName().equals("HUD")) active.add(m);
            }
            active.sort(Comparator.comparingInt((Module m) -> mc.font.width(m.getName())).reversed());

            int rightEdge = mobile ? w - Math.max(58, (int) (w * 0.115)) : w - 4;
            int ay = mobile ? 5 : 4;
            for (Module m : active) {
                String name = m.getName();
                int tw = mc.font.width(name);
                int lx = rightEdge - tw - 7;
                g.fill(lx, ay, rightEdge, ay + 11, BG);
                g.fill(rightEdge - 2, ay, rightEdge, ay + 11, accent);
                g.drawString(mc.font, name, lx + 3, ay + 2, TEXT, false);
                ay += 12;
            }
        }

        // Toggle / Config Toast Notifications
        if (hud.toasts.get()) {
            List<Notifications.Toast> toasts = Notifications.getActive();
            int ty = h - (mobile ? 56 : 52);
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
