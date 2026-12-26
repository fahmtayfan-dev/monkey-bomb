package com.zeyad.monkeybomb;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The game screen. The host is the judge: it owns the modules, the clock and the
 * strikes, and it sends each phone only the view its role is allowed to see.
 */
public class GameActivity extends Activity {


    private boolean isHost;
    private String playerName;
    private int mySeat;
    private int timerSeconds = 300;
    private final List<String> endpoints = new ArrayList<>();
    private final List<String> names = new ArrayList<>();

    private NearbyConnectionManager mgr;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();

    // host only
    private List<Module> modules = new ArrayList<>();
    private int active;
    private int roleOffset;
    private StagePlan plan;
    private final List<String> customModules = new ArrayList<>();
    private String gameMode = "CAMPAIGN";
    private int maxStrikes = 3;
    private int customStrikes = 3;
    private int customDifficulty = 2;
    private Progress progress;

    // shared state
    private int stage = 1;
    private int strikes;
    private int secondsLeft;
    private String status = Protocol.STATUS_PLAYING;
    private String myRole = "";
    private String notice = "";
    private String moduleTitle = "";
    private String moduleProgress = "";

    // views held by a client phone
    private Module.ViewSpec deafSpec;
    private Module.ViewSpec muteSpec;
    private Module.ViewSpec blindSpec;

    private LinearLayout root;
    private TextView clockView;
    private TextView infoView;
    private long pressStartedAt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        isHost = "HOST".equals(getIntent().getStringExtra("mode"));
        playerName = getIntent().getStringExtra("name");
        mySeat = getIntent().getIntExtra("seat", 0);
        timerSeconds = getIntent().getIntExtra("timer", 300);
        ArrayList<String> eps = getIntent().getStringArrayListExtra("endpoints");
        if (eps != null) {
            endpoints.addAll(eps);
        }
        ArrayList<String> ns = getIntent().getStringArrayListExtra("names");
        if (ns != null) {
            names.addAll(ns);
        }
        String mode = getIntent().getStringExtra("gameMode");
        if (mode != null) {
            gameMode = mode;
        }
        stage = getIntent().getIntExtra("stage", 1);
        customStrikes = getIntent().getIntExtra("customStrikes", 3);
        customDifficulty = getIntent().getIntExtra("customDifficulty", 2);
        ArrayList<String> chosen = getIntent().getStringArrayListExtra("customModules");
        if (chosen != null) {
            customModules.addAll(chosen);
        }
        progress = new Progress(this);
        secondsLeft = timerSeconds;

        mgr = Net.get(this).manager();
        mgr.setListener(listener);

        if (isHost) {
            roleOffset = random.nextInt(Roles.ALL.length);
            buildRound();
            sendStartToEveryone();
            sendAllViews();
            broadcastState();
            startClock();
        }
        render();

