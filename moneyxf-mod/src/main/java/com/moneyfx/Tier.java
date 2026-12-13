package com.moneyfx;

public enum Tier {
    FIREWORKS(1e6, 6f, "BIG PAYMENT!", 0xFFFFD54A),
    ROCKET(1e7, 6f, "TO THE MOON!", 0xFF5AD1FF),
    BLACK_HOLE(1e8, 7f, "MASSIVE PAYMENT!", 0xFFC58CFF),
    NUKE(1e9, 8f, "NUCLEAR PAYMENT!", 0xFFFF5A36);

    public final double min;
    public final float seconds;
    public final String title;
    public final int color;

    Tier(double min, float seconds, String title, int color) {
        this.min = min;
        this.seconds = seconds;
        this.title = title;
        this.color = color;
    }

    public static Tier of(double amount) {
        Tier best = null;
        for (Tier t : values()) if (amount >= t.min) best = t;
        return best;
    }
}
