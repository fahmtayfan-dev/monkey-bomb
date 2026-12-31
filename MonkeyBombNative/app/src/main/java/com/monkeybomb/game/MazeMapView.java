package com.monkeybomb.game;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/**
 * خريطة المتاهة في الدليل: مربعات ممرات وحيطان مليانة، بنفس اتجاه لوحة اللعب
 * (الصف الأول فوق، والعمود الأول على الشمال). مش بنرسم مكان اللاعب هنا —
 * مكانه بيوصفه الوصّاف، والخريطة عند صاحب الدليل.
 */
public class MazeMapView extends View {
    private final boolean[] walls = new boolean[25];
    private int start = 0, target = 24;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final float d;

    public MazeMapView(Context c, GameLogic.Module m) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        for (int i = 0; i < 25; i++) walls[i] = m.flags[i];
        start = m.nums[0];
        target = m.nums[1];
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        if (w <= 0) w = (int) (d * 240);
        int side = Math.min(w, (int) (d * 250));
        setMeasuredDimension(side, side);
    }

    @Override
    protected void onDraw(Canvas cv) {
        float side = Math.min(getWidth(), getHeight());
        float cell = side / 5f;
        float gap = Math.max(1f, d * 2f);
        float rad = d * 4f;
        for (int y = 0; y < 5; y++) {
            for (int x = 0; x < 5; x++) {
                int i = y * 5 + x;
                float left = x * cell + gap / 2f;
                float top = y * cell + gap / 2f;
                r.set(left, top, left + cell - gap, top + cell - gap);
                if (walls[i]) {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(0xFF2A2118);
                    cv.drawRoundRect(r, rad, rad, p);
                } else {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(0xFFFBF3DC);
                    cv.drawRoundRect(r, rad, rad, p);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(Math.max(1f, d));
                    p.setColor(0xFFB49B6B);
                    cv.drawRoundRect(r, rad, rad, p);
                }
                float cx = r.centerX(), cy = r.centerY();
                if (i == target) {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(Math.max(2f, d * 2f));
                    p.setColor(0xFF2F8F52);
                    cv.drawCircle(cx, cy, cell * 0.26f, p);
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(0xFF2F8F52);
                    cv.drawCircle(cx, cy, cell * 0.11f, p);
                } else if (i == start) {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(0xFFB97E00);
                    cv.drawCircle(cx, cy, cell * 0.16f, p);
                }
            }
        }
    }
}
