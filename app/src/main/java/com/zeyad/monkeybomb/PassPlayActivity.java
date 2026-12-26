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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Pass & Play: three players on one phone. The same HostEngine judges everything;
 * between turns a black cover screen hides every trace of the previous role.
 */
public class PassPlayActivity extends Activity implements HostEngine.Listener, GameView.ActionListener {

    private HostEngine engine;
    private final Random random = new Random();
    private final List<String> players = new ArrayList<>(Arrays.asList("لاعب ١", "لاعب ٢", "لاعب ٣"));

    private int turnSeat;
    private boolean covering = true;
    private String notice = "";
    private final Beep beep = new Beep();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        engine = new HostEngine();
        engine.setProgress(new Progress(this));
        engine.configure(getIntent().getStringExtra("gameMode"),
                getIntent().getIntExtra("stage", 1),
                getIntent().getStringArrayListExtra("customModules"),
                getIntent().getIntExtra("customStrikes", 3),
                getIntent().getIntExtra("customDifficulty", 2),
                getIntent().getIntExtra("timer", 300));
        engine.setRoleOffset(random.nextInt(Roles.ALL.length));
        engine.setSurprisesEnabled(new Settings(this).surprises());
        engine.setListener(this);
        engine.start();
        turnSeat = 0;
        covering = true;
        render();
    }

    private String roleOfTurn() {
        return engine.roleOfSeat(turnSeat);
    }

    // ---------------------------------------------------------------- engine callbacks

    @Override
    public void onChanged() {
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
        render();
    }

    // ---------------------------------------------------------------- actions

    @Override
    public void onTap(int index) {
        engine.judge(action(Module.KIND_TAP, index, 0, false));
    }

    @Override
    public void onHold(long durationMs) {
        engine.judge(action(Module.KIND_HOLD, 0, durationMs, true));
    }

    @Override
    public void onToggle(int index, boolean value) {
        engine.judge(action(Module.KIND_TOGGLE, index, 0, value));
    }

    @Override
    public void onTalk() {
        engine.strike("حد اتكلم");
    }

    @Override
    public void onNextStage() {
        engine.nextStage();
        turnSeat = 0;
        covering = true;
        notice = "";
        render();
    }

    @Override
    public void onReplaySame() {
        engine.replay(true);
        turnSeat = 0;
        covering = true;
        notice = "";
        render();
    }

    @Override
    public void onReplayNew() {
        engine.replay(false);
        turnSeat = 0;
        covering = true;
        notice = "";
        render();
    }

    @Override
    public void onHandOff() {
        turnSeat = (turnSeat + 1) % 3;
        covering = true;
        notice = "";
        render();
    }

    private org.json.JSONObject action(String kind, int index, long duration, boolean value) {
        org.json.JSONObject a = new org.json.JSONObject();
        try {
            a.put(Protocol.K_TYPE, Protocol.ACTION);
            a.put(Protocol.K_KIND, kind);
            a.put(Protocol.K_INDEX, index);
            a.put(Protocol.K_DURATION, duration);
            a.put(Protocol.K_VALUE, value);
        } catch (org.json.JSONException ignored) {
        }
        return a;
    }

    // ---------------------------------------------------------------- drawing

    private void render() {
        if (covering && engine.playing()) {
            setContentView(coverScreen());
            return;
        }
        Module module = engine.activeModule();
        Module.ViewSpec spec = null;
        String role = roleOfTurn();
        if (module != null) {
            if (Roles.seesColors(role)) {
                spec = module.deafView();
            } else if (Roles.hasTalkButton(role)) {
                spec = module.muteView();
            } else {
                spec = module.blindView();
            }
        }
        setContentView(GameView.build(this, engine, role, spec, false, notice,
                players.get(0), players.subList(1, 3), true, true, this));
    }

    private View coverScreen() {
        LinearLayout root = Ui.screen(this);
        root.setGravity(Gravity.CENTER);

        TextView hand = new TextView(this);
        hand.setText("سلّم الموبايل لـ " + players.get(turnSeat));
        hand.setTextSize(28);
        hand.setTextColor(Ui.TEXT);
        hand.setTypeface(Typeface.DEFAULT_BOLD);
        hand.setGravity(Gravity.CENTER);
        root.addView(hand);

        TextView hint = Ui.muted(this, "الشاشة دي مخفية عشان محدش يشوف معلومات الدور اللي قبله.");
        hint.setGravity(Gravity.CENTER);
        root.addView(hint);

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

    private void renderClock() {
        View clock = findViewById(R.id.game_clock);
        if (clock instanceof TextView) {
            ((TextView) clock).setText(Ui.mmss(engine.secondsLeft()));
            ((TextView) clock).setTextColor(engine.secondsLeft() <= 30 ? Ui.RED
                    : (covering ? Ui.YELLOW : Ui.TEXT));
        }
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
