package com.zeyad.monkeybomb;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The setup screen, remembered. Every change is written the moment it is made, so
 * closing the app and opening it again gives the group exactly the game they left.
 */
public final class GameOptions {

    private static final String FILE = "monkeybomb_options";

    public static final String EASY = "EASY";
    public static final String NORMAL = "NORMAL";
    public static final String HARD = "HARD";

    /** The whole bomb allows this many mistakes when the group picks a number. */
    public static final int AUTO_MISTAKES = 0;

    private final SharedPreferences prefs;

    public GameOptions(Context context) {
        prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    // ---------------------------------------------------------------- time

    public int minutes() {
        return clamp(prefs.getInt("minutes", 5), 1, 10);
    }

    public void setMinutes(int value) {
        prefs.edit().putInt("minutes", clamp(value, 1, 10)).apply();
    }

    // ---------------------------------------------------------------- mistakes

    /** 0 = every module decides its own limit, 1..6 = one cap for the whole bomb. */
    public int mistakes() {
        return clamp(prefs.getInt("mistakes", AUTO_MISTAKES), 0, MistakeLimit.BOMB_CAP);
    }

    public void setMistakes(int value) {
        prefs.edit().putInt("mistakes", clamp(value, 0, MistakeLimit.BOMB_CAP)).apply();
    }

    public boolean automaticMistakes() {
        return mistakes() == AUTO_MISTAKES;
    }

    // ---------------------------------------------------------------- manual

    /** How much the manual explains: an example on easy, the rules on normal, bare rules on hard. */
    public String manualLevel() {
        String level = prefs.getString("manual_level", NORMAL);
        if (EASY.equals(level) || HARD.equals(level)) {
            return level;
        }
        return NORMAL;
    }

    public void setManualLevel(String level) {
        String value = EASY.equals(level) || HARD.equals(level) ? level : NORMAL;
        prefs.edit().putString("manual_level", value).apply();
    }

    public static String manualLevelTitle(String level) {
        if (EASY.equals(level)) {
            return "سهل";
        }
        if (HARD.equals(level)) {
            return "صعب";
        }
        return "متوسط";
    }

    // ---------------------------------------------------------------- players and saboteur

    public int players() {
        return clamp(prefs.getInt("players", Roles.MIN_PLAYERS), Roles.MIN_PLAYERS, Roles.MAX_PLAYERS);
    }

    public void setPlayers(int value) {
        prefs.edit().putInt("players", clamp(value, Roles.MIN_PLAYERS, Roles.MAX_PLAYERS)).apply();
    }

    /** The saboteur is off unless the group turns him on. */
    public boolean saboteur() {
        return prefs.getBoolean("saboteur", false);
    }

    public void setSaboteur(boolean value) {
        prefs.edit().putBoolean("saboteur", value).apply();
    }

    // ---------------------------------------------------------------- difficulty

    public int difficulty() {
        return clamp(prefs.getInt("difficulty", 2), 1, 8);
    }

    public void setDifficulty(int value) {
        prefs.edit().putInt("difficulty", clamp(value, 1, 8)).apply();
    }

    // ---------------------------------------------------------------- the last choices

    /** The mode picked last time (0 campaign, 1 endless, 2 custom), shown first next time. */
    public int lastMode() {
        return clamp(prefs.getInt("last_mode", 0), 0, 2);
    }

    public void setLastMode(int mode) {
        prefs.edit().putInt("last_mode", clamp(mode, 0, 2)).apply();
    }

    /** The round length picked last time. */
    public String lastLength() {
        String length = prefs.getString("last_length", StageTime.NORMAL);
        if (StageTime.QUICK.equals(length) || StageTime.MARATHON.equals(length)) {
            return length;
        }
        return StageTime.NORMAL;
    }

    public void setLastLength(String length) {
        String value = StageTime.QUICK.equals(length) || StageTime.MARATHON.equals(length)
                ? length : StageTime.NORMAL;
        prefs.edit().putString("last_length", value).apply();
    }

    // ---------------------------------------------------------------- modules

    /** The modules the bomb is built from, in the game's own order. Empty means all of them. */
    public List<String> modules() {
        Set<String> chosen = new LinkedHashSet<>();
        String raw = prefs.getString("modules", "");
        if (raw != null && !raw.isEmpty()) {
            for (String id : raw.split(",")) {
                if (!id.trim().isEmpty()) {
                    chosen.add(id.trim());
                }
            }
        }
        List<String> out = new ArrayList<>();
        for (String id : ModuleFactory.ALL) {
            if (chosen.isEmpty() || chosen.contains(id)) {
                out.add(id);
            }
        }
        if (out.isEmpty()) {
            out.addAll(ModuleFactory.ALL);
        }
        return out;
    }

    public boolean hasModule(String id) {
        return modules().contains(id);
    }

    /** Ticking a module on or off never leaves the bomb without a single module. */
    public void toggleModule(String id) {
        List<String> current = modules();
        if (current.contains(id)) {
            if (current.size() <= 1) {
                return;
            }
            current.remove(id);
        } else {
            current.add(id);
        }
        saveModules(current);
    }

    public void selectAllModules() {
        saveModules(new ArrayList<>(ModuleFactory.ALL));
    }

    public boolean allModulesSelected() {
        return modules().size() == ModuleFactory.ALL.size();
    }

    private void saveModules(List<String> ids) {
        StringBuilder b = new StringBuilder();
        for (String id : ModuleFactory.ALL) {
            if (ids.contains(id)) {
                if (b.length() > 0) {
                    b.append(',');
                }
                b.append(id);
            }
        }
        prefs.edit().putString("modules", b.toString()).apply();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
