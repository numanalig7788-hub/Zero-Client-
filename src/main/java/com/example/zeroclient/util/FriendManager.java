package com.example.zeroclient.util;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class FriendManager {
    private static final Set<String> friends = new LinkedHashSet<>();

    public static boolean add(String name) {
        if (name == null || name.isBlank()) return false;
        return friends.add(name.trim().toLowerCase());
    }

    public static boolean remove(String name) {
        if (name == null) return false;
        return friends.remove(name.trim().toLowerCase());
    }

    public static void clear() {
        friends.clear();
    }

    public static void setAll(List<String> list) {
        friends.clear();
        for (String s : list) add(s);
    }

    public static List<String> getAll() {
        return new ArrayList<>(friends);
    }

    public static boolean isFriend(Entity e) {
        if (!(e instanceof Player p)) return false;
        return friends.contains(p.getName().getString().toLowerCase());
    }
}
