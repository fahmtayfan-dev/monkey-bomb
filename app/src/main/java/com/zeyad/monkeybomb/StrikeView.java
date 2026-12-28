package com.zeyad.monkeybomb;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Big strike markers: grey when unused, red once spent. */
public class StrikeView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int max = 3;
    private int used;

    public StrikeView(Context context) {
        super(context);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setColor(Ui.BORDER);
    }

    public void set(int used, int max) {
        this.used = used;
        this.max = Math.max(1, max);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        float gap = w * 0.06f;
        float cell = (w - gap * (max - 1)) / max;
        float size = Math.min(cell, h);
        float top = (h - size) / 2f;
        stroke.setStrokeWidth(Math.max(2f, size * 0.08f));
        for (int i = 0; i < max; i++) {
            float left = i * (cell + gap);
            RectF box = new RectF(left, top, left + size, top + size);
            paint.setColor(i < used ? Ui.RED : 0xFF171C22);
            canvas.drawRoundRect(box, size * 0.22f, size * 0.22f, paint);
            canvas.drawRoundRect(box, size * 0.22f, size * 0.22f, stroke);
            if (i < used) {
                Paint cross = new Paint(Paint.ANTI_ALIAS_FLAG);
                cross.setColor(0xFFFFFFFF);
                cross.setStrokeWidth(size * 0.12f);
                canvas.drawLine(left + size * 0.28f, top + size * 0.28f,
                        left + size * 0.72f, top + size * 0.72f, cross);
                canvas.drawLine(left + size * 0.72f, top + size * 0.28f,
                        left + size * 0.28f, top + size * 0.72f, cross);
            }
        }
    }
}
