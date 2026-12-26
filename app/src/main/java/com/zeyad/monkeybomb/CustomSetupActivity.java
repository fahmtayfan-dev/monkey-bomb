package com.zeyad.monkeybomb;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Custom game: the host picks the clock, the modules, the strikes and the difficulty. */
public class CustomSetupActivity extends Activity {

    private int minutes = 5;
    private int strikes = 3;
    private int difficulty = 2;
    private final Map<String, CheckBox> boxes = new LinkedHashMap<>();

    private TextView minutesLabel;
    private TextView strikesLabel;
    private TextView difficultyLabel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);

        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "لعبة مخصصة"));

        root.addView(stepper("الوقت (دقايق)", 1, 10, true));
        root.addView(stepper("عدد الغلطات", 1, 5, false));
        root.addView(stepper("الصعوبة", 1, 5, false));

        LinearLayout moduleCard = Ui.card(this);
        moduleCard.addView(Ui.body(this, "الموديولات"));
        for (String id : ModuleFactory.ALL) {
            CheckBox box = new CheckBox(this);
            box.setText(ModuleFactory.arabicName(id));
            box.setTextColor(Ui.TEXT);
            box.setTextSize(18);
            box.setChecked(true);
            boxes.put(id, box);
            moduleCard.addView(box);
        }
        root.addView(moduleCard);

        Button start = Ui.button(this, "ابدأ", Ui.YELLOW, 0xFF101010);
        start.setOnClickListener(v -> startRoom());
        root.addView(start);

        Button back = Ui.button(this, "رجوع", 0xFF000000, Ui.RED);
        back.setOnClickListener(v -> finish());
        root.addView(back);

        setContentView(root);
        refresh();
    }

    private LinearLayout stepper(String title, int min, int max, boolean isMinutes) {
        LinearLayout card = Ui.card(this);
        card.addView(Ui.body(this, title));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        Button minus = Ui.button(this, "−", Ui.CARD, Ui.TEXT);
        TextView value = Ui.title(this, "");
        Button plus = Ui.button(this, "+", Ui.CARD, Ui.TEXT);

        if (isMinutes) {
            minutesLabel = value;
        } else if (title.contains("غلطات")) {
            strikesLabel = value;
        } else {
            difficultyLabel = value;
        }

        minus.setOnClickListener(v -> {
            if (isMinutes) {
                minutes = Math.max(min, minutes - 1);
            } else if (title.contains("غلطات")) {
                strikes = Math.max(min, strikes - 1);
            } else {
                difficulty = Math.max(min, difficulty - 1);
            }
            refresh();
        });
        plus.setOnClickListener(v -> {
            if (isMinutes) {
                minutes = Math.min(max, minutes + 1);
            } else if (title.contains("غلطات")) {
                strikes = Math.min(max, strikes + 1);
            } else {
                difficulty = Math.min(max, difficulty + 1);
            }
            refresh();
        });

        row.addView(minus, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(value);
        row.addView(plus, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(row);
        return card;
    }

    private void refresh() {
        if (minutesLabel != null) {
            minutesLabel.setText(String.valueOf(minutes));
        }
        if (strikesLabel != null) {
            strikesLabel.setText(String.valueOf(strikes));
        }
        if (difficultyLabel != null) {
            difficultyLabel.setText(String.valueOf(difficulty));
        }
    }

    private void startRoom() {
        List<String> chosen = new ArrayList<>();
        for (Map.Entry<String, CheckBox> entry : boxes.entrySet()) {
            if (entry.getValue().isChecked()) {
                chosen.add(entry.getKey());
            }
        }
        if (chosen.isEmpty()) {
            chosen.addAll(ModuleFactory.ALL);
        }
        String name = getSharedPreferences("monkeybomb", MODE_PRIVATE).getString("name", "لاعب");
        Intent intent = new Intent(this, LobbyActivity.class);
        intent.putExtra("mode", "HOST");
        intent.putExtra("name", name);
        intent.putExtra("gameMode", "CUSTOM");
        intent.putExtra("stage", 1);
        intent.putExtra("customStrikes", strikes);
        intent.putExtra("customDifficulty", difficulty);
        intent.putExtra("customMinutes", minutes);
        intent.putStringArrayListExtra("customModules", new ArrayList<>(chosen));
        startActivity(intent);
        finish();
    }
}
