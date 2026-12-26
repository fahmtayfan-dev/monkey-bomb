package com.zeyad.monkeybomb;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Deque;
import java.util.Locale;

/**
 * The game's own log: every screen, handoff, press and crash, kept in memory and
 * appended to a file so it survives a crash or a restart.
 */
public final class Diag {

    private static final int MAX_LINES = 400;
    private static final String FILE = "diag.log";

    private static final Deque<String> LINES = new ArrayDeque<>();
    private static final SimpleDateFormat TIME = new SimpleDateFormat("HH:mm:ss", Locale.US);
    private static File file;
    private static boolean installed;

    private Diag() {
    }

    public static synchronized void install(Context context) {
        if (context != null && file == null) {
            file = new File(context.getApplicationContext().getFilesDir(), FILE);
        }
        if (installed || context == null) {
            return;
        }
        installed = true;
        final Context app = context.getApplicationContext();
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            log("CRASH " + throwable);
            for (StackTraceElement element : throwable.getStackTrace()) {
                log("    at " + element);
            }
            if (previous != null) {
                previous.uncaughtException(thread, throwable);
            }
        });
    }

    public static synchronized void log(String message) {
        String line = TIME.format(new Date()) + "  " + message;
        LINES.addLast(line);
        while (LINES.size() > MAX_LINES) {
            LINES.removeFirst();
        }
        append(line);
    }

    private static void append(String line) {
        if (file == null) {
            return;
        }
        try (FileOutputStream out = new FileOutputStream(file, true)) {
            out.write((line + "\n").getBytes("UTF-8"));
        } catch (Exception ignored) {
        }
    }

    /** The live log, or the saved file when the app has just started. */
    public static synchronized String dump() {
        if (!LINES.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (String line : LINES) {
                sb.append(line).append('\n');
            }
            return sb.toString();
        }
        return readFile();
    }

    private static String readFile() {
        if (file == null || !file.exists()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            int lines = 0;
            while ((line = reader.readLine()) != null && lines++ < MAX_LINES) {
                sb.append(line).append('\n');
            }
        } catch (Exception ignored) {
        }
        return sb.toString();
    }

    public static synchronized void clear() {
        LINES.clear();
        if (file != null && file.exists()) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
    }
}
