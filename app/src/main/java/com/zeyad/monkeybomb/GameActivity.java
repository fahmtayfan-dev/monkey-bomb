package com.zeyad.monkeybomb;

import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The game screen. The host is the judge: it builds the bomb, keeps the clock,
 * checks every cut and tells each phone only what its own role may know.
 */
public class GameActivity extends Activity {

    private static final int MAX_STRIKES = 3;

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
    private List<Wires.Wire> wires = new ArrayList<>();
    private int roleOffset;

    // shared state
    private int stage = 1;
    private int strikes;
    private int secondsLeft;
    private String status = Protocol.STATUS_PLAYING;
    private String myRole = "";
    private String notice = "";

    private LinearLayout root;
    private TextView clockView;
    private TextView infoView;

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
        secondsLeft = timerSeconds;

        mgr = Net.get(this).manager();
        mgr.setListener(listener);

        if (isHost) {
            roleOffset = random.nextInt(Roles.ALL.length);
            myRole = roleOfSeat(0);
            newRound(true);
            sendStartToEveryone();
        }

        render();

        if (!isHost) {
            // The host may have sent the role while this screen was still opening.
            sendReady();
        }
    }

    // ---------------------------------------------------------------- host logic

    private String roleOfSeat(int seat) {
        return Roles.forSeat(seat, stage, roleOffset);
    }

    private void newRound(boolean first) {
        strikes = 0;
        secondsLeft = timerSeconds;
        status = Protocol.STATUS_PLAYING;
        wires = Wires.generate(Wires.MIN_WIRES + random.nextInt(Wires.MAX_WIRES - Wires.MIN_WIRES + 1), random);
        myRole = roleOfSeat(0);
        if (!first) {
            sendRolesAndBombs();
        }
        broadcastState();
        startClock();
    }

    private void sendStartToEveryone() {
        for (int i = 0; i < endpoints.size(); i++) {
            try {
                JSONObject start = new JSONObject();
                start.put(Protocol.K_TYPE, Protocol.START);
                start.put(Protocol.K_SEAT, i + 1);
                start.put(Protocol.K_TIMER, timerSeconds);
                start.put(Protocol.K_STAGE, stage);
                JSONArray roster = new JSONArray();
                roster.put(playerName);
                for (String n : names) {
                    roster.put(n);
                }
                start.put(Protocol.K_PLAYERS, roster);
                mgr.send(endpoints.get(i), start.toString());
            } catch (JSONException ignored) {
            }
        }
        sendRolesAndBombs();
    }

    /** Each phone hears its own role, and only the bomb data that role is allowed to see. */
    private void sendRolesAndBombs() {
        for (int i = 0; i < endpoints.size(); i++) {
            sendRoleAndBomb(endpoints.get(i), i + 1);
        }
    }

    /** Sends one phone its role plus the part of the bomb that role may know. */
    private void sendRoleAndBomb(String endpointId, int seat) {
        String role = roleOfSeat(seat);
        try {
            JSONObject msg = new JSONObject();
            msg.put(Protocol.K_TYPE, Protocol.ROLE);
            msg.put(Protocol.K_ROLE, role);
            msg.put(Protocol.K_STAGE, stage);
            msg.put(Protocol.K_TIMER, timerSeconds);
            msg.put(Protocol.K_SECONDS, secondsLeft);
            mgr.send(endpointId, msg.toString());

            if (Roles.seesColors(role)) {
                JSONArray colors = new JSONArray();
                for (Wires.Wire w : wires) {
                    colors.put(w.color.name());
                }
                JSONObject bomb = new JSONObject();
                bomb.put(Protocol.K_TYPE, Protocol.BOMB);
                bomb.put(Protocol.K_WIRES, colors);
                mgr.send(endpointId, bomb.toString());
            } else if (Roles.canTouch(role)) {
                JSONObject slots = new JSONObject();
                slots.put(Protocol.K_TYPE, Protocol.SLOTS);
                slots.put(Protocol.K_COUNT, wires.size());
                mgr.send(endpointId, slots.toString());
            }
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
            state.put(Protocol.K_STATUS, status);
            JSONArray cut = new JSONArray();
            for (Wires.Wire w : wires) {
                cut.put(w.cut);
            }
            state.put(Protocol.K_CUT, cut);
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

    private void judgeCut(int index) {
        if (!isHost || !Protocol.STATUS_PLAYING.equals(status)) {
            return;
        }
        if (index < 0 || index >= wires.size()) {
            return;
        }
        int correct = Wires.correctIndex(wires);
        if (index == correct) {
            wires.get(index).cut = true;
            status = Protocol.STATUS_DEFUSED;
            handler.removeCallbacksAndMessages(null);
            broadcastState();
            broadcastResult("اتفكت القنبلة");
        } else {
            strike("قص غلط");
            return;
        }
        render();
    }

    private void strike(String reason) {
        if (!isHost || !Protocol.STATUS_PLAYING.equals(status)) {
            return;
        }
        strikes++;
        notice = reason;
        if (strikes >= MAX_STRIKES) {
            status = Protocol.STATUS_EXPLODED;
            handler.removeCallbacksAndMessages(null);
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
        newRound(false);
        render();
    }

    // ---------------------------------------------------------------- network in

    private final NearbyConnectionManager.Listener listener = new NearbyConnectionManager.Listener() {
        @Override
        public void onMessage(String endpointId, String json) {
            try {
                JSONObject msg = new JSONObject(json);
                String type = msg.optString(Protocol.K_TYPE);
                if (Protocol.CUT.equals(type) && isHost) {
                    judgeCut(msg.optInt(Protocol.K_INDEX, -1));
                } else if (Protocol.TALK.equals(type) && isHost) {
                    strike("حد اتكلم");
                } else if (Protocol.READY.equals(type) && isHost) {
                    int seat = endpoints.indexOf(endpointId) + 1;
                    if (seat > 0) {
                        sendRoleAndBomb(endpointId, seat);
                    }
                } else if (Protocol.ROLE.equals(type)) {
                    myRole = msg.optString(Protocol.K_ROLE, myRole);
                    stage = msg.optInt(Protocol.K_STAGE, stage);
                    timerSeconds = msg.optInt(Protocol.K_TIMER, timerSeconds);
                    secondsLeft = msg.optInt(Protocol.K_SECONDS, secondsLeft);
                    render();
                } else if (Protocol.BOMB.equals(type)) {
                    applyBomb(msg.optJSONArray(Protocol.K_WIRES));
                    render();
                } else if (Protocol.SLOTS.equals(type)) {
                    applySlots(msg.optInt(Protocol.K_COUNT, 0));
                    render();
                } else if (Protocol.STATE.equals(type)) {
                    applyState(msg);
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

    private void applyBomb(JSONArray colors) {
        if (colors == null) {
            return;
        }
        List<Wires.Wire> list = new ArrayList<>();
        for (int i = 0; i < colors.length(); i++) {
            String name = colors.optString(i, Wires.Color.WHITE.name());
            Wires.Color color;
            try {
                color = Wires.Color.valueOf(name);
            } catch (IllegalArgumentException e) {
                color = Wires.Color.WHITE;
            }
            list.add(Wires.create(color));
        }
        wires = list;
    }

    private void applySlots(int count) {
        List<Wires.Wire> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add(Wires.create(Wires.Color.WHITE));
        }
        wires = list;
    }

    private void applyState(JSONObject msg) {
        stage = msg.optInt(Protocol.K_STAGE, stage);
        secondsLeft = msg.optInt(Protocol.K_SECONDS, secondsLeft);
        strikes = msg.optInt(Protocol.K_STRIKES, strikes);
        status = msg.optString(Protocol.K_STATUS, status);
        JSONArray cut = msg.optJSONArray(Protocol.K_CUT);
        if (cut != null && wires != null) {
            for (int i = 0; i < wires.size() && i < cut.length(); i++) {
                Wires.Wire w = wires.get(i);
                if (w != null) {
                    w.cut = cut.optBoolean(i, false);
                }
            }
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

    private void sendCut(int index) {
        if (isHost) {
            judgeCut(index);
            return;
        }
        try {
            JSONObject cut = new JSONObject();
            cut.put(Protocol.K_TYPE, Protocol.CUT);
            cut.put(Protocol.K_INDEX, index);
            mgr.broadcast(cut.toString());
        } catch (JSONException ignored) {
        }
    }

    // ---------------------------------------------------------------- drawing

    /** The clock ticks every second, so only its two texts are rewritten. */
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
            return "المرحلة " + stage + "  ·  غلطات " + strikes + "/" + MAX_STRIKES;
        }
        StringBuilder dots = new StringBuilder();
        for (int i = 0; i < MAX_STRIKES; i++) {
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
        clock.setTypeface(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD);
        bar.addView(clock, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView info = new TextView(this);
        infoView = info;
        info.setText(infoText());
        info.setTextSize(words ? 16 : 20);
        info.setTextColor(strikes > 0 ? Ui.RED : Ui.MUTED);
        bar.addView(info);
        return bar;
    }

    private LinearLayout judgeCard() {
        LinearLayout card = Ui.card(this);
        TextView head = Ui.body(this, "لوحة الحكم — إنت اللي بتحكم");
        head.setTextSize(18);
        card.addView(head);
        StringBuilder roles = new StringBuilder();
        roles.append("١. ").append(playerName).append(" — ").append(Roles.title(roleOfSeat(0)));
        for (int i = 0; i < names.size(); i++) {
            roles.append("\n").append(i + 2).append(". ").append(names.get(i))
                    .append(" — ").append(Roles.title(roleOfSeat(i + 1)));
        }
        card.addView(Ui.muted(this, roles.toString()));
        if (Roles.deafMustStaySilent(stage)) {
            card.addView(Ui.muted(this, "من المرحلة ١٠: اللي مبيسمعش كمان ممنوع يتكلم ويشاور."));
        }
        return card;
    }

    private LinearLayout roleCard() {
        LinearLayout card = Ui.card(this);
        if (myRole == null || myRole.isEmpty()) {
            card.addView(Ui.body(this, "بنجهز دورك…"));
            return card;
        }
        TextView head = Ui.title(this, Roles.title(myRole));
        head.setTextSize(22);
        card.addView(head);

        if (Roles.seesColors(myRole)) {
            card.addView(Ui.body(this, Roles.job(myRole)));
            if (Roles.deafMustStaySilent(stage)) {
                card.addView(Ui.muted(this, "من المرحلة دي ممنوع تتكلم وتشاور كمان."));
            }
            card.addView(wireRow(true, false));
        } else if (Roles.canTouch(myRole)) {
            card.addView(wireRow(false, true));
            if (!Protocol.STATUS_PLAYING.equals(status)) {
                card.addView(Ui.body(this, Protocol.STATUS_DEFUSED.equals(status)
                        ? "اتفكت القنبلة" : "انفجرت"));
            }
        } else {
            card.addView(Ui.body(this, Roles.job(myRole)));
            card.addView(Ui.muted(this, Manual.MUTE_HINT));
            TextView rules = Ui.body(this, Manual.WIRE_RULES);
            rules.setTextSize(17);
            rules.setPadding(0, Ui.dp(this, 10), 0, 0);
            card.addView(rules);
        }
        return card;
    }

    /** The wire strip. Colours only for the deaf player; plain grey slots for the blind one. */
    private LinearLayout wireRow(boolean showColors, boolean clickable) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        int gap = Ui.dp(this, 8);
        row.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 8));

        if (wires.isEmpty()) {
            row.addView(Ui.muted(this, "…"));
            return row;
        }

        for (int i = 0; i < wires.size(); i++) {
            final int index = i;
            Wires.Wire wire = wires.get(i);
            boolean cut = wire != null && wire.cut;

            LinearLayout column = new LinearLayout(this);
            column.setOrientation(LinearLayout.VERTICAL);
            column.setGravity(Gravity.CENTER);

            View bar = new View(this);
            GradientDrawable shape = new GradientDrawable();
            int color;
            if (showColors && wire != null) {
                color = cut ? 0xFF3A3A3A : Wires.argb(wire.color);
            } else {
                color = cut ? 0xFF2A2A2A : 0xFF8A8A8A;
            }
            shape.setColor(color);
            shape.setCornerRadius(Ui.dp(this, 10));
            bar.setBackground(shape);
            LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                    Ui.dp(this, 46), Ui.dp(this, 190));
            barLp.setMargins(gap / 2, 0, gap / 2, 0);
            bar.setLayoutParams(barLp);
            column.addView(bar);

            if (showColors && wire != null) {
                TextView label = Ui.muted(this, Wires.arabicName(wire.color));
                label.setTextSize(13);
                label.setGravity(Gravity.CENTER);
                column.addView(label);
            }

            if (clickable) {
                column.setOnClickListener(v -> sendCut(index));
                column.setClickable(true);
            }
            row.addView(column);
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
