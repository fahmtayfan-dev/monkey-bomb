package com.zeyad.monkeybomb;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

/**
 * The bomb's own components, drawn on a Canvas: wires, the big button, the
 * switches, the symbols and the memory pads. They only ever show what the
 * current role's ViewSpec allows, and they never reveal the answer.
 */
public final class ModuleViews {

    public interface Handler {
        void onTap(int index);

        void onHold(long durationMs);

        void onToggle(int index, boolean value);
    }

    private ModuleViews() {
    }

    /** A soft coloured glow behind the result screen. */
    public static View glow(Context c, int color) {
        return new Glow(c, color);
    }

    static final class Glow extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int color;

        Glow(Context c, int color) {
            super(c);
            this.color = color;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float cx = getWidth() / 2f;
            float cy = getHeight() * 0.32f;
            float r = Math.max(getWidth(), getHeight()) * 0.7f;
            paint.setShader(new RadialGradient(cx, cy, r,
                    Color.argb(120, Color.red(color), Color.green(color), Color.blue(color)),
                    Color.argb(0, Color.red(color), Color.green(color), Color.blue(color)),
                    Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
        }
    }

    /** Flashes green or red on whichever component is on screen. */
    public static void flash(View view, boolean success) {
        if (view instanceof Wires) {
            ((Wires) view).feedback(success);
        } else if (view instanceof BigButton) {
            ((BigButton) view).feedback(success);
        } else if (view instanceof Switches) {
            ((Switches) view).feedback(success);
        } else if (view instanceof Symbols) {
            ((Symbols) view).feedback(success);
        } else if (view instanceof Memory) {
            ((Memory) view).feedback(success);
        }
    }

    /** Seconds left on the clock, so the bomb's own light can blink faster as time runs out. */
    public static volatile int danger = 0;

    /** Industrial frame: screws, a hazard strip and vents around any component. */
    public static android.widget.FrameLayout panel(Context c, View content) {
        Frame frame = new Frame(c);
        int pad = Ui.dp(c, 14);
        frame.setPadding(pad, pad, pad, pad);
        android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(c, 250));
        content.setLayoutParams(lp);
        frame.addView(content);
        return frame;
    }

    static final class Frame extends android.widget.FrameLayout {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean ledOn = true;

        Frame(Context c) {
            super(c);
            setWillNotDraw(false);
        }

        /** The light blinks once a second, twice in the last minute, four times in the last ten. */
        private void drawStatusLight(Canvas canvas, float w, float h) {
            int period = danger <= 0 ? 1000 : (danger <= 10 ? 250 : (danger <= 30 ? 500 : 1000));
            ledOn = (System.currentTimeMillis() % period) < period / 2;
            int color = danger <= 10 ? 0xFFFF5252 : (danger <= 30 ? 0xFFFFC400 : 0xFF4ADE80);
            float x = w - Ui.dp(getContext(), 26);
            float y = Ui.dp(getContext(), 26);
            float r = Ui.dp(getContext(), 7);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(ledOn ? color : Ui.mix(color, 0xFF000000, 0.65f));
            canvas.drawCircle(x, y, r, paint);
            if (ledOn) {
                paint.setColor(Ui.mix(color, 0xFF000000, 0.55f));
                canvas.drawCircle(x, y, r * 1.9f, paint);
            }
            postInvalidateDelayed(60);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            paint.setStyle(Paint.Style.FILL);
            // casing: a dark metal gradient, with an inner lip so it reads as a real shell
            paint.setShader(new android.graphics.LinearGradient(0, 0, 0, h,
                    0xFF1B222B, 0xFF0B0F14, android.graphics.Shader.TileMode.CLAMP));
            canvas.drawRoundRect(new RectF(0, 0, w, h), 22, 22, paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Ui.dp(getContext(), 1.5f));
            paint.setColor(Ui.BORDER);
            canvas.drawRoundRect(new RectF(1, 1, w - 1, h - 1), 22, 22, paint);
            paint.setStrokeWidth(Ui.dp(getContext(), 1f));
            paint.setColor(0x22FFFFFF);
            float inset = Ui.dp(getContext(), 7);
            canvas.drawRoundRect(new RectF(inset, inset, w - inset, h - inset), 16, 16, paint);

            // screws
            float s = Ui.dp(getContext(), 7);
            float[][] corners = {{s * 2, s * 2}, {w - s * 2, s * 2}, {s * 2, h - s * 2}, {w - s * 2, h - s * 2}};
            paint.setStyle(Paint.Style.FILL);
            for (float[] corner : corners) {
                paint.setColor(0xFF2A323B);
                canvas.drawCircle(corner[0], corner[1], s, paint);
                paint.setColor(0xFF0B0E11);
                canvas.drawLine(corner[0] - s * 0.5f, corner[1], corner[0] + s * 0.5f, corner[1], paint);
            }

            // hazard strip
            float stripY = h - Ui.dp(getContext(), 12);
            float cell = Ui.dp(getContext(), 12);
            for (float x = 12; x < w - 12; x += cell * 2) {
                paint.setColor(Ui.YELLOW);
                canvas.drawRect(x, stripY, Math.min(x + cell, w - 12), stripY + cell * 0.45f, paint);
            }
            drawStatusLight(canvas, w, h);
        }
    }

