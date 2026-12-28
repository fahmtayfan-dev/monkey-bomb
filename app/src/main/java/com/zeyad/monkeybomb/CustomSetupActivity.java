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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Custom game: separate cards for time, strikes, difficulty and modules. */
public class CustomSetupActivity extends Activity {

    private int minutes = 5;
    private int strikes = 3;
    private int difficulty = 2;
    private final Map<String, Boolean> selected = new LinkedHashMap<>();

    private TextView minutesValue;
    private TextView strikesValue;
    private TextView difficultyValue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);
        for (String id : ModuleFactory.ALL) {
            selected.put(id, true);
        }

        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "لعبة مخصصة"));
        LinearLayout inner = Ui.scrollBody(this, root);

        inner.addView(stepper("الوقت", "دقايق", true));
        inner.addView(stepper("عدد الأخطاء", "غلطات مسموحة", false));
        inner.addView(stepper("الصعوبة", "من ١ لـ ٥", false));

        inner.addView(Ui.sectionTitle(this, "الموديولات"));
        List<View> chips = new ArrayList<>();
        for (final String id : ModuleFactory.ALL) {
            final LinearLayout chip = new LinearLayout(this);
            chip.setOrientation(LinearLayout.VERTICAL);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10));
            chip.addView(Icons.glyph(this, Icons.moduleGlyph(id), 36));
            TextView name = Ui.label(this, ModuleFactory.arabicName(id), Ui.TEXT);
            chip.addView(name);
            paintChip(chip, Boolean.TRUE.equals(selected.get(id)));
            chip.setOnClickListener(v -> {
                boolean now = !Boolean.TRUE.equals(selected.get(id));
                selected.put(id, now);
                paintChip(chip, now);
            });
            chips.add(chip);
        }
        inner.addView(Ui.grid(this, 2, chips));

        Button brutal = Ui.button(this, "وحشي — كل حاجة شغالة ووقت قصير", Ui.RED, 0xFF101010);
        brutal.setOnClickListener(v -> {
            for (String id : ModuleFactory.ALL) {
                selected.put(id, true);
            }
            difficulty = 8;
            strikes = 1;
            minutes = 2;
            refresh();
            startRoom();
        });
        inner.addView(brutal);

        Button start = Ui.primary(this, "ابدأ");
        start.setOnClickListener(v -> startRoom());
        inner.addView(start);

        Button back = Ui.secondary(this, "رجوع");
        back.setOnClickListener(v -> finish());
        root.addView(back);

        setContentView(root);
        refresh();
    }

    private void paintChip(View chip, boolean on) {
        chip.setBackground(on ? Ui.selectedBackground(this, Ui.YELLOW, 14)
                : Ui.cardBackground(this, Ui.CARD, Ui.BORDER));
        chip.setAlpha(on ? 1f : 0.55f);
    }

    private LinearLayout stepper(String title, String hint, boolean isMinutes) {
        LinearLayout card = Ui.card(this);
        LinearLayout row = Ui.row(this);

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        TextView t = Ui.body(this, title);
        t.setTextSize(17);
        labels.addView(t);
        labels.addView(Ui.muted(this, hint));
        row.addView(labels, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView value = new TextView(this);
        value.setTextSize(30);
        value.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        value.setTextColor(Ui.YELLOW);
        value.setGravity(Gravity.CENTER);
        value.setMinWidth(Ui.dp(this, 56));
        row.addView(value);

        if (isMinutes) {
            minutesValue = value;
        } else if (title.contains("الأخطاء")) {
            strikesValue = value;
        } else {
            difficultyValue = value;
        }
        card.addView(row);

        LinearLayout controls = Ui.row(this);
        Button minus = Ui.small(this, "−", Ui.CARD2, Ui.TEXT);
        minus.setOnClickListener(v -> {
            if (isMinutes) {
                minutes = Math.max(1, minutes - 1);
            } else if (title.contains("الأخطاء")) {
                strikes = Math.max(1, strikes - 1);
            } else {
                difficulty = Math.max(1, difficulty - 1);
            }
            refresh();
        });
        Button plus = Ui.small(this, "+", Ui.YELLOW, 0xFF0B0B0E);
        plus.setOnClickListener(v -> {
            if (isMinutes) {
                minutes = Math.min(10, minutes + 1);
            } else if (title.contains("الأخطاء")) {
                strikes = Math.min(5, strikes + 1);
            } else {
                difficulty = Math.min(8, difficulty + 1);
            }
            refresh();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(this, 46), 1f);
        lp.setMargins(Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4), 0);
        minus.setLayoutParams(lp);
        plus.setLayoutParams(lp);
        controls.addView(minus);
        controls.addView(plus);
        card.addView(controls);
        return card;
    }

    private void refresh() {
        if (minutesValue != null) {
            minutesValue.setText(String.valueOf(minutes));
        }
        if (strikesValue != null) {
            strikesValue.setText(String.valueOf(strikes));
        }
        if (difficultyValue != null) {
            difficultyValue.setText(String.valueOf(difficulty));
        }
    }

    private void startRoom() {
        List<String> chosen = new ArrayList<>();
        for (Map.Entry<String, Boolean> entry : selected.entrySet()) {
            if (Boolean.TRUE.equals(entry.getValue())) {
                chosen.add(entry.getKey());
            }
        }
        if (chosen.isEmpty()) {
            chosen.addAll(ModuleFactory.ALL);
        }
        String name = getSharedPreferences("monkeybomb", MODE_PRIVATE).getString("name", "لاعب");
        // The same setup screen feeds both modes: one phone, or three phones.
        boolean single = getIntent().getBooleanExtra("singleDevice", false);
        boolean manual = getIntent().getBooleanExtra("manual", false);
        Class<?> target = !single ? LobbyActivity.class
                : (manual ? RoleAssignActivity.class : PassPlayActivity.class);
        Intent intent = new Intent(this, target);
        if (difficulty >= 8) {
            intent.putExtra("brutal", true);
        }
        if (single) {
            intent.putExtra("timer", minutes * 60);
            intent.putExtra("customMinutes", minutes);
        }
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
