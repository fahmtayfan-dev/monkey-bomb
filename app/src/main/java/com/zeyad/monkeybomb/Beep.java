package com.zeyad.monkeybomb;

import android.media.AudioManager;
import android.media.ToneGenerator;

/** Short beeps for the last thirty seconds. Nothing else makes noise. */
public final class Beep {

    private ToneGenerator tone;

    public void once() {
        try {
            if (tone == null) {
                tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 55);
            }
            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 80);
        } catch (Exception ignored) {
            // A device without a usable tone generator just stays silent.
        }
    }

    public void release() {
        if (tone != null) {
            tone.release();
            tone = null;
        }
    }
}
