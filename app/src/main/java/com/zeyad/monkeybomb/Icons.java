package com.zeyad.monkeybomb;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Hand drawn glyphs: bomb, roles and modules. No images, no emoji. */
public final class Icons {

    public static final String BOMB = "bomb";
    public static final String EXPLODED = "exploded";
    public static final String ROLE_DEAF = "role_deaf";
    public static final String ROLE_MUTE = "role_mute";
    public static final String ROLE_BLIND = "role_blind";
    public static final String SECTION_ROOM = "section_room";
    public static final String SECTION_JOIN = "section_join";
    public static final String SECTION_PHONE = "section_phone";
    public static final String SECTION_CUSTOM = "section_custom";
    public static final String SECTION_ENDLESS = "section_endless";
    public static final String SECTION_TRAIN = "section_train";
    public static final String SECTION_BOOK = "section_book";
    public static final String ROLE_HOUR = "role_hour";
    public static final String ROLE_SABOT = "role_sabot";
    public static final String MODULE_WIRES = "wires";
    public static final String MODULE_BUTTON = "button";
    public static final String MODULE_SWITCHES = "switches";
    public static final String MODULE_SYMBOLS = "symbols";
    public static final String MODULE_MEMORY = "memory";

    private Icons() {
    }

    public static View glyph(Context c, String kind, int sizeDp) {
        Glyph g = new Glyph(c, kind);
        g.setLayoutParams(new android.widget.LinearLayout.LayoutParams(
                Ui.dp(c, sizeDp), Ui.dp(c, sizeDp)));
        return g;
    }

    public static View glyph(Context c, String kind, int widthDp, int heightDp) {
        Glyph g = new Glyph(c, kind);
        g.setLayoutParams(new android.widget.LinearLayout.LayoutParams(
                Ui.dp(c, widthDp), Ui.dp(c, heightDp)));
        return g;
    }

    public static String moduleGlyph(String moduleId) {
        if (Module.ID_WIRES.equals(moduleId)) {
            return MODULE_WIRES;
        }
        if (Module.ID_BUTTON.equals(moduleId)) {
            return MODULE_BUTTON;
        }
        if (Module.ID_SWITCHES.equals(moduleId)) {
            return MODULE_SWITCHES;
        }
        if (Module.ID_SYMBOLS.equals(moduleId)) {
            return MODULE_SYMBOLS;
        }
        if (Module.ID_COUNTER.equals(moduleId)) {
            return MODULE_BUTTON;
        }
        return MODULE_MEMORY;
    }

    private static final class Glyph extends View {
        private final String kind;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);

        Glyph(Context c, String kind) {
            super(c);
            this.kind = kind;
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(Ui.dp(c, 2.5f));
            stroke.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            float cx = w / 2f;
            float cy = h / 2f;
            float r = Math.min(w, h) / 2f;

            if (BOMB.equals(kind) || EXPLODED.equals(kind)) {
                drawBomb(canvas, cx, cy, r, EXPLODED.equals(kind));
                return;
            }
            if (kind.startsWith("role_")) {
                drawRole(canvas, cx, cy, r);
                return;
            }
            drawModule(canvas, cx, cy, r);
        }

        private void drawBomb(Canvas canvas, float cx, float cy, float r, boolean exploded) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(exploded ? 0xFF3A1414 : 0xFF1B2026);
            canvas.drawCircle(cx, cy + r * 0.12f, r * 0.62f, paint);

            stroke.setColor(Ui.BORDER);
            canvas.drawCircle(cx, cy + r * 0.12f, r * 0.62f, stroke);

            // fuse
            Path fuse = new Path();
            fuse.moveTo(cx + r * 0.18f, cy - r * 0.42f);
            fuse.quadTo(cx + r * 0.55f, cy - r * 0.95f, cx + r * 0.15f, cy - r * 0.95f);
            stroke.setColor(exploded ? Ui.RED : Ui.YELLOW);
            stroke.setStrokeWidth(r * 0.12f);
            canvas.drawPath(fuse, stroke);
            stroke.setStrokeWidth(r * 0.06f);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(exploded ? Ui.RED : Ui.YELLOW);
            canvas.drawCircle(cx + r * 0.15f, cy - r * 0.95f, r * 0.12f, paint);

