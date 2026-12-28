package com.zeyad.monkeybomb;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The judge, independent of how the phones are wired together.
 * Both the three phone game and the single phone Pass & Play game drive this
 * same engine, so the rules live in exactly one place.
 */
public class HostEngine {

    public interface Listener {
        /** Something the screens draw has changed. */
        void onChanged();

        /** One second passed. */
        void onTick();

        /** The bomb was defused or exploded. */
        void onFinished(String status, String reason);

        /** A surprise fired: LIGHTS_OUT or SHAKE. */
        default void onSurprise(String event, int durationMs) {
        }
    }

    private Random random = new Random();
    private long seed;
    private long nextSurpriseAt;
    private long reverseUntil;
    private long hideUntil;
    private long lockUntil;
    private boolean surprisesEnabled = true;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private Listener listener;
    private Progress progress;

    private String gameMode = "CAMPAIGN";
    private List<String> customModules = new ArrayList<>();
    private int customStrikes = 3;
    private int customDifficulty = 2;
    private int timerOverride;

    private int stage = 1;
    private int roleOffset;
    private int playerCount = 3;
    private boolean saboteur = true;
    private int bonusSeconds;
    private StagePlan plan;
    private List<Module> modules = new ArrayList<>();
    private int active;
    private int strikes;
    private int maxStrikes = 3;
    /** 0 = every module decides its own limit, 1..6 = one cap for the whole bomb. */
    private int mistakeCap;
    private int[] moduleMistakes = new int[0];
    private int difficulty = 1;
    private int secondsLeft;
    private String status = Protocol.STATUS_PLAYING;
    private boolean paused;
    private String challenge = "";
    private long lastActionAt;
    private int lastResult = Module.IGNORED;
    private String lastStrikeReason = "";
    private long lastResultAt;
    private long silentUntil;
    private long moduleStartedAt;
    private int points;
    private int bonusModules;
    private boolean boss;
    private boolean accelerating = true;

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setProgress(Progress progress) {
        this.progress = progress;
    }

    public void configure(String gameMode, int stage, List<String> customModules,
                          int customStrikes, int customDifficulty, int timerSeconds) {
        this.gameMode = gameMode == null ? "CAMPAIGN" : gameMode;
        this.stage = Math.max(1, stage);
        this.customModules = customModules == null ? new ArrayList<>() : new ArrayList<>(customModules);
        this.customStrikes = Math.max(1, Math.min(5, customStrikes));
        this.customDifficulty = Math.max(1, Math.min(5, customDifficulty));
        this.timerOverride = Math.max(60, timerSeconds);
    }

    /** How many people are playing this stage: 3 to 7. Drives the role table. */
    public void setPlayerCount(int count) {
        this.playerCount = Math.max(Roles.MIN_PLAYERS, Math.min(Roles.MAX_PLAYERS, count));
    }

    public int playerCount() {
        return playerCount;
    }

    /** Seventh player is the saboteur when this is on, the witness when it is off. */
    /** The clock runs twice as fast once half of the modules are done. */
    public void setAccelerating(boolean enabled) {
        this.accelerating = enabled;
    }

    public boolean accelerating() {
        return accelerating;
    }

    /** How many seconds one tick costs right now. */
    public int tickCost() {
        return Speed.tickCost(accelerating, modules.size(), active);
    }

    public void setSaboteurEnabled(boolean enabled) {
        this.saboteur = enabled;
    }

    public boolean saboteurEnabled() {
        return saboteur;
    }

    /** The electrician's number and the keyholder's code for this round. */
    public RoundSecrets secrets() {
        return RoundSecrets.fromSeed(seed == 0 ? 1 : seed);
    }

    /** The clock of the next stage, in seconds. */
    public void setTimerSeconds(int seconds) {
        this.timerOverride = Math.max(60, seconds);
        this.secondsLeft = this.timerOverride;
        this.bonusSeconds = 0;
        notifyChanged();
    }

    /** Extra time on the clock, used by the saboteur vote bonus. */
    public void addSeconds(int seconds) {
        if (seconds <= 0) {
            return;
        }
        secondsLeft += seconds;
        bonusSeconds += seconds;
        notifyChanged();
    }

    public void setRoleOffset(int offset) {
        roleOffset = offset;
    }

    public void setSurprisesEnabled(boolean enabled) {
        surprisesEnabled = enabled;
    }

    /** Replaying the exact same puzzle uses the same seed; a new puzzle gets a new one. */
    public void setSeed(long seed) {
        this.seed = seed;
        this.random = new Random(seed);
    }

    public long seed() {
        return seed;
    }

