package com.moneyfx;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** Decides which animations are on screen. First come, first served. */
public final class Shows {
    private static final int MAX_AT_ONCE = 3, MAX_WAITING = 20;

    public static final class Show {
        public final Tier tier;
        public final String name;
        public final double amount;
        public long start;
        public int slot;        // which banner line, so names don't overlap
        public int soundStep;

        Show(Tier tier, String name, double amount) {
            this.tier = tier;
            this.name = name;
            this.amount = amount;
        }

        public float time(long now) { return (now - start) / 1e9f; }
    }

    private final ArrayDeque<Show> waiting = new ArrayDeque<>();
    private final List<Show> active = new ArrayList<>();

    public void add(Tier tier, String name, double amount) {
        if (waiting.size() < MAX_WAITING) waiting.add(new Show(tier, name, amount));
    }

    public List<Show> update(long now, boolean sameTime) {
        active.removeIf(s -> s.time(now) >= s.tier.seconds);
        int limit = sameTime ? MAX_AT_ONCE : 1;
        while (active.size() < limit && !waiting.isEmpty()) {
            Show s = waiting.poll();
            s.start = now;
            s.slot = freeSlot();
            active.add(s);
        }
        return active;
    }

    private int freeSlot() {
        int slot = 0;
        while (taken(slot)) slot++;
        return slot;
    }

    private boolean taken(int slot) {
        for (Show s : active) if (s.slot == slot) return true;
        return false;
    }

    public void clear() {
        waiting.clear();
        active.clear();
    }
}
