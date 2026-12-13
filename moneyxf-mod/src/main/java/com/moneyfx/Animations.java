package com.moneyfx;

import java.util.Random;

/** All drawing is plain rectangles and text, driven by t = seconds since start. */
public final class Animations {

    public static void draw(Canvas c, Tier tier, String name, double amount, float t, int slot) {
        switch (tier) {
            case FIREWORKS -> fireworks(c, t);
            case ROCKET -> rocket(c, t);
            case BLACK_HOLE -> blackHole(c, t);
            case NUKE -> nuke(c, t);
        }
        banner(c, tier, name, amount, t, slot);
    }

    private static void banner(Canvas c, Tier tier, String name, double amount, float t, int slot) {
        float a = clamp(t * 3) * clamp((tier.seconds - t) * 2);
        // the nuke keeps its text back until the flash is over
        if (tier == Tier.NUKE) a *= clamp((t - 2.6f) * 2);
        if (a < 0.05f) return;
        int cx = c.width() / 2, y = c.height() / 8 + slot * 46;
        c.text(tier.title, cx, y, 2.5f, alpha(tier.color, a));
        c.text(name + " paid you " + Payments.format(amount), cx, y + 28, 1.5f, alpha(0xFFFFFFFF, a));
    }

    // ---------- 1M ----------
    private static void fireworks(Canvas c, float t) {
        int[] colors = {0xFFFF4D6D, 0xFFFFD54A, 0xFF5AD1FF, 0xFF7CFF6B, 0xFFC58CFF, 0xFFFF9F40};
        int w = c.width(), h = c.height();
        float unit = h / 270f;
        c.rect(0, 0, w, h, alpha(0xFF050A24, 0.4f * clamp(t * 2) * clamp((6f - t) * 2)));
        for (int i = 0; i < 9; i++) {
            Random r = new Random(100 + i);
            float local = t - i * 0.5f;
            if (local < 0) continue;
            float x = w * (0.1f + 0.8f * r.nextFloat());
            float y = h * (0.2f + 0.35f * r.nextFloat());
            int color = colors[i % colors.length];
            if (local < 0.6f) {                       // shell going up
                float p = ease(local / 0.6f);
                float sy = h + (y - h) * p;
                for (int k = 0; k < 6; k++) dot(c, x, sy + k * 5 * unit, 2 * unit, alpha(color, 1 - k / 6f));
                continue;
            }
            float e = local - 0.6f;
            if (e > 1.6f) continue;
            float fade = 1 - e / 1.6f;
            for (int k = 0; k < 70; k++) {
                double ang = r.nextDouble() * Math.PI * 2;
                float speed = (25 + 70 * r.nextFloat()) * unit;
                for (int tail = 0; tail < 3; tail++) {
                    float te = Math.max(0, e - tail * 0.05f);
                    float d = speed * (1 - (float) Math.exp(-2.5f * te)) * 1.2f;
                    float px = x + (float) Math.cos(ang) * d;
                    float py = y + (float) Math.sin(ang) * d + 25 * unit * te * te;
                    dot(c, px, py, (2.5f - tail * 0.6f) * unit, alpha(color, fade * (1 - tail * 0.3f)));
                }
            }
        }
    }

    // ---------- 10M ----------
    private static void rocket(Canvas c, float t) {
        int w = c.width(), h = c.height();
        float unit = h / 270f;
        float fade = clamp(t * 2) * clamp((6f - t) * 2);
        c.rect(0, 0, w, h, alpha(0xFF050A24, 0.45f * fade));
        Random r = new Random(7);
        for (int i = 0; i < 90; i++) {                // stars streaming down
            float x = r.nextFloat() * w, speed = 30 + 180 * r.nextFloat();
            float y = (r.nextFloat() * h + speed * t * unit) % h;
            c.rect((int) x, (int) y, (int) x + 1, (int) (y + 1 + speed / 30), alpha(0xFFFFFFFF, fade * 0.8f));
        }
        float p = clamp((t - 0.8f) / 4.2f);
        float shake = t < 1.6f ? (float) Math.sin(t * 60) * 2 * unit : 0;
        float x = w * 0.5f + shake + (float) Math.sin(t * 2) * 10 * unit;
        float y = h * 0.78f - p * p * p * h * 1.4f;
        float s = 3 * unit;
        // smoke and flame
        Random f = new Random((long) (t * 30));
        for (int i = 0; i < 60; i++) {
            float life = (t * 1.6f + i / 60f) % 1f;
            dot(c, x + (i % 7 - 3) * (1 + 7 * life) * s / 2, y + 14 * s + life * 70 * unit,
                    (3 + 8 * life) * unit, alpha(0xFFB9C0CC, 0.5f * (1 - life) * fade));
        }
        for (int i = 0; i < 40; i++) {
            float d = f.nextFloat();
            int col = d < 0.3f ? 0xFFFFF3B0 : d < 0.65f ? 0xFFFFAA22 : 0xFFFF4411;
            dot(c, x + (f.nextFloat() - 0.5f) * 6 * s * (1 - d), y + 12 * s + d * 16 * s, 2 * s, alpha(col, fade));
        }
        // body
        for (int i = 0; i < 8; i++) box(c, x, y - 14 * s + i * s, (i + 1) * 0.5f * s, s, alpha(0xFFE5383B, fade));
        box(c, x, y - 6 * s, 4 * s, 18 * s, alpha(0xFFEDF2F4, fade));
        box(c, x + 2.5f * s, y - 6 * s, 1.5f * s, 18 * s, alpha(0xFFBFC7CF, fade));
        for (int i = 0; i < 6; i++) {                  // fins
            box(c, x - 4 * s - i * 0.5f * s, y + (6 + i) * s, 0.5f * s + i * 0.25f * s, s, alpha(0xFFE5383B, fade));
            box(c, x + 4 * s + i * 0.5f * s, y + (6 + i) * s, 0.5f * s + i * 0.25f * s, s, alpha(0xFFE5383B, fade));
        }
        circle(c, x, y - s, 2.6f * s, alpha(0xFF33415C, fade));
        circle(c, x, y - s, 1.9f * s, alpha(0xFF6FD6FF, fade));
    }