        if (!isHost) {
            sendReady();
        }
    }

    // ---------------------------------------------------------------- rounds

    /** Builds this stage from the mode: campaign ladder, endless, or the host's custom setup. */
    private StagePlan buildPlan() {
        StagePlan base;
        if ("ENDLESS".equals(gameMode)) {
            base = Campaign.endless(stage, random);
        } else if ("CUSTOM".equals(gameMode)) {
            base = Campaign.custom(stage, customModules, Math.max(1, timerSeconds / 60), customStrikes, customDifficulty);
        } else {
            base = Campaign.campaign(stage);
        }
        // The host's clock setting always wins; the lobby seeds it from the plan.
        return new StagePlan(base.stage, base.modules, timerSeconds, base.maxStrikes, base.difficulty, base.label);
    }

    private void buildRound() {
        plan = buildPlan();
        maxStrikes = plan.maxStrikes;
        strikes = 0;
        secondsLeft = timerSeconds;
        status = Protocol.STATUS_PLAYING;
        modules = ModuleFactory.createAll(plan.modules);
        for (Module module : modules) {
            module.generate(random, plan.difficulty);
        }
        active = 0;
        myRole = roleOfSeat(0);
        updateLabels();
    }

    private void updateLabels() {
        if (modules.isEmpty() || active >= modules.size()) {
            moduleTitle = "";
            moduleProgress = "";
            return;
        }
        moduleTitle = modules.get(active).title();
        moduleProgress = modules.get(active).progress();
    }

    private String roleOfSeat(int seat) {
        return Roles.forSeat(seat, stage, roleOffset);
    }

    // ---------------------------------------------------------------- sending

    private void sendStartToEveryone() {
        for (int i = 0; i < endpoints.size(); i++) {
            try {
                JSONObject start = new JSONObject();
                start.put(Protocol.K_TYPE, Protocol.START);
                start.put(Protocol.K_SEAT, i + 1);
                start.put(Protocol.K_TIMER, timerSeconds);
                start.put(Protocol.K_STAGE, stage);
                JSONObject roster = new JSONObject();
                roster.put("host", playerName);
                for (int n = 0; n < names.size(); n++) {
                    roster.put("p" + n, names.get(n));
                }
                start.put(Protocol.K_PLAYERS, roster);
                mgr.send(endpoints.get(i), start.toString());
            } catch (JSONException ignored) {
            }
        }
    }

    private void sendAllViews() {
        for (int i = 0; i < endpoints.size(); i++) {
            sendViewsTo(endpoints.get(i), i + 1);
        }
    }

    /** One phone gets its role, the module name, and exactly one view. */
    private void sendViewsTo(String endpointId, int seat) {
        String role = roleOfSeat(seat);
        try {
            JSONObject roleMsg = new JSONObject();
            roleMsg.put(Protocol.K_TYPE, Protocol.ROLE);
            roleMsg.put(Protocol.K_ROLE, role);
            roleMsg.put(Protocol.K_STAGE, stage);
            roleMsg.put(Protocol.K_TIMER, timerSeconds);
            roleMsg.put(Protocol.K_SECONDS, secondsLeft);
            roleMsg.put(Protocol.K_STRIKES_MAX, maxStrikes);
            mgr.send(endpointId, roleMsg.toString());

            if (modules.isEmpty() || active >= modules.size()) {
                return;
            }
            Module module = modules.get(active);

            JSONObject head = new JSONObject();
            head.put(Protocol.K_TYPE, Protocol.MODULE);
            head.put(Protocol.K_MODULE, module.id());
            head.put(Protocol.K_TITLE, module.title());
            head.put(Protocol.K_PROGRESS, module.progress());
            mgr.send(endpointId, head.toString());

            JSONObject view = new JSONObject();
            if (Roles.seesColors(role)) {
                view.put(Protocol.K_TYPE, Protocol.VIEW_DEAF);
                view.put(Protocol.K_SPEC, Module.toJson(module.deafView()));
            } else if (Roles.hasTalkButton(role)) {
                view.put(Protocol.K_TYPE, Protocol.VIEW_MUTE);
                view.put(Protocol.K_SPEC, Module.toJson(module.muteView()));
            } else {
                view.put(Protocol.K_TYPE, Protocol.VIEW_BLIND);
                view.put(Protocol.K_SPEC, Module.toJson(module.blindView()));
            }
            mgr.send(endpointId, view.toString());
        } catch (JSONException ignored) {
        }
    }

    private void broadcastState() {
        if (!isHost) {
            return;
        }
        try {
            JSONObject state = new JSONObject();
            state.put(Protocol.K_TYPE, Protocol.STATE);
            state.put(Protocol.K_STAGE, stage);
            state.put(Protocol.K_SECONDS, secondsLeft);
            state.put(Protocol.K_STRIKES, strikes);
            state.put(Protocol.K_STRIKES_MAX, maxStrikes);
            state.put(Protocol.K_STATUS, status);
            state.put(Protocol.K_MODULE, moduleTitle);
            state.put(Protocol.K_PROGRESS, moduleProgress);
            mgr.broadcast(state.toString());
        } catch (JSONException ignored) {
        }
    }

    private void broadcastResult(String reason) {
        try {
            JSONObject result = new JSONObject();
            result.put(Protocol.K_TYPE, Protocol.RESULT);
            result.put(Protocol.K_STATUS, status);
            result.put(Protocol.K_REASON, reason);
            mgr.broadcast(result.toString());
        } catch (JSONException ignored) {
        }
        notice = reason;
    }

    private void startClock() {
        handler.removeCallbacksAndMessages(null);
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!Protocol.STATUS_PLAYING.equals(status)) {
                    return;
                }
                secondsLeft--;
                if (secondsLeft <= 0) {
                    secondsLeft = 0;
                    status = Protocol.STATUS_EXPLODED;
                    progress.recordResult(false, 0, stage);
                    broadcastState();
                    broadcastResult("خلص الوقت");
                    render();
                    return;
                }
                broadcastState();
                renderTopBarOnly();
                handler.postDelayed(this, 1000);
            }
        }, 1000);
    }

    // ---------------------------------------------------------------- judging

    private void judge(JSONObject action) {
        if (!isHost || !Protocol.STATUS_PLAYING.equals(status)) {
            return;
        }
        if (modules.isEmpty() || active >= modules.size()) {
            return;
        }
        Module module = modules.get(active);
        int result = module.apply(action);
        if (result == Module.IGNORED) {
            return;
        }
        if (result == Module.WRONG) {
            strike("إجراء غلط");
            return;
        }
        if (module.isSolved()) {
            active++;
            if (active >= modules.size()) {
                status = Protocol.STATUS_DEFUSED;
                handler.removeCallbacksAndMessages(null);
                progress.recordResult(true, secondsLeft, stage);
                if ("CAMPAIGN".equals(gameMode)) {
                    progress.unlockNext(stage);
                }
                broadcastState();
                broadcastResult("اتفكت القنبلة");
                render();
                return;
            }
        }
        updateLabels();
        sendAllViews();
        broadcastState();
        render();
    }

    private void strike(String reason) {
        if (!isHost || !Protocol.STATUS_PLAYING.equals(status)) {
            return;
        }
        strikes++;
        notice = reason;
        if (strikes >= maxStrikes) {
            status = Protocol.STATUS_EXPLODED;
            handler.removeCallbacksAndMessages(null);
            progress.recordResult(false, secondsLeft, stage);
            broadcastState();
            broadcastResult("٣ غلطات — انفجرت");
        } else {
            broadcastState();
        }
        render();
    }

    private void nextStage() {
        stage++;
        handler.removeCallbacksAndMessages(null);
        buildRound();
        sendAllViews();
        broadcastState();
        startClock();
        render();
    }

    // ---------------------------------------------------------------- network in

    private final NearbyConnectionManager.Listener listener = new NearbyConnectionManager.Listener() {
        @Override
        public void onMessage(String endpointId, String json) {
            try {
                JSONObject msg = new JSONObject(json);
                String type = msg.optString(Protocol.K_TYPE);
                if (Protocol.ACTION.equals(type) && isHost) {
                    judge(msg);
                } else if (Protocol.TALK.equals(type) && isHost) {
                    strike("حد اتكلم");
                } else if (Protocol.READY.equals(type) && isHost) {
                    int seat = endpoints.indexOf(endpointId) + 1;
                    if (seat > 0) {
                        sendViewsTo(endpointId, seat);
                    }
                } else if (Protocol.ROLE.equals(type)) {
                    myRole = msg.optString(Protocol.K_ROLE, myRole);
                    stage = msg.optInt(Protocol.K_STAGE, stage);
                    timerSeconds = msg.optInt(Protocol.K_TIMER, timerSeconds);
                    secondsLeft = msg.optInt(Protocol.K_SECONDS, secondsLeft);
                    maxStrikes = msg.optInt(Protocol.K_STRIKES_MAX, maxStrikes);
                    render();
                } else if (Protocol.MODULE.equals(type)) {
                    moduleTitle = msg.optString(Protocol.K_TITLE, "");
                    moduleProgress = msg.optString(Protocol.K_PROGRESS, "");
                    render();
                } else if (Protocol.VIEW_DEAF.equals(type)) {
                    deafSpec = Module.fromJson(msg.optJSONObject(Protocol.K_SPEC));
                    render();
                } else if (Protocol.VIEW_MUTE.equals(type)) {
                    muteSpec = Module.fromJson(msg.optJSONObject(Protocol.K_SPEC));
                    render();
                } else if (Protocol.VIEW_BLIND.equals(type)) {
                    blindSpec = Module.fromJson(msg.optJSONObject(Protocol.K_SPEC));
                    render();
                } else if (Protocol.STATE.equals(type)) {
                    stage = msg.optInt(Protocol.K_STAGE, stage);
                    secondsLeft = msg.optInt(Protocol.K_SECONDS, secondsLeft);
                    strikes = msg.optInt(Protocol.K_STRIKES, strikes);
                    maxStrikes = msg.optInt(Protocol.K_STRIKES_MAX, maxStrikes);
                    status = msg.optString(Protocol.K_STATUS, status);
                    String title = msg.optString(Protocol.K_MODULE, "");
                    if (!title.isEmpty()) {
                        moduleTitle = title;
                    }
                    moduleProgress = msg.optString(Protocol.K_PROGRESS, moduleProgress);
                    renderTopBarOnly();
                } else if (Protocol.RESULT.equals(type)) {
                    status = msg.optString(Protocol.K_STATUS, status);
                    notice = msg.optString(Protocol.K_REASON, "");
                    render();
                }
            } catch (JSONException ignored) {
            }
        }

        @Override
        public void onDisconnected(String endpointId) {
            notice = "جهاز فصل من الروم";
            render();
        }

        @Override
        public void onError(String message) {
            notice = message;
            render();
        }
    };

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

    private void sendAction(String kind, int index, long duration, boolean value) {
        JSONObject a = action(kind, index, duration, value);
        if (isHost) {
            judge(a);
        } else {
            mgr.broadcast(a.toString());
        }
    }

    private void sendTalk() {
        if (isHost) {
            strike("حد اتكلم");
            return;
        }
        try {
            JSONObject talk = new JSONObject();
            talk.put(Protocol.K_TYPE, Protocol.TALK);
            talk.put(Protocol.K_NAME, playerName);
            mgr.broadcast(talk.toString());
            notice = "دست على «حد اتكلم» — دي غلطة";
            render();
        } catch (JSONException ignored) {
        }
    }

    private void sendReady() {
        try {
            JSONObject ready = new JSONObject();
            ready.put(Protocol.K_TYPE, Protocol.READY);
            ready.put(Protocol.K_NAME, playerName);
            mgr.broadcast(ready.toString());
        } catch (JSONException ignored) {
        }
    }

    // ---------------------------------------------------------------- drawing

    private void renderTopBarOnly() {
        if (clockView != null) {
            clockView.setText(Ui.mmss(secondsLeft));
            clockView.setTextColor(secondsLeft <= 30 && Protocol.STATUS_PLAYING.equals(status) ? Ui.RED : Ui.TEXT);
        }
        if (infoView != null) {
            infoView.setText(infoText());
            infoView.setTextColor(strikes > 0 ? Ui.RED : Ui.MUTED);
        }
    }

    private String infoText() {
        boolean words = !Roles.BLIND.equals(myRole) || isHost;
        if (words) {
            return "المرحلة " + stage + " · غلطات " + strikes + "/" + maxStrikes
                    + (moduleTitle.isEmpty() ? "" : " · " + moduleTitle);
        }
        StringBuilder dots = new StringBuilder();
        for (int i = 0; i < maxStrikes; i++) {
            dots.append(i < strikes ? "● " : "○ ");
        }
        return dots.toString().trim();
    }

    private void render() {
        root = Ui.screen(this);
        root.addView(topBar());
        if (isHost) {
            root.addView(judgeCard());
        }
        root.addView(roleCard());
        if (notice != null && !notice.isEmpty()) {
            root.addView(Ui.muted(this, notice));
        }
        if (isHost && !Protocol.STATUS_PLAYING.equals(status)) {
            Button next = Ui.button(this, "المرحلة التالية", Ui.YELLOW, 0xFF101010);
            next.setOnClickListener(v -> nextStage());
            root.addView(next);
        }
        if (Roles.hasTalkButton(myRole) && Protocol.STATUS_PLAYING.equals(status)) {
            Button talk = Ui.button(this, "حد اتكلم", Ui.CARD, Ui.RED);
            talk.setOnClickListener(v -> sendTalk());
            root.addView(talk);
        }
        setContentView(root);
    }

    private LinearLayout topBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        boolean words = !Roles.BLIND.equals(myRole) || isHost;

        TextView clock = new TextView(this);
        clockView = clock;
        clock.setText(Ui.mmss(secondsLeft));
        clock.setTextSize(34);
        clock.setTextColor(secondsLeft <= 30 && Protocol.STATUS_PLAYING.equals(status) ? Ui.RED : Ui.TEXT);
        clock.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        bar.addView(clock, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView info = new TextView(this);
        infoView = info;
        info.setText(infoText());
        info.setTextSize(words ? 15 : 20);
        info.setTextColor(strikes > 0 ? Ui.RED : Ui.MUTED);
        bar.addView(info);
        return bar;
    }

    private LinearLayout judgeCard() {
        LinearLayout card = Ui.card(this);
        TextView head = Ui.body(this, "لوحة الحكم — إنت اللي بتحكم");
        head.setTextSize(17);
        card.addView(head);
        StringBuilder roles = new StringBuilder();
        roles.append("١. ").append(playerName).append(" — ").append(Roles.title(roleOfSeat(0)));
        for (int i = 0; i < names.size(); i++) {
            roles.append("\n").append(i + 2).append(". ").append(names.get(i))
                    .append(" — ").append(Roles.title(roleOfSeat(i + 1)));
        }
        card.addView(Ui.muted(this, roles.toString()));
        if (!moduleTitle.isEmpty()) {
            card.addView(Ui.muted(this, "الموديول: " + moduleTitle + (moduleProgress.isEmpty() ? "" : " · " + moduleProgress)));
        }
        if (Roles.deafMustStaySilent(stage)) {
            card.addView(Ui.muted(this, "من المرحلة ١٠: اللي مبيسمعش كمان ممنوع يتكلم ويشاور."));
        }
        return card;
    }

    private Module.ViewSpec currentSpec() {
        if (myRole == null || myRole.isEmpty()) {
            return null;
        }
        if (Roles.seesColors(myRole)) {
            return isHost ? (modules.isEmpty() ? null : modules.get(Math.min(active, modules.size() - 1)).deafView()) : deafSpec;
        }
        if (Roles.hasTalkButton(myRole)) {
            return isHost ? (modules.isEmpty() ? null : modules.get(Math.min(active, modules.size() - 1)).muteView()) : muteSpec;
        }
        return isHost ? (modules.isEmpty() ? null : modules.get(Math.min(active, modules.size() - 1)).blindView()) : blindSpec;
    }

    private LinearLayout roleCard() {
        LinearLayout card = Ui.card(this);
        if (myRole == null || myRole.isEmpty()) {
            card.addView(Ui.body(this, "بنجهز دورك…"));
            return card;
        }
        TextView head = Ui.title(this, Roles.title(myRole));
        head.setTextSize(20);
        card.addView(head);
        card.addView(Ui.muted(this, Roles.job(myRole)));

        Module.ViewSpec spec = currentSpec();
        if (spec == null) {
            card.addView(Ui.muted(this, "بنجهز الموديول…"));
            return card;
        }
        if (spec.headline != null && !spec.headline.isEmpty()) {
            TextView h = Ui.body(this, spec.headline);
            h.setTextSize(17);
            card.addView(h);
        }
        if (!spec.chips.isEmpty()) {
            card.addView(chipsRow(spec));
        }
        for (String line : spec.lines) {
            TextView v = Ui.body(this, line);
            v.setTextSize(16);
            card.addView(v);
        }
        if (spec.controls > 0) {
            card.addView(controlsRow(spec));
        }
        if (!Protocol.STATUS_PLAYING.equals(status) && Roles.canTouch(myRole)) {
            card.addView(Ui.body(this, Protocol.STATUS_DEFUSED.equals(status) ? "اتفكت القنبلة" : "انفجرت"));
        }
        return card;
    }

    private LinearLayout chipsRow(Module.ViewSpec spec) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 6));
        for (Module.Chip chip : spec.chips) {
            LinearLayout column = new LinearLayout(this);
            column.setOrientation(LinearLayout.VERTICAL);
            column.setGravity(Gravity.CENTER);

            View bar = new View(this);
            GradientDrawable shape = new GradientDrawable();
            shape.setColor(chip.color);
            shape.setCornerRadius(Ui.dp(this, 10));
            bar.setBackground(shape);
            LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                    Ui.dp(this, 44), Ui.dp(this, 150));
            barLp.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
            column.addView(bar, barLp);

            String label = chip.glyph != null && !chip.glyph.isEmpty() ? chip.glyph : chip.label;
            if (label != null && !label.isEmpty()) {
                TextView t = new TextView(this);
                t.setText(label);
                t.setTextSize(chip.glyph != null && !chip.glyph.isEmpty() ? 30 : 13);
                t.setTextColor(Ui.TEXT);
                t.setGravity(Gravity.CENTER);
                column.addView(t);
            }
            row.addView(column);
        }
        return row;
    }

    private LinearLayout controlsRow(Module.ViewSpec spec) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 8));

        if (Module.KIND_HOLD.equals(spec.controlKind)) {
            View pad = new View(this);
            GradientDrawable shape = Ui.rounded(this, 0xFF4A4A4A, 26);
            pad.setBackground(shape);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    Ui.dp(this, 210), Ui.dp(this, 210));
            pad.setLayoutParams(lp);
            pad.setOnTouchListener((v, event) -> {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    pressStartedAt = System.currentTimeMillis();
                    v.setAlpha(0.75f);
                    return true;
                }
                if (event.getAction() == MotionEvent.ACTION_UP
                        || event.getAction() == MotionEvent.ACTION_CANCEL) {
                    v.setAlpha(1f);
                    long held = System.currentTimeMillis() - pressStartedAt;
                    if (held >= 500) {
                        sendAction(Module.KIND_HOLD, 0, held, true);
                    } else {
                        sendAction(Module.KIND_TAP, 0, held, false);
                    }
                    return true;
                }
                return false;
            });
            row.addView(pad);
            return row;
        }

        for (int i = 0; i < spec.controls; i++) {
            final int index = i;
            boolean on = spec.states != null && i < spec.states.length && spec.states[i];
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            GradientDrawable shape = new GradientDrawable();
            shape.setColor(on ? 0xFF6E6E6E : 0xFF2C2C2C);
            shape.setCornerRadius(Ui.dp(this, 14));
            cell.setBackground(shape);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    Ui.dp(this, 58), Ui.dp(this, 120));
            lp.setMargins(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
            cell.setLayoutParams(lp);

            if (Module.KIND_TOGGLE.equals(spec.controlKind)) {
                View lamp = new View(this);
                GradientDrawable dot = new GradientDrawable();
                dot.setShape(GradientDrawable.OVAL);
                dot.setColor(on ? 0xFFF5F5F5 : 0xFF151515);
                lamp.setBackground(dot);
                cell.addView(lamp, new LinearLayout.LayoutParams(Ui.dp(this, 26), Ui.dp(this, 26)));
            }

            cell.setOnClickListener(v -> {
                if (Module.KIND_TOGGLE.equals(spec.controlKind)) {
                    sendAction(Module.KIND_TOGGLE, index, 0, !on);
                } else {
                    sendAction(Module.KIND_TAP, index, 0, false);
                }
            });
            row.addView(cell);
        }
        return row;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        if (isHost) {
            mgr.shutdown();
        }
    }
}
