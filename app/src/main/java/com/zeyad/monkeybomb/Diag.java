package com.zeyad.monkeybomb;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Deque;
import java.util.Locale;

/**
 * A tiny in-memory log of what the game did, so a stuck round can be reported
 * with real evidence instead of a guess. Survives crashes through prefs.
 */
public final class Diag {

    private static final int MAX_LINES = 250;
    private static final String PREFS = "monkeybomb_diag";
    private static final String KEY = "last_log";

    private static final Deque<String> LINES = new ArrayDeque<>();
    private static final SimpleDateFormat TIME = new SimpleDateFormat("HH:mm:ss", Locale.US);
    private static boolean installed;

    private Diag() {
    }

    public static synchronized void log(String message) {
        LINES.addLast(TIME.format(new Date()) + "  " + message);
        while (LINES.size() > MAX_LINES) {
            LINES.removeFirst();
        }
    }

    public static synchronized String dump() {
        StringBuilder sb = new StringBuilder();
        for (String line : LINES) {
            sb.append(line).append('\n');
        }
        return sb.toString();
    }

    public static synchronized void clear() {
        LINES.clear();
    }

    /** Saves the log so it is still there after a crash or a restart. */
    public static synchronized void save(Context context) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY, dump()).apply();
    }

    public static String lastSaved(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "");
    }

    /** Any crash gets written into the log instead of disappearing. */
    public static synchronized void install(final Context context) {
        if (installed) {
            return;
        }
        installed = true;
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            log("CRASH: " + throwable);
            StringBuilder sb = new StringBuilder();
            for (StackTraceElement element : throwable.getStackTrace()) {
                sb.append("\n    at ").append(element);
            }
            log(sb.toString());
            save(context);
            if (previous != null) {
                previous.uncaughtException(thread, throwable);
            }
        });
    }
}
