package com.zeyad.monkeybomb;

import android.app.Activity;
import android.os.Bundle;
import android.view.WindowManager;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The three phone game. All rules live in HostEngine; this screen only moves
 * messages and draws the role the phone is allowed to see.
 */
public class GameActivity extends Activity implements HostEngine.Listener, GameView.ActionListener {

    private boolean isHost;
    private String playerName;
    private int mySeat;
    private int timerSeconds = 300;
    private final List<String> endpoints = new ArrayList<>();
    private final List<String> names = new ArrayList<>();

    private NearbyConnectionManager mgr;
    private HostEngine engine;
    private final Random random = new Random();

    private String myRole = "";
    private boolean showRoles = true;
    private int rolesStageSeen = -1;
    private final List<String> rosterNames = new ArrayList<>();
    private final List<String> rosterRoles = new ArrayList<>();
    private String notice = "";
    private RoundSecrets clientSecrets;
    private Module.ViewSpec deafSpec;
    private Module.ViewSpec muteSpec;
    private Module.ViewSpec blindSpec;
    private LinearLayout root;
    private SoundFx sound;
    private final android.os.Handler reconnectHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable reconnectTimeout;
    private boolean waitingForReconnect;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);
        Diag.install(this);
        Diag.log("GameActivity onCreate host=" + isHost);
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

        mgr = Net.get(this).manager();
        mgr.setListener(networkListener);

        sound = new SoundFx(this);
        engine = new HostEngine();
        engine.setProgress(new Progress(this));
        engine.setSurprisesEnabled(new Settings(this).surprises());
        engine.configure(getIntent().getStringExtra("gameMode"),
                getIntent().getIntExtra("stage", 1),
                getIntent().getStringArrayListExtra("customModules"),
                getIntent().getIntExtra("customStrikes", 3),
                getIntent().getIntExtra("customDifficulty", 2),
                timerSeconds);

        int phones = 1 + endpoints.size();
        engine.setPlayerCount(phones);
        if (isHost) {
            engine.setRoleOffset(random.nextInt(Roles.rolesFor(phones, true).length));
            engine.setListener(this);
            engine.start();
            sendStartToEveryone();
            sendAllViews();
            broadcastState();
        } else {
            engine.setListener(this);
        }

        render();

        if (!isHost) {
            sendReady();
        }
    }

    // ---------------------------------------------------------------- engine callbacks

    @Override
    public void onChanged() {
        if (isHost) {
            sendAllViews();
            broadcastState();
        }
        render();
    }

    @Override
    public void onTick() {
        if (isHost) {
            broadcastState();
        }
        renderClock();
        if (engine.playing() && engine.secondsLeft() <= 30) {
            sound.tick();
        }
    }

    @Override
    public void onSurprise(String event, int durationMs) {
        broadcastEvent(event, durationMs);
        SurpriseFx.apply(root, event, durationMs, new Settings(this));
    }

    private void broadcastEvent(String event, int durationMs) {
        engine.setEffect(event, durationMs);
        try {
            JSONObject msg = new JSONObject();
            msg.put(Protocol.K_TYPE, Protocol.EVENT);
            msg.put(Protocol.K_EVENT, event);
            msg.put(Protocol.K_MS, durationMs);
            mgr.broadcast(msg.toString());
        } catch (JSONException ignored) {
        }
    }

    @Override
    public void onFinished(String status, String reason) {
        if (Protocol.STATUS_DEFUSED.equals(status)) {
            sound.win();
        } else {
            sound.explosion();
        }
        notice = reason;
        if (isHost) {
            broadcastState();
            broadcastResult(reason);
        }
        render();
    }

    // ---------------------------------------------------------------- sending

    private void sendStartToEveryone() {
        for (int i = 0; i < endpoints.size(); i++) {
            try {
                JSONObject start = new JSONObject();
                start.put(Protocol.K_TYPE, Protocol.START);
                start.put(Protocol.K_SEAT, i + 1);
                start.put(Protocol.K_TIMER, timerSeconds);
                start.put(Protocol.K_STAGE, engine.stage());
                start.put(Protocol.K_STRIKES_MAX, engine.maxStrikes());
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

    private void sendViewsTo(String endpointId, int seat) {
        String role = engine.roleOfSeat(seat);
        try {
            JSONObject roleMsg = new JSONObject();
            roleMsg.put(Protocol.K_TYPE, Protocol.ROLE);
            roleMsg.put(Protocol.K_ROLE, role);
            roleMsg.put(Protocol.K_STAGE, engine.stage());
            roleMsg.put(Protocol.K_TIMER, timerSeconds);
            roleMsg.put(Protocol.K_SECONDS, engine.secondsLeft());
            roleMsg.put(Protocol.K_STRIKES_MAX, engine.maxStrikes());
            roleMsg.put(Protocol.K_PLAYERS, rolesJson());
            RoundSecrets round = engine.secrets();
            roleMsg.put(Protocol.K_PARITY, round.number());
            roleMsg.put(Protocol.K_CODE, round.code());
            mgr.send(endpointId, roleMsg.toString());

            Module module = engine.activeModule();
            if (module == null) {
                return;
            }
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
        try {
            JSONObject state = new JSONObject();
            state.put(Protocol.K_TYPE, Protocol.STATE);
            state.put(Protocol.K_STAGE, engine.stage());
            state.put(Protocol.K_SECONDS, engine.secondsLeft());
            state.put(Protocol.K_STRIKES, engine.strikes());
            state.put(Protocol.K_STRIKES_MAX, engine.maxStrikes());
            state.put(Protocol.K_STATUS, engine.status());
            state.put(Protocol.K_MODULE, engine.moduleTitle());
            state.put(Protocol.K_PROGRESS, engine.moduleProgress());
            mgr.broadcast(state.toString());
        } catch (JSONException ignored) {
        }
    }

    private void broadcastResult(String reason) {
        try {
            JSONObject result = new JSONObject();
            result.put(Protocol.K_TYPE, Protocol.RESULT);
            result.put(Protocol.K_STATUS, engine.status());
            result.put(Protocol.K_REASON, reason);
            mgr.broadcast(result.toString());
        } catch (JSONException ignored) {
        }
    }

    /** The whole table: who plays which role this stage. No puzzle information. */
    private org.json.JSONArray rolesJson() {
        org.json.JSONArray array = new org.json.JSONArray();
        try {
            org.json.JSONObject host = new org.json.JSONObject();
            host.put(Protocol.K_NAME, playerName);
            host.put(Protocol.K_ROLE, engine.roleOfSeat(0));
            array.put(host);
            for (int i = 0; i < names.size(); i++) {
                org.json.JSONObject row = new org.json.JSONObject();
                row.put(Protocol.K_NAME, names.get(i));
                row.put(Protocol.K_ROLE, engine.roleOfSeat(i + 1));
                array.put(row);
            }
        } catch (JSONException ignored) {
        }
        return array;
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

    // ---------------------------------------------------------------- network in

    private final NearbyConnectionManager.Listener networkListener = new NearbyConnectionManager.Listener() {
        @Override
        public void onMessage(String endpointId, String json) {
            try {
                JSONObject msg = new JSONObject(json);
                String type = msg.optString(Protocol.K_TYPE);
                if (Protocol.ACTION.equals(type) && isHost) {
                    engine.judge(msg);
                } else if (Protocol.TALK.equals(type) && isHost) {
                    engine.strike("حد اتكلم");
                } else if (Protocol.READY.equals(type) && isHost) {
                    if (waitingForReconnect) {
                        waitingForReconnect = false;
                        reconnectHandler.removeCallbacksAndMessages(null);
                        engine.resume();
                        notice = "الجهاز رجع. كملنا.";
                        Diag.log("host: endpoint reconnected");
                    }
                    int seat = endpoints.indexOf(endpointId) + 1;
                    if (seat > 0) {
                        sendViewsTo(endpointId, seat);
                        broadcastState();
                    }
                } else if (Protocol.ROLE.equals(type)) {
                    myRole = msg.optString(Protocol.K_ROLE, myRole);
                    if (msg.has(Protocol.K_CODE)) {
                        clientSecrets = RoundSecrets.of(msg.optInt(Protocol.K_PARITY, 5),
                                msg.optString(Protocol.K_CODE, "000"));
                    }
                    int incomingStage = msg.optInt(Protocol.K_STAGE, engine.stage());
                    if (incomingStage != rolesStageSeen) {
                        rolesStageSeen = incomingStage;
                        showRoles = true;
                    }
                    org.json.JSONArray roster = msg.optJSONArray(Protocol.K_PLAYERS);
                    if (roster != null) {
                        rosterNames.clear();
                        rosterRoles.clear();
                        for (int i = 0; i < roster.length(); i++) {
                            org.json.JSONObject row = roster.optJSONObject(i);
                            if (row == null) {
                                continue;
                            }
                            rosterNames.add(row.optString(Protocol.K_NAME, "لاعب"));
                            rosterRoles.add(row.optString(Protocol.K_ROLE, Roles.DEAF));
                        }
                    }
                    engine.applyRemoteState(msg.optInt(Protocol.K_STAGE, engine.stage()),
                            msg.optInt(Protocol.K_SECONDS, engine.secondsLeft()),
                            engine.strikes(),
                            msg.optInt(Protocol.K_STRIKES_MAX, engine.maxStrikes()),
                            engine.status());
                    timerSeconds = msg.optInt(Protocol.K_TIMER, timerSeconds);
                    render();
                } else if (Protocol.MODULE.equals(type)) {
                    engine.applyRemoteState(engine.stage(), engine.secondsLeft(), engine.strikes(),
                            engine.maxStrikes(), engine.status());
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
                    engine.applyRemoteState(msg.optInt(Protocol.K_STAGE, engine.stage()),
                            msg.optInt(Protocol.K_SECONDS, engine.secondsLeft()),
                            msg.optInt(Protocol.K_STRIKES, engine.strikes()),
                            msg.optInt(Protocol.K_STRIKES_MAX, engine.maxStrikes()),
                            msg.optString(Protocol.K_STATUS, engine.status()));
                    renderClock();
                } else if (Protocol.EVENT.equals(type)) {
                    String event = msg.optString(Protocol.K_EVENT, "");
                    int ms = msg.optInt(Protocol.K_MS, 1000);
                    engine.setEffect(event, ms);
                    SurpriseFx.apply(root, event, ms, new Settings(GameActivity.this));
                    render();
                } else if (Protocol.RESULT.equals(type)) {
                    engine.applyRemoteState(engine.stage(), engine.secondsLeft(), engine.strikes(),
                            engine.maxStrikes(), msg.optString(Protocol.K_STATUS, engine.status()));
                    notice = msg.optString(Protocol.K_REASON, "");
                    render();
                }
            } catch (JSONException ignored) {
            }
        }

        @Override
        public void onDisconnected(String endpointId) {
            if (isHost) {
                Diag.log("host: endpoint disconnected " + endpointId);
                engine.pause();
                waitingForReconnect = true;
                notice = "جهاز فصل. المؤقت وقف، وبنستنى رجوعه ٣٠ ثانية.";
                reconnectHandler.removeCallbacksAndMessages(null);
                reconnectTimeout = () -> {
                    if (waitingForReconnect) {
                        waitingForReconnect = false;
                        Diag.log("host: reconnect window expired");
                        notice = "الجهاز مرجعش. الجولة خلصت.";
                        engine.strike("جهاز فصل");
                        render();
                    }
                };
                reconnectHandler.postDelayed(reconnectTimeout, 30000);
            } else {
                Diag.log("client: disconnected from host");
                notice = "الاتصال بصاحب الروم اتقطع.";
            }
            render();
        }

        @Override
        public void onError(String message) {
            notice = message;
            render();
        }
    };

    // ---------------------------------------------------------------- actions

    @Override
    public void onTap(int index) {
        act(action(Module.KIND_TAP, index, 0, false));
    }

    @Override
    public void onHold(long durationMs) {
        act(action(Module.KIND_HOLD, 0, durationMs, true));
    }

    @Override
    public void onToggle(int index, boolean value) {
        act(action(Module.KIND_TOGGLE, index, 0, value));
    }

    private void act(JSONObject a) {
        if (isHost) {
            engine.judge(a);
            int result = engine.lastResult();
            if (result == Module.WRONG) {
                sound.wrong();
            } else if (result == Module.CORRECT) {
                sound.success();
            }
        } else {
            mgr.broadcast(a.toString());
            sound.press();
        }
    }

    @Override
    public void onTalk() {
        if (isHost) {
            engine.strike("حد اتكلم");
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

    @Override
    public void onNextStage() {
        engine.nextStage();
        sendAllViews();
        broadcastState();
        render();
    }

    @Override
    public void onHandOff() {
        // Only the single phone mode hands the device over.
    }

    @Override
    public void onReplaySame() {
        engine.replay(true);
        sendAllViews();
        broadcastState();
        notice = "";
        render();
    }

    @Override
    public void onReplayNew() {
        engine.replay(false);
        sendAllViews();
        broadcastState();
        notice = "";
        render();
    }

    // ---------------------------------------------------------------- drawing

    private String role() {
        return isHost ? engine.roleOfSeat(0) : myRole;
    }

    private Module.ViewSpec spec() {
        String role = role();
        if (isHost) {
            Module module = engine.activeModule();
            if (module == null) {
                return null;
            }
            if (Roles.seesColors(role)) {
                return module.deafView();
            }
            if (Roles.seesManual(role)) {
                return module.muteView();
            }
            if (Roles.canTouch(role)) {
                return module.blindView();
            }
            return null;
        }
        if (Roles.seesColors(role)) {
            return deafSpec;
        }
        if (Roles.seesManual(role)) {
            return muteSpec;
        }
        if (Roles.canTouch(role)) {
            return blindSpec;
        }
        return null;
    }

    private void render() {
        if (showRoles && engine.playing()) {
            setContentView(rolesScreen());
            return;
        }
        root = GameView.build(this, engine, role(), spec(), isHost, notice, playerName, names, false, isHost, this,
                isHost ? null : clientSecrets);
        setContentView(root);
    }

    private View rolesScreen() {
        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "أدوار المرحلة " + engine.stage()));
        LinearLayout inner = Ui.scrollBody(this, root);
        inner.addView(Ui.muted(this, "اقروا الأدوار مرة واحدة قبل ما تبدأ الجولة."));
        for (int i = 0; i < rosterNames.size(); i++) {
            String role = rosterRoles.get(i);
            LinearLayout card = Ui.card(this);
            card.setBackground(Ui.cardBackground(this, Ui.CARD,
                    Roles.DEAF.equals(role) ? Ui.BLUE : (Roles.MUTE.equals(role) ? Ui.YELLOW : Ui.MUTED)));
            LinearLayout row = Ui.row(this);
            row.addView(Icons.glyph(this, Roles.DEAF.equals(role) ? Icons.ROLE_DEAF
                    : (Roles.MUTE.equals(role) ? Icons.ROLE_MUTE : Icons.ROLE_BLIND), 32));
            LinearLayout text = new LinearLayout(this);
            text.setOrientation(LinearLayout.VERTICAL);
            text.setPadding(Ui.dp(this, 10), 0, 0, 0);
            TextView name = Ui.body(this, rosterNames.get(i));
            name.setTextSize(16);
            text.addView(name);
            text.addView(Ui.muted(this, Roles.title(role)));
            row.addView(text);
            card.addView(row);
            inner.addView(card);
        }
        Button start = Ui.primary(this, "تمام، يلا نبدأ");
        start.setOnClickListener(v -> {
            showRoles = false;
            render();
        });
        root.addView(start);
        return root;
    }

    private void renderClock() {
        if (root == null) {
            return;
        }
        View clock = root.findViewById(R.id.game_clock);
        if (clock instanceof ClockView) {
            ((ClockView) clock).set(engine.secondsLeft(), engine.totalSeconds(), engine.playing());
        } else if (clock instanceof TextView) {
            ((TextView) clock).setText(Ui.mmss(engine.secondsLeft()));
            ((TextView) clock).setTextColor(engine.secondsLeft() <= 30 && engine.playing() ? Ui.RED : Ui.TEXT);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (isHost && engine != null && engine.playing()) {
            engine.pause();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isHost && engine != null && engine.paused() && !waitingForReconnect) {
            engine.resume();
        }
        render();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        reconnectHandler.removeCallbacksAndMessages(null);
        if (engine != null) {
            engine.stopClock();
        }
        if (sound != null) {
            sound.release();
        }
        if (isHost) {
            mgr.shutdown();
        }
    }
}
