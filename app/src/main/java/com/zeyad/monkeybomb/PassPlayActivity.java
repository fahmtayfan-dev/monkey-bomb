package com.zeyad.monkeybomb;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Pass & Play for 3 to 7 players on one phone.
 * The same HostEngine judges everything; this screen only walks the group
 * through the three roles and hides every screen between turns.
 */
public class PassPlayActivity extends Activity implements HostEngine.Listener, GameView.ActionListener {

    private HostEngine engine;
    private Progress progress;
    private Roster roster;
    private final List<String> names = new ArrayList<>();
    private final Random random = new Random();

    private int offset;
    private int[] manualRoles;
    private final TurnQueue turns = new TurnQueue();
    private boolean covering = true;
    private boolean showRoles = true;
    private String notice = "";
    private int lastActive = -1;
    private int actionsThisStage;
    private int strikesThisStage;
    private boolean resultRecorded;
    private SoundFx sound;

    // 3 to 7 players: secrets, the information lock and the saboteur vote.
    private RoundSecrets secrets;
    private boolean saboteurOn = true;
    private boolean unlocked;
    private int armedTurn = -1;
    private int infoLeft;
    private TextView infoClock;
    private String codeEntry = "";
    private long resultShownAt;
    private String roundLength = StageTime.NORMAL;
    private int customMinutes;
    private final java.util.HashMap<String, int[]> stageStats = new java.util.HashMap<>();
    private int[] roleSwapPair;
    private boolean swappedThisStage;
    private int blackoutCountdown = 9;
    private View currentRoot;
    private boolean peeking;
    private int peekPlayer = -1;
    private Vote vote;
    private int voteIndex;
    private int pendingBonusSeconds;
    private final android.os.Handler infoHandler = new android.os.Handler(android.os.Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        // Keeps the game off the recent-apps preview and out of screenshots.
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);

        Diag.install(this);
        Diag.log("PassPlay onCreate");
        roster = new Roster(this);
        names.addAll(roster.names());
        while (names.size() < Roster.MIN_PLAYERS) {
            names.add("لاعب " + (names.size() + 1));
        }

