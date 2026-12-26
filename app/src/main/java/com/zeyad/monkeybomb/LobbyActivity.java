package com.zeyad.monkeybomb;

import android.app.Activity;
import android.content.Intent;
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

/**
 * The room screen. The host advertises the room and waits for two phones;
 * the other two discover the room and connect to it.
 */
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
            status.setText("الروم مفتوح. استنى الجهازين التانيين يدخلوا.");
        } else {
            mgr.startDiscovery();
            status.setText("بندور على روم قريب…");
        }
        refresh();
    }

    private void buildUi() {
        root = Ui.screen(this);
        String roomTitle = "روم " + playerName;
        if (isHost && "CAMPAIGN".equals(gameMode)) {
            roomTitle = "الحملة — مرحلة " + stageNumber;
        } else if (isHost && "ENDLESS".equals(gameMode)) {
            roomTitle = "بلا نهاية";
        }
        root.addView(Ui.title(this, isHost ? roomTitle : "ادخل روم"));

        status = Ui.muted(this, "");
        status.setGravity(Gravity.CENTER);
        root.addView(status);

        if (isHost) {
            LinearLayout card = Ui.card(this);
            TextView header = Ui.body(this, "اللاعبين");
            header.setTextSize(20);
            card.addView(header);
            playersBox = new LinearLayout(this);
            playersBox.setOrientation(LinearLayout.VERTICAL);
            card.addView(playersBox);
            root.addView(card);

            LinearLayout timerCard = Ui.card(this);
            timerCard.addView(Ui.body(this, "وقت المرحلة (دقايق)"));
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            Button minus = Ui.button(this, "−", Ui.CARD, Ui.TEXT);
            minus.setOnClickListener(v -> {
                timerMinutes = Math.max(1, timerMinutes - 1);
                refresh();
            });
            timerLabel = Ui.title(this, "");
            timerLabel.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            Button plus = Ui.button(this, "+", Ui.CARD, Ui.TEXT);
            plus.setOnClickListener(v -> {
                timerMinutes = Math.min(10, timerMinutes + 1);
                refresh();
            });
            row.addView(minus, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(timerLabel);
            row.addView(plus, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            timerCard.addView(row);
            timerCard.addView(Ui.muted(this, "دي الإعدادات الوحيدة في اللعبة كلها."));
            root.addView(timerCard);

            startButton = Ui.button(this, "ابدأ اللعبة", Ui.YELLOW, 0xFF101010);
            startButton.setOnClickListener(v -> startGameAsHost());
            root.addView(startButton);
        } else {
            LinearLayout card = Ui.card(this);
            card.addView(Ui.body(this, "الرومات القريبة"));
            roomsBox = new LinearLayout(this);
            roomsBox.setOrientation(LinearLayout.VERTICAL);
            card.addView(roomsBox);
            root.addView(card);
            root.addView(Ui.muted(this, "لو مش لاقي الروم: قرب الموبايلات من بعض وخلي البلوتوث شغال."));
        }

        Button leave = Ui.button(this, "خروج", 0xFF000000, Ui.RED);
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
                // A malformed payload is dropped; the room keeps working.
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
        if (isHost) {
            playersBox.removeAllViews();
            playersBox.addView(Ui.body(this, "١. " + playerName + " (صاحب الروم)"));
            int seat = 2;
            for (String name : players.values()) {
                playersBox.addView(Ui.body(this, seat + ". " + name));
                seat++;
            }
            int count = players.size() + 1;
            playersBox.addView(Ui.muted(this, "العدد: " + count + " من ٣"));
            timerLabel.setText(String.valueOf(timerMinutes));
            startButton.setEnabled(count == 3);
            startButton.setAlpha(count == 3 ? 1f : 0.4f);
            if (count < 3) {
                startButton.setText("محتاج ٣ أجهزة (" + count + "/٣)");
            } else {
                startButton.setText("ابدأ اللعبة");
            }
        } else if (roomsBox != null) {
            roomsBox.removeAllViews();
            if (found.isEmpty()) {
                roomsBox.addView(Ui.muted(this, "مفيش رومات لسه…"));
            }
            for (String[] room : found) {
                Button b = Ui.button(this, room[1], Ui.CARD, Ui.YELLOW);
                b.setOnClickListener(v -> {
                    mgr.stopDiscovery();
                    mgr.connect(room[0]);
                    status.setText("بنتصل بـ " + room[1] + "…");
                });
                roomsBox.addView(b);
            }
        }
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
