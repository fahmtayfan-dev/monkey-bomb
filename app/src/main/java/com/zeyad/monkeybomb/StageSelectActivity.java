package com.zeyad.monkeybomb;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** The 30 stage campaign: pick any stage you have reached. */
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
        root.addView(Ui.title(this, "الحملة — ٣٠ مرحلة"));

        LinearLayout stats = Ui.card(this);
        stats.addView(Ui.muted(this, "أسرع فوز: "
                + (progress.fastestLeft() > 0 ? Ui.mmss(progress.fastestLeft()) + " فاضل" : "—")
                + " · أطول سلسلة: " + progress.bestStreak()
                + " · اتفكّت: " + progress.defused()
                + " · انفجرت: " + progress.exploded()));
        root.addView(stats);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll);

        int unlocked = progress.highestUnlocked();
        for (int stage = 1; stage <= Campaign.STAGES; stage++) {
            StagePlan plan = Campaign.campaign(stage);
            boolean open = stage <= unlocked;
            Button row = Ui.button(this, open
                    ? "مرحلة " + stage + " · " + modulesLabel(plan) + " · " + (plan.timerSeconds / 60) + " دقايق"
                    : "مرحلة " + stage + " · مقفولة", open ? Ui.CARD : 0xFF151515, open ? Ui.TEXT : Ui.MUTED);
            if (open) {
                final int chosen = stage;
                row.setOnClickListener(v -> {
                    Intent intent = new Intent(this, LobbyActivity.class);
                    intent.putExtra("mode", "HOST");
                    intent.putExtra("name", playerName);
                    intent.putExtra("gameMode", "CAMPAIGN");
                    intent.putExtra("stage", chosen);
                    startActivity(intent);
                    finish();
                });
            }
            list.addView(row);
        }

        Button back = Ui.button(this, "رجوع", 0xFF000000, Ui.RED);
        back.setOnClickListener(v -> finish());
        root.addView(back);

        setContentView(root);
    }

    private String modulesLabel(StagePlan plan) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < plan.modules.size(); i++) {
            if (i > 0) {
                sb.append(" + ");
            }
            sb.append(ModuleFactory.arabicName(plan.modules.get(i)));
        }
        return sb.toString();
    }
}
