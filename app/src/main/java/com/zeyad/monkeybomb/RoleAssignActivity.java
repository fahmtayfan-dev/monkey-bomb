package com.zeyad.monkeybomb;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Manual role assignment: every role needs at least one player. */
public class RoleAssignActivity extends Activity {

    private final List<String> names = new ArrayList<>();
    private final int[] roles = new int[0];
    private int[] chosen;
    private LinearLayout listBox;
    private TextView hint;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);
        names.addAll(new Roster(this).names());
        chosen = new int[names.size()];
        for (int i = 0; i < chosen.length; i++) {
            chosen[i] = i % Roles.ALL.length;
        }
        build();
    }

    private void build() {
        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "توزيع الأدوار"));
        root.addView(Ui.muted(this, "كل دور لازم يكون فيه لاعب واحد على الأقل. الأدوار بتلف كل مرحلة بعد كده."));

        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(listBox);

        hint = Ui.muted(this, "");
        root.addView(hint);

        Button start = Ui.button(this, "ابدأ", Ui.YELLOW, 0xFF101010);
        start.setOnClickListener(v -> {
            if (!valid()) {
                hint.setText("كل دور لازم يكون فيه لاعب واحد على الأقل.");
                return;
            }
            Intent intent = new Intent(this, PassPlayActivity.class);
            intent.putExtras(getIntent());
            intent.putExtra("manualRoles", chosen);
            startActivity(intent);
            finish();
        });
        root.addView(start);

        Button back = Ui.button(this, "رجوع", 0xFF000000, Ui.RED);
        back.setOnClickListener(v -> finish());
        root.addView(back);

        setContentView(root);
        refresh();
    }

    private boolean valid() {
        for (int r = 0; r < Roles.ALL.length; r++) {
            boolean found = false;
            for (int value : chosen) {
                if (value == r) {
                    found = true;
                }
            }
            if (!found) {
                return false;
            }
        }
        return true;
    }

    private void refresh() {
        listBox.removeAllViews();
        for (int i = 0; i < names.size(); i++) {
            final int index = i;
            LinearLayout card = Ui.card(this);
            card.addView(Ui.body(this, names.get(i)));
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            for (int r = 0; r < Roles.ALL.length; r++) {
                final int roleIndex = r;
                Button b = new Button(this);
                b.setText(Roles.title(Roles.ALL[r]));
                b.setAllCaps(false);
                b.setTextSize(15);
                boolean active = chosen[index] == r;
                b.setTextColor(active ? 0xFF101010 : Ui.TEXT);
                b.setBackground(Ui.rounded(this, active ? Ui.YELLOW : Ui.CARD, 12));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(this, 52), 1f);
                lp.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
                b.setLayoutParams(lp);
                b.setOnClickListener(v -> {
                    chosen[index] = roleIndex;
                    refresh();
                });
                row.addView(b);
            }
            card.addView(row);
            listBox.addView(card);
        }
        hint.setText(names.size() + " لاعبين");
    }
}
