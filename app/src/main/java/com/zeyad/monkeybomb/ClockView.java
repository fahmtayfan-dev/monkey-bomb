package com.zeyad.monkeybomb;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/** The stage clock: a ring that empties, with the time in the middle. */
public class ClockView extends View {

    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int secondsLeft = 300;
    private int totalSeconds = 300;
    private boolean running = true;

    public ClockView(Context context) {
        super(context);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeCap(Paint.Cap.ROUND);
        track.setStyle(Paint.Style.STROKE);
        track.setColor(Ui.BORDER);
        text.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        text.setTextAlign(Paint.Align.CENTER);
        text.setColor(Ui.TEXT);
    }

    public void set(int secondsLeft, int totalSeconds, boolean running) {
        this.secondsLeft = Math.max(0, secondsLeft);
        this.totalSeconds = Math.max(1, totalSeconds);
        this.running = running;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        float size = Math.min(w, h);
        float stroke = size * 0.09f;
        ring.setStrokeWidth(stroke);
        track.setStrokeWidth(stroke);

        float pad = stroke * 1.4f;
        RectF box = new RectF(pad, pad, size - pad, size - pad);
        canvas.drawArc(box, 0, 360, false, track);

        float ratio = Math.min(1f, secondsLeft / (float) totalSeconds);
        boolean danger = running && secondsLeft <= 30;
        ring.setColor(danger ? Ui.RED : Ui.YELLOW);
        canvas.drawArc(box, -90, 360 * ratio, false, ring);

        text.setTextSize(size * 0.26f);
        text.setColor(danger ? Ui.RED : Ui.TEXT);
        float baseline = size / 2f - (text.descent() + text.ascent()) / 2f;
        canvas.drawText(Ui.mmss(secondsLeft), size / 2f, baseline, text);
    }
}
