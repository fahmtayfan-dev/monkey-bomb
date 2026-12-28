package com.zeyad.monkeybomb;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The group screen: names in, order set, then pick a mode and start. */
public class PassPlaySetupActivity extends Activity {

    private Roster roster;
    private LinearLayout listBox;
    private TextView hint;
    private Button start;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);
        roster = new Roster(this);
        if (roster.size() == 0) {
            roster.add("لاعب ١");
            roster.add("لاعب ٢");
            roster.add("لاعب ٣");
        }
        build();
    }

    private void build() {
        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "بلاي على جهاز واحد"));
        root.addView(Ui.muted(this, "من ٣ لـ ٦ لاعبين. الأسماء بتتحفظ وبترجع تاني في الجلسة اللي بعدها."));

        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(listBox);

        hint = Ui.muted(this, "");
        root.addView(hint);

        Button add = Ui.button(this, "أضف لاعب", Ui.CARD, Ui.TEXT);
        add.setOnClickListener(v -> {
            if (roster.size() >= Roster.MAX_PLAYERS) {
                hint.setText("الحد الأقصى ٦ لاعبين.");
                return;
            }
            roster.add("لاعب " + (roster.size() + 1));
            roster.save();
            refresh();
        });
        root.addView(add);

        Button manual = Ui.button(this, "وزّع الأدوار بنفسي", Ui.CARD, Ui.YELLOW);
        manual.setOnClickListener(v -> {
            if (!roster.valid()) {
                hint.setText("لازم ٣ لاعبين على الأقل، ومفيش اسم فاضي.");
                return;
            }
            roster.save();
            chooseMode(true);
        });
        root.addView(manual);

        start = Ui.button(this, "ابدأ (توزيع عشوائي)", Ui.YELLOW, 0xFF101010);
        start.setOnClickListener(v -> {
            if (!roster.valid()) {
                hint.setText("لازم ٣ لاعبين على الأقل، ومفيش اسم فاضي.");
                return;
            }
            roster.save();
            chooseMode(false);
        });
        root.addView(start);

        Button back = Ui.button(this, "رجوع", 0xFF000000, Ui.RED);
        back.setOnClickListener(v -> finish());
        root.addView(back);

        setContentView(root);
        refresh();
    }

    private void refresh() {
        if (listBox == null) {
            return;
        }
        listBox.removeAllViews();
        for (int i = 0; i < roster.size(); i++) {
            final int index = i;
            Roster.Player player = roster.players().get(i);

            LinearLayout row = Ui.row(this);
            row.setBackground(Ui.cardBackground(this, Ui.CARD, Ui.BORDER));
            int rowPad = Ui.dp(this, 8);
            row.setPadding(rowPad, rowPad, rowPad, rowPad);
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
                    commit(index, name.getText().toString());
                }
            });
            row.addView(name);

            Button up = smallButton("▲");
            up.setOnClickListener(v -> {
                commitAll();
                roster.move(index, Math.max(0, index - 1));
                roster.save();
                refresh();
            });
            row.addView(up);

            Button down = smallButton("▼");
            down.setOnClickListener(v -> {
                commitAll();
                roster.move(index, Math.min(roster.size() - 1, index + 1));
                roster.save();
                refresh();
            });
            row.addView(down);

            Button del = smallButton("✕");
            del.setOnClickListener(v -> {
                commitAll();
                roster.remove(index);
                roster.save();
                refresh();
            });
            row.addView(del);

            listBox.addView(row);
        }
        hint.setText(roster.size() + " لاعبين · " + (roster.valid() ? "جاهز" : "ناقص"));
    }

    private Button smallButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Ui.TEXT);
        b.setBackground(Ui.rounded(this, Ui.CARD, 10));
        b.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        b.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 46), Ui.dp(this, 46)));
        return b;
    }

    private void commit(int index, String name) {
        roster.rename(index, name == null ? "" : name.trim());
        roster.save();
    }

    private void commitAll() {
        for (int i = 0; i < listBox.getChildCount(); i++) {
            View child = listBox.getChildAt(i);
            if (child instanceof LinearLayout) {
                LinearLayout row = (LinearLayout) child;
                for (int c = 0; c < row.getChildCount(); c++) {
                    View cell = row.getChildAt(c);
                    if (cell instanceof EditText) {
                        roster.rename(i, ((EditText) cell).getText().toString().trim());
                    }
                }
            }
        }
        roster.save();
    }

    /** The mode menu, with whatever the group picked last time sitting on top. */
    private void chooseMode(final boolean manual) {
        final Progress progress = new Progress(this);
        final GameOptions options = new GameOptions(this);
        final int remembered = options.lastMode();
        final int[] order = new int[3];
        order[0] = remembered;
        int slot = 1;
        for (int i = 0; i < 3; i++) {
            if (i != remembered) {
                order[slot++] = i;
            }
        }
        String[] labels = new String[3];
        for (int i = 0; i < 3; i++) {
            if (order[i] == 0) {
                labels[i] = "الحملة — من المرحلة " + progress.highestUnlocked();
            } else if (order[i] == 1) {
                labels[i] = "بلا نهاية";
            } else {
                labels[i] = "مخصص — الوقت والموديولات والغلطات والصعوبة";
            }
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle("الوضع")
                .setItems(labels, (dialog, which) -> {
                    options.setLastMode(order[which]);
                    askLength(manual, order[which], progress);
                })
                .show();
    }

    /** Quick, normal or a marathon: the length of the round, last choice first. */
    private void askLength(final boolean manual, final int mode, Progress progress) {
        if (mode == 2) {
            // Custom asks for its own time, modules, strikes and difficulty.
            Intent custom = new Intent(this, CustomSetupActivity.class);
            custom.putExtra("singleDevice", !manual);
            if (manual) {
                custom.putExtra("manual", true);
            }
            startActivity(custom);
            finish();
            return;
        }
        final GameOptions options = new GameOptions(this);
        String remembered = options.lastLength();
        final String[] lengths = {StageTime.QUICK, StageTime.NORMAL, StageTime.MARATHON};
        final String[] labels = {"سريعة — ٩٠ ثانية", "عادية — ٥ دقايق", "ماراثون — ١٠ دقايق"};
        final int[] order = new int[3];
        int slot = 0;
        for (int i = 0; i < 3; i++) {
            if (lengths[i].equals(remembered)) {
                order[slot++] = i;
            }
        }
        for (int i = 0; i < 3; i++) {
            if (!lengths[i].equals(remembered)) {
                order[slot++] = i;
            }
        }
        final String[] shown = new String[3];
        for (int i = 0; i < 3; i++) {
            shown[i] = labels[order[i]];
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle("طول الجولة")
                .setItems(shown, (dialog, which) -> {
                    String length = lengths[order[which]];
                    options.setLastLength(length);
                    options.setPlayers(roster.size());
                    Intent intent = new Intent(this, manual ? RoleAssignActivity.class : PassPlayActivity.class);
                    intent.putExtra("players", roster.size());
                    intent.putExtra("timer", 300);
                    intent.putExtra("length", length);
                    if (mode == 0) {
                        intent.putExtra("gameMode", "CAMPAIGN");
                        intent.putExtra("stage", progress.highestUnlocked());
                    } else if (mode == 1) {
                        intent.putExtra("gameMode", "ENDLESS");
                        intent.putExtra("stage", 1);
                    } else {
                        intent.putExtra("gameMode", "CUSTOM");
                        intent.putExtra("stage", 1);
                        intent.putExtra("customDifficulty", 2);
                        intent.putExtra("customStrikes", 3);
                    }
                    startActivity(intent);
                    finish();
                })
                .show();
    }
}