    public int roleOffset() {
        return roleOffset;
    }

    /** Builds the round for the current stage and starts the clock. */
    public void start() {
        if (seed == 0) {
            seed = System.currentTimeMillis();
        }
        random = new Random(seed);
        buildRound();
        startClock();
    }

    /** Replays the stage: the same puzzle when sameSeed is true, a fresh one otherwise. */
    public void replay(boolean sameSeed) {
        handler.removeCallbacksAndMessages(null);
        if (!sameSeed || seed == 0) {
            seed = System.currentTimeMillis();
        }
        random = new Random(seed);
        buildRound();
        startClock();
        notifyChanged();
    }

    public void buildRound() {
        plan = buildPlan();
        maxStrikes = plan.maxStrikes;
        difficulty = plan.difficulty;
        strikes = 0;
        bonusSeconds = 0;
        secondsLeft = timerOverride;
        status = Protocol.STATUS_PLAYING;
        modules = ModuleFactory.createAll(plan.modules);
        RoundSecrets round = secrets();
        boolean electrician = playerCount >= 5;
        for (Module module : modules) {
            module.generate(random, difficulty);
            module.setElectrician(electrician, round.even());
        }
        moduleMistakes = new int[modules.size()];
        maxStrikes = budget();
        active = 0;
        points = 0;
        bonusModules = 0;
        moduleStartedAt = System.currentTimeMillis();
        challenge = Challenge.pick(random, stage);
        lastActionAt = 0;
        // The harder the stage, the sooner something goes wrong with the room.
        long gap = Math.max(12000L, 45000L - difficulty * 4000L);
        nextSurpriseAt = System.currentTimeMillis() + gap + random.nextInt(8000);
    }

    private StagePlan buildPlan() {
        StagePlan base;
        if ("ENDLESS".equals(gameMode)) {
            base = Campaign.endless(stage, random);
        } else if ("CUSTOM".equals(gameMode)) {
            base = Campaign.custom(stage, customModules, Math.max(1, timerOverride / 60),
                    customStrikes, customDifficulty);
        } else {
            base = Campaign.campaign(stage);
        }
        boss = base.boss;
        return new StagePlan(base.stage, base.modules, timerOverride, base.maxStrikes, base.difficulty,
                base.label, base.boss);
    }

    /**
     * Adds modules until the stage has at least {@code count} of them, so every
     * member of the blind team gets a turn to execute. Rules are unchanged.
     */
    public void ensureModules(int count) {
        if (count <= modules.size()) {
            return;
        }
        // A module that is already in this bomb never comes back: the pool only holds
        // the ones this round has not used yet.
        List<String> pool = new ArrayList<>(ModuleFactory.ALL);
        for (Module used : modules) {
            pool.remove(used.id());
        }
        if (pool.isEmpty()) {
            pool.addAll(ModuleFactory.ALL);
        }
        java.util.Collections.shuffle(pool, random);
        int added = 0;
        while (modules.size() < count) {
            Module extra = ModuleFactory.create(pool.get(added % pool.size()));
            extra.generate(random, difficulty);
            modules.add(extra);
            added++;
        }
        moduleMistakes = java.util.Arrays.copyOf(moduleMistakes, modules.size());
        maxStrikes = budget();
        notifyChanged();
    }

    /** The next stage of the same mode. */
    public void nextStage() {
        stage++;
        handler.removeCallbacksAndMessages(null);
        buildRound();
        startClock();
        notifyChanged();
    }

    public String roleOfSeat(int seat) {
        return Roles.forSeat(playerCount, seat, stage, roleOffset, saboteur);
    }

    public Module activeModule() {
        if (modules.isEmpty() || active >= modules.size()) {
            return null;
        }
        return modules.get(active);
    }

