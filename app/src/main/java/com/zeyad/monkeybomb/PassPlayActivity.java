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
 * Pass & Play for 3 to 6 players on one phone.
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
    private List<Integer> turns = new ArrayList<>();
    private int turnIndex;
    private boolean covering = true;
    private String notice = "";
    private int lastActive = -1;
    private int actionsThisStage;
    private int strikesThisStage;
    private boolean resultRecorded;
    private final Beep beep = new Beep();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        // Keeps the game off the recent-apps preview and out of screenshots.
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);

        roster = new Roster(this);
        names.addAll(roster.names());
        while (names.size() < Roster.MIN_PLAYERS) {
            names.add("لاعب " + (names.size() + 1));
        }

        progress = new Progress(this);
        engine = new HostEngine();
        engine.setProgress(progress);
        engine.configure(getIntent().getStringExtra("gameMode"),
                getIntent().getIntExtra("stage", 1),
                getIntent().getStringArrayListExtra("customModules"),
                getIntent().getIntExtra("customStrikes", 3),
                getIntent().getIntExtra("customDifficulty", 2),
                getIntent().getIntExtra("timer", 300));
        engine.setSurprisesEnabled(new Settings(this).surprises());
        manualRoles = getIntent().getIntArrayExtra("manualRoles");
        offset = random.nextInt(Roles.ALL.length);
        engine.setRoleOffset(offset);
        engine.setListener(this);
        engine.start();
        lastActive = engine.activeIndex();
        buildTurns();
        render();
    }

    // ---------------------------------------------------------------- roles and turns

    private String roleOfPlayer(int playerIndex) {
        if (manualRoles != null && playerIndex < manualRoles.length) {
            int index = Math.floorMod(manualRoles[playerIndex] + (engine.stage() - 1), Roles.ALL.length);
            return Roles.ALL[index];
        }
        return RoleTeams.roleOf(playerIndex, engine.stage(), offset);
    }

    /** Info phase first (deaf team, then mute team), then the blind team executes. */
    private void buildTurns() {
        turns = new ArrayList<>();
        for (String role : Roles.ALL) {
            for (int i = 0; i < names.size(); i++) {
                if (role.equals(roleOfPlayer(i))) {
                    turns.add(i);
                }
            }
        }
        if (turns.isEmpty()) {
            // Never stall: worst case every player takes one turn in roster order.
            for (int i = 0; i < names.size(); i++) {
                turns.add(i);
            }
        }
        turnIndex = 0;
        covering = true;
    }

    private int firstBlindTurn() {
        for (int i = 0; i < turns.size(); i++) {
            if (Roles.BLIND.equals(roleOfPlayer(turns.get(i)))) {
                return i;
            }
        }
        return 0;
    }

    private String currentPlayer() {
        if (turns.isEmpty()) {
            return names.isEmpty() ? "لاعب" : names.get(0);
        }
        int index = Math.min(turnIndex, turns.size() - 1);
        return names.get(turns.get(index));
    }

    private String currentRole() {
        if (turns.isEmpty()) {
            return Roles.DEAF;
        }
        int index = Math.min(turnIndex, turns.size() - 1);
        return roleOfPlayer(turns.get(index));
    }

    // ---------------------------------------------------------------- engine callbacks

    @Override
    public void onChanged() {
        if (engine.activeIndex() != lastActive) {
            // A new module: the group sees the information again before anyone presses.
            lastActive = engine.activeIndex();
            buildTurns();
        }
        render();
    }

    @Override
    public void onTick() {
        renderClock();
        if (engine.playing() && engine.secondsLeft() <= 30 && new Settings(this).sound()) {
            beep.once();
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
        notice = reason;
        covering = false;
        if (!resultRecorded) {
            resultRecorded = true;
            boolean won = Protocol.STATUS_DEFUSED.equals(status);
            progress.recordSession(won);
        }
        render();
    }

    // ---------------------------------------------------------------- actions

    private void judge(JSONObject action) {
        int before = engine.strikes();
        engine.judge(action);
        int delta = Math.max(0, engine.strikes() - before);
        // Attribute the action to whoever is holding the phone right now.
        progress.recordPlayer(currentPlayer(), 1, delta);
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
        actionsThisStage = 0;
        strikesThisStage = 0;
        resultRecorded = false;
        offset = RoleTeams.nextOffset(offset);
        engine.setRoleOffset(offset);
        engine.nextStage();
        buildTurns();
        notice = "";
        render();
    }

    @Override
    public void onReplaySame() {
        actionsThisStage = 0;
        strikesThisStage = 0;
        resultRecorded = false;
        engine.replay(true);
        buildTurns();
        notice = "";
        render();
    }

    @Override
    public void onReplayNew() {
        actionsThisStage = 0;
        strikesThisStage = 0;
        resultRecorded = false;
        engine.replay(false);
        buildTurns();
        notice = "";
        render();
    }

    @Override
    public void onHandOff() {
        turnIndex++;
        if (turnIndex >= turns.size()) {
            // The blind team keeps executing; the info phase comes back with a new module.
            turnIndex = firstBlindTurn();
        }
        covering = true;
        notice = "";
        render();
    }

    /** Jump back to the first turn (the deaf player) without restarting the stage. */
    private void backToInfoPhase() {
        turnIndex = 0;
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
            } else if (Roles.hasTalkButton(role)) {
                spec = module.muteView();
            } else {
                spec = module.blindView();
            }
        }
        LinearLayout root = GameView.build(this, engine, role, spec, false, notice,
                names.get(0), names.subList(1, Math.min(names.size(), 6)), true, true, this);
        root.addView(header(), 0);
        setContentView(root);
    }

    /** Always shows whose turn it is and where they sit in the order. */
    private LinearLayout header() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.VERTICAL);
        TextView who = Ui.body(this, currentPlayer() + " — " + Roles.title(currentRole()));
        who.setTextSize(18);
        who.setTypeface(Typeface.DEFAULT_BOLD);
        bar.addView(who);
        bar.addView(Ui.muted(this, "دور " + (Math.min(turnIndex, turns.size() - 1) + 1) + " من " + turns.size()
                + " · " + names.size() + " لاعبين · المرحلة " + engine.stage()));
        if (turnIndex != 0) {
            Button info = Ui.small(this, "معلومات تانية", Ui.CARD2, Ui.YELLOW);
            info.setOnClickListener(v -> backToInfoPhase());
            bar.addView(info);
        }
        return bar;
    }

    private View coverScreen() {
        LinearLayout root = Ui.screen(this);
        root.setGravity(Gravity.CENTER);

        TextView hand = new TextView(this);
        hand.setText("سلم الموبايل لـ " + currentPlayer());
        hand.setTextSize(28);
        hand.setTextColor(Ui.TEXT);
        hand.setTypeface(Typeface.DEFAULT_BOLD);
        hand.setGravity(Gravity.CENTER);
        root.addView(hand);

        TextView role = Ui.muted(this, "دور " + (Math.min(turnIndex, turns.size() - 1) + 1) + " من " + turns.size());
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

        Button ready = Ui.button(this, "أنا جاهز", Ui.YELLOW, 0xFF101010);
        ready.setOnClickListener(v -> {
            covering = false;
            render();
        });
        root.addView(ready);
        return root;
    }

    /** Victory or defeat, with the whole group and how each one did. */
    private View resultScreen() {
        boolean won = Protocol.STATUS_DEFUSED.equals(engine.status());
        LinearLayout root = Ui.screen(this);
        TextView head = Ui.title(this, won ? "اتفكت القنبلة" : "انفجرت القنبلة");
        head.setTextColor(won ? Ui.GREEN : Ui.RED);
        root.addView(head);
        root.addView(Ui.body(this, "المرحلة " + engine.stage() + " · الصعوبة " + engine.difficulty()
                + " · الغلطات " + engine.strikes() + "/" + engine.maxStrikes()
                + " · الوقت الفاضل " + Ui.mmss(engine.secondsLeft())));

        LinearLayout card = Ui.card(this);
        card.addView(Ui.body(this, "الفريق"));
        for (String line : progress.playerLines(names)) {
            card.addView(Ui.muted(this, line));
        }
        root.addView(card);

        LinearLayout roles = Ui.card(this);
        roles.addView(Ui.body(this, "الأدوار في المرحلة الجاية"));
        for (int i = 0; i < names.size(); i++) {
            String nextRole = RoleTeams.roleOf(i, engine.stage() + 1, RoleTeams.nextOffset(offset));
            roles.addView(Ui.muted(this, names.get(i) + " — " + Roles.title(nextRole)));
        }
        root.addView(roles);

        Button next = Ui.button(this, "المرحلة التالية", Ui.YELLOW, 0xFF101010);
        next.setOnClickListener(v -> onNextStage());
        root.addView(next);

        Button again = Ui.button(this, "نفس اللغز تاني", Ui.CARD, Ui.TEXT);
        again.setOnClickListener(v -> onReplaySame());
        root.addView(again);

        Button fresh = Ui.button(this, "لغز جديد", Ui.CARD, Ui.TEXT);
        fresh.setOnClickListener(v -> onReplayNew());
        root.addView(fresh);

        Button done = Ui.button(this, "خلصنا", 0xFF000000, Ui.RED);
        done.setOnClickListener(v -> finish());
        root.addView(done);
        return root;
    }

    private void renderClock() {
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
    protected void onDestroy() {
        super.onDestroy();
        if (engine != null) {
            engine.stopClock();
        }
        beep.release();
    }
}