    // ---------- 100M ----------
    private static void blackHole(Canvas c, float t) {
        int w = c.width(), h = c.height();
        float unit = h / 270f;
        float fade = clamp(t) * clamp((7f - t) * 1.5f);
        float grow = ease(clamp(t / 2f)) * (1 - ease(clamp((t - 5.8f) / 0.8f)));
        c.rect(0, 0, w, h, alpha(0xFF07000F, 0.6f * fade));
        float cx = w / 2f, cy = h * 0.55f, core = 36 * unit * grow;
        Random r = new Random(3);
        for (int i = 0; i < 90; i++) {                 // stars being sucked in
            float a = r.nextFloat() * 6.283f, start = r.nextFloat();
            float life = (start + t * 0.35f) % 1f;
            float d = core + (1 - life * life) * w * 0.55f;
            float ang = a + life * life * 3;
            dot(c, cx + (float) Math.cos(ang) * d, cy + (float) Math.sin(ang) * d, 1.5f * unit,
                    alpha(0xFFFFFFFF, life * fade));
        }
        disk(c, cx, cy, core, unit, t, fade * grow, false);   // back half
        for (int i = 10; i >= 1; i--) circle(c, cx, cy, core + i * 1.6f * unit, alpha(0xFFFF9B3D, 0.06f * fade));
        circle(c, cx, cy, core + 1.5f * unit, alpha(0xFFFFE2A8, fade));
        circle(c, cx, cy, core, alpha(0xFF000000, fade));
        disk(c, cx, cy, core, unit, t, fade * grow, true);    // front half
        float boom = (t - 6.2f) / 0.7f;                       // collapse flash
        if (boom > 0 && boom < 1) ring(c, cx, cy, boom * w * 0.6f, 6 * unit, alpha(0xFFE0C3FF, 1 - boom));
    }

    private static void disk(Canvas c, float cx, float cy, float core, float unit, float t, float a, boolean front) {
        Random r = new Random(11);
        for (int i = 0; i < 650; i++) {
            float d = r.nextFloat();
            float rad = core * (1.25f + 1.9f * d);
            float ang = r.nextFloat() * 6.283f + t * (3.2f - 2.2f * d);
            float sin = (float) Math.sin(ang);
            if ((sin > 0) != front) continue;
            int col = d < 0.25f ? 0xFFFFF1C9 : d < 0.55f ? 0xFFFFA23A : d < 0.8f ? 0xFFE0468C : 0xFF7B3FE4;
            for (int k = 0; k < 3; k++) {
                float an = ang - k * 0.05f;
                dot(c, cx + (float) Math.cos(an) * rad, cy + (float) Math.sin(an) * rad * 0.28f,
                        1.8f * unit, alpha(col, a * (1 - k * 0.3f)));
            }
        }
    }

