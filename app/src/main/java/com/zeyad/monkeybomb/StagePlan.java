package com.zeyad.monkeybomb;

import java.util.List;

/** Everything the host needs to build one stage. */
public final class StagePlan {

    public final int stage;
    public final List<String> modules;
    public final int timerSeconds;
    public final int maxStrikes;
    public final int difficulty;
    public final boolean boss;
    public final String label;

    public StagePlan(int stage, List<String> modules, int timerSeconds, int maxStrikes, int difficulty, String label) {
        this(stage, modules, timerSeconds, maxStrikes, difficulty, label, false);
    }

    public StagePlan(int stage, List<String> modules, int timerSeconds, int maxStrikes, int difficulty,
                     String label, boolean boss) {
        this.stage = stage;
        this.modules = modules;
        this.timerSeconds = timerSeconds;
        this.maxStrikes = maxStrikes;
        this.difficulty = difficulty;
        this.boss = boss;
        this.label = label;
    }
}
