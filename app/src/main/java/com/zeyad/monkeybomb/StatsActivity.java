package com.zeyad.monkeybomb;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;

/** Team statistics: fastest win, streaks, bombs defused and explosions. */
public class StatsActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);
        Progress progress = new Progress(this);

        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "إحصائيات الفريق"));

        LinearLayout card = Ui.card(this);
        card.addView(Ui.body(this, "أسرع فوز: "
                + (progress.fastestLeft() > 0 ? Ui.mmss(progress.fastestLeft()) + " فاضل" : "—")));
        card.addView(Ui.body(this, "أطول سلسلة انتصارات: " + progress.bestStreak()));
        card.addView(Ui.body(this, "السلسلة الحالية: " + progress.currentStreak()));
        card.addView(Ui.body(this, "قنابل اتفكّت: " + progress.defused()));
        card.addView(Ui.body(this, "قنابل انفجرت: " + progress.exploded()));
        card.addView(Ui.body(this, "إجمالي الجولات: " + progress.games()));
        card.addView(Ui.body(this, "أبعد مرحلة وصلتوها: " + progress.deepestStage()));
        root.addView(card);

        Button reset = Ui.button(this, "إعادة الحملة من الأول", Ui.CARD, Ui.RED);
        reset.setOnClickListener(v -> {
            new android.app.AlertDialog.Builder(this)
                    .setMessage("هتقفل المراحل اللي فتحتها وترجع من مرحلة ١. الإحصائيات هتفضل زي ما هي.")
                    .setPositiveButton("إعادة", (d, w) -> {
                        progress.resetCampaign();
                        finish();
                    })
                    .setNegativeButton("إلغاء", null)
                    .show();
        });
        root.addView(reset);

        Button back = Ui.button(this, "رجوع", 0xFF000000, Ui.TEXT);
        back.setOnClickListener(v -> finish());
        root.addView(back);
        setContentView(root);
    }
}
