package com.zeyad.monkeybomb;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The 30 stage campaign and the endless ladder.
 * Difficulty grows by making the puzzles themselves harder (more modules,
 * longer wire sets, extra switch flips, more memory rounds, a wider symbol pool)
 * and only then by shaving time.
 */
public final class Campaign {

    public static final int STAGES = 30;

    private Campaign() {
    }

    public static StagePlan campaign(int stage) {
        int s = Math.max(1, Math.min(STAGES, stage));
        List<String> all = ModuleFactory.ALL;
        List<String> modules = new ArrayList<>();
        int difficulty;
        int timer;

        if (s == 1) {
            // The only easy stage: one module, three minutes, difficulty 1.
            modules.add(all.get(0));
            difficulty = 1;
            timer = 180;
        } else if (s <= 3) {
            modules.add(all.get((s - 1) % all.size()));
            difficulty = 2;
            timer = 150;
        } else if (s <= 6) {
            int i = (s - 4) % all.size();
            modules.add(all.get(i));
            modules.add(all.get((i + 1) % all.size()));
            difficulty = 3;
            timer = 200;
        } else if (s <= 9) {
            int i = (s - 7) % all.size();
            modules.add(all.get(i));
            modules.add(all.get((i + 2) % all.size()));
            difficulty = 4;
            timer = 190;
        } else if (s <= 14) {
            int i = (s - 10) % all.size();
            modules.add(all.get(i));
            modules.add(all.get((i + 1) % all.size()));
            modules.add(all.get((i + 3) % all.size()));
            difficulty = 5;
            timer = 240;
        } else if (s <= 19) {
            int i = (s - 15) % all.size();
            modules.add(all.get(i));
            modules.add(all.get((i + 2) % all.size()));
            modules.add(all.get((i + 4) % all.size()));
            difficulty = 6;
            timer = 220;
        } else if (s <= 24) {
            int i = (s - 20) % all.size();
            modules.add(all.get(i));
            modules.add(all.get((i + 1) % all.size()));
            modules.add(all.get((i + 3) % all.size()));
            difficulty = 7;
            timer = 200;
        } else {
            int i = (s - 25) % all.size();
            modules.add(all.get(i));
            modules.add(all.get((i + 1) % all.size()));
            modules.add(all.get((i + 2) % all.size()));
            modules.add(all.get((i + 4) % all.size()));
            difficulty = 8;
            timer = 200;
        }
        boolean boss = s % 5 == 0;
        if (boss) {
            while (modules.size() < 3) {
                for (String id : all) {
                    if (!modules.contains(id) && modules.size() < 3) {
                        modules.add(id);
                    }
                }
            }
            // A boss adds modules and a little time, but never jumps the difficulty ramp.
            timer += 30;
        }
        return new StagePlan(s, modules, timer, 3, difficulty,
                (boss ? "بوس — مرحلة " : "الحملة — مرحلة ") + s, boss);
    }

    /** The brutal preset: every module at the top difficulty, on the normal clock. */
    public static StagePlan brutal(int stage) {
        return new StagePlan(stage, new ArrayList<>(ModuleFactory.ALL), 300, 3, 8,
                "وحشي — كل حاجة شغالة", false);
    }

    /** Endless: random module mixes, difficulty climbs every few stages, time never below 3 minutes. */
    public static StagePlan endless(int stage, Random random) {
        int difficulty = Math.min(8, 1 + (stage - 1) / 3);
        int count = Math.min(3, 1 + (stage - 1) / 3);
        List<String> pool = new ArrayList<>(ModuleFactory.ALL);
        Collections.shuffle(pool, random);
        List<String> modules = new ArrayList<>(pool.subList(0, Math.min(count, pool.size())));
        int timer = Math.max(180, 300 - (stage - 1) * 5);
        return new StagePlan(stage, modules, timer, 3, difficulty, "بلا نهاية — مرحلة " + stage);
    }

    /** Custom: the host chooses time, modules, strikes and difficulty. */
    public static StagePlan custom(int stage, List<String> modules, int timerMinutes, int maxStrikes, int difficulty) {
        List<String> chosen = modules.isEmpty() ? new ArrayList<>(ModuleFactory.ALL) : new ArrayList<>(modules);
        int timer = Math.max(1, Math.min(10, timerMinutes)) * 60;
        int strikes = Math.max(1, Math.min(5, maxStrikes));
        int diff = Math.max(1, Math.min(8, difficulty));
        return new StagePlan(stage, chosen, timer, strikes, diff, "مخصص — مرحلة " + stage);
    }
}
