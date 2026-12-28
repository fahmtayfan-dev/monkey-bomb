package com.zeyad.monkeybomb;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The room: who is in, who is the host, and the clock the host picks. */
public class LobbyActivity extends Activity {

    private boolean isHost;
    private String playerName;
    private int timerMinutes = 5;
    private String gameMode = "CAMPAIGN";
    private int stageNumber = 1;
    private int customStrikes = 3;
    private int customDifficulty = 2;
    private final List<String> customModules = new ArrayList<>();

    private NearbyConnectionManager mgr;
    private final Map<String, String> players = new LinkedHashMap<>();
    private final List<String[]> found = new ArrayList<>();

    private LinearLayout root;
    private LinearLayout playersBox;
    private LinearLayout roomsBox;
    private TextView status;
    private TextView timerLabel;
    private Button startButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);
        isHost = "HOST".equals(getIntent().getStringExtra("mode"));
        playerName = getIntent().getStringExtra("name");
        String mode = getIntent().getStringExtra("gameMode");
        if (mode != null) {
            gameMode = mode;
        }
        stageNumber = getIntent().getIntExtra("stage", 1);
        customStrikes = getIntent().getIntExtra("customStrikes", 3);
        customDifficulty = getIntent().getIntExtra("customDifficulty", 2);
        ArrayList<String> chosen = getIntent().getStringArrayListExtra("customModules");
        if (chosen != null) {
            customModules.addAll(chosen);
        }
        int customMinutes = getIntent().getIntExtra("customMinutes", 0);
        if (customMinutes > 0) {
            timerMinutes = Math.max(1, Math.min(10, customMinutes));
        } else if ("CAMPAIGN".equals(gameMode)) {
            timerMinutes = Math.max(1, Math.min(10, Campaign.campaign(stageNumber).timerSeconds / 60));
        }

        mgr = Net.get(this).manager();
        mgr.setLocalName(playerName);
        mgr.setListener(listener);

        buildUi();

        if (isHost) {
            mgr.startAdvertising();
            status.setText("الروم مفتوح. استنى الجهازين التانيين.");
        } else {
            mgr.startDiscovery();
            status.setText("بندور على روم قريب…");
        }
        refresh();
    }

    private String roomTitle() {
        if ("CAMPAIGN".equals(gameMode)) {
            return "الحملة — مرحلة " + stageNumber;
        }
        if ("ENDLESS".equals(gameMode)) {
            return "بلا نهاية";
        }
        return "روم " + playerName;
    }

    private void buildUi() {
        root = Ui.screen(this);
        root.addView(Ui.title(this, isHost ? roomTitle() : "ادخل روم"));
        LinearLayout inner = Ui.scrollBody(this, root);

        LinearLayout stateCard = Ui.card(this);
        stateCard.addView(Ui.label(this, isHost ? "الحالة" : "البحث", Ui.MUTED));
        status = Ui.body(this, "");
        status.setTextSize(16);
        stateCard.addView(status);
        inner.addView(stateCard);

        if (isHost) {
            LinearLayout card = Ui.card(this);
            LinearLayout head = Ui.row(this);
            head.addView(Icons.glyph(this, Icons.ROLE_DEAF, 30));
            TextView header = Ui.body(this, "اللاعبين");
            header.setTextSize(18);
            header.setPadding(Ui.dp(this, 8), 0, 0, 0);
            head.addView(header);
            card.addView(head);
            playersBox = new LinearLayout(this);
            playersBox.setOrientation(LinearLayout.VERTICAL);
            card.addView(playersBox);
            inner.addView(card);

            LinearLayout timerCard = Ui.card(this);
            timerCard.addView(Ui.body(this, "وقت المرحلة (دقايق)"));
            LinearLayout row = Ui.row(this);
            Button minus = Ui.small(this, "−", Ui.CARD2, Ui.TEXT);
            minus.setOnClickListener(v -> {
                timerMinutes = Math.max(1, timerMinutes - 1);
                refresh();
            });
            timerLabel = Ui.bigNumber(this, "", Ui.YELLOW);
            Button plus = Ui.small(this, "+", Ui.YELLOW, 0xFF0B0B0E);
            plus.setOnClickListener(v -> {
                timerMinutes = Math.min(10, timerMinutes + 1);
                refresh();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(this, 46), 1f);
            lp.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
            minus.setLayoutParams(lp);
            plus.setLayoutParams(lp);
            row.addView(minus);
            row.addView(timerLabel, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(plus);
            timerCard.addView(row);
            timerCard.addView(Ui.muted(this, "دي الإعدادات الوحيدة في اللعبة."));
            inner.addView(timerCard);
        } else {
            LinearLayout card = Ui.card(this);
            card.addView(Ui.body(this, "الرومات القريبة"));
            roomsBox = new LinearLayout(this);
            roomsBox.setOrientation(LinearLayout.VERTICAL);
            card.addView(roomsBox);
            inner.addView(card);
            inner.addView(Ui.muted(this, "لو مش لاقي الروم: قرب الموبايلات وخلي البلوتوث شغال."));
        }

        if (isHost) {
            startButton = Ui.primary(this, "ابدأ اللعبة");
            startButton.setOnClickListener(v -> startGameAsHost());
            root.addView(startButton);
        }

        Button leave = Ui.danger(this, "خروج");
        leave.setOnClickListener(v -> {
            mgr.shutdown();
            finish();
        });
        root.addView(leave);

        setContentView(root);
    }

    private final NearbyConnectionManager.Listener listener = new NearbyConnectionManager.Listener() {
        @Override
        public void onEndpointFound(String endpointId, String endpointName) {
            found.add(new String[]{endpointId, endpointName});
            refresh();
        }

        @Override
        public void onEndpointLost(String endpointId) {
            for (int i = found.size() - 1; i >= 0; i--) {
                if (found.get(i)[0].equals(endpointId)) {
                    found.remove(i);
                }
            }
            refresh();
        }

        @Override
        public void onConnected(String endpointId, String endpointName) {
            if (isHost) {
                status.setText("جهاز اتصل. استنى اسمه…");
            } else {
                mgr.stopDiscovery();
                status.setText("وصلت للروم. استنى صاحب الروم يبدأ.");
                sendHello(endpointId);
            }
            refresh();
        }

        @Override
        public void onDisconnected(String endpointId) {
            players.remove(endpointId);
            if (isHost) {
                status.setText("جهاز خرج من الروم.");
                broadcastRoster();
            } else {
                status.setText("الاتصال اتقطع.");
            }
            refresh();
        }

        @Override
        public void onMessage(String endpointId, String json) {
            try {
                JSONObject msg = new JSONObject(json);
                String type = msg.optString(Protocol.K_TYPE);
                if (Protocol.HELLO.equals(type) && isHost) {
                    players.put(endpointId, msg.optString(Protocol.K_NAME, "لاعب"));
                    status.setText("دخل: " + players.get(endpointId));
                    broadcastRoster();
                    refresh();
                } else if (Protocol.START.equals(type) && !isHost) {
                    joinStartedGame(msg);
                }
            } catch (JSONException ignored) {
            }
        }

        @Override
        public void onError(String message) {
            status.setText(message);
        }
    };

    private void sendHello(String endpointId) {
        try {
            JSONObject hello = new JSONObject();
            hello.put(Protocol.K_TYPE, Protocol.HELLO);
            hello.put(Protocol.K_NAME, playerName);
            mgr.send(endpointId, hello.toString());
        } catch (JSONException ignored) {
        }
    }

    private void broadcastRoster() {
        try {
            JSONObject roster = new JSONObject();
            roster.put(Protocol.K_TYPE, Protocol.ROSTER);
            JSONArray names = new JSONArray();
            names.put(playerName);
            for (String name : players.values()) {
                names.put(name);
            }
            roster.put(Protocol.K_PLAYERS, names);
            mgr.broadcast(roster.toString());
        } catch (JSONException ignored) {
        }
    }

    private void refresh() {
        if (isHost && playersBox != null) {
            playersBox.removeAllViews();
            playersBox.addView(playerRow("١. " + playerName, true));
            int seat = 2;
            for (String name : players.values()) {
                playersBox.addView(playerRow(seat + ". " + name, false));
                seat++;
            }
            int count = players.size() + 1;
            playersBox.addView(Ui.muted(this, "العدد: " + count + " من ٣"));
            if (timerLabel != null) {
                timerLabel.setText(String.valueOf(timerMinutes));
            }
            if (startButton != null) {
                boolean ready = count == 3;
                startButton.setEnabled(ready);
                startButton.setText(ready ? "ابدأ اللعبة" : "محتاج ٣ أجهزة (" + count + "/٣)");
            }
        } else if (roomsBox != null) {
            roomsBox.removeAllViews();
            if (found.isEmpty()) {
                roomsBox.addView(Ui.muted(this, "مفيش رومات لسه…"));
            }
            for (final String[] room : found) {
                Button b = Ui.secondary(this, room[1]);
                b.setOnClickListener(v -> {
                    mgr.stopDiscovery();
                    mgr.connect(room[0]);
                    status.setText("بنتصل بـ " + room[1] + "…");
                });
                roomsBox.addView(b);
            }
        }
    }

    private View playerRow(String text, boolean host) {
        LinearLayout row = Ui.row(this);
        row.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        TextView name = Ui.body(this, text);
        name.setTextSize(17);
        row.addView(name, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView badge = Ui.label(this, host ? "الهوست" : "متصل", host ? Ui.YELLOW : Ui.GREEN);
        badge.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        row.addView(badge);
        if (host) {
            row.setBackground(Ui.cardBackground(this, Ui.CARD2, Ui.YELLOW));
            int p = Ui.dp(this, 8);
            row.setPadding(p, p, p, p);
        }
        return row;
    }

    private void startGameAsHost() {
        List<String> endpoints = new ArrayList<>(players.keySet());
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra("mode", "HOST");
        intent.putExtra("name", playerName);
        intent.putExtra("timer", timerMinutes * 60);
        intent.putExtra("gameMode", gameMode);
        intent.putExtra("stage", stageNumber);
        intent.putExtra("customStrikes", customStrikes);
        intent.putExtra("customDifficulty", customDifficulty);
        intent.putStringArrayListExtra("customModules", new ArrayList<>(customModules));
        intent.putStringArrayListExtra("endpoints", new ArrayList<>(endpoints));
        intent.putStringArrayListExtra("names", new ArrayList<>(players.values()));
        startActivity(intent);
        finish();
    }

    private void joinStartedGame(JSONObject msg) {
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra("mode", "CLIENT");
        intent.putExtra("name", playerName);
        intent.putExtra("seat", msg.optInt(Protocol.K_SEAT, 1));
        intent.putExtra("timer", msg.optInt(Protocol.K_TIMER, 300));
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        View decor = getWindow().getDecorView();
        if (decor != null) {
            decor.setKeepScreenOn(false);
        }
    }
}
