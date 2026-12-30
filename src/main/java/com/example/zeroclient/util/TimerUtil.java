package com.example.zeroclient.util;

public class TimerUtil {
    private long lastMs = System.currentTimeMillis();

    public boolean hasPassed(long ms) {
        return System.currentTimeMillis() - lastMs >= ms;
    }

    public void reset() {
        lastMs = System.currentTimeMillis();
    }

    public long elapsed() {
        return System.currentTimeMillis() - lastMs;
    }
}
