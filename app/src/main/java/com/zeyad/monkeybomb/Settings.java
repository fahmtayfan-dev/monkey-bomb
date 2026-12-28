package com.zeyad.monkeybomb;

import android.content.Context;
import android.content.SharedPreferences;

/** Player options: effects, accessibility and sound. */
public final class Settings {

    private static final String FILE = "monkeybomb_settings";

    private final SharedPreferences prefs;

    public Settings(Context context) {
        prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** Turn off screen shake and other movement. */
    public boolean reduceMotion() {
        return prefs.getBoolean("reduce_motion", false);
    }

    /** Turn off flashing; surprises become a steady dim instead. */
    public boolean reduceFlash() {
        return prefs.getBoolean("reduce_flash", false);
    }

    /** Draw a shape next to every colour so colour-blind players can read it. */
    public boolean colorBlind() {
        return prefs.getBoolean("color_blind", false);
    }

    /** How loud the generated sounds play: 0 silent, 1 full. */
    public float volume() {
        return Math.max(0f, Math.min(1f, prefs.getFloat("volume", 0.8f)));
    }

    public void setVolume(float value) {
        prefs.edit().putFloat("volume", Math.max(0f, Math.min(1f, value))).apply();
    }

    public boolean sound() {
        return prefs.getBoolean("sound", true);
    }

    /** Shows the small status strip and the diagnostics entry. */
    public boolean diagnostics() {
        return prefs.getBoolean("diagnostics", true);
    }

    public boolean vibration() {
        return prefs.getBoolean("vibration", true);
    }

    /** Surprises (lights out, shake) can be switched off completely. */
    /** The bomb goes dark for a couple of seconds now and then. */
    public boolean blackout() {
        return prefs.getBoolean("blackout", true);
    }

    /** Two roles change places halfway through the stage, without telling anyone. */
    public boolean roleSwap() {
        return prefs.getBoolean("role_swap", true);
    }

    /** The clock speeds up in the second half of a stage. */
    public boolean speedingClock() {
        return prefs.getBoolean("speeding_clock", true);
    }

    /** True once the one minute demo has been shown automatically. */
    public boolean demoSeen() {
        return prefs.getBoolean("demo_seen", false);
    }

    public void setDemoSeen(boolean seen) {
        prefs.edit().putBoolean("demo_seen", seen).apply();
    }

    /** Seventh player is the saboteur when on, the witness when off. */
    public boolean saboteur() {
        return prefs.getBoolean("saboteur", true);
    }

    public boolean surprises() {
        return prefs.getBoolean("surprises", true);
    }

    public void set(String key, boolean value) {
        prefs.edit().putBoolean(key, value).apply();
    }

    public boolean get(String key, boolean fallback) {
        return prefs.getBoolean(key, fallback);
    }
}
