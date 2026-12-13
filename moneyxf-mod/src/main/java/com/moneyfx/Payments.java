package com.moneyfx;

import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parsing only, no Minecraft code. */
public final class Payments {
    public record Payment(String name, double amount) {}

    // Anchored at both ends so a player typing "x paid you $1B" in chat doesn't count.
    private static final Pattern PAID = Pattern.compile(
            "^(\\.?[A-Za-z0-9_]{1,16}) paid you \\$ ?([0-9][0-9,]*(?:\\.[0-9]+)?) ?([KkMmBbTt])?\\.?$");

    public static Payment parse(String message) {
        String clean = message.replaceAll("§.", "").trim();
        Matcher m = PAID.matcher(clean);
        if (!m.matches()) return null;
        Double amount = amount(m.group(2) + (m.group(3) == null ? "" : m.group(3)));
        return amount == null ? null : new Payment(m.group(1), amount);
    }

    /** "1.5m" -> 1500000. Returns null if it isn't a number. */
    public static Double amount(String s) {
        s = s.replace(",", "").replace("$", "").trim().toUpperCase();
        if (s.isEmpty()) return null;
        int power = "KMBT".indexOf(s.charAt(s.length() - 1)) + 1;
        if (power > 0) s = s.substring(0, s.length() - 1);
        try {
            return new BigDecimal(s).doubleValue() * Math.pow(1000, power);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static String format(double v) {
        String[] units = {"", "K", "M", "B", "T"};
        int i = 0;
        while (v >= 1000 && i < units.length - 1) { v /= 1000; i++; }
        String n = String.format(java.util.Locale.ROOT, "%.2f", v).replaceAll("\\.?0+$", "");
        return "$" + n + units[i];
    }
}
