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