    /** Judges one action from the blind player. */
    public int judge(JSONObject action) {
        if (!Protocol.STATUS_PLAYING.equals(status)) {
            return Module.IGNORED;
        }
        long now = System.currentTimeMillis();
        if (Challenge.BLIND_SLOW.equals(challenge) && lastActionAt > 0 && now - lastActionAt < 1500) {
            strike("تحدي الدور: ضغط بسرعة");
            return Module.WRONG;
        }
        lastActionAt = now;
        Module module = activeModule();
        if (module == null) {
            return Module.IGNORED;
        }
        module.setClockParity(secondsLeft % 2 == 0);
        int result = module.apply(action);
        lastResult = result;
        lastResultAt = System.currentTimeMillis();
        if (result == Module.IGNORED) {
            return Module.IGNORED;
        }
        if (result == Module.WRONG) {
            strike("إجراء غلط");
            return Module.WRONG;
        }
        if (module.isSolved()) {
            boolean fast = SpeedBonus.earned(System.currentTimeMillis() - moduleStartedAt,
                    SpeedBonus.allottedMs(totalSeconds(), modules.size()));
            active++;
            if (active >= modules.size()) {
                finish(Protocol.STATUS_DEFUSED, "اتفكت القنبلة");
                return Module.CORRECT;
            }
            if (fast && bonusModules < 2) {
                // A quick solve brings a bonus module worth points.
                List<String> pool = new ArrayList<>(ModuleFactory.ALL);
                java.util.Collections.shuffle(pool, random);
                Module extra = ModuleFactory.create(pool.get(0));
                extra.generate(random, Math.min(5, difficulty + 1));
                modules.add(extra);
                bonusModules++;
                points += SpeedBonus.POINTS;
                Diag.log("speed bonus: +" + SpeedBonus.POINTS + " points, module " + extra.id());
            }
            moduleStartedAt = System.currentTimeMillis();
        }
        notifyChanged();
        return Module.CORRECT;
    }

    public void strike(String reason) {
        if (!Protocol.STATUS_PLAYING.equals(status)) {
            return;
        }
        strikes++;
        if (active >= 0 && active < moduleMistakes.length) {
            moduleMistakes[active]++;
        }
        lastStrikeReason = reason;
        // A mistake costs five seconds and five seconds of silence.
        secondsLeft = Mistake.afterPenalty(secondsLeft);
        silentUntil = Mistake.silenceUntil(System.currentTimeMillis());
        int limit = moduleLimit(active);
        Diag.log("strike " + strikes + "/" + maxStrikes + " module " + moduleMistakes(active)
                + "/" + limit + " reason=" + reason + " clock=" + secondsLeft);
        if (secondsLeft <= 0) {
            finish(Protocol.STATUS_EXPLODED, "الوقت خلص بعد الغلطة");
            return;
        }
        // One mistake past what the module allows, or past what the whole bomb allows.
        if (strikes > maxStrikes) {
            finish(Protocol.STATUS_EXPLODED, "الغلطات خلصت — انفجرت");
            return;
        }
        if (limit > 0 && moduleMistakes(active) > limit) {
            finish(Protocol.STATUS_EXPLODED, "غلطات " + moduleTitle() + " خلصت — انفجرت");
            return;
        }
        notifyChanged();
    }

    /**
     * 0 lets every module decide its own limit; 1..6 puts one cap on the whole bomb.
     * The setup screen writes this.
     */
    public void setMistakeCap(int cap) {
        this.mistakeCap = Math.max(0, Math.min(MistakeLimit.BOMB_CAP, cap));
        this.maxStrikes = budget();
    }

    /** What the modules of this bomb allow together, capped at six. */
    private int budget() {
        int sum = 0;
        for (int i = 0; i < modules.size(); i++) {
            sum += MistakeLimit.forModule(modules.get(i).choices());
        }
        return MistakeLimit.bombBudget(sum, mistakeCap);
    }

    /** How many mistakes the module in front of the team allows before the bomb goes off. */
    public int moduleLimit() {
        return moduleLimit(active);
    }

    public int moduleLimit(int index) {
        if (index < 0 || index >= modules.size()) {
            return 0;
        }
        return MistakeLimit.forModule(modules.get(index).choices());
    }

    /** Mistakes already made on the module in front of the team. */
    public int moduleMistakes() {
        return moduleMistakes(active);
    }

    public int moduleMistakes(int index) {
        if (index < 0 || index >= moduleMistakes.length) {
            return 0;
        }
        return moduleMistakes[index];
    }

    private void finish(String newStatus, String reason) {
        status = newStatus;
        handler.removeCallbacksAndMessages(null);
        if (progress != null) {
            progress.recordResult(Protocol.STATUS_DEFUSED.equals(newStatus), secondsLeft, stage);
            if (Protocol.STATUS_DEFUSED.equals(newStatus) && "CAMPAIGN".equals(gameMode)) {
                progress.unlockNext(stage);
            }
        }
        if (listener != null) {
            listener.onChanged();
            listener.onFinished(status, reason);
        }
    }

