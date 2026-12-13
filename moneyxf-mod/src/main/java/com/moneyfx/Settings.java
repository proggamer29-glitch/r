package com.moneyfx;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** The menu switches, saved so they stay after a restart. */
public final class Settings {
    public boolean enabled = true, animations = true, popups = true, sounds = true;
    public boolean sameTime = false;   // false = second payment waits its turn

    public boolean donutOnly = true, sessionTotal = true, popupsLeft = false;
    public boolean lastPayerWins = false;
    public int auctionSeconds = 60;
    public int popupMin = 1_000_000, popupSeconds = 6, volume = 100;

    /** Next choice in a list, wrapping around. */
    public static int next(int current, int... choices) {
        for (int i = 0; i < choices.length; i++) {
            if (choices[i] == current) return choices[(i + 1) % choices.length];
        }
        return choices[0];
    }

    private final Path file;

    public Settings(Path file) {
        this.file = file;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file)) {
            p.load(r);
        } catch (IOException ignored) {
            // first run: keep the defaults
        }
        enabled = get(p, "enabled", enabled);
        animations = get(p, "animations", animations);
        popups = get(p, "popups", popups);
        sounds = get(p, "sounds", sounds);
        sameTime = get(p, "sameTime", sameTime);
        donutOnly = get(p, "donutOnly", donutOnly);
        sessionTotal = get(p, "sessionTotal", sessionTotal);
        popupsLeft = get(p, "popupsLeft", popupsLeft);
        popupMin = number(p, "popupMin", popupMin);
        popupSeconds = number(p, "popupSeconds", popupSeconds);
        volume = number(p, "volume", volume);
        lastPayerWins = get(p, "lastPayerWins", lastPayerWins);
        auctionSeconds = number(p, "auctionSeconds", auctionSeconds);
    }

    private static boolean get(Properties p, String key, boolean fallback) {
        return Boolean.parseBoolean(p.getProperty(key, String.valueOf(fallback)));
    }

    private static int number(Properties p, String key, int fallback) {
        try {
            return Integer.parseInt(p.getProperty(key, String.valueOf(fallback)));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public void save() {
        Properties p = new Properties();
        p.setProperty("enabled", String.valueOf(enabled));
        p.setProperty("animations", String.valueOf(animations));
        p.setProperty("popups", String.valueOf(popups));
        p.setProperty("sounds", String.valueOf(sounds));
        p.setProperty("sameTime", String.valueOf(sameTime));
        p.setProperty("donutOnly", String.valueOf(donutOnly));
        p.setProperty("sessionTotal", String.valueOf(sessionTotal));
        p.setProperty("popupsLeft", String.valueOf(popupsLeft));
        p.setProperty("popupMin", String.valueOf(popupMin));
        p.setProperty("popupSeconds", String.valueOf(popupSeconds));
        p.setProperty("volume", String.valueOf(volume));
        p.setProperty("lastPayerWins", String.valueOf(lastPayerWins));
        p.setProperty("auctionSeconds", String.valueOf(auctionSeconds));
        try (Writer w = Files.newBufferedWriter(file)) {
            p.store(w, "MoneyFX");
        } catch (IOException e) {
            System.err.println("MoneyFX could not save settings: " + e);
        }
    }
}
