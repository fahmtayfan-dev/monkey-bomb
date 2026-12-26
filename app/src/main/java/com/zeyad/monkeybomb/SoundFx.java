package com.zeyad.monkeybomb;

import android.content.Context;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;

/** Every sound and buzz in the game, all gated by the player's settings. */
public final class SoundFx {

    private final Settings settings;
    private final Context context;
    private ToneGenerator tone;

    public SoundFx(Context context) {
        this.context = context.getApplicationContext();
        this.settings = new Settings(context);
    }

    private void tone(int type, int durationMs) {
        if (!settings.sound()) {
            return;
        }
        try {
            if (tone == null) {
                tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 60);
            }
            tone.startTone(type, durationMs);
        } catch (Exception ignored) {
            // A device without a usable tone generator just stays silent.
        }
    }

    public void press() {
        tone(ToneGenerator.TONE_PROP_BEEP, 40);
    }

    public void success() {
        tone(ToneGenerator.TONE_PROP_ACK, 120);
        buzz(20);
    }

    public void wrong() {
        tone(ToneGenerator.TONE_PROP_NACK, 180);
        buzz(60);
    }

    public void explosion() {
        tone(ToneGenerator.TONE_SUP_ERROR, 700);
        buzz(400);
    }

    public void win() {
        tone(ToneGenerator.TONE_PROP_ACK, 200);
        buzz(60);
    }

    public void tick() {
        tone(ToneGenerator.TONE_PROP_BEEP, 70);
    }

    public void buzz(int ms) {
        if (!settings.vibration()) {
            return;
        }
        try {
            Vibrator vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator == null || !vibrator.hasVibrator()) {
                return;
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(ms);
            }
        } catch (Exception ignored) {
        }
    }

    public void release() {
        if (tone != null) {
            tone.release();
            tone = null;
        }
    }
}