    // ---------- 1B ----------
    private static void nuke(Canvas c, float t) {
        int w = c.width(), h = c.height();
        float unit = h / 270f;
        float cx = w / 2f, ground = h * 0.86f;
        float fade = clamp((8f - t));
        if (t < 2f) {                                  // siren + falling bomb
            if ((int) (t * 4) % 2 == 0) c.rect(0, 0, w, h, 0x28FF0000);
            float p = t / 2f;
            float y = -30 * unit + (ground + 30 * unit) * p * p;
            box(c, cx, y - 30 * unit, 14 * unit, 6 * unit, 0xFF2B2B2B);
            box(c, cx, y - 24 * unit, 4 * unit, 6 * unit, 0xFF2B2B2B);
            circle(c, cx, y - 12 * unit, 8 * unit, 0xFF3A3F44);
            box(c, cx, y - 14 * unit, 16 * unit, 4 * unit, 0xFFFFD000);
            c.text("INCOMING!", w / 2, h / 4, 3f, 0xFFFF3030);
            return;
        }
        float e = t - 2f;
        float sx = e < 1.5f ? (float) Math.sin(t * 70) * 5 * unit * (1 - e / 1.5f) : 0;
        cx += sx;
        c.rect(0, 0, w, h, alpha(0xFFFF6A00, 0.35f * clamp(1 - e / 5f) * fade));
        float rise = ease(clamp(e / 3.5f));
        float capY = ground - 40 * unit - rise * h * 0.42f;
        float capR = (22 + 48 * rise) * unit;
        ring(c, cx, ground, e * w * 0.45f, 9 * unit, alpha(0xFFFFF0D0, clamp(1 - e / 1.6f)));
        Random r = new Random(5);
        for (int i = 0; i < 90; i++) {                 // stem
            float k = (i / 90f + e * 0.25f) % 1f;
            float y = ground - k * (ground - capY);
            float wide = (10 + 16 * Math.abs(k - 0.5f)) * unit;
            circle(c, cx + (r.nextFloat() - 0.5f) * wide, y, (8 + 6 * r.nextFloat()) * unit,
                    alpha(heat(e, r.nextFloat()), 0.85f * fade));
        }
        for (int i = 0; i < 70; i++) {                 // base dust
            float side = r.nextFloat() * 2 - 1;
            circle(c, cx + side * capR * 2.4f, ground + 4 * unit - r.nextFloat() * 10 * unit,
                    (6 + 9 * r.nextFloat()) * unit, alpha(heat(e + 1, r.nextFloat()), 0.8f * fade));
        }
        for (int i = 0; i < 130; i++) {                // cap
            double a = r.nextDouble() * Math.PI * 2;
            float d = (float) Math.sqrt(r.nextFloat());
            float px = cx + (float) Math.cos(a) * d * capR * 1.35f;
            float py = capY + (float) Math.sin(a) * d * capR * 0.62f + (float) Math.sin(e * 3 + i) * 2 * unit;
            circle(c, px, py, capR * (0.16f + 0.14f * r.nextFloat()),
                    alpha(heat(e, d * 0.7f + r.nextFloat() * 0.3f), 0.9f * fade));
        }
        if (e < 0.7f) c.rect(0, 0, w, h, alpha(0xFFFFFFFF, 1 - e / 0.7f));  // one flash
    }

    private static int heat(float e, float n) {
        float v = n + e * 0.11f;
        return v < 0.3f ? 0xFFFFF2A6 : v < 0.55f ? 0xFFFFB12B : v < 0.8f ? 0xFFF25C1F
                : v < 1.05f ? 0xFF9E3420 : 0xFF4A403C;
    }

    // ---------- helpers ----------
    private static float clamp(float v) { return Math.max(0, Math.min(1, v)); }

    private static float ease(float v) { return 1 - (1 - v) * (1 - v) * (1 - v); }

    private static int alpha(int argb, float a) {
        return ((int) (clamp(a) * (argb >>> 24)) << 24) | (argb & 0xFFFFFF);
    }

    private static void box(Canvas c, float cx, float top, float half, float height, int color) {
        c.rect(Math.round(cx - half), Math.round(top), Math.round(cx + half), Math.round(top + height), color);
    }

    private static void dot(Canvas c, float x, float y, float size, int color) {
        int s = Math.max(1, Math.round(size));
        int ix = Math.round(x), iy = Math.round(y);
        if ((color >>> 24) == 0 || ix < -s || iy < -s || ix > c.width() || iy > c.height()) return;
        c.rect(ix, iy, ix + s, iy + s, color);
    }

    private static void circle(Canvas c, float cx, float cy, float rad, int color) {
        if ((color >>> 24) == 0 || rad < 1) return;
        int step = 2;
        for (float dy = -rad; dy < rad; dy += step) {
            float mid = dy + step / 2f;
            float half = (float) Math.sqrt(Math.max(0, rad * rad - mid * mid));
            box(c, cx, cy + dy, half, step, color);
        }
    }

    private static void ring(Canvas c, float cx, float cy, float rad, float thick, int color) {
        if ((color >>> 24) == 0 || rad <= 0) return;
        int n = (int) Math.min(500, rad * 2);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            dot(c, cx + (float) Math.cos(a) * rad, cy + (float) Math.sin(a) * rad * 0.35f, thick, color);
        }
    }
}
