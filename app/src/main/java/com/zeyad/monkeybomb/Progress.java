package com.zeyad.monkeybomb;

import android.content.Context;
import android.content.SharedPreferences;

/** Saved campaign progress and team statistics. */
public final class Progress {

    private static final String FILE = "monkeybomb_progress";

    private final SharedPreferences prefs;

    public Progress(Context context) {
        prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public int highestUnlocked() {
        return Math.max(1, prefs.getInt("campaign_unlocked", 1));
    }

    /** Called when a campaign stage is defused: unlock the next one. */
    public void unlockNext(int clearedStage) {
        int next = Math.min(Campaign.STAGES, clearedStage + 1);
        if (next > highestUnlocked()) {
            prefs.edit().putInt("campaign_unlocked", next).apply();
        }
    }

    public void recordResult(boolean defused, int secondsLeft, int stage) {
        SharedPreferences.Editor edit = prefs.edit();
        edit.putInt("games", prefs.getInt("games", 0) + 1);
        if (defused) {
            edit.putInt("defused", prefs.getInt("defused", 0) + 1);
            int fastest = prefs.getInt("fastest_left", 0);
            if (secondsLeft > fastest) {
                edit.putInt("fastest_left", secondsLeft);
            }
            int streak = prefs.getInt("streak", 0) + 1;
            edit.putInt("streak", streak);
            if (streak > prefs.getInt("best_streak", 0)) {
                edit.putInt("best_streak", streak);
            }
        } else {
            edit.putInt("exploded", prefs.getInt("exploded", 0) + 1);
            edit.putInt("streak", 0);
        }
        int deepest = prefs.getInt("deepest_stage", 1);
        if (stage > deepest) {
            edit.putInt("deepest_stage", stage);
        }
        edit.apply();
    }

    /** Adds one player's numbers for this session. */
    public void recordPlayer(String name, int actions, int strikes) {
        if (name == null || name.trim().isEmpty()) {
            return;
        }
        org.json.JSONObject stats = playerStats();
        try {
            org.json.JSONObject entry = stats.optJSONObject(name);
            int a = entry == null ? 0 : entry.optInt("a", 0);
            int s = entry == null ? 0 : entry.optInt("s", 0);
            org.json.JSONObject fresh = new org.json.JSONObject();
            fresh.put("a", a + actions);
            fresh.put("s", s + strikes);
            stats.put(name, fresh);
            prefs.edit().putString("player_stats", stats.toString()).apply();
        } catch (org.json.JSONException ignored) {
        }
    }

    public void recordSession(boolean won) {
        prefs.edit()
                .putInt("sessions", prefs.getInt("sessions", 0) + 1)
                .putInt(won ? "session_wins" : "session_losses",
                        prefs.getInt(won ? "session_wins" : "session_losses", 0) + 1)
                .apply();
    }

    /** Saves the most accurate player of a finished stage. */
    public void recordAccuracy(String name, int percent) {
        if (name == null || name.trim().isEmpty()) {
            return;
        }
        if (percent > prefs.getInt("best_accuracy", 0)) {
            prefs.edit()
                    .putInt("best_accuracy", percent)
                    .putString("best_accuracy_name", name)
                    .apply();
        }
    }

    public String bestAccuracyName() {
        return prefs.getString("best_accuracy_name", "");
    }

    public int bestAccuracy() {
        return prefs.getInt("best_accuracy", 0);
    }

    public int fastestLeft() {
        return prefs.getInt("fastest_left", 0);
    }

    public int bestStreak() {
        return prefs.getInt("best_streak", 0);
    }

    /** Per player actions and strikes of the saved history. */
    public java.util.List<int[]> playerNumbers(java.util.List<String> names) {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        org.json.JSONObject stats = playerStats();
        for (String name : names) {
            org.json.JSONObject entry = stats.optJSONObject(name);
            out.add(new int[]{entry == null ? 0 : entry.optInt("a", 0),
                    entry == null ? 0 : entry.optInt("s", 0)});
        }
        return out;
    }

    public int sessions() {
        return prefs.getInt("sessions", 0);
    }

    public int sessionWins() {
        return prefs.getInt("session_wins", 0);
    }

    public int sessionLosses() {
        return prefs.getInt("session_losses", 0);
    }

    private org.json.JSONObject playerStats() {
        try {
            return new org.json.JSONObject(prefs.getString("player_stats", "{}"));
        } catch (org.json.JSONException e) {
            return new org.json.JSONObject();
        }
    }

    /** "اسم — ٥ إجراء · ٢ غلطة" per saved player, for the result screen. */
    public java.util.List<String> playerLines(java.util.List<String> names) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        org.json.JSONObject stats = playerStats();
        for (String name : names) {
            org.json.JSONObject entry = stats.optJSONObject(name);
            int a = entry == null ? 0 : entry.optInt("a", 0);
            int s = entry == null ? 0 : entry.optInt("s", 0);
            lines.add(name + " — " + a + " إجراء · " + s + " غلطة");
        }
        return lines;
    }

    public int games() {
        return prefs.getInt("games", 0);
    }

    public int defused() {
        return prefs.getInt("defused", 0);
    }

    public int exploded() {
        return prefs.getInt("exploded", 0);
    }

    public int fastestLeft() {
        return prefs.getInt("fastest_left", 0);
    }

    public int bestStreak() {
        return prefs.getInt("best_streak", 0);
    }

    public int currentStreak() {
        return prefs.getInt("streak", 0);
    }

    public int deepestStage() {
        return prefs.getInt("deepest_stage", 1);
    }

    /** Resets the campaign ladder, keeps statistics. */
    public void resetCampaign() {
        prefs.edit().putInt("campaign_unlocked", 1).apply();
    }
}
