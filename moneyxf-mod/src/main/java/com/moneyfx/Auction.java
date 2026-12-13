package com.moneyfx;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The auction rules, no Minecraft code. */
public final class Auction {
    public static final int SNIPE_SECONDS = 10;

    public record Bid(String name, double total, long order) {}

    private final Map<String, Bid> bids = new LinkedHashMap<>();
    private final long length;   // nanoseconds
    private long endsAt, count;
    private String lastBidder;

    public Auction(int seconds, long now) {
        length = seconds * 1_000_000_000L;
        endsAt = now + length;
    }

    public boolean over(long now) { return now >= endsAt; }

    public int secondsLeft(long now) {
        return (int) Math.ceil(Math.max(0, endsAt - now) / 1e9);
    }

    /** Adds to that player's total. Returns true if the timer was reset. */
    public boolean pay(String name, double amount, long now) {
        if (over(now)) return false;
        String key = name.toLowerCase(Locale.ROOT);
        Bid old = bids.get(key);
        bids.put(key, new Bid(name, amount + (old == null ? 0 : old.total()), ++count));
        lastBidder = key;
        if (endsAt - now > SNIPE_SECONDS * 1_000_000_000L) return false;
        endsAt = now + length;
        return true;
    }

    /** Highest total first. On a tie, whoever got there first. */
    public List<Bid> ranking() {
        List<Bid> list = new ArrayList<>(bids.values());
        list.sort(Comparator.comparingDouble(Bid::total).reversed().thenComparingLong(Bid::order));
        return list;
    }

    public Bid winner(boolean lastPayerWins) {
        if (bids.isEmpty()) return null;
        return lastPayerWins ? bids.get(lastBidder) : ranking().get(0);
    }
}
