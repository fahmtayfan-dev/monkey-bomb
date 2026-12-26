package com.zeyad.monkeybomb;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small helpers so every screen shares the same dark, RTL, big-button look. */
public final class Ui {

    public static final int BG = 0xFF0B0B0B;
    public static final int CARD = 0xFF1C1C1F;
    public static final int YELLOW = 0xFFFFC400;
    public static final int GREEN = 0xFF4ADE80;
    public static final int RED = 0xFFFF6B6B;
    public static final int TEXT = 0xFFF5F5F5;
    public static final int MUTED = 0xFF9A9A9A;

    private Ui() {
    }

    public static int dp(Context c, float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                c.getResources().getDisplayMetrics()));
    }

    public static void rtl(Activity activity) {
        activity.getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        activity.getWindow().setStatusBarColor(BG);
        activity.getWindow().setNavigationBarColor(BG);
    }

    public static LinearLayout screen(Context c) {
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        int p = dp(c, 20);
        root.setPadding(p, p, p, p);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return root;
    }

    public static TextView title(Context c, String text) {
        TextView v = new TextView(c);
        v.setText(text);
        v.setTextColor(TEXT);
        v.setTextSize(26);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setGravity(Gravity.CENTER);
        v.setPadding(0, dp(c, 8), 0, dp(c, 12));
        return v;
    }

    public static TextView body(Context c, String text) {
        TextView v = new TextView(c);
        v.setText(text);
        v.setTextColor(TEXT);
        v.setTextSize(18);
        v.setLineSpacing(dp(c, 4), 1f);
        return v;
    }

    public static TextView muted(Context c, String text) {
        TextView v = body(c, text);
        v.setTextColor(MUTED);
        v.setTextSize(15);
        return v;
    }

    public static LinearLayout card(Context c) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD);
        bg.setCornerRadius(dp(c, 16));
        box.setBackground(bg);
        int p = dp(c, 16);
        box.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, 12);
        box.setLayoutParams(lp);
        return box;
    }

    public static Button button(Context c, String text, int background, int textColor) {
        Button b = new Button(c);
        b.setText(text);
        b.setTextSize(20);
        b.setTextColor(textColor);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setAllCaps(false);
        b.setBackground(rounded(c, background, 18));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 64));
        lp.topMargin = dp(c, 12);
        b.setLayoutParams(lp);
        return b;
    }

    public static GradientDrawable rounded(Context c, int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static View spacer(Context c, int heightDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(c, heightDp)));
        return v;
    }

    public static String mmss(int totalSeconds) {
        int s = Math.max(0, totalSeconds);
        return String.format(java.util.Locale.US, "%d:%02d", s / 60, s % 60);
    }

    public static int colorInt(int argb) {
        return Color.argb(255, Color.red(argb), Color.green(argb), Color.blue(argb));
    }
}
