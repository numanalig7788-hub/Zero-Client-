package com.example.zeroclient.util;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class Notifications {
    public record Toast(String text, int accent, long createdMs, long durationMs) {}

    private static final List<Toast> list = new ArrayList<>();

    public static void push(String text, int accent) {
        push(text, accent, 2000L);
    }

    public static void push(String text, int accent, long durationMs) {
        synchronized (list) {
            list.add(new Toast(text, accent, System.currentTimeMillis(), durationMs));
            while (list.size() > 3) list.remove(0);
        }
    }

    public static List<Toast> getActive() {
        long now = System.currentTimeMillis();
        synchronized (list) {
            Iterator<Toast> it = list.iterator();
            while (it.hasNext()) {
                Toast t = it.next();
                if (now - t.createdMs() > t.durationMs()) it.remove();
            }
            return new ArrayList<>(list);
        }
    }
}
