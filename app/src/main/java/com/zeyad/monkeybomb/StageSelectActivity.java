package com.zeyad.monkeybomb;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** The campaign: 30 stages in a 3 column grid, with clear open / done / locked states. */
public class StageSelectActivity extends Activity {

    private String playerName;
    private Progress progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);
        playerName = getIntent().getStringExtra("name");
        if (playerName == null || playerName.trim().isEmpty()) {
            playerName = getSharedPreferences("monkeybomb", MODE_PRIVATE).getString("name", "لاعب");
        }
        progress = new Progress(this);

        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "الحملة"));
        LinearLayout inner = Ui.scrollBody(this, root);

        int unlocked = progress.highestUnlocked();
        LinearLayout head = Ui.highlightCard(this);
        head.addView(Ui.body(this, "وصلت للمرحلة " + unlocked + " من " + Campaign.STAGES));
        head.addView(Ui.muted(this, "الصعوبة بتزيد بالموديولات والألغاز، مش بالوقت بس."));
        inner.addView(head);

        List<View> cells = new ArrayList<>();
        for (int stage = 1; stage <= Campaign.STAGES; stage++) {
            cells.add(stageCell(stage, unlocked));
        }
        inner.addView(Ui.grid(this, 3, cells));

        LinearLayout back = Ui.card(this);
        TextView backText = Ui.body(this, "رجوع");
        backText.setGravity(Gravity.CENTER);
        back.addView(backText);
        back.setOnClickListener(v -> finish());
        inner.addView(back);

        setContentView(root);
    }

    private View stageCell(final int stage, int unlocked) {
        StagePlan plan = Campaign.campaign(stage);
        boolean done = stage < unlocked;
        boolean open = stage <= unlocked;
        int accent = done ? Ui.GREEN : (open ? Ui.YELLOW : Ui.BORDER);

        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);
        cell.setBackground(Ui.cardBackground(this, open ? Ui.CARD : 0xFF10141A, accent));
        cell.setMinimumHeight(Ui.dp(this, 72));

        TextView number = new TextView(this);
        number.setText(String.valueOf(stage));
        number.setTextSize(22);
        number.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        number.setTextColor(open ? Ui.TEXT : Ui.MUTED);
        number.setGravity(Gravity.CENTER);
        cell.addView(number);

        TextView info = new TextView(this);
        info.setText(done ? "✓ خلصت" : (open ? plan.modules.size() + " موديول" : "مقفولة"));
        info.setTextSize(12);
        info.setTextColor(accent);
        info.setGravity(Gravity.CENTER);
        cell.addView(info);

        if (open) {
            cell.setOnClickListener(v -> {
                Intent intent = new Intent(this, LobbyActivity.class);
                intent.putExtra("mode", "HOST");
                intent.putExtra("name", playerName);
                intent.putExtra("gameMode", "CAMPAIGN");
                intent.putExtra("stage", stage);
                startActivity(intent);
                finish();
            });
        }
        return cell;
    }
}
