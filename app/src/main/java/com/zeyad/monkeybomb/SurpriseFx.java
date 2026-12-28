package com.zeyad.monkeybomb;

import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

/** Lights out and screen shake. Neither one blocks or moves the controls themselves. */
public final class SurpriseFx {

    public static final String LIGHTS_OUT = "LIGHTS_OUT";
    public static final String SHAKE = "SHAKE";

    private SurpriseFx() {
    }

    public static void apply(View content, String event, int durationMs, Settings settings) {
        if (content == null || event == null) {
            return;
        }
        if (SHAKE.equals(event)) {
            if (!settings.reduceMotion()) {
                shake(content);
            }
            return;
        }
        if (LIGHTS_OUT.equals(event)) {
            float dark = settings.reduceFlash() ? 0.35f : 0.05f;
            content.animate().cancel();
            content.animate().alpha(dark).setDuration(settings.reduceFlash() ? 600 : 120).start();
            content.postDelayed(() -> content.animate().alpha(1f).setDuration(250).start(), Math.max(500, durationMs));
        }
    }

    private static void shake(View content) {
        content.animate().cancel();
        float d = Ui.dp(content.getContext(), 12);
        content.animate()
                .translationX(d).setDuration(60).setInterpolator(new AccelerateDecelerateInterpolator())
                .withEndAction(() -> content.animate().translationX(-d).setDuration(60)
                        .withEndAction(() -> content.animate().translationX(d / 2f).setDuration(60)
                                .withEndAction(() -> content.animate().translationX(-d / 2f).setDuration(60)
                                        .withEndAction(() -> content.animate().translationX(0).setDuration(60).start())
                                        .start())
                                .start())
                        .start())
                .start();
    }
}