    public static View create(Context c, String moduleId, Module.ViewSpec spec, boolean interactive,
                              boolean blind, Handler handler) {
        if (Module.ID_WIRES.equals(moduleId)) {
            return new Wires(c, spec, interactive, blind, handler);
        }
        if (Module.ID_BUTTON.equals(moduleId)) {
            return new BigButton(c, spec, interactive, blind, handler);
        }
        if (Module.ID_SWITCHES.equals(moduleId)) {
            return new Switches(c, spec, interactive, handler);
        }
        if (Module.ID_SYMBOLS.equals(moduleId)) {
            return new Symbols(c, spec, interactive, blind, handler);
        }
        if (Module.ID_COUNTER.equals(moduleId)) {
            return new Counter(c, spec, interactive, handler);
        }
        return new Memory(c, spec, interactive, blind, handler);
    }

    // ------------------------------------------------------------ shared bits

    private static Paint fill(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.FILL);
        return p;
    }

    private static Paint stroke(int color, float width) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setStrokeCap(Paint.Cap.ROUND);
        return p;
    }

    /** A quick green or red wash over the whole component. */
    private static void drawFeedback(Canvas canvas, int width, int height, long sinceMs, boolean success) {
        if (sinceMs > 700) {
            return;
        }
        int alpha = (int) (120 * (1 - sinceMs / 700f));
        Paint p = new Paint();
        p.setColor(Color.argb(alpha, success ? 0x4A : 0xFF, success ? 0xDE : 0x52, success ? 0x80 : 0x52));
        canvas.drawRoundRect(new RectF(0, 0, width, height), 14, 14, p);
    }

    // ------------------------------------------------------------ wires

    static final class Wires extends View {
        private final int[] colors;
        private final boolean[] cut;
        private final boolean interactive;
        private final boolean blind;
        private final Handler handler;
        private int selected = -1;
        private long touchedAt;
        private final boolean[] wasCut;
        private int sparkIndex = -1;
        private long sparkAt;

        Wires(Context c, Module.ViewSpec spec, boolean interactive, boolean blind, Handler handler) {
            super(c);
            this.interactive = interactive;
            this.blind = blind;
            this.handler = handler;
            // The blind player's spec has no colours, only a count, so the wire count
            // has to come from controls as well. Otherwise the blind screen is empty.
            int n = Math.max(spec.chips.size(), spec.controls);
            colors = new int[n];
            for (int i = 0; i < n; i++) {
                colors[i] = i < spec.chips.size() ? spec.chips.get(i).color : 0xFF6E7781;
            }
            cut = new boolean[n];
            wasCut = new boolean[n];
            if (spec.states != null) {
                for (int i = 0; i < n && i < spec.states.length; i++) {
                    cut[i] = spec.states[i];
                }
            }
        }

        private float rowHeight() {
            int n = Math.max(1, colors.length);
            return getHeight() / (float) n;
        }

        private float yFor(int i) {
            return rowHeight() * (i + 0.5f);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float left = getWidth() * 0.08f;
            float right = getWidth() * 0.92f;
            float thickness = Math.min(rowHeight() * 0.42f, 22f);

            Paint metal = fill(0xFF2A323B);
            for (int i = 0; i < colors.length; i++) {
                float y = yFor(i);
                int color = blind ? 0xFF6E7781 : colors[i];

                canvas.drawRoundRect(new RectF(left - 10, y - thickness * 0.8f,
                        left + 6, y + thickness * 0.8f), 4, 4, metal);
                canvas.drawRoundRect(new RectF(right - 6, y - thickness * 0.8f,
                        right + 10, y + thickness * 0.8f), 4, 4, metal);

                Paint wire = stroke(color, thickness);
                if (cut[i] && !wasCut[i]) {
                    wasCut[i] = true;
                    sparkIndex = i;
                    sparkAt = System.currentTimeMillis();
                    postInvalidateOnAnimation();
                }
                if (cut[i]) {
                    float mid = (left + right) / 2f;
                    canvas.drawLine(left, y, mid - 16, y - 4, wire);
                    canvas.drawLine(mid + 16, y + 4, right, y, wire);
                    Paint spark = fill(0xFF2A323B);
                    canvas.drawCircle(mid - 16, y - 4, thickness * 0.35f, spark);
                    canvas.drawCircle(mid + 16, y + 4, thickness * 0.35f, spark);
                } else {
                    Path path = new Path();
                    path.moveTo(left, y);
                    path.cubicTo(left + (right - left) * 0.33f, y - rowHeight() * 0.12f,
                            left + (right - left) * 0.66f, y + rowHeight() * 0.12f, right, y);
                    canvas.drawPath(path, wire);
                }

                if (!cut[i]) {
                    // a soft shadow under the cable and a highlight along its top
                    Paint shadow = stroke(Ui.mix(color, 0xFF000000, 0.75f), thickness * 0.9f);
                    shadow.setAlpha(70);
                    canvas.drawLine(left, y + thickness * 0.45f, right, y + thickness * 0.45f, shadow);
                    Paint gloss = stroke(Ui.mix(color, 0xFFFFFFFF, 0.45f), Math.max(1.5f, thickness * 0.16f));
                    gloss.setAlpha(150);
                    canvas.drawLine(left + thickness, y - thickness * 0.22f,
                            right - thickness, y - thickness * 0.22f, gloss);
                }

                if (i == selected && interactive) {
                    Paint ring = stroke(Ui.YELLOW, 3f);
                    canvas.drawRoundRect(new RectF(left - 14, y - thickness * 1.4f,
                            right + 14, y + thickness * 1.4f), 12, 12, ring);
                }
            }
            long sinceSpark = System.currentTimeMillis() - sparkAt;
            if (sparkIndex >= 0 && sinceSpark < 450) {
                float y = yFor(sparkIndex);
                float mid = getWidth() / 2f;
                Paint spark = fill(Ui.YELLOW);
                spark.setAlpha((int) (255 * (1 - sinceSpark / 450f)));
                canvas.drawCircle(mid, y, thickness * 0.9f, spark);
                postInvalidateOnAnimation();
            }
            drawFeedback(canvas, getWidth(), getHeight(), System.currentTimeMillis() - touchedAt, lastSuccess);
        }

        private boolean lastSuccess = true;

        void feedback(boolean success) {
            lastSuccess = success;
            touchedAt = System.currentTimeMillis();
            invalidate();
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (!interactive) {
                return false;
            }
            float y = event.getY();
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                selected = -1;
                for (int i = 0; i < colors.length; i++) {
                    if (Math.abs(y - yFor(i)) < rowHeight() * 0.5f) {
                        selected = i;
                    }
                }
                invalidate();
                return selected >= 0;
            }
            if (event.getAction() == MotionEvent.ACTION_UP && selected >= 0) {
                if (Math.abs(y - yFor(selected)) < rowHeight() * 0.5f) {
                    handler.onTap(selected);
                }
                return true;
            }
            return true;
        }
    }

    // ------------------------------------------------------------ big button

    static final class BigButton extends View {
        private final int color;
        private final String word;
        private final boolean interactive;
        private final boolean blind;
        private final Handler handler;
        private boolean pressed;
        private long pressedAt;
        private long touchedAt;
        private boolean lastSuccess = true;

        BigButton(Context c, Module.ViewSpec spec, boolean interactive, boolean blind, Handler handler) {
            super(c);
            this.interactive = interactive;
            this.blind = blind;
            this.handler = handler;
            this.color = spec.chips.isEmpty() ? 0xFFE03131 : spec.chips.get(0).color;
            this.word = spec.word == null ? "" : spec.word;
        }

        void feedback(boolean success) {
            lastSuccess = success;
            touchedAt = System.currentTimeMillis();
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float r = Math.min(getWidth(), getHeight()) * 0.36f;
            if (pressed) {
                r *= 0.96f;
                cy += r * 0.03f;
            }

            Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
            rim.setShader(new RadialGradient(cx, cy - r * 0.3f, r * 1.5f,
                    0xFF3A444F, 0xFF141A20, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, r * 1.18f, rim);

            Paint face = fill(blind ? 0xFF4A4A4A : color);
            canvas.drawCircle(cx, cy, r, face);

            Paint gloss = new Paint(Paint.ANTI_ALIAS_FLAG);
            gloss.setShader(new LinearGradient(cx - r, cy - r, cx + r, cy + r,
                    Color.argb(90, 255, 255, 255), Color.argb(0, 0, 0, 0), Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, r * 0.94f, gloss);

            Paint ring = stroke(0xFF0B0E11, Math.max(2f, r * 0.05f));
            canvas.drawCircle(cx, cy, r, ring);

            if (!blind && !word.isEmpty()) {
                Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
                text.setColor(0xFF0B0E11);
                text.setTextAlign(Paint.Align.CENTER);
                text.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
                text.setTextSize(r * 0.42f);
                canvas.drawText(word, cx, cy + text.getTextSize() * 0.35f, text);
            }
            drawFeedback(canvas, getWidth(), getHeight(), System.currentTimeMillis() - touchedAt, lastSuccess);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (!interactive) {
                return false;
            }
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                pressed = true;
                pressedAt = System.currentTimeMillis();
                invalidate();
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                pressed = false;
                long held = System.currentTimeMillis() - pressedAt;
                if (held >= 500) {
                    handler.onHold(held);
                } else if (event.getAction() == MotionEvent.ACTION_UP) {
                    handler.onTap(0);
                }
                invalidate();
                return true;
            }
            return true;
        }
    }

    // ------------------------------------------------------------ switches

    static final class Switches extends View {
        private final boolean[] states;
        private final boolean interactive;
        private final Handler handler;
        private final float[] knobs;
        private long touchedAt;
        private boolean lastSuccess = true;

        Switches(Context c, Module.ViewSpec spec, boolean interactive, Handler handler) {
            super(c);
            this.interactive = interactive;
            this.handler = handler;
            int n = Math.max(4, spec.controls);
            states = new boolean[n];
            knobs = new float[n];
            if (spec.states != null) {
                for (int i = 0; i < n && i < spec.states.length; i++) {
                    states[i] = spec.states[i];
                }
            }
            for (int i = 0; i < n; i++) {
                knobs[i] = states[i] ? 1f : 0f;
            }
        }

        void feedback(boolean success) {
            lastSuccess = success;
            touchedAt = System.currentTimeMillis();
            invalidate();
        }

        private RectF cell(int index) {
            float w = getWidth() / 2f;
            float h = getHeight() / 2f;
            float pad = Math.min(w, h) * 0.08f;
            int col = index % 2;
            int row = index / 2;
            return new RectF(col * w + pad, row * h + pad, (col + 1) * w - pad, (row + 1) * h - pad);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            Paint panel = fill(0xFF10151A);
            canvas.drawRoundRect(new RectF(0, 0, getWidth(), getHeight()), 14, 14, panel);

            for (int i = 0; i < states.length; i++) {
                RectF box = cell(i);
                Paint plate = fill(0xFF1B222A);
                canvas.drawRoundRect(box, 12, 12, plate);
                canvas.drawRoundRect(box, 12, 12, stroke(Ui.BORDER, 1.5f));

                float lampR = Math.min(box.width(), box.height()) * 0.11f;
                float lampX = box.centerX();
                float lampY = box.top + box.height() * 0.22f;
                Paint lamp = fill(states[i] ? Ui.YELLOW : 0xFF232A33);
                canvas.drawCircle(lampX, lampY, lampR, lamp);
                canvas.drawCircle(lampX, lampY, lampR, stroke(0xFF0B0E11, 1.5f));

                float trackW = box.width() * 0.6f;
                float trackH = box.height() * 0.22f;
                RectF track = new RectF(box.centerX() - trackW / 2, box.bottom - box.height() * 0.34f,
                        box.centerX() + trackW / 2, box.bottom - box.height() * 0.34f + trackH);
                canvas.drawRoundRect(track, trackH / 2, trackH / 2,
                        fill(states[i] ? 0xFF3C4A57 : 0xFF232A33));
                float knobX = track.left + trackH / 2 + knobs[i] * (trackW - trackH);
                canvas.drawCircle(knobX, track.centerY(), trackH * 0.62f,
                        fill(states[i] ? Ui.YELLOW : 0xFF6E7781));
            }
            drawFeedback(canvas, getWidth(), getHeight(), System.currentTimeMillis() - touchedAt, lastSuccess);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (!interactive || event.getAction() != MotionEvent.ACTION_DOWN) {
                return interactive;
            }
            for (int i = 0; i < states.length; i++) {
                if (cell(i).contains(event.getX(), event.getY())) {
                    knobs[i] = states[i] ? 0f : 1f;
                    handler.onToggle(i, !states[i]);
                    invalidate();
                    return true;
                }
            }
            return true;
        }
    }


    // ------------------------------------------------------------ counter

    /** Two big keys: «دوس» and «خلصت». The counter itself is never shown to the blind player. */
    static final class Counter extends View {
        private final boolean interactive;
        private final Handler handler;
        private int taps;
        private long touchedAt = -10000;
        private int touchedIndex = -1;

        Counter(Context c, Module.ViewSpec spec, boolean interactive, Handler handler) {
            super(c);
            this.interactive = interactive;
            this.handler = handler;
        }

        private RectF cell(int index) {
            float pad = getWidth() * 0.08f;
            float w = getWidth() - pad * 2;
            float h = (getHeight() - pad * 3) / 2f;
            float top = pad + index * (h + pad);
            return new RectF(pad, top, pad + w, top + h);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
            text.setTextAlign(Paint.Align.CENTER);
            text.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD));
            for (int i = 0; i < 2; i++) {
                RectF r = cell(i);
                paint.setColor(i == 0 ? 0xFF1B3A57 : 0xFF1E3A24);
                canvas.drawRoundRect(r, r.height() * 0.2f, r.height() * 0.2f, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(getWidth() * 0.012f);
                paint.setColor(i == 0 ? 0xFF45B6FF : 0xFF4ADE80);
                canvas.drawRoundRect(r, r.height() * 0.2f, r.height() * 0.2f, paint);
                paint.setStyle(Paint.Style.FILL);
                if (i == 0 && System.currentTimeMillis() - touchedAt < 260 && touchedIndex == 0) {
                    paint.setColor(0x33FFFFFF);
                    canvas.drawRoundRect(r, r.height() * 0.2f, r.height() * 0.2f, paint);
                }
                text.setColor(i == 0 ? 0xFFEAF6FF : 0xFFE8FFEE);
                text.setTextSize(r.height() * 0.4f);
                canvas.drawText(i == 0 ? "دوس" : "خلصت", r.centerX(), r.centerY() + text.getTextSize() * 0.35f, text);
            }
            if (System.currentTimeMillis() - touchedAt < 400) {
                postInvalidateOnAnimation();
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (!interactive || event.getAction() != MotionEvent.ACTION_DOWN) {
                return interactive;
            }
            for (int i = 0; i < 2; i++) {
                if (cell(i).contains(event.getX(), event.getY())) {
                    touchedAt = System.currentTimeMillis();
                    touchedIndex = i;
                    if (i == 0) {
                        taps++;
                    }
                    handler.onTap(i);
                    invalidate();
                    return true;
                }
            }
            return true;
        }
    }

    // ------------------------------------------------------------ symbols

    static final class Symbols extends View {
        private final String[] glyphs;
        private final boolean interactive;
        private final boolean blind;
        private final Handler handler;
        private int selected = -1;
        private long touchedAt;
        private int sparkIndex = -1;
        private long sparkAt;
        private boolean lastSuccess = true;

        Symbols(Context c, Module.ViewSpec spec, boolean interactive, boolean blind, Handler handler) {
            super(c);
            this.interactive = interactive;
            this.blind = blind;
            this.handler = handler;
            int n = Math.max(4, spec.controls);
            glyphs = new String[n];
            for (int i = 0; i < n; i++) {
                glyphs[i] = i < spec.chips.size() && spec.chips.get(i).glyph != null
                        ? spec.chips.get(i).glyph : "";
            }
        }

        void feedback(boolean success) {
            lastSuccess = success;
            touchedAt = System.currentTimeMillis();
            invalidate();
        }

        private RectF cell(int index) {
            float w = getWidth() / 4f;
            float pad = w * 0.1f;
            return new RectF(index * w + pad, pad, (index + 1) * w - pad, getHeight() - pad);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            for (int i = 0; i < glyphs.length; i++) {
                RectF box = cell(i);
                canvas.drawRoundRect(box, 12, 12, fill(0xFF1B222A));
                canvas.drawRoundRect(box, 12, 12,
                        stroke(i == selected ? Ui.YELLOW : Ui.BORDER, i == selected ? 3f : 1.5f));
                if (!blind && !glyphs[i].isEmpty()) {
                    Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
                    t.setColor(Ui.TEXT);
                    t.setTextAlign(Paint.Align.CENTER);
                    t.setTextSize(box.width() * 0.55f);
                    t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
                    canvas.drawText(glyphs[i], box.centerX(), box.centerY() + box.width() * 0.18f, t);
                }
            }
            drawFeedback(canvas, getWidth(), getHeight(), System.currentTimeMillis() - touchedAt, lastSuccess);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (!interactive) {
                return false;
            }
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                for (int i = 0; i < glyphs.length; i++) {
                    if (cell(i).contains(event.getX(), event.getY())) {
                        selected = i;
                        invalidate();
                        return true;
                    }
                }
            }
            if (event.getAction() == MotionEvent.ACTION_UP && selected >= 0) {
                handler.onTap(selected);
                selected = -1;
                invalidate();
                return true;
            }
            return true;
        }
    }

    // ------------------------------------------------------------ memory

    static final class Memory extends View {
        private static final int[] PAD_COLORS = {0xFFE03131, 0xFF2F6FED, 0xFFFFC400, 0xFF4ADE80};
        private final boolean interactive;
        private final boolean blind;
        private final Handler handler;
        private int glow = -1;
        private long touchedAt;
        private boolean lastSuccess = true;

        Memory(Context c, Module.ViewSpec spec, boolean interactive, boolean blind, Handler handler) {
            super(c);
            this.interactive = interactive;
            this.blind = blind;
            this.handler = handler;
        }

        void feedback(boolean success) {
            lastSuccess = success;
            touchedAt = System.currentTimeMillis();
            invalidate();
        }

        private RectF pad(int index) {
            float w = getWidth() / 2f;
            float h = getHeight() / 2f;
            float pad = Math.min(w, h) * 0.1f;
            int col = index % 2;
            int row = index / 2;
            return new RectF(col * w + pad, row * h + pad, (col + 1) * w - pad, (row + 1) * h - pad);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            for (int i = 0; i < 4; i++) {
                RectF box = pad(i);
                int color = blind ? 0xFF4A4A4A : PAD_COLORS[i];
                Paint p = fill(color);
                if (i == glow) {
                    p.setColor(Ui.mix(color, 0xFFFFFFFF, 0.55f));
                }
                canvas.drawRoundRect(box, 16, 16, p);
                canvas.drawRoundRect(box, 16, 16, stroke(0xFF0B0E11, 3f));
            }
            drawFeedback(canvas, getWidth(), getHeight(), System.currentTimeMillis() - touchedAt, lastSuccess);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (!interactive) {
                return false;
            }
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                for (int i = 0; i < 4; i++) {
                    if (pad(i).contains(event.getX(), event.getY())) {
                        glow = i;
                        invalidate();
                        return true;
                    }
                }
            }
            if (event.getAction() == MotionEvent.ACTION_UP && glow >= 0) {
                int index = glow;
                glow = -1;
                handler.onTap(index);
                invalidate();
                return true;
            }
            return true;
        }
    }
}
