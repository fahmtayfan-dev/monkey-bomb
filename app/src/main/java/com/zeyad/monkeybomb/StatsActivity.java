package com.zeyad.monkeybomb;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Team numbers as cards, plus one simple bar instead of seven identical lines. */
public class StatsActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);
        Progress progress = new Progress(this);

        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "إحصائيات الفريق"));
        LinearLayout inner = Ui.scrollBody(this, root);

        List<View> cards = new ArrayList<>();
        cards.add(statCard("أبعد مرحلة", String.valueOf(progress.deepestStage()), Ui.YELLOW));
        cards.add(statCard("أسرع فوز", progress.fastestLeft() > 0 ? Ui.mmss(progress.fastestLeft()) : "—", Ui.GREEN));
        cards.add(statCard("أطول سلسلة", String.valueOf(progress.bestStreak()), Ui.BLUE));
        cards.add(statCard("السلسلة الحالية", String.valueOf(progress.currentStreak()), Ui.TEXT));
        cards.add(statCard("قنابل اتفكّت", String.valueOf(progress.defused()), Ui.GREEN));
        cards.add(statCard("قنابل انفجرت", String.valueOf(progress.exploded()), Ui.RED));
        cards.add(statCard("إجمالي الجولات", String.valueOf(progress.games()), Ui.TEXT));
        cards.add(statCard("جلسات جهاز واحد", String.valueOf(progress.sessions()), Ui.TEXT));
        cards.add(statCard("أدق لاعب",
                progress.bestAccuracy() > 0
                        ? progress.bestAccuracyName() + " · " + progress.bestAccuracy() + "%"
                        : "—", Ui.BLUE));
        inner.addView(Ui.grid(this, 2, cards));

        LinearLayout ratio = Ui.card(this);
        ratio.addView(Ui.body(this, "نسبة الفك للانفجار"));
        BarView bar = new BarView(this);
        bar.set(progress.defused(), progress.exploded());
        bar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 26)));
        ratio.addView(bar);
        ratio.addView(Ui.muted(this, "أخضر: اتفكّت · أحمر: انفجرت"));
        inner.addView(ratio);

        Button reset = Ui.danger(this, "إعادة الحملة من الأول");
        reset.setOnClickListener(v -> new android.app.AlertDialog.Builder(this)
                .setMessage("هتقفل المراحل اللي فتحتها وترجع من مرحلة ١. الإحصائيات هتفضل زي ما هي.")
                .setPositiveButton("إعادة", (d, w) -> {
                    progress.resetCampaign();
                    finish();
                })
                .setNegativeButton("إلغاء", null)
                .show());
        inner.addView(reset);

        Button back = Ui.secondary(this, "رجوع");
        back.setOnClickListener(v -> finish());
        root.addView(back);

        setContentView(root);
    }

    private View statCard(String label, String value, int color) {
        LinearLayout card = Ui.card(this);
        card.setGravity(Gravity.CENTER);
        card.addView(Ui.bigNumber(this, value, color));
        card.addView(Ui.muted(this, label));
        return card;
    }

    /** Two segments: defused against exploded. */
    private static final class BarView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int defused;
        private int exploded;

        BarView(Context context) {
            super(context);
        }

        void set(int defused, int exploded) {
            this.defused = defused;
            this.exploded = exploded;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int total = defused + exploded;
            float w = getWidth();
            float h = getHeight();
            paint.setColor(0xFF171C22);
            canvas.drawRoundRect(new RectF(0, 0, w, h), h / 2f, h / 2f, paint);
            if (total == 0) {
                return;
            }
            float green = w * defused / total;
            paint.setColor(Ui.GREEN);
            canvas.drawRoundRect(new RectF(0, 0, Math.max(green, h), h), h / 2f, h / 2f, paint);
            if (exploded > 0) {
                paint.setColor(Ui.RED);
                canvas.drawRoundRect(new RectF(Math.max(green, h), 0, w, h), h / 2f, h / 2f, paint);
            }
        }
    }
}
