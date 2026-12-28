package com.zeyad.monkeybomb;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;

import java.util.HashMap;
import java.util.Map;

/**
 * Every sound and buzz in the game. The sounds are generated in code (see {@link Tones})
 * and played through small static AudioTracks, so the APK carries no audio files.
 */
public final class SoundFx {

    private final Settings settings;
    private final Context context;
    private final Map<Tones.Kind, AudioTrack> tracks = new HashMap<>();

    public SoundFx(Context context) {
        this.context = context.getApplicationContext();
        this.settings = new Settings(context);
    }

    public void ui() {
        play(Tones.Kind.UI);
    }

    public void press() {
        play(Tones.Kind.UI);
    }

    /** A wire being cut. */
    public void cut() {
        play(Tones.Kind.CUT);
    }

    public void switchFlip() {
        play(Tones.Kind.SWITCH);
    }

    public void symbol() {
        play(Tones.Kind.SYMBOL);
    }

    public void memory() {
        play(Tones.Kind.MEMORY);
    }

    public void success() {
        play(Tones.Kind.SUCCESS);
        buzz(20);
    }

    /** A whole module solved. */
    public void moduleDone() {
        play(Tones.Kind.MODULE);
    }

    public void wrong() {
        play(Tones.Kind.WRONG);
        buzz(90);
    }

    public void explosion() {
        play(Tones.Kind.EXPLOSION);
        buzz(400);
    }

    public void win() {
        play(Tones.Kind.WIN);
        buzz(60);
    }

    public void tick() {
        tick(false);
    }

    public void tick(boolean fast) {
        play(fast ? Tones.Kind.TICK_FAST : Tones.Kind.TICK);
    }

    /** The sound for one step of a module. */
    public void step(String moduleId) {
        if (Module.ID_BUTTON.equals(moduleId) || Module.ID_SWITCHES.equals(moduleId)) {
            switchFlip();
        } else if (Module.ID_SYMBOLS.equals(moduleId)) {
            symbol();
        } else if (Module.ID_MEMORY.equals(moduleId)) {
            memory();
        } else {
            cut();
        }
    }

    private void play(Tones.Kind kind) {
        if (!settings.sound()) {
            return;
        }
        try {
            AudioTrack track = tracks.get(kind);
            if (track == null) {
                short[] pcm = Tones.build(kind);
                AudioTrack built = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build())
                        .setAudioFormat(new AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(Tones.RATE)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build())
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .setBufferSizeInBytes(pcm.length * 2)
                        .build();
                built.write(pcm, 0, pcm.length);
                tracks.put(kind, built);
                track = built;
            }
            track.stop();
            track.reloadStaticData();
            track.setVolume(Math.max(0f, Math.min(1f, settings.volume())));
            track.play();
        } catch (Exception ignored) {
            // A device that refuses audio just stays silent; the game keeps playing.
        }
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
            int length = new Settings(context).reduceMotion() ? Math.max(10, ms / 2) : ms;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(length, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(length);
            }
        } catch (Exception ignored) {
        }
    }

    public void release() {
        for (AudioTrack track : tracks.values()) {
            try {
                track.stop();
                track.release();
            } catch (Exception ignored) {
            }
        }
        tracks.clear();
    }
}
