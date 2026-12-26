package com.zeyad.monkeybomb;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;
import java.util.Locale;

/**
 * The design system: colours, spacing, type, cards and buttons.
 * Tactical, industrial, dark, high contrast. Everything is built in code.
 */
public final class Ui {

    // palette
    public static final int BG = 0xFF090B0E;
    public static final int CARD = 0xFF151A20;
    public static final int CARD2 = 0xFF202730;
    public static final int YELLOW = 0xFFFFC400;
    public static final int YELLOW_LIGHT = 0xFFFFE082;
    public static final int GREEN = 0xFF4ADE80;
    public static final int RED = 0xFFFF5252;
    public static final int BLUE = 0xFF45B6FF;
    public static final int TEXT = 0xFFF5F5F5;
    public static final int MUTED = 0xFFA7B0BA;
    public static final int BORDER = 0xFF303944;

    // spacing
    public static final int SCREEN_PAD = 20;
    public static final int SECTION_GAP = 24;
    public static final int ITEM_GAP = 12;
    public static final int CARD_PAD = 16;
    public static final int TIGHT = 8;

    // type
    public static final float TITLE = 28f;
    public static final float SECTION = 22f;
    public static final float BODY = 17f;
    public static final float RULES = 16f;
    public static final float CAPTION = 15f;
    public static final float CLOCK = 44f;
    public static final float BIG_NUMBER = 26f;

    private Ui() {
    }