            // monkey face: ears, muzzle, eyes
            paint.setColor(0xFF2A323B);
            canvas.drawCircle(cx - r * 0.58f, cy + r * 0.05f, r * 0.17f, paint);
            canvas.drawCircle(cx + r * 0.58f, cy + r * 0.05f, r * 0.17f, paint);
            paint.setColor(0xFF10151A);
            canvas.drawOval(new RectF(cx - r * 0.36f, cy - r * 0.02f, cx + r * 0.36f, cy + r * 0.5f), paint);
            paint.setColor(exploded ? Ui.RED : Ui.YELLOW_LIGHT);
            canvas.drawCircle(cx - r * 0.17f, cy + r * 0.18f, r * 0.07f, paint);
            canvas.drawCircle(cx + r * 0.17f, cy + r * 0.18f, r * 0.07f, paint);
            stroke.setColor(Ui.MUTED);
            canvas.drawLine(cx - r * 0.16f, cy + r * 0.38f, cx + r * 0.16f, cy + r * 0.38f, stroke);
        }

        private void drawSection(Canvas canvas, float cx, float cy, float r) {
            stroke.setStrokeWidth(r * 0.11f);
            stroke.setColor(Ui.YELLOW);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(Ui.YELLOW);
            if (SECTION_ROOM.equals(kind)) {
                // two phones talking to each other
                canvas.drawRoundRect(new RectF(cx - r * 0.75f, cy - r * 0.5f, cx - r * 0.1f, cy + r * 0.5f), r * 0.15f, r * 0.15f, stroke);
                canvas.drawRoundRect(new RectF(cx + r * 0.1f, cy - r * 0.5f, cx + r * 0.75f, cy + r * 0.5f), r * 0.15f, r * 0.15f, stroke);
                stroke.setColor(Ui.GREEN);
                canvas.drawLine(cx - r * 0.06f, cy, cx + r * 0.06f, cy, stroke);
                return;
            }
            if (SECTION_JOIN.equals(kind)) {
                // a key going into a lock
                canvas.drawCircle(cx - r * 0.15f, cy, r * 0.4f, stroke);
                canvas.drawLine(cx + r * 0.2f, cy, cx + r * 0.8f, cy, stroke);
                canvas.drawLine(cx + r * 0.55f, cy, cx + r * 0.55f, cy + r * 0.28f, stroke);
                return;
            }
            if (SECTION_PHONE.equals(kind)) {
                canvas.drawRoundRect(new RectF(cx - r * 0.4f, cy - r * 0.75f, cx + r * 0.4f, cy + r * 0.75f), r * 0.2f, r * 0.2f, stroke);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Ui.YELLOW);
                canvas.drawCircle(cx, cy + r * 0.5f, r * 0.09f, paint);
                return;
            }
            if (SECTION_CUSTOM.equals(kind)) {
                // three sliders
                for (int i = -1; i <= 1; i++) {
                    float y = cy + i * r * 0.45f;
                    stroke.setColor(Ui.MUTED);
                    canvas.drawLine(cx - r * 0.7f, y, cx + r * 0.7f, y, stroke);
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(Ui.YELLOW);
                    canvas.drawCircle(cx + i * r * 0.35f, y, r * 0.14f, paint);
                }
                return;
            }
            if (SECTION_ENDLESS.equals(kind)) {
                // an infinity loop
                canvas.drawCircle(cx - r * 0.32f, cy, r * 0.32f, stroke);
                canvas.drawCircle(cx + r * 0.32f, cy, r * 0.32f, stroke);
                return;
            }
            if (SECTION_TRAIN.equals(kind)) {
                // a target
                canvas.drawCircle(cx, cy, r * 0.7f, stroke);
                canvas.drawCircle(cx, cy, r * 0.38f, stroke);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Ui.GREEN);
                canvas.drawCircle(cx, cy, r * 0.14f, paint);
                return;
            }
            // book
            canvas.drawRoundRect(new RectF(cx - r * 0.6f, cy - r * 0.7f, cx + r * 0.6f, cy + r * 0.7f), r * 0.12f, r * 0.12f, stroke);
            canvas.drawLine(cx, cy - r * 0.7f, cx, cy + r * 0.7f, stroke);
            stroke.setStrokeWidth(r * 0.06f);
        }

        private void drawRole(Canvas canvas, float cx, float cy, float r) {
            if (kind != null && kind.startsWith("section_")) {
                drawSection(canvas, cx, cy, r);
                return;
            }
            stroke.setColor(Ui.TEXT);
            if (ROLE_DEAF.equals(kind)) {
                // an open ear with sound waves
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Ui.BLUE);
                Path ear = new Path();
                ear.moveTo(cx - r * 0.35f, cy - r * 0.45f);
                ear.quadTo(cx + r * 0.35f, cy - r * 0.55f, cx + r * 0.15f, cy);
                ear.quadTo(cx + r * 0.05f, cy + r * 0.45f, cx - r * 0.35f, cy + r * 0.45f);
                ear.close();
                canvas.drawPath(ear, paint);
                stroke.setColor(Ui.BLUE);
                canvas.drawArc(new RectF(cx + r * 0.05f, cy - r * 0.6f, cx + r * 0.85f, cy + r * 0.6f),
                        -50, 100, false, stroke);
                canvas.drawArc(new RectF(cx - r * 0.15f, cy - r * 0.35f, cx + r * 0.55f, cy + r * 0.35f),
                        -50, 100, false, stroke);
                return;
            }
            if (ROLE_MUTE.equals(kind)) {
                // a mouth with a line across it
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Ui.YELLOW);
                canvas.drawOval(new RectF(cx - r * 0.55f, cy - r * 0.3f, cx + r * 0.55f, cy + r * 0.3f), paint);
                stroke.setColor(Ui.BG);
                stroke.setStrokeWidth(r * 0.12f);
                canvas.drawLine(cx - r * 0.6f, cy + r * 0.45f, cx + r * 0.6f, cy - r * 0.45f, stroke);
                stroke.setStrokeWidth(r * 0.06f);
                return;
            }
            if (ROLE_HOUR.equals(kind)) {
                // a clock face with two hands
                stroke.setColor(Ui.GREEN);
                canvas.drawCircle(cx, cy, r * 0.55f, stroke);
                canvas.drawLine(cx, cy, cx, cy - r * 0.35f, stroke);
                canvas.drawLine(cx, cy, cx + r * 0.28f, cy + r * 0.12f, stroke);
                return;
            }
            if (ROLE_SABOT.equals(kind)) {
                // a masked face: two eyes over a grin
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Ui.RED);
                canvas.drawCircle(cx - r * 0.25f, cy - r * 0.15f, r * 0.12f, paint);
                canvas.drawCircle(cx + r * 0.25f, cy - r * 0.15f, r * 0.12f, paint);
                stroke.setColor(Ui.RED);
                canvas.drawArc(new RectF(cx - r * 0.4f, cy - r * 0.05f, cx + r * 0.4f, cy + r * 0.55f),
                        20, 140, false, stroke);
                return;
            }
            // blind: an eye with a slash
            stroke.setColor(Ui.MUTED);
            canvas.drawOval(new RectF(cx - r * 0.65f, cy - r * 0.35f, cx + r * 0.65f, cy + r * 0.35f), stroke);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Ui.MUTED);
            canvas.drawCircle(cx, cy, r * 0.18f, paint);
            stroke.setColor(Ui.RED);
            stroke.setStrokeWidth(r * 0.12f);
            canvas.drawLine(cx - r * 0.6f, cy + r * 0.5f, cx + r * 0.6f, cy - r * 0.5f, stroke);
            stroke.setStrokeWidth(r * 0.06f);
        }

        private void drawModule(Canvas canvas, float cx, float cy, float r) {
            paint.setStyle(Paint.Style.FILL);
            stroke.setColor(Ui.YELLOW);
            if (MODULE_WIRES.equals(kind)) {
                int[] colors = {0xFFE03131, 0xFF2F6FED, 0xFFFFC400, 0xFFF1F1F1};
                for (int i = 0; i < 4; i++) {
                    stroke.setColor(colors[i]);
                    float y = cy - r * 0.6f + i * r * 0.4f;
                    canvas.drawLine(cx - r * 0.6f, y, cx + r * 0.6f, y, stroke);
                }
                return;
            }
            if (MODULE_BUTTON.equals(kind)) {
                paint.setColor(Ui.RED);
                canvas.drawCircle(cx, cy, r * 0.55f, paint);
                paint.setColor(Ui.mix(Ui.RED, 0xFF000000, 0.35f));
                canvas.drawCircle(cx, cy, r * 0.35f, paint);
                return;
            }
            if (MODULE_SWITCHES.equals(kind)) {
                for (int i = 0; i < 3; i++) {
                    float y = cy - r * 0.5f + i * r * 0.5f;
                    stroke.setColor(Ui.MUTED);
                    canvas.drawLine(cx - r * 0.55f, y, cx + r * 0.55f, y, stroke);
                    paint.setColor(i % 2 == 0 ? Ui.GREEN : 0xFF2A323B);
                    canvas.drawCircle(cx + (i % 2 == 0 ? r * 0.25f : -r * 0.25f), y, r * 0.15f, paint);
                }
                return;
            }
            if (MODULE_SYMBOLS.equals(kind)) {
                stroke.setColor(Ui.BLUE);
                canvas.drawRect(cx - r * 0.55f, cy - r * 0.55f, cx + r * 0.05f, cy + r * 0.05f, stroke);
                canvas.drawCircle(cx + r * 0.3f, cy + r * 0.3f, r * 0.26f, stroke);
                return;
            }
            // memory colours: four squares
            int[] colors = {0xFFE03131, 0xFF2F6FED, 0xFFFFC400, 0xFF4ADE80};
            for (int i = 0; i < 4; i++) {
                paint.setColor(colors[i]);
                float x = cx - r * 0.6f + (i % 2) * r * 0.62f;
                float y = cy - r * 0.6f + (i / 2) * r * 0.62f;
                canvas.drawRect(x, y, x + r * 0.5f, y + r * 0.5f, paint);
            }
        }
    }
}