        progress = new Progress(this);
        sound = new SoundFx(this);
        String length = getIntent().getStringExtra("length");
        roundLength = length == null ? StageTime.NORMAL : length;
        customMinutes = getIntent().getIntExtra("customMinutes", 0);
        engine = new HostEngine();
        engine.setProgress(progress);
        engine.configure(getIntent().getStringExtra("gameMode"),
                getIntent().getIntExtra("stage", 1),
                getIntent().getStringArrayListExtra("customModules"),
                getIntent().getIntExtra("customStrikes", 3),
                getIntent().getIntExtra("customDifficulty", 2),
                customMinutes > 0 ? customMinutes * 60 : StageTime.secondsFor(roundLength, names.size()));
        engine.setSurprisesEnabled(new Settings(this).surprises());
        engine.setAccelerating(new Settings(this).speedingClock());
        manualRoles = getIntent().getIntArrayExtra("manualRoles");
        saboteurOn = getIntent().getBooleanExtra("saboteur", new Settings(this).saboteur());
        engine.setPlayerCount(names.size());
        engine.setSaboteurEnabled(saboteurOn);
        offset = random.nextInt(Roles.rolesFor(names.size(), saboteurOn).length);
        engine.setRoleOffset(offset);
        engine.setListener(this);
        engine.start();
        // The clock waits: roles, the manual and the handoffs are free time.
        engine.pause();
        secrets = engine.secrets();
        applyTimeBonus();
        if (getIntent().getBooleanExtra("brutal", false)) {
            // The brutal preset: every module, the shortest clock.
            engine.setTimerSeconds(Campaign.brutal(engine.stage()).timerSeconds);
            engine.ensureModules(Math.min(5, ModuleFactory.ALL.size()));
        }
        if (StageTime.MARATHON.equals(roundLength)) {
            // A marathon stacks modules on top of each other.
            engine.ensureModules(Math.min(5, ModuleFactory.ALL.size()));
        }
        ensureEnoughModules();
        lastActive = engine.activeIndex();
        buildTurns();
        render();
    }

    // ---------------------------------------------------------------- roles and turns

    /** One module per blind player at least, so nobody sits out the whole stage. */
    private void ensureEnoughModules() {
        int blindCount = 0;
        for (int i = 0; i < names.size(); i++) {
            if (Roles.BLIND.equals(TurnQueue.roleOf(i, engine.stage(), offset, manualRoles))) {
                blindCount++;
            }
        }
        if (blindCount > engine.moduleCount()) {
            Diag.log("adding modules: blind=" + blindCount + " modules=" + engine.moduleCount());
            engine.ensureModules(blindCount);
        }
    }

    private String roleOfPlayer(int playerIndex) {
        if (manualRoles != null && names.size() <= 3) {
            return TurnQueue.roleOf(playerIndex, engine.stage(), offset, manualRoles,
                    names.size(), saboteurOn);
        }
        return RoleSwap.roleAt(playerIndex, names.size(), engine.stage(), offset, saboteurOn, roleSwapPair);
    }

    /** The stage clock follows the group size; the only extra time is the vote bonus. */
    private void applyTimeBonus() {
        engine.setTimerSeconds(customMinutes > 0
                ? customMinutes * 60
                : StageTime.secondsFor(roundLength, names.size()));
        int extra = pendingBonusSeconds;
        pendingBonusSeconds = 0;
        engine.addSeconds(extra);
    }

    /** Info phase first (deaf team, then mute team), then the blind team executes. */
    private void buildTurns() {
        int blindRotation = engine.activeIndex();
        turns.build(names.size(), engine.stage(), offset, manualRoles, blindRotation, saboteurOn);
        covering = true;
        showRoles = true;
        unlocked = false;
        armedTurn = -1;
        infoLeft = 0;
        codeEntry = "";
        Diag.log("turns built players=" + names.size() + " stage=" + engine.stage()
                + " offset=" + offset + " manual=" + (manualRoles != null)
                + " size=" + turns.size() + " index=" + turns.index());
    }

    private String currentPlayer() {
        TurnQueue.Turn turn = turns.current();
        if (turn == null) {
            return names.isEmpty() ? "لاعب" : names.get(0);
        }
        return names.get(turn.player);
    }

    private String currentRole() {
        TurnQueue.Turn turn = turns.current();
        if (turn == null) {
            return Roles.DEAF;
        }
        return roleOfPlayer(turn.player);
    }


    /**
     * Halfway through the stage two roles change places without a word. The handoff
     * screens show the new role, so the team has to notice it themselves.
     */
    private void maybeSwapRoles() {
        if (swappedThisStage || !engine.playing() || !new Settings(this).roleSwap()) {
            return;
        }
        if (engine.moduleCount() < 2 || engine.activeIndex() < Math.max(1, engine.moduleCount() / 2)) {
            return;
        }
        int[] pair = RoleSwap.pair(names.size(), engine.stage(), offset, saboteurOn);
        if (pair == null) {
            return;
        }
        roleSwapPair = pair;
        swappedThisStage = true;
        showRoles = false;
        Diag.log("role swap: seats " + pair[0] + " and " + pair[1]);
    }

    // ---------------------------------------------------------------- engine callbacks

    @Override
    public void onChanged() {
        Diag.log("engine changed active=" + engine.activeIndex() + " status=" + engine.status()
                + " strikes=" + engine.strikes() + " secs=" + engine.secondsLeft());
        if (engine.activeIndex() != lastActive) {
            // A new module: the group sees the information again before anyone presses.
            lastActive = engine.activeIndex();
            buildTurns();
            maybeSwapRoles();
        }
        render();
    }

    @Override
    public void onTick() {
        renderClock();
        applyDanger();
        if (engine.playing() && new Settings(this).blackout()) {
            blackoutCountdown--;
            if (blackoutCountdown <= 0) {
                engine.setEffect("HIDE", 2200);
                blackoutCountdown = 9 + random.nextInt(4);
                Diag.log("blackout for 2.2s");
            }
        }
        if (engine.playing() && ClockTicks.shouldTick(engine.secondsLeft())) {
            sound.tick(ClockTicks.fast(engine.secondsLeft()));
        }
    }

    @Override
    public void onSurprise(String event, int durationMs) {
        engine.setEffect(event, durationMs);
        SurpriseFx.apply(getWindow().getDecorView(), event, durationMs, new Settings(this));
        render();
    }

    @Override
    public void onFinished(String status, String reason) {
        ModuleViews.danger = 0;
        notice = reason;
        covering = false;
        if (!resultRecorded) {
            resultRecorded = true;
            boolean won = Protocol.STATUS_DEFUSED.equals(status);
            progress.recordSession(won);
            if (won) {
                sound.win();
            } else {
                sound.explosion();
                shakeScreen();
            }
        }
        render();
    }

    // ---------------------------------------------------------------- actions

    private void judge(JSONObject action) {
        Diag.log("action " + action.optString(Protocol.K_KIND) + " i=" + action.optInt(Protocol.K_INDEX, -1)
                + " by=" + currentPlayer() + " role=" + currentRole());
        int activeBefore = engine.activeIndex();
        int playerBefore = turns.current() == null ? -1 : turns.current().player;
        int before = engine.strikes();
        engine.judge(action);
        int delta = Math.max(0, engine.strikes() - before);
        Diag.log("result=" + engine.lastResult() + " strikes=" + engine.strikes()
                + " module=" + engine.activeIndex() + "/" + engine.moduleCount());
        if (engine.playing() && engine.activeIndex() == activeBefore
                && engine.lastResult() == Module.CORRECT) {
            // a correct step moves the phone to the next blind member, a wrong one stays put,
            // and a solved module never rotates (the info phase already took over).
            turns.advanceBlind();
            boolean moved = turns.current() != null && turns.current().player != playerBefore;
            covering = moved;
            render();
        }
        String moduleId = engine.activeModule() == null ? Module.ID_WIRES : engine.activeModule().id();
        boolean solved = engine.playing() && engine.activeIndex() != activeBefore;
        if (engine.lastResult() == Module.CORRECT && !new Settings(this).reduceMotion()) {
            View bomb = findViewById(R.id.game_bomb);
            if (bomb != null) {
                bomb.animate().scaleX(0.985f).scaleY(0.985f).setDuration(70)
                        .withEndAction(() -> bomb.animate().scaleX(1f).scaleY(1f).setDuration(90).start())
                        .start();
            }
        }
        if (delta > 0) {
            notice = "غلطة: −" + Mistake.PENALTY_SECONDS + " ثواني من الوقت و"
                    + Mistake.SILENCE_SECONDS + " ثواني صمت.";
        }
        if (delta > 0 || engine.lastResult() == Module.WRONG) {
            sound.wrong();
        } else if (engine.lastResult() == Module.CORRECT) {
            sound.step(moduleId);
            if (solved) {
                sound.moduleDone();
            }
        } else {
            sound.press();
        }
        // Attribute the action to whoever is holding the phone right now.
        String who = currentPlayer();
        int[] numbers = stageStats.get(who);
        if (numbers == null) {
            numbers = new int[2];
            stageStats.put(who, numbers);
        }
        numbers[0]++;
        numbers[1] += delta;
        progress.recordPlayer(who, 1, delta);
        actionsThisStage++;
        strikesThisStage += delta;
    }

    @Override
    public void onTap(int index) {
        judge(action(Module.KIND_TAP, index, 0, false));
    }

    @Override
    public void onHold(long durationMs) {
        judge(action(Module.KIND_HOLD, 0, durationMs, true));
    }

    @Override
    public void onToggle(int index, boolean value) {
        judge(action(Module.KIND_TOGGLE, index, 0, value));
    }

    @Override
    public void onTalk() {
        engine.strike("حد اتكلم");
    }

    @Override
    public void onNextStage() {
        stageStats.clear();
        roleSwapPair = null;
        swappedThisStage = false;
        blackoutCountdown = 9;
        actionsThisStage = 0;
        strikesThisStage = 0;
        resultRecorded = false;
        // The stage number already turns the table one role over, so the offset stays put.
        engine.nextStage();
        secrets = engine.secrets();
        applyTimeBonus();
        ensureEnoughModules();
        buildTurns();
        notice = "";
        render();
    }

    @Override
    public void onReplaySame() {
        stageStats.clear();
        roleSwapPair = null;
        swappedThisStage = false;
        blackoutCountdown = 9;
        actionsThisStage = 0;
        strikesThisStage = 0;
        resultRecorded = false;
        engine.replay(true);
        secrets = engine.secrets();
        applyTimeBonus();
        ensureEnoughModules();
        buildTurns();
        notice = "";
        render();
    }

    @Override
    public void onReplayNew() {
        stageStats.clear();
        roleSwapPair = null;
        swappedThisStage = false;
        blackoutCountdown = 9;
        actionsThisStage = 0;
        strikesThisStage = 0;
        resultRecorded = false;
        engine.replay(false);
        secrets = engine.secrets();
        applyTimeBonus();
        ensureEnoughModules();
        buildTurns();
        notice = "";
        render();
    }

    @Override
    public void onOpenManual() {
        sound.ui();
        startActivity(new android.content.Intent(this, ManualActivity.class));
    }

    @Override
    public void onHandOff() {
        sound.ui();
        String from = currentPlayer();
        turns.advance();
        Diag.log("handoff from=" + from + " to=" + currentPlayer()
                + " index=" + turns.index() + "/" + turns.size());
        covering = true;
        notice = "";
        render();
    }

    /** Jump back to the first turn (the deaf player) without restarting the stage. */
    private void backToInfoPhase() {
        turns.backToInfo();
        covering = true;
        notice = "";
        render();
    }

    private JSONObject action(String kind, int index, long duration, boolean value) {
        JSONObject a = new JSONObject();
        try {
            a.put(Protocol.K_TYPE, Protocol.ACTION);
            a.put(Protocol.K_KIND, kind);
            a.put(Protocol.K_INDEX, index);
            a.put(Protocol.K_DURATION, duration);
            a.put(Protocol.K_VALUE, value);
        } catch (JSONException ignored) {
        }
        return a;
    }

    // ---------------------------------------------------------------- drawing

    private void render() {
        try {
            renderInternal();
            syncClock();
        } catch (RuntimeException e) {
            Diag.log("RENDER FAILED: " + e);
            setContentView(recoveryScreen(e));
        }
    }

    /** Shown if a screen could not be built: the round can still move on. */
    private View recoveryScreen(RuntimeException e) {
        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "حصلت مشكلة في الشاشة"));
        root.addView(Ui.muted(this, String.valueOf(e)));
        Button next = Ui.primary(this, "الدور التالي");
        next.setOnClickListener(v -> {
            covering = true;
            turns.advance();
            render();
        });
        root.addView(next);
        Button copy = Ui.secondary(this, "انسخ اللوج");
        copy.setOnClickListener(v -> {
            android.content.ClipboardManager clipboard =
                    (android.content.ClipboardManager) getSystemService(android.content.Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Monkey Bomb log", Diag.dump()));
                android.widget.Toast.makeText(this, "اتنسخ. ابعته لزياد.", android.widget.Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(copy);
        Button log = Ui.secondary(this, "افتح اللوج");
        log.setOnClickListener(v -> startActivity(new android.content.Intent(this, DiagnosticsActivity.class)));
        root.addView(log);
        return root;
    }

    private void renderInternal() {
        if (vote != null) {
            setContentView(voteScreen());
            return;
        }
        if (peeking) {
            setContentView(peekScreen());
            return;
        }
        if (showRoles && engine.playing()) {
            setContentView(rolesScreen());
            return;
        }
        Diag.log("render cover=" + covering + " playing=" + engine.playing()
                + " turn=" + turns.index() + "/" + turns.size() + " role=" + currentRole());
        if (!engine.playing()) {
            setContentView(resultScreen());
            return;
        }
        if (covering) {
            setContentView(coverScreen());
            return;
        }
        Module module = engine.activeModule();
        String role = currentRole();
        Module.ViewSpec spec = null;
        if (module != null) {
            if (Roles.seesColors(role)) {
                spec = module.deafView();
            } else if (Roles.seesManual(role)) {
                spec = module.muteView();
            } else if (Roles.canTouch(role)) {
                spec = module.blindView();
            }
        }
        if (Roles.canTouch(role) && needsCode()) {
            setContentView(lockScreen());
            return;
        }
        LinearLayout root = GameView.build(this, engine, role, spec, false, notice,
                names.get(0), names.subList(1, Math.min(names.size(), 7)), true, true, this);
        root.addView(header(), 0);
        armInfoLock(role);
        nameHandoffButton(root);
        if (engine.activeModule() == null) {
            // No module left to show: give a way forward instead of a dead screen.
            Button skip = Ui.small(this, "الدور التالي", Ui.CARD2, Ui.YELLOW);
            skip.setOnClickListener(v -> onHandOff());
            root.addView(skip);
        }
        setContentView(root);
    }

    /** Who plays which role this stage. Never any puzzle information. */
    private View rolesScreen() {
        LinearLayout root = Ui.screen(this);
        TextView title = Ui.title(this, "أدوار المرحلة " + engine.stage());
        title.setGravity(Gravity.CENTER);
        root.addView(title);
        LinearLayout inner = Ui.scrollBody(this, root);
        TextView line = Ui.muted(this, "اقروها مرة واحدة بصوت عالي، وبعدها كل واحد ياخد الموبايل في دوره.");
        line.setGravity(Gravity.CENTER);
        line.setTextSize(12);
        inner.addView(line);

        for (int i = 0; i < names.size(); i++) {
            String role = roleOfPlayer(i);
            LinearLayout card = Ui.card(this);
            card.setBackground(Ui.cardBackground(this, Ui.CARD, roleAccent(role)));
            LinearLayout row = Ui.row(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout text = new LinearLayout(this);
            text.setOrientation(LinearLayout.VERTICAL);
            TextView name = Ui.body(this, names.get(i) + " — " + Roles.title(role));
            name.setTextSize(15);
            name.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            text.addView(name);
            TextView job = Ui.muted(this, Roles.shortJob(role));
            job.setTextSize(12);
            job.setLineSpacing(Ui.dp(this, 2), 1f);
            text.addView(job);
            row.addView(text, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(Ui.dot(this, roleAccent(role), 34));
            card.addView(row);
            inner.addView(card);
        }

        Button start = Ui.primary(this, "يلا نبدأ");
        start.setOnClickListener(v -> {
            showRoles = false;
            covering = true;
            render();
        });
        root.addView(start);
        currentRoot = root;
        setContentView(root);
        return root;
    }

    /** Always shows whose turn it is and where they sit in the order. */
    private LinearLayout header() {
        infoClock = Ui.muted(this, "");
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.VERTICAL);
        TextView who = Ui.body(this, currentPlayer() + " — " + Roles.title(currentRole()));
        who.setTextSize(18);
        who.setTypeface(Typeface.DEFAULT_BOLD);
        bar.addView(who);
        if (engine.boss()) {
            bar.addView(Ui.muted(this, "بوس: كل الموديولات في مرحلة واحدة — لازم تتكلموا كلكم."));
        }
        bar.addView(Ui.muted(this, "دور " + currentPlayer() + " · " + (turns.index() + 1) + " من " + turns.size()
                + " · فاضل " + Math.max(0, turns.size() - turns.index() - 1) + " دور"));
        android.widget.ProgressBar progress = new android.widget.ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        progress.setMax(Math.max(1, turns.size()));
        progress.setProgress(Math.min(turns.size(), turns.index() + 1));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 6));
        plp.topMargin = Ui.dp(this, 4);
        progress.setLayoutParams(plp);
        bar.addView(progress);
        if (infoClock != null && infoLeft > 0 && !Roles.canTouch(currentRole())) {
            bar.addView(infoClock);
        }
        if (new Settings(this).diagnostics()) {
            TextView status = Ui.muted(this, "دور " + turns.index() + "/" + turns.size()
                    + " · موديول " + (engine.activeIndex() + 1) + "/" + Math.max(1, engine.moduleCount())
                    + " · " + engine.status());
            status.setTextSize(11);
            bar.addView(status);
        }
        LinearLayout buttons = Ui.row(this);
        Button peek = Ui.small(this, "شوف دوري", Ui.CARD2, Ui.GREEN);
        peek.setOnClickListener(v -> openPeek());
        buttons.addView(peek);
        if (turns.index() != 0) {
            Button info = Ui.small(this, "معلومات تانية", Ui.CARD2, Ui.YELLOW);
            info.setOnClickListener(v -> backToInfoPhase());
            buttons.addView(info);
        }
        Button nextTurn = Ui.small(this, "الدور التالي", Ui.CARD2, Ui.TEXT);
        nextTurn.setOnClickListener(v -> onHandOff());
        buttons.addView(nextTurn);
        bar.addView(buttons);
        return bar;
    }

    private View coverScreen() {
        LinearLayout root = Ui.screen(this);
        root.setGravity(Gravity.CENTER);
        root.setBackground(Ui.cardBackground(this, Ui.CARD, roleAccent(currentRole())));

        TextView hand = new TextView(this);
        hand.setText("سلم الموبايل لـ " + currentPlayer() + "\nإنت " + Roles.title(currentRole()));
        hand.setTextSize(28);
        hand.setTextColor(Ui.TEXT);
        hand.setTypeface(Typeface.DEFAULT_BOLD);
        hand.setGravity(Gravity.CENTER);
        root.addView(hand);

        TextView role = Ui.muted(this, "إنت " + Roles.title(currentRole())
                + " · دور " + (turns.index() + 1) + " من " + turns.size());
        role.setGravity(Gravity.CENTER);
        root.addView(role);

        root.addView(Ui.muted(this, "الشاشة دي مخفية عشان محدش يشوف معلومات الدور اللي قبله."));

        TextView clock = new TextView(this);
        clock.setId(R.id.game_clock);
        clock.setText(Ui.mmss(engine.secondsLeft()));
        clock.setTextSize(40);
        clock.setTextColor(engine.secondsLeft() <= 30 ? Ui.RED : Ui.YELLOW);
        clock.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        clock.setGravity(Gravity.CENTER);
        root.addView(clock);
        root.addView(Ui.muted(this, "الوقت شغال. مفيش إيقاف."));

        Button peekHere = Ui.button(this, "شوف دوري", Ui.CARD2, Ui.GREEN);
        peekHere.setOnClickListener(v -> openPeek());
        root.addView(peekHere);

        Button ready = Ui.button(this, "أنا جاهز", Ui.YELLOW, 0xFF101010);
        ready.setOnClickListener(v -> {
            sound.ui();
            covering = false;
            render();
        });
        root.addView(ready);
        return root;
    }

    /** Victory or defeat: a full screen that stays until somebody chooses. */
    private View resultScreen() {
        boolean won = Protocol.STATUS_DEFUSED.equals(engine.status());
        resultShownAt = System.currentTimeMillis();
        Diag.log("result screen won=" + won + " status=" + engine.status()
                + " strikes=" + engine.strikes() + " secs=" + engine.secondsLeft());

        LinearLayout root = Ui.screen(this);
        LinearLayout inner = Ui.scrollBody(this, root);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setGravity(Gravity.CENTER);
        head.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 8));
        head.addView(Ui.glow(this, won ? Ui.GREEN : Ui.RED, 120));
        TextView title = Ui.title(this, won ? "القنبلة اتفكت" : "القنبلة انفجرت");
        title.setTextColor(won ? Ui.TEXT : Ui.RED);
        title.setGravity(Gravity.CENTER);
        head.addView(title);
        TextView subtitle = Ui.muted(this, won
                ? "مرحلة " + engine.stage() + (engine.strikes() == 0
                        ? " خلصت من غير ولا غلطة" : " خلصت بـ" + engine.strikes() + " غلطة")
                : (engine.secondsLeft() <= 0 ? "الوقت خلص"
                        : engine.strikes() + " غلطات، والتالتة كانت في " + engine.moduleTitle()));
        subtitle.setGravity(Gravity.CENTER);
        head.addView(subtitle);
        inner.addView(head);

        LinearLayout numbers = Ui.row(this);
        numbers.addView(statBox("الوقت اللي فاضل", Ui.mmss(engine.secondsLeft()),
                won ? Ui.GREEN : Ui.TEXT));
        numbers.addView(statBox("الغلطات", engine.strikes() + " / " + engine.maxStrikes(),
                engine.strikes() == 0 ? Ui.GREEN : Ui.RED));
        inner.addView(numbers);

        if (!won) {
            Module last = engine.activeModule();
            String solution = last == null ? "" : last.solution();
            if (!solution.isEmpty()) {
                LinearLayout card = Ui.card(this);
                card.setBackground(Ui.cardBackground(this, Ui.CARD, Ui.RED));
                card.addView(Ui.body(this, "كان الحل الصح إيه؟"));
                TextView line = Ui.rules(this, solution);
                line.setTextSize(17);
                card.addView(line);
                inner.addView(card);
            }
            LinearLayout two = Ui.row(this);
            two.addView(statBox("وصلتوا لحد", (engine.activeIndex() + 1) + " / "
                    + Math.max(1, engine.moduleCount()), Ui.TEXT));
            two.addView(statBox("النقاط", "0", Ui.MUTED));
            inner.addView(two);
        } else {
            LinearLayout points = Ui.card(this);
            points.addView(Ui.body(this, "النقاط"));
            points.addView(Ui.statRow(this, "قنابل اتفكت × المرحلة",
                    String.valueOf(Score.base(engine.moduleCount(), engine.stage())), Ui.TEXT));
            points.addView(Ui.statRow(this, "ثواني فاضلة",
                    "+" + Score.timeBonus(engine.secondsLeft()), Ui.GREEN));
            points.addView(Ui.statRow(this, "من غير غلطات",
                    "+" + Score.cleanBonus(engine.strikes()), Ui.GREEN));
            if (engine.points() > 0) {
                points.addView(Ui.statRow(this, "بونص السرعة", "+" + engine.points(), Ui.GREEN));
            }
            points.addView(Ui.statRow(this, "المجموع", String.valueOf(Score.total(
                    engine.moduleCount(), engine.stage(), engine.secondsLeft(),
                    engine.strikes(), engine.points())), Ui.YELLOW));
            inner.addView(points);
        }
        if (notice != null && !notice.isEmpty()) {
            inner.addView(Ui.muted(this, notice));
        }

        LinearLayout team = Ui.card(this);
        team.addView(Ui.body(this, "الفريق في المرحلة دي"));
        for (int i = 0; i < names.size(); i++) {
            String role = roleOfPlayer(i);
            team.addView(Ui.muted(this, names.get(i) + " — " + Roles.title(role)
                    + ": " + Roles.shortJob(role)));
        }
        inner.addView(team);

        if (!stageStats.isEmpty()) {
            LinearLayout accuracy = Ui.card(this);
            accuracy.addView(Ui.body(this, "دقة كل لاعب في المرحلة دي"));
            java.util.List<String> who = new java.util.ArrayList<>();
            java.util.List<int[]> stageNumbers = new java.util.ArrayList<>();
            for (int i = 0; i < names.size(); i++) {
                int[] pair = stageStats.get(names.get(i));
                if (pair == null) {
                    continue;
                }
                who.add(names.get(i));
                stageNumbers.add(pair);
                accuracy.addView(Ui.muted(this, Accuracy.line(names.get(i), pair[0], pair[1])));
            }
            String best = Accuracy.best(who, stageNumbers);
            if (best != null) {
                accuracy.addView(Ui.body(this, "أدق لاعب: " + best));
                int index = who.indexOf(best);
                if (index >= 0) {
                    progress.recordAccuracy(best,
                            Accuracy.percent(stageNumbers.get(index)[0], stageNumbers.get(index)[1]));
                }
            }
            inner.addView(accuracy);
        }

        LinearLayout roles = Ui.card(this);
        roles.addView(Ui.body(this, "الأدوار في المرحلة الجاية"));
        for (int i = 0; i < names.size(); i++) {
            String nextRole = RoleTeams.roleOf(names.size(), i, engine.stage() + 1, offset, saboteurOn);
            roles.addView(Ui.muted(this, names.get(i) + " — " + Roles.title(nextRole)));
        }
        inner.addView(roles);

        if (saboteurOn && names.size() == Roles.MAX_PLAYERS) {
            Button voteButton = Ui.button(this, "تصويت: مين المخرب؟", Ui.BLUE, 0xFF101010);
            guard(voteButton, this::startVote);
            inner.addView(voteButton);
        }

        Button next = Ui.button(this, won ? "المرحلة التالية" : "حاولوا تاني",
                won ? Ui.YELLOW : Ui.RED, 0xFF101010);
        guard(next, this::onNextStage);
        inner.addView(next);

        Button again = Ui.button(this, "نفس اللغز تاني", Ui.CARD, Ui.TEXT);
        guard(again, this::onReplaySame);
        inner.addView(again);

        Button fresh = Ui.button(this, "لغز جديد", Ui.CARD, Ui.TEXT);
        guard(fresh, this::onReplayNew);
        inner.addView(fresh);

        Button exit = Ui.button(this, "خروج", Ui.CARD, Ui.RED);
        guard(exit, this::confirmExit);
        inner.addView(exit);

        setContentView(root);
        return root;
    }

    /**
     * The tap that solved the last module lands where the tools were, so the result
     * screen ignores taps for a moment: nobody leaves it by accident.
     */
    private void guard(View button, Runnable action) {
        button.setOnClickListener(v -> {
            if (System.currentTimeMillis() - resultShownAt < 700) {
                return;
            }
            action.run();
        });
    }

    /** Leaving is a choice, so it asks first. */
    private void confirmExit() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("تخرج من اللعبة؟")
                .setMessage("نتيجة المرحلة اتحفظت.")
                .setPositiveButton("خروج", (dialog, which) -> finish())
                .setNegativeButton("كمل", null)
                .show();
    }


    /** One number with its label under it, like the mockup's stat boxes. */
    private LinearLayout statBox(String label, String value, int color) {
        LinearLayout box = Ui.card(this);
        box.setGravity(Gravity.CENTER);
        TextView v = Ui.bigNumber(this, value, color);
        v.setTextSize(24);
        box.addView(v);
        box.addView(Ui.muted(this, label));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginEnd(Ui.dp(this, 6));
        box.setLayoutParams(lp);
        return box;
    }


    /** The round clock only runs while the blind player is actually working. */
    private void syncClock() {
        if (engine == null || !engine.playing()) {
            return;
        }
        boolean run = ClockGate.shouldRun(currentRole(), covering);
        if (run && engine.paused()) {
            engine.resume();
        } else if (!run && !engine.paused()) {
            engine.pause();
        }
    }

    private void renderClock() {
        View progressView = findViewById(R.id.game_progress);
        if (progressView instanceof android.widget.ProgressBar) {
            android.widget.ProgressBar bar = (android.widget.ProgressBar) progressView;
            int total = Math.max(1, engine.totalSeconds());
            bar.setMax(total);
            bar.setProgress(Math.max(0, Math.min(total, engine.secondsLeft())));
        }
        View clock = findViewById(R.id.game_clock);
        if (clock instanceof ClockView) {
            ((ClockView) clock).set(engine.secondsLeft(), engine.totalSeconds(), engine.playing());
        } else if (clock instanceof TextView) {
            ((TextView) clock).setText(Ui.mmss(engine.secondsLeft()));
            ((TextView) clock).setTextColor(engine.secondsLeft() <= 30 ? Ui.RED
                    : (covering ? Ui.YELLOW : Ui.TEXT));
        }
    }

    /** Back never reveals the previous role: it goes to a cover screen instead. */
    @Override
    public void onBackPressed() {
        if (covering) {
            super.onBackPressed();
            return;
        }
        covering = true;
        render();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (engine != null && engine.playing()) {
            engine.pause();
            Diag.log("paused (background)");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Coming back from the background must never leave the screen stale.
        if (engine != null) {
            if (turns.isEmpty()) {
                buildTurns();
            }
            render();
        }
    }

    @Override
    protected void onDestroy() {
        infoHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
        if (engine != null) {
            engine.stopClock();
        }
        if (sound != null) {
            sound.release();
        }
    }

    // ---------------------------------------------------------------- 3 to 7 players

    private static int roleAccent(String role) {
        if (Roles.DEAF.equals(role)) {
            return Ui.BLUE;
        }
        if (Roles.MUTE.equals(role)) {
            return Ui.YELLOW;
        }
        if (Roles.HOUR.equals(role)) {
            return Ui.GREEN;
        }
        if (Roles.ELEC.equals(role)) {
            return Ui.YELLOW_LIGHT;
        }
        if (Roles.KEY.equals(role)) {
            return Ui.BLUE;
        }
        if (Roles.SABOT.equals(role)) {
            return Ui.RED;
        }
        return Ui.MUTED;
    }

    private static String roleGlyph(String role) {
        if (Roles.DEAF.equals(role)) {
            return Icons.ROLE_DEAF;
        }
        if (Roles.MUTE.equals(role) || Roles.ELEC.equals(role)) {
            return Icons.ROLE_MUTE;
        }
        if (Roles.HOUR.equals(role) || Roles.KEY.equals(role)) {
            return Icons.ROLE_HOUR;
        }
        if (Roles.SABOT.equals(role)) {
            return Icons.ROLE_SABOT;
        }
        return Icons.ROLE_BLIND;
    }

    /** From six players on, the bomb stays shut until the keyholder's code is typed. */
    private boolean needsCode() {
        return names.size() >= 6 && secrets != null && !unlocked;
    }

    /** Fifteen seconds of information, then the screen locks itself. */
    private void armInfoLock(String role) {
        if (engine == null || !engine.playing() || Roles.canTouch(role)) {
            return;
        }
        if (armedTurn == turns.index()) {
            return;
        }
        armedTurn = turns.index();
        infoLeft = 15;
        infoHandler.removeCallbacksAndMessages(null);
        tickInfo();
    }

    private void tickInfo() {
        if (infoClock != null) {
            infoClock.setText("معلوماتك: " + Math.max(0, infoLeft) + " ثانية وبعدها الشاشة تقفل");
        }
        if (infoLeft <= 0) {
            infoHandler.removeCallbacksAndMessages(null);
            // The screen locks itself and the phone moves on by itself.
            turns.advance();
            armedTurn = -1;
            covering = true;
            notice = "الوقت خلص — الشاشة اتقفلت. سلّم الموبايل للي بعده.";
            render();
            return;
        }
        infoLeft--;
        infoHandler.postDelayed(this::tickInfo, 1000);
    }

    /** The keyholder's code, typed on the blind player's own screen. */
    private View lockScreen() {
        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "القنبلة مقفولة"));
        root.addView(Ui.muted(this, "صاحب المفتاح شايف الكود. اكتبه هنا وبعدها الأدوات هتفتح."));

        TextView entry = Ui.title(this, codeEntry.isEmpty() ? "_ _ _" : spaced(codeEntry));
        entry.setGravity(Gravity.CENTER);
        entry.setTextColor(Ui.YELLOW);
        root.addView(entry);
        if (!notice.isEmpty()) {
            root.addView(Ui.muted(this, notice));
        }

        LinearLayout pad = new LinearLayout(this);
        pad.setOrientation(LinearLayout.VERTICAL);
        pad.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        String[][] rows = {{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"امسح", "0", "افتح"}};
        for (String[] row : rows) {
            LinearLayout line = Ui.row(this);
            for (String key : row) {
                Button b = Ui.button(this, key, "امسح".equals(key) || "افتح".equals(key) ? Ui.CARD : Ui.CARD2, Ui.TEXT);
                b.setOnClickListener(v -> onKey(key));
                line.addView(b);
            }
            pad.addView(line);
        }
        root.addView(pad);
        return root;
    }

    private void onKey(String key) {
        if ("امسح".equals(key)) {
            codeEntry = "";
            notice = "";
            render();
            return;
        }
        if ("افتح".equals(key)) {
            if (secrets != null && secrets.matchesCode(codeEntry)) {
                unlocked = true;
                notice = "";
                Diag.log("code unlocked by " + currentPlayer());
            } else {
                notice = "الكود غلط — اسأل صاحب المفتاح تاني.";
                codeEntry = "";
            }
            render();
            return;
        }
        if (codeEntry.length() < 3) {
            codeEntry = codeEntry + key;
        }
        if (codeEntry.length() == 3 && secrets != null && secrets.matchesCode(codeEntry)) {
            unlocked = true;
            notice = "";
        }
        render();
    }

    private static String spaced(String code) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < code.length(); i++) {
            if (i > 0) {
                b.append(' ');
            }
            b.append(code.charAt(i));
        }
        return b.toString();
    }

    /** Everybody says who they think the saboteur is, one phone pass at a time. */
    private void startVote() {
        vote = new Vote(names.size());
        voteIndex = 0;
        render();
    }

    private View voteScreen() {
        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "تصويت: مين المخرب؟"));
        LinearLayout inner = Ui.scrollBody(this, root);
        inner.addView(Ui.muted(this, names.get(voteIndex)
                + "، اختار مين في رأيك المخرب. مفيش حد هيعرف اختيارك."));
        for (int i = 0; i < names.size(); i++) {
            if (i == voteIndex) {
                continue;
            }
            final int suspect = i;
            Button b = Ui.button(this, names.get(i), Ui.CARD, Ui.TEXT);
            b.setOnClickListener(v -> {
                vote.cast(voteIndex, suspect);
                voteIndex++;
                if (voteIndex >= names.size()) {
                    finishVote();
                } else {
                    render();
                }
            });
            inner.addView(b);
        }
        setContentView(root);
        return root;
    }

    private void finishVote() {
        int saboteurSeat = -1;
        for (int i = 0; i < names.size(); i++) {
            if (Roles.isSaboteur(roleOfPlayer(i))) {
                saboteurSeat = i;
            }
        }
        boolean caught = saboteurSeat >= 0 && vote != null && vote.caught(saboteurSeat);
        pendingBonusSeconds = caught ? 30 : 0;
        vote = null;
        voteIndex = 0;
        notice = caught
                ? "الفريق كشف المخرب — بونص +30 ثانية في المرحلة الجاية."
                : (saboteurSeat >= 0 ? "المخرب لسه مستخبي — مفيش بونص." : "مفيش مخرب في المرحلة دي.");
        Diag.log("vote caught=" + caught + " saboteurSeat=" + saboteurSeat);
        render();
    }

    // ---------------------------------------------------------------- peek at my role

    private void openPeek() {
        peeking = true;
        peekPlayer = -1;
        render();
    }

    /** Names the big handoff button after the player who gets the phone next. */
    private void nameHandoffButton(LinearLayout root) {
        View button = root.findViewById(R.id.game_handoff);
        if (!(button instanceof Button)) {
            return;
        }
        TurnQueue.Turn next = turns.peekNext();
        if (next == null) {
            return;
        }
        String who = next.player >= 0 && next.player < names.size() ? names.get(next.player) : "اللاعب اللي بعده";
        ((Button) button).setText("سلّم لـ " + who);
    }

    /**
     * "شوف دوري": pick your name, hold the button to read your own role, let go and the
     * screen hides it again. No countdown, and it returns to exactly where you were.
     */
    private View peekScreen() {
        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "شوف دوري"));

        if (peekPlayer < 0) {
            LinearLayout inner = Ui.scrollBody(this, root);
            inner.addView(Ui.muted(this, "اختار اسمك. هتشوف دورك ومعلوماتك في أي وقت، ومفيش عدّ ثواني هنا."));
            for (int i = 0; i < names.size(); i++) {
                final int seat = i;
                Button b = Ui.button(this, names.get(i) + " — " + Roles.title(roleOfPlayer(i)),
                        Ui.CARD, Ui.TEXT);
                b.setOnClickListener(v -> {
                    peekPlayer = seat;
                    render();
                });
                inner.addView(b);
            }
        } else {
            String role = roleOfPlayer(peekPlayer);
            LinearLayout card = Ui.card(this);
            card.setBackground(Ui.cardBackground(this, Ui.CARD, roleAccent(role)));
            LinearLayout head = Ui.row(this);
            head.addView(Icons.glyph(this, roleGlyph(role), 34));
            TextView name = Ui.body(this, names.get(peekPlayer) + " — " + Roles.title(role));
            name.setTextSize(19);
            name.setTextColor(roleAccent(role));
            name.setPadding(Ui.dp(this, 10), 0, 0, 0);
            head.addView(name);
            card.addView(head);
            card.addView(Ui.rules(this, Roles.job(role)));

            final LinearLayout secret = new LinearLayout(this);
            secret.setOrientation(LinearLayout.VERTICAL);
            secret.setVisibility(View.GONE);
            Module module = engine.activeModule();
            if (module != null && (Roles.seesColors(role) || Roles.canTouch(role))) {
                Module.ViewSpec own = Roles.seesColors(role) ? module.deafView() : module.blindView();
                secret.addView(ModuleViews.panel(this,
                        ModuleViews.create(this, module.id(), own, false, false, null)));
            }
            if (Roles.seesManual(role) && module != null) {
                for (String line : module.muteView().lines) {
                    TextView rule = Ui.rules(this, line);
                    rule.setTextSize(19);
                    secret.addView(rule);
                }
            }
            for (String line : RoleInfo.lines(role, names.size(), engine.secondsLeft(),
                    engine.strikes(), engine.maxStrikes(), secrets, engine.lastStrikeReason())) {
                secret.addView(Ui.rules(this, line));
            }
            card.addView(secret);
            root.addView(card);

            Button hold = Ui.button(this, "اضغط وامسك لتشوف معلوماتك", Ui.YELLOW, 0xFF101010);
            hold.setOnTouchListener((v, event) -> {
                if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                    secret.setVisibility(View.VISIBLE);
                } else if (event.getAction() == android.view.MotionEvent.ACTION_UP
                        || event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                    secret.setVisibility(View.GONE);
                }
                return true;
            });
            root.addView(hold);
        }

        Button back = Ui.button(this, "رجوع", Ui.CARD, Ui.TEXT);
        back.setOnClickListener(v -> {
            peeking = false;
            peekPlayer = -1;
            render();
        });
        root.addView(back);
        setContentView(root);
        return root;
    }

    /**
     * The bomb feels alive: it pulses faster as the clock runs down, and the whole
     * screen goes red in the last ten seconds.
     */
    private void applyDanger() {
        if (currentRoot == null || !engine.playing()) {
            return;
        }
        int left = engine.secondsLeft();
        ModuleViews.danger = left;
        float red = left <= 10 ? 0.32f : (left <= 30 ? 0.12f : 0f);
        currentRoot.setBackgroundColor(red <= 0f ? Ui.BG : Ui.mix(Ui.BG, Ui.RED, red));
        if (new Settings(this).reduceMotion() || left > 30) {
            return;
        }
        View bomb = currentRoot.findViewById(R.id.game_bomb);
        if (bomb == null) {
            return;
        }
        long duration = left <= 10 ? 90 : 180;
        bomb.animate().scaleX(1.02f).scaleY(1.02f).setDuration(duration)
                .withEndAction(() -> bomb.animate().scaleX(1f).scaleY(1f).setDuration(duration).start())
                .start();
    }

    /** The explosion shakes the screen itself, unless motion is reduced. */
    private void shakeScreen() {
        if (new Settings(this).reduceMotion()) {
            return;
        }
        // A flash of fire over the whole screen, then back to normal.
        if (currentRoot != null) {
            currentRoot.setBackgroundColor(0xFFFFB300);
            currentRoot.postDelayed(() -> {
                if (currentRoot != null) {
                    currentRoot.setBackgroundColor(Ui.BG);
                }
            }, 240);
        }
        View decor = getWindow().getDecorView();
        android.animation.ObjectAnimator shake = android.animation.ObjectAnimator.ofFloat(
                decor, "translationX", 0f, 26f, -22f, 18f, -12f, 8f, 0f);
        shake.setDuration(520);
        shake.start();
    }
}
