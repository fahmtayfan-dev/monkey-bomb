package com.zeyad.monkeybomb;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * One phone, one screen: the group's names and every setting of the round, saved the
 * moment it changes. Closing the app and coming back gives the same game again.
 */
public class PassPlaySetupActivity extends Activity {

    private Roster roster;
    private GameOptions options;
    private LinearLayout listBox;
    private LinearLayout modulesBox;
    private TextView hint;
    private TextView minutesValue;
    private TextView mistakesValue;
    private TextView playersValue;
    private TextView difficultyValue;
    private LinearLayout levelRow;
    private Button saboteurButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);
        roster = new Roster(this);
        options = new GameOptions(this);
        while (roster.size() < options.players()) {
            roster.add("لاعب " + (roster.size() + 1));
        }
        while (roster.size() > options.players()) {
            roster.remove(roster.size() - 1);
        }
        if (roster.size() < Roles.MIN_PLAYERS) {
            roster.add("لاعب " + (roster.size() + 1));
        }
        roster.save();
        build();
    }

    private void build() {
        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "تلفون واحد"));
        LinearLayout inner = Ui.scrollBody(this, root);

        TextView lead = Ui.muted(this, "الموبايل بيلف بينكم. كل واحد بيفتح دوره بزرار «دوري»، "
                + "وبيقفل الشاشة بزرار «خلصت». الوقت شغال طول الوقت.");
        lead.setTextSize(13);
        lead.setLineSpacing(Ui.dp(this, 2), 1f);
        inner.addView(lead);

        inner.addView(Ui.sectionTitle(this, "اللاعبين"));
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        inner.addView(listBox);

        hint = Ui.muted(this, "");
        inner.addView(hint);

        inner.addView(Ui.sectionTitle(this, "إعدادات الجولة"));
        inner.addView(numberCard("الوقت", "دقايق", true));
        inner.addView(numberCard("الغلطات", "٠ = تلقائي على قد الموديول", false));
        inner.addView(levelCard());
        inner.addView(numberCard("عدد اللاعبين", "من ٣ لـ٦", false));
        inner.addView(saboteurCard());
        inner.addView(numberCard("الصعوبة", "من ١ لـ٨ — الصعوبة من الألغاز مش من الوقت", false));

        inner.addView(Ui.sectionTitle(this, "الموديولات"));
        modulesBox = new LinearLayout(this);
        modulesBox.setOrientation(LinearLayout.VERTICAL);
        inner.addView(modulesBox);

        Button start = Ui.primary(this, "ابدأ");
        start.setOnClickListener(v -> startRound(false));
        inner.addView(start);

        Button manual = Ui.button(this, "وزّع الأدوار بنفسي", Ui.CARD, Ui.YELLOW);
        manual.setOnClickListener(v -> startRound(true));
        inner.addView(manual);

        Button back = Ui.button(this, "رجوع", 0xFF000000, Ui.RED);
        back.setOnClickListener(v -> finish());
        inner.addView(back);

        setContentView(root);
        refresh();
    }

    // ---------------------------------------------------------------- the cards

    /** A number with − and +, saved on every press. */
    private LinearLayout numberCard(String title, String note, boolean isMinutes) {
        LinearLayout card = Ui.card(this);
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        TextView t = Ui.body(this, title);
        t.setTextSize(17);
        labels.addView(t);
        labels.addView(Ui.muted(this, note));
        row.addView(labels, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView value = new TextView(this);
        value.setTextSize(30);
        value.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        value.setTextColor(Ui.YELLOW);
        value.setGravity(Gravity.CENTER);
        value.setMinWidth(Ui.dp(this, 64));
        row.addView(value);
        card.addView(row);

        if (isMinutes) {
            minutesValue = value;
        } else if ("الغلطات".equals(title)) {
            mistakesValue = value;
        } else if ("عدد اللاعبين".equals(title)) {
            playersValue = value;
        } else {
            difficultyValue = value;
        }

        LinearLayout controls = Ui.row(this);
        Button minus = Ui.small(this, "−", Ui.CARD2, Ui.TEXT);
        minus.setOnClickListener(v -> step(title, -1));
        Button plus = Ui.small(this, "+", Ui.YELLOW, 0xFF0B0B0E);
        plus.setOnClickListener(v -> step(title, +1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(this, 46), 1f);
        lp.setMargins(Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4), 0);
        minus.setLayoutParams(lp);
        plus.setLayoutParams(lp);
        controls.addView(minus);
        controls.addView(plus);
        card.addView(controls);
        return card;
    }

    private void step(String title, int delta) {
        if ("الوقت".equals(title)) {
            options.setMinutes(options.minutes() + delta);
        } else if ("الغلطات".equals(title)) {
            options.setMistakes(options.mistakes() + delta);
        } else if ("عدد اللاعبين".equals(title)) {
            int wanted = Math.max(Roles.MIN_PLAYERS,
                    Math.min(Roles.MAX_PLAYERS, roster.size() + delta));
            while (roster.size() < wanted) {
                roster.add("لاعب " + (roster.size() + 1));
            }
            while (roster.size() > wanted) {
                roster.remove(roster.size() - 1);
            }
            roster.save();
            options.setPlayers(roster.size());
        } else {
            options.setDifficulty(options.difficulty() + delta);
        }
        refresh();
    }

    /** How much the manual explains. */
    private LinearLayout levelCard() {
        LinearLayout card = Ui.card(this);
        card.addView(Ui.body(this, "شرح الدليل"));
        card.addView(Ui.muted(this, "سهل: قاعدتين ومثال. متوسط: ٣ قواعد. صعب: ٤ بالكتير."));
        levelRow = Ui.row(this);
        String[] levels = {GameOptions.EASY, GameOptions.NORMAL, GameOptions.HARD};
        for (String level : levels) {
            Button b = Ui.small(this, GameOptions.manualLevelTitle(level), Ui.CARD2, Ui.TEXT);
            b.setOnClickListener(v -> {
                options.setManualLevel(level);
                refresh();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(this, 46), 1f);
            lp.setMargins(Ui.dp(this, 3), Ui.dp(this, 8), Ui.dp(this, 3), 0);
            b.setLayoutParams(lp);
            levelRow.addView(b);
        }
        card.addView(levelRow);
        return card;
    }

    private LinearLayout saboteurCard() {
        LinearLayout card = Ui.card(this);
        card.addView(Ui.body(this, "المخرب"));
        card.addView(Ui.muted(this, "مقفول افتراضيًا. لو شغّلته، الفريق بيصوّت مين المخرب آخر المرحلة."));
        saboteurButton = Ui.button(this, "", Ui.CARD2, Ui.TEXT);
        saboteurButton.setOnClickListener(v -> {
            options.setSaboteur(!options.saboteur());
            refresh();
        });
        card.addView(saboteurButton);
        return card;
    }

    // ---------------------------------------------------------------- refresh

    private void refresh() {
        if (minutesValue != null) {
            minutesValue.setText(String.valueOf(options.minutes()));
        }
        if (mistakesValue != null) {
            int mistakes = options.mistakes();
            mistakesValue.setText(mistakes == 0 ? "تلقائي" : String.valueOf(mistakes));
        }
        if (playersValue != null) {
            playersValue.setText(String.valueOf(roster.size()));
        }
        if (difficultyValue != null) {
            difficultyValue.setText(String.valueOf(options.difficulty()));
        }
        if (saboteurButton != null) {
            boolean on = options.saboteur();
            saboteurButton.setText(on ? "شغّال — دوس تقفله" : "مقفول — دوس تشغّله");
            saboteurButton.setBackground(Ui.rounded(this, on ? Ui.RED : Ui.CARD2, Ui.RADIUS));
        }
        paintLevels();
        paintNames();
        paintModules();
        if (hint != null) {
            hint.setText(roster.size() + " لاعبين · " + (roster.valid() ? "جاهز" : "ناقص أسماء"));
        }
    }

    private void paintLevels() {
        if (levelRow == null) {
            return;
        }
        String chosen = options.manualLevel();
        for (int i = 0; i < levelRow.getChildCount(); i++) {
            View child = levelRow.getChildAt(i);
            if (!(child instanceof Button)) {
                continue;
            }
            String label = ((Button) child).getText().toString();
            boolean on = label.equals(GameOptions.manualLevelTitle(chosen));
            child.setBackground(Ui.rounded(this, on ? Ui.YELLOW : Ui.CARD2, 12));
            ((Button) child).setTextColor(on ? 0xFF101010 : Ui.TEXT);
        }
    }

    private void paintNames() {
        if (listBox == null) {
            return;
        }
        listBox.removeAllViews();
        for (int i = 0; i < roster.size(); i++) {
            final int index = i;
            Roster.Player player = roster.players().get(i);

            LinearLayout row = Ui.row(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Ui.cardBackground(this, Ui.CARD, Ui.BORDER));
            int pad = Ui.dp(this, 8);
            row.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowLp.topMargin = Ui.dp(this, 8);
            row.setLayoutParams(rowLp);

            TextView order = Ui.muted(this, String.valueOf(i + 1));
            order.setPadding(0, 0, Ui.dp(this, 8), 0);
            row.addView(order);

            EditText name = new EditText(this);
            name.setText(player.name);
            name.setTextColor(Ui.TEXT);
            name.setTextSize(18);
            name.setSingleLine(true);
            name.setInputType(InputType.TYPE_CLASS_TEXT);
            name.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            name.setOnFocusChangeListener((v, hasFocus) -> {
                if (!hasFocus) {
                    roster.rename(index, name.getText().toString().trim());
                    roster.save();
                    hint.setText(roster.size() + " لاعبين · "
                            + (roster.valid() ? "جاهز" : "ناقص أسماء"));
                }
            });
            row.addView(name);
            listBox.addView(row);
        }
    }

    private void paintModules() {
        if (modulesBox == null) {
            return;
        }
        modulesBox.removeAllViews();
        List<View> chips = new ArrayList<>();
        for (final String id : ModuleFactory.ALL) {
            boolean on = options.hasModule(id);
            LinearLayout chip = new LinearLayout(this);
            chip.setOrientation(LinearLayout.VERTICAL);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10));
            chip.setBackground(on ? Ui.selectedBackground(this, Ui.YELLOW, 14)
                    : Ui.cardBackground(this, Ui.CARD, Ui.BORDER));
            chip.setAlpha(on ? 1f : 0.55f);
            chip.addView(Icons.glyph(this, Icons.moduleGlyph(id), 34));
            chip.addView(Ui.label(this, ModuleFactory.arabicName(id), Ui.TEXT));
            chip.setOnClickListener(v -> {
                options.toggleModule(id);
                paintModules();
            });
            chips.add(chip);
        }
        modulesBox.addView(Ui.grid(this, 2, chips));
        modulesBox.addView(Ui.muted(this, options.allModulesSelected()
                ? "كل الموديولات شغالة. دوس على اللي مش عايزه يقفل."
                : "شغال: " + options.modules().size() + " من " + ModuleFactory.ALL.size()));
    }

    // ---------------------------------------------------------------- start

    private void startRound(boolean manualRoles) {
        if (!roster.valid()) {
            hint.setText("لازم ٣ لاعبين على الأقل، ومفيش اسم فاضي.");
            return;
        }
        roster.save();
        options.setPlayers(roster.size());
        Intent intent = new Intent(this, manualRoles ? RoleAssignActivity.class : PassPlayActivity.class);
        intent.putExtra("players", roster.size());
        intent.putExtra("gameMode", "CUSTOM");
        intent.putExtra("stage", 1);
        intent.putExtra("customModules", new ArrayList<>(options.modules()));
        intent.putExtra("customDifficulty", options.difficulty());
        intent.putExtra("customMinutes", options.minutes());
        intent.putExtra("customStrikes", options.mistakes());
        intent.putExtra("saboteur", options.saboteur());
        intent.putExtra("manualLevel", options.manualLevel());
        intent.putExtra("timer", options.minutes() * 60);
        startActivity(intent);
        finish();
    }
}