    private void startClock() {
        handler.removeCallbacksAndMessages(null);
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!Protocol.STATUS_PLAYING.equals(status)) {
                    return;
                }
                if (paused) {
                    handler.postDelayed(this, 500);
                    return;
                }
                secondsLeft -= tickCost();
                if (secondsLeft <= 0) {
                    secondsLeft = 0;
                    finish(Protocol.STATUS_EXPLODED, "خلص الوقت");
                    return;
                }
                maybeSurprise();
                if (listener != null) {
                    listener.onTick();
                }
                handler.postDelayed(this, 1000);
            }
        }, 1000);
    }

    /** Applies a timed effect: REVERSE, HIDE, LOCK, LIGHTS_OUT or SHAKE. */
    public void setEffect(String effect, int durationMs) {
        long until = System.currentTimeMillis() + Math.max(300, durationMs);
        if ("REVERSE".equals(effect)) {
            reverseUntil = until;
        } else if ("HIDE".equals(effect)) {
            hideUntil = until;
        } else if ("LOCK".equals(effect)) {
            lockUntil = until;
        }
    }

    /** Colours are shown in the opposite order while the effect lasts. */
    public boolean reverseView() {
        return System.currentTimeMillis() < reverseUntil;
    }

    /** The manual is blanked out for a few seconds. */
    public boolean infoHidden() {
        return System.currentTimeMillis() < hideUntil;
    }

    /** The blind player's buttons are dead for a few seconds. */
    public boolean controlsLocked() {
        return System.currentTimeMillis() < lockUntil;
    }

    /** Surprises only start once the stage is hard enough, and never right before the end. */
    private void maybeSurprise() {
        if (!surprisesEnabled || difficulty < 3 || secondsLeft < 20) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < nextSurpriseAt) {
            return;
        }
        nextSurpriseAt = now + 45000 + random.nextInt(25000);
        String[] events = {"LIGHTS_OUT", "SHAKE", "REVERSE", "HIDE", "LOCK"};
        String event = events[random.nextInt(events.length)];
        int duration = "LIGHTS_OUT".equals(event) ? 4000
                : ("SHAKE".equals(event) ? 900 : 5000);
        if (listener != null) {
            listener.onSurprise(event, duration);
        }
    }

    /** Freezes the clock (a phone call, or a phone that dropped out). */
    public void pause() {
        paused = true;
        notifyChanged();
    }

    public void resume() {
        paused = false;
        notifyChanged();
    }

    public boolean paused() {
        return paused;
    }

    public void stopClock() {
        handler.removeCallbacksAndMessages(null);
    }

    private void notifyChanged() {
        if (listener != null) {
            listener.onChanged();
        }
    }

    // ---------------------------------------------------------------- getters

    public String status() {
        return status;
    }

    public boolean playing() {
        return Protocol.STATUS_PLAYING.equals(status);
    }

    public int stage() {
        return stage;
    }

    public int secondsLeft() {
        return secondsLeft;
    }

    public int totalSeconds() {
        return Math.max(1, timerOverride + bonusSeconds);
    }

    public int strikes() {
        return strikes;
    }

    public int maxStrikes() {
        return maxStrikes;
    }

    public int difficulty() {
        return difficulty;
    }

    /** CORRECT or WRONG for the action judged a moment ago, so the module can flash. */
    /** Points earned from speed bonuses this stage. */
    public int points() {
        return points;
    }

    public int bonusModules() {
        return bonusModules;
    }

    /** Boss stages are the big ones: every fifth stage of the campaign. */
    public boolean boss() {
        return boss;
    }

    /** Seconds of the silence penalty still to serve, 0 when talking is allowed. */
    public int silenceLeft() {
        return Mistake.silenceLeft(System.currentTimeMillis(), silentUntil);
    }

    public String lastStrikeReason() {
        return lastStrikeReason;
    }

    public int lastResult() {
        return System.currentTimeMillis() - lastResultAt < 900 ? lastResult : Module.IGNORED;
    }

    public String challenge() {
        return challenge;
    }

    /** The opening stages are training: everybody may talk and nothing is counted. */
    public boolean trainingLap() {
        return Roles.trainingStage(stage);
    }

    public boolean deafSilenced() {
        return Roles.deafMustStaySilent(stage);
    }

    public int activeIndex() {
        return active;
    }

    public int moduleCount() {
        return modules.size();
    }

    public String gameMode() {
        return gameMode;
    }

    public String moduleTitle() {
        Module m = activeModule();
        return m == null ? "" : m.title();
    }

    public String moduleProgress() {
        Module m = activeModule();
        return m == null ? "" : m.progress();
    }

    public List<Module> modules() {
        return modules;
    }

    /** A client phone keeps the same engine object purely as a view model. */
    public void applyRemoteState(int stage, int secondsLeft, int strikes, int maxStrikes, String status) {
        this.stage = stage;
        this.secondsLeft = secondsLeft;
        this.strikes = strikes;
        this.maxStrikes = Math.max(1, maxStrikes);
        this.status = status;
    }
}