    public static int dp(Context c, float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                c.getResources().getDisplayMetrics()));
    }

    public static void rtl(Activity activity) {
        Diag.install(activity);
        Diag.log("screen " + activity.getClass().getSimpleName());
        activity.getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        activity.getWindow().setStatusBarColor(BG);
        activity.getWindow().setNavigationBarColor(BG);
    }

    // ------------------------------------------------------------ containers

    public static LinearLayout screen(Context c) {
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        int p = dp(c, SCREEN_PAD);
        root.setPadding(p, p, p, p);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        applyInsets(root, p);
        return root;
    }

    /** Android 15+ draws edge to edge, so keep the content clear of the system bars. */
    private static void applyInsets(final View root, final int base) {
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            int top;
            int bottom;
            int left;
            int right;
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                android.graphics.Insets bars = insets.getInsets(
                        android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout());
                top = bars.top;
                bottom = bars.bottom;
                left = bars.left;
                right = bars.right;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
                left = insets.getSystemWindowInsetLeft();
                right = insets.getSystemWindowInsetRight();
            }
            view.setPadding(base + left, base + top, base + right, base + bottom);
            return insets;
        });
    }

    /** Adds a scroll area under the title and returns the layout to fill. */
    public static LinearLayout scrollBody(Activity activity, LinearLayout root) {
        android.widget.ScrollView scroll = new android.widget.ScrollView(activity);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        scroll.setFillViewport(true);
        LinearLayout inner = new LinearLayout(activity);
        inner.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(inner);
        root.addView(scroll);
        return inner;
    }

    public static LinearLayout row(Context c) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return row;
    }

    /** Two or three columns of equal cells, wrapped in rows. */
    public static LinearLayout grid(Context c, int columns, List<View> cells) {
        LinearLayout grid = new LinearLayout(c);
        grid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout current = null;
        for (int i = 0; i < cells.size(); i++) {
            if (i % columns == 0) {
                current = row(c);
                current.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                grid.addView(current);
            }
            View cell = cells.get(i);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(c, TIGHT / 2), dp(c, TIGHT / 2), dp(c, TIGHT / 2), dp(c, TIGHT / 2));
            cell.setLayoutParams(lp);
            if (current != null) {
                current.addView(cell);
            }
        }
        return grid;
    }

    // ------------------------------------------------------------ type

    public static TextView title(Context c, String text) {
        TextView v = new TextView(c);
        v.setText(text);
        v.setTextColor(TEXT);
        v.setTextSize(TITLE);
        v.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        v.setGravity(Gravity.CENTER);
        v.setPadding(0, dp(c, TIGHT), 0, dp(c, ITEM_GAP));
        return v;
    }

    public static TextView sectionTitle(Context c, String text) {
        TextView v = new TextView(c);
        v.setText(text);
        v.setTextColor(YELLOW);
        v.setTextSize(SECTION);
        v.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        v.setPadding(0, dp(c, TIGHT), 0, dp(c, TIGHT));
        return v;
    }

    public static TextView body(Context c, String text) {
        TextView v = new TextView(c);
        v.setText(text);
        v.setTextColor(TEXT);
        v.setTextSize(BODY);
        v.setLineSpacing(dp(c, 5), 1f);
        return v;
    }

    public static TextView rules(Context c, String text) {
        TextView v = body(c, text);
        v.setTextSize(RULES);
        return v;
    }

    public static TextView muted(Context c, String text) {
        TextView v = new TextView(c);
        v.setText(text);
        v.setTextColor(MUTED);
        v.setTextSize(CAPTION);
        v.setLineSpacing(dp(c, 4), 1f);
        return v;
    }

    public static TextView bigNumber(Context c, String text, int color) {
        TextView v = new TextView(c);
        v.setText(text);
        v.setTextColor(color);
        v.setTextSize(BIG_NUMBER);
        v.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        v.setGravity(Gravity.CENTER);
        return v;
    }

    public static TextView label(Context c, String text, int color) {
        TextView v = new TextView(c);
        v.setText(text);
        v.setTextColor(color);
        v.setTextSize(CAPTION);
        v.setGravity(Gravity.CENTER);
        return v;
    }

    // ------------------------------------------------------------ cards

    public static LinearLayout card(Context c) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(cardBackground(c, CARD, BORDER));
        box.setElevation(dp(c, 6));
        int p = dp(c, CARD_PAD);
        box.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, ITEM_GAP);
        box.setLayoutParams(lp);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return box;
    }

    public static LinearLayout highlightCard(Context c) {
        LinearLayout box = card(c);
        box.setBackground(cardBackground(c, CARD, YELLOW));
        return box;
    }


    /** Corner radius used by every card and sheet. */
    public static final int RADIUS = 20;

    /** A soft press: the view dips a little and springs back. */
    public static void pressable(View view) {
        view.setOnTouchListener((v, event) -> {
            if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                v.animate().scaleX(0.98f).scaleY(0.98f).setDuration(70).start();
            } else if (event.getAction() == android.view.MotionEvent.ACTION_UP
                    || event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1f).scaleY(1f).setDuration(110).start();
            }
            return false;
        });
    }

    /** Gradient fill with a real ripple on top of it. */
    public static android.graphics.drawable.Drawable rippleBackground(Context c, int fill, Integer stroke, int radiusDp) {
        GradientDrawable shape = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{mix(fill, 0xFFFFFFFF, 0.10f), mix(fill, 0xFF000000, 0.22f)});
        shape.setCornerRadius(dp(c, radiusDp));
        if (stroke != null) {
            shape.setStroke(dp(c, 1), stroke);
        }
        android.content.res.ColorStateList ripple = android.content.res.ColorStateList.valueOf(0x33FFFFFF);
        return new android.graphics.drawable.RippleDrawable(ripple, shape, null);
    }

    public static GradientDrawable cardBackground(Context c, int fill, int stroke) {
        // A card is a soft vertical gradient, not a flat block: it reads as a surface.
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{mix(fill, 0xFFFFFFFF, 0.06f), mix(fill, 0xFF000000, 0.18f)});
        d.setCornerRadius(dp(c, RADIUS));
        d.setStroke(dp(c, 1), stroke);
        return d;
    }

    public static GradientDrawable rounded(Context c, int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    // ------------------------------------------------------------ buttons

    /** Filled yellow action: the one thing the screen wants you to do. */
    public static Button primary(Context c, String text) {
        return styled(c, text, YELLOW, 0xFF0B0B0B, 60, 18f, 16, null);
    }

    /** Dark card button for everything else. */
    public static Button secondary(Context c, String text) {
        return styled(c, text, CARD2, TEXT, 54, 17f, 16, BORDER);
    }

    /** Red, only for leaving or destroying something. */
    public static Button danger(Context c, String text) {
        return styled(c, text, RED, 0xFFFFFFFF, 54, 17f, 16, null);
    }

    public static Button small(Context c, String text, int fill, int textColor) {
        return styled(c, text, fill, textColor, 46, 15f, 12, BORDER);
    }

    public static Button tile(Context c, String text, int fill, int textColor, int stroke) {
        return styled(c, text, fill, textColor, 72, 17f, 16, stroke);
    }

    private static Button styled(Context c, String text, int fill, int textColor,
                                 int heightDp, float textSize, int radiusDp, Integer stroke) {
        Button b = new Button(c);
        b.setText(text);
        b.setTextSize(textSize);
        b.setTextColor(textColor);
        b.setAllCaps(false);
        b.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        b.setGravity(Gravity.CENTER);
        b.setBackground(rippleBackground(c, fill, stroke, radiusDp));
        b.setElevation(dp(c, 4));
        pressable(b);
        b.setMinimumHeight(0);
        b.setMinHeight(0);
        b.setPadding(dp(c, 12), 0, dp(c, 12), 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(c, heightDp));
        lp.topMargin = dp(c, ITEM_GAP);
        b.setLayoutParams(lp);
        return b;
    }

    /** Normal, pressed and disabled states in one drawable. */
    public static StateListDrawable buttonBackground(Context c, int fill, Integer stroke, int radiusDp) {
        StateListDrawable states = new StateListDrawable();

        GradientDrawable disabled = new GradientDrawable();
        disabled.setColor(mix(fill, BG, 0.65f));
        disabled.setCornerRadius(dp(c, radiusDp));
        if (stroke != null) {
            disabled.setStroke(dp(c, 1), mix(stroke, BG, 0.5f));
        }
        states.addState(new int[]{-android.R.attr.state_enabled}, disabled);

        GradientDrawable pressed = new GradientDrawable();
        pressed.setColor(mix(fill, 0xFF000000, 0.25f));
        pressed.setCornerRadius(dp(c, radiusDp));
        if (stroke != null) {
            pressed.setStroke(dp(c, 2), stroke);
        }
        states.addState(new int[]{android.R.attr.state_pressed}, pressed);

        GradientDrawable normal = new GradientDrawable();
        normal.setColor(fill);
        normal.setCornerRadius(dp(c, radiusDp));
        if (stroke != null) {
            normal.setStroke(dp(c, 1), stroke);
        }
        states.addState(new int[]{}, normal);
        return states;
    }

    /** Selected style: border plus a light wash, so it is not colour alone. */
    public static GradientDrawable selectedBackground(Context c, int accent, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(mix(accent, BG, 0.75f));
        d.setCornerRadius(dp(c, radiusDp));
        d.setStroke(dp(c, 2), accent);
        return d;
    }

    public static int mix(int color, int other, float ratio) {
        float r = ratio;
        return Color.rgb(
                (int) (Color.red(color) * (1 - r) + Color.red(other) * r),
                (int) (Color.green(color) * (1 - r) + Color.green(other) * r),
                (int) (Color.blue(color) * (1 - r) + Color.blue(other) * r));
    }

    public static ColorStateList tint(int normal, int pressed) {
        return new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_pressed}, new int[]{}},
                new int[]{pressed, normal});
    }

    // ------------------------------------------------------------ misc

    public static View spacer(Context c, int heightDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(c, heightDp)));
        return v;
    }

    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(BORDER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 1));
        lp.topMargin = dp(c, ITEM_GAP);
        lp.bottomMargin = dp(c, ITEM_GAP);
        v.setLayoutParams(lp);
        return v;
    }

    public static String mmss(int totalSeconds) {
        int s = Math.max(0, totalSeconds);
        return String.format(Locale.US, "%d:%02d", s / 60, s % 60);
    }

    /** Kept for older call sites that just want a plain filled button. */
    public static Button button(Context c, String text, int background, int textColor) {
        boolean light = background == YELLOW || background == GREEN || background == YELLOW_LIGHT;
        int fill = background == 0xFF000000 ? CARD2 : background;
        int stroke = fill == CARD2 || fill == CARD ? BORDER : 0;
        Button b = styled(c, text, fill, light ? 0xFF0B0B0E : textColor, 56, 17f, 16,
                stroke == 0 ? null : stroke);
        return b;
    }

    // ------------------------------------------------------------ pieces of the design

    /** Small rounded label, like «مرحلة 12». */
    public static TextView pill(Context c, String text, int fill, int textColor) {
        TextView v = new TextView(c);
        v.setText(text);
        v.setTextSize(13);
        v.setTextColor(textColor);
        v.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD));
        v.setBackground(rounded(c, fill, 999));
        v.setPadding(dp(c, 12), dp(c, 5), dp(c, 12), dp(c, 5));
        return v;
    }

    /** A filled circle with a letter or a short label inside. */
    public static TextView avatar(Context c, String text, int fill, int textColor, int sizeDp) {
        TextView v = new TextView(c);
        v.setText(text);
        v.setTextSize(sizeDp * 0.4f);
        v.setTextColor(textColor);
        v.setGravity(Gravity.CENTER);
        v.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD));
        v.setBackground(rounded(c, fill, 999));
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return v;
    }

    /** A small coloured dot: module alive, role colour, and so on. */
    public static View dot(Context c, int color, int sizeDp) {
        View v = new View(c);
        v.setBackground(rounded(c, color, 999));
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return v;
    }

    /** The X marks of the strike counter: used ones are red, the rest are grey. */
    public static LinearLayout strikeDots(Context c, int used, int total) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        for (int i = 0; i < total; i++) {
            TextView x = new TextView(c);
            x.setText("✕");
            x.setTextSize(14);
            x.setGravity(Gravity.CENTER);
            boolean on = i < used;
            x.setTextColor(on ? 0xFFFFFFFF : MUTED);
            x.setBackground(rounded(c, on ? RED : CARD2, 10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(c, 26), dp(c, 26));
            lp.setMarginStart(dp(c, 6));
            x.setLayoutParams(lp);
            row.addView(x);
        }
        return row;
    }

    /** The thin yellow bar under the clock. */
    public static android.widget.ProgressBar bar(Context c) {
        android.widget.ProgressBar bar = new android.widget.ProgressBar(c, null,
                android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setProgress(100);
        try {
            bar.setProgressTintList(android.content.res.ColorStateList.valueOf(YELLOW));
            bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(CARD2));
        } catch (Exception ignored) {
        }
        bar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(c, 6)));
        return bar;
    }

    /** A big glowing circle used on the win and loss screens. */
    public static View glow(Context c, int color, int sizeDp) {
        return new Glow(c, color, sizeDp);
    }

    private static final class Glow extends View {
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final int color;

        Glow(Context c, int color, int sizeDp) {
            super(c);
            this.color = color;
            setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        }

        @Override
        protected void onDraw(android.graphics.Canvas canvas) {
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float r = Math.min(cx, cy);
            int glowColor = mix(color, BG, 0.72f);
            paint.setColor(glowColor);
            canvas.drawCircle(cx, cy, r * 0.98f, paint);
            paint.setColor(mix(color, BG, 0.45f));
            canvas.drawCircle(cx, cy, r * 0.78f, paint);
            paint.setColor(color);
            canvas.drawCircle(cx, cy, r * 0.6f, paint);
        }
    }

    /** One row of a stat list: label on the right, value on the left. */
    public static LinearLayout statRow(Context c, String label, String value, int valueColor) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(c, 5), 0, dp(c, 5));
        TextView v = new TextView(c);
        v.setText(value);
        v.setTextSize(16);
        v.setTextColor(valueColor);
        v.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD));
        row.addView(v);
        TextView l = new TextView(c);
        l.setText(label);
        l.setTextSize(14);
        l.setTextColor(MUTED);
        l.setGravity(Gravity.END);
        row.addView(l, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }
}
