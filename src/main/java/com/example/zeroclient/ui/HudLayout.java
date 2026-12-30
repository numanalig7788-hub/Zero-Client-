package com.example.zeroclient.ui;

public class HudLayout {
    public static double infoX = 0.255, infoY = 0.098;
    public static double coordsX = 0.255, coordsY = 0.150;
    public static double arrayRightX = 0.885, arrayY = 0.019;
    public static double toastY = 0.793;

    public static void resetMobile() {
        infoX = 0.255; infoY = 0.098;
        coordsX = 0.255; coordsY = 0.150;
        arrayRightX = 0.885; arrayY = 0.019;
        toastY = 0.793;
    }

    public static void resetPC() {
        infoX = 0.010; infoY = 0.015;
        coordsX = 0.010; coordsY = 0.920;
        arrayRightX = 0.990; arrayY = 0.015;
        toastY = 0.800;
    }

    public static double clamp(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }
}
