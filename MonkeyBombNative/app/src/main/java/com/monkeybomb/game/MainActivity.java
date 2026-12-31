package com.monkeybomb.game;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.text.Editable;
import android.text.InputType;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.WindowInsets;
import android.window.OnBackInvokedCallback;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * قنبلة القرود — Native Android كاملة (Java + framework Views).
 * مفيش WebView ومفيش HTML: كل شاشة Views حقيقية، القنبلة Canvas،
 * الأيقونات vector، خط Tajawal ملفات جوه الـAPK، والروم سوكتات محلية.
 * التصميم = المعرض حرف بحرف، والقواعد = نسخة الويب بالظبط (GameLogic).
 */
public class MainActivity extends Activity {

    // ------------------------------------------------------------ palette
    private static final int BG = 0xFF090B0E;
    private static final int CARD = 0xFF151A20;
    private static final int CARD_TOP = 0xFF1B222C;
    private static final int CARD_BOTTOM = 0xFF12171E;
    private static final int CARD_STROKE = 0xFF28313D;
    private static final int YELLOW = 0xFFFFC400;
    private static final int YELLOW_LIGHT = 0xFFFFD23F;
    private static final int RED = 0xFFFF5252;
    private static final int GREEN = 0xFF4ADE80;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int MUTED = 0xFFB9C2CC;
    private static final int FAINT = 0xFF8B96A3;
    private static final int GRAY_WIRE = 0xFF4A5563;
    private static final int[] PLAYER_COLORS = {YELLOW, 0xFF4FA3FF, GREEN, 0xFFFF9F43, 0xFFC7D0DA, 0xFFFFD93D, RED};

    private Typeface tReg, tMed, tBold;
    private Vibrator vibrator;
    private SharedPreferences prefs;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private FrameLayout root;
    private FrameLayout contentHolder;
    private View blackoutOverlay;
    private View dangerOverlay; // احمرار آخر الثواني — فيو واحد خفيف
    private int flashToken;
    private int playbackGen;
    private String screen = "splash";
    private boolean roleGuideTab; // تاب الدليل الكامل في شاشة الدور
    private boolean peekFromLock; // فتح الدور تاني من شاشة القفل

    // settings
    private boolean setSound = true, setVibrate = true, setSurprises = true;
    private boolean setReduceMotion, setReduceFlash, setColorblind;
    private float setVolume = 0.8f;
    private boolean setSaboteur; // المخرب اختياري ومقفول افتراضيًا
    private int setLevel = 1; // مستوى صعوبة اللاعب: ٠ سهل ١ متوسط ٢ صعب ٣ فوضى
    // تخصيص محفوظ: شرح الدليل، الوقت، الغلطات، الموديولات المختارة
    private int setGuide = 0; // ٠ حسب الصعوبة ١ مبسط ٢ متوسط ٣ بدون تلميحات
    private int setTimePct = 0; // -٢٥ / ٠ / +٢٥ / +٥٠
    private int setStrikeAdj = 0; // -١ / ٠ / +١ في حدود اختيارات الموديول
    private final List<String> setModules = new ArrayList<>();

    // stats
    private int stGames, stWins, stExplosions, stStrikes, stModules, stBest, stPoints;
    private final List<String[]> stHistory = new ArrayList<>(); // won,mode,stage,remainingMs

    // ------------------------------------------------------------ models
    static class Player {
        String id, name, role;
        boolean isHost, connected = true;
        // 6.6 تقييم الجولة: وقت مسك التلفون والغلطات والحركات الصح على صاحب الدور
        long holdMs;
        int holdStrikes, goodActions, opens;
        Player(String id, String name, String role) { this.id = id; this.name = name; this.role = role; }
    }

    static class Setup {
        String mode = "campaign";
        int stage, level, difficulty = 1, time = 180, maxStrikes = 3, count = 3;
        int moduleCount = 0; // ٠ = حسب الصعوبة
        int userLevel = 1, surpriseFrom = 3;
        boolean forceChaos;
        boolean poolModules; // الموديولات مجموعة اختيار مش قايمة ثابتة
        List<String> modules;
        boolean surprises = true;
        List<String> names = new ArrayList<>();
        String backScreen = "home";
        int scenarioIdx; // 6.6 جو الجولة (مترو/مستشفى/سفينة…)
    }

    static class Game {
        String mode;
        int stage, level, difficulty, timeSec, maxStrikes = 3, strikes;
        long remainingMs;
        List<GameLogic.Module> modules = new ArrayList<>();
        List<Player> players = new ArrayList<>();
        int selectedIdx;
        int electricSecret, score, stars;
        String keyCode;
        String phase = "handover"; // handover / reveal / play / peek / peekSelf
        int revealIdx;
        String currentPhase = "deaf";
        int handoverTo;
        String handoverNext = "reveal"; // reveal / phase / peek
        String peekRole, returnPhase = "deaf";
        boolean started, finished, won, hintUsed, deafSilent, surprisesOn = true, warned30;
        boolean paused; // إيقاف مؤقت: الوقت يقف والشاشة تتقفل
        int hintsLeft = GameLogic.WITNESS_HINTS;
        boolean freezeUsed, sabotageUsed;
        long freezeUntil;
        int lastWatchAlertSec = -1;
        int userLevel = 1, surpriseFrom = 3;
        String lastWrong = "";
        List<String> strikeLog = new ArrayList<>(); // مين غلط في أنهي موديول
        int lastWarnSec = -1;
        long silenceUntil, lockUntil, nextSurpriseAt, hideInfoUntil;
        int lastTickSec = -1;
        String loseReason = "", lastStrikeType = "", votePick;
        int manualPage = -2; // -1 role page, >=0 module idx, -2 = selected module
        Setup setup;
        int scenarioIdx;
        String holderId;      // مين ماسك التلفون دلوقتي (تلفون واحد بس)
        long holderSinceMs;   // من لحظة ما فتح دوره
    }

    static class Train {
        String type = "wires";
        int d = 4;
        GameLogic.Module m;
        String msg = "", msgKind = "";
        String manualPage;
    }

    static class Room {
        boolean isHost;
        String code, myName, myId, myRole, error = "";
        String phase = "lobby"; // lobby / play / result
        int difficulty = 3;
        String mode = "campaign"; // campaign / custom
        int stage = 1;
        int roleStage; // 0 hidden, 1 reveal, 2 play
        List<Player> players = new ArrayList<>();
        RoomNet.Host host;
        RoomNet.Conn clientConn;
        Game game;
    }

    private Setup setup;
    private Game game;      // pass-and-play أو لعبة الهوست
    private Room room;
    private Train train;

    // custom config
    private int cuDifficulty = 4, cuTime = 210, cuStrikes = 3;
    private boolean cuBrutal, cuSurprises = true;
    private String cuReturn = "home";
    private String cuPreset = "bombWires";
    private int cuScenario = -1; // ٦.٨: -١ = أوتوماتيك، غير كده رقم السيناريو
    private final List<String> cuModules = new ArrayList<>(
            Arrays.asList("wires", "calc", "symbols", "switches", "button"));

    // live play view refs for tick updates
    private TextView timerNumView, silenceView;
    private boolean timerShowsExact;
    private View timeBarFill;
    private int timeBarTotalSec;
    private boolean playbackBusy;

    // ------------------------------------------------------------ lifecycle

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        tReg = Typeface.createFromAsset(getAssets(), "fonts/Tajawal-Regular.ttf");
        tMed = Typeface.createFromAsset(getAssets(), "fonts/Tajawal-Medium.ttf");
        tBold = Typeface.createFromAsset(getAssets(), "fonts/Tajawal-Bold.ttf");
        vibrator = getSystemService(Vibrator.class);
        prefs = getSharedPreferences("monkeybomb", MODE_PRIVATE);
        loadSettings();
        loadStats();

        root = new FrameLayout(this);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(BG);
        root.addView(new GridBackgroundView(this), matchParent());
        contentHolder = new FrameLayout(this);
        contentHolder.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.addView(contentHolder, matchParent());
        dangerOverlay = new View(this);
        dangerOverlay.setBackgroundColor(0x00000000);
        dangerOverlay.setClickable(false);
        root.addView(dangerOverlay, matchParent());
        blackoutOverlay = new View(this);
        blackoutOverlay.setBackgroundColor(0xFF000000);
        blackoutOverlay.setVisibility(View.GONE);
        blackoutOverlay.setClickable(true);
        root.addView(blackoutOverlay, matchParent());
        setContentView(root);
        // أندرويد 15/16: edge-to-edge إجباري مع targetSdk 35 — نحترم الـinsets
        // عشان المحتوى ما يدخلش تحت شريط الحالة/التنقل ولا يعلّق.
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top = 0, bottom = 0, left = 0, right = 0;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                top = bars.top; bottom = bars.bottom; left = bars.left; right = bars.right;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
                left = insets.getSystemWindowInsetLeft();
                right = insets.getSystemWindowInsetRight();
            }
            contentHolder.setPadding(left, top, right, bottom);
            return insets;
        });
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                    (OnBackInvokedCallback) this::handleBack);
        }

        installCrashGuard();
        showSplash();
        // 6.9.2: لو أندرويد عمل إعادة إنشاء للنشاط (تغيير إعداد/خط/كثافة)،
        // نرجع لنفس الشاشة بدل ما نرمي اللاعب على الرئيسية
        if (savedInstanceState != null) {
            String back = savedInstanceState.getString("mbScreen", "home");
            boolean gameScreen = "play".equals(back) || "win".equals(back)
                    || "lose".equals(back) || "room".equals(back) || "lobby".equals(back);
            if (!gameScreen && !"splash".equals(back)) {
                handler.postDelayed(() -> { if ("splash".equals(screen) || "home".equals(screen)) show(back); }, 1200);
            }
        }
        // فرع shots بس: قفزة مباشرة لشاشة عشان السكرين شوت تطلع من نفس كود الرسم
        String mbShot = getIntent() == null ? null : getIntent().getStringExtra("mb_shot");
        if (mbShot != null) handler.postDelayed(() -> shotsJump(mbShot), 1800);
        handler.post(tickRunnable);
    }

    @Override
    protected void onSaveInstanceState(android.os.Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("mbScreen", screen == null ? "home" : screen);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(tickRunnable);
        leaveRoomQuiet();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        handleBack();
    }

    private void handleBack() {
        switch (screen) {
            case "home":
            case "splash":
                finish();
                break;
            case "play":
                quitGame();
                break;
            case "room":
            case "lobby":
                leaveRoom();
                break;
            case "win":
            case "lose":
                game = null;
                if (room != null) leaveRoom(); else show("home");
                break;
            default:
                show("home");
        }
    }

    private FrameLayout.LayoutParams matchParent() {
        return new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    // ------------------------------------------------------------ persistence

    private void loadSettings() {
        setSound = prefs.getBoolean("sound", true);
        setVibrate = prefs.getBoolean("vibrate", true);
        setSurprises = prefs.getBoolean("surprises", true);
        setReduceMotion = prefs.getBoolean("reduceMotion", false);
        setReduceFlash = prefs.getBoolean("reduceFlash", false);
        setColorblind = prefs.getBoolean("colorblind", false);
        setVolume = prefs.getFloat("volume", 0.8f);
        setSaboteur = prefs.getBoolean("saboteurMode", false);
        setLevel = Math.max(0, Math.min(3, prefs.getInt("level", 1)));
        setGuide = Math.max(0, Math.min(3, prefs.getInt("guideLevel", 0)));
        setTimePct = prefs.getInt("timePct", 0);
        setStrikeAdj = Math.max(-1, Math.min(1, prefs.getInt("strikeAdj", 0)));
        setModules.clear();
        String sm = prefs.getString("selModules", null);
        if (sm == null) setModules.addAll(Arrays.asList(GameLogic.MODULE_ORDER));
        else for (String t : sm.split(",")) if (Arrays.asList(GameLogic.MODULE_ORDER).contains(t)) setModules.add(t);
        if (setModules.isEmpty()) setModules.addAll(Arrays.asList(GameLogic.MODULE_ORDER));
    }

    private void saveSettings() {
        prefs.edit()
                .putBoolean("sound", setSound).putBoolean("vibrate", setVibrate)
                .putBoolean("surprises", setSurprises).putBoolean("reduceMotion", setReduceMotion)
                .putBoolean("reduceFlash", setReduceFlash).putBoolean("colorblind", setColorblind)
                .putFloat("volume", setVolume).putBoolean("saboteurMode", setSaboteur)
                .putInt("level", setLevel).putInt("guideLevel", setGuide)
                .putInt("timePct", setTimePct).putInt("strikeAdj", setStrikeAdj)
                .putString("selModules", String.join(",", setModules))
                .apply();
    }

    private void loadStats() {
        stGames = prefs.getInt("st_games", 0);
        stWins = prefs.getInt("st_wins", 0);
        stExplosions = prefs.getInt("st_explosions", 0);
        stStrikes = prefs.getInt("st_strikes", 0);
        stModules = prefs.getInt("st_modules", 0);
        stBest = prefs.getInt("st_best", 0);
        stPoints = prefs.getInt("st_points", 0);
        stHistory.clear();
        String h = prefs.getString("st_history", "");
        if (!h.isEmpty()) {
            for (String row : h.split(";")) {
                String[] p = row.split(",");
                if (p.length == 4) stHistory.add(p);
            }
        }
    }

    private void saveStats() {
        StringBuilder sb = new StringBuilder();
        for (String[] row : stHistory) {
            if (sb.length() > 0) sb.append(';');
            sb.append(row[0]).append(',').append(row[1]).append(',')
                    .append(row[2]).append(',').append(row[3]);
        }
        prefs.edit()
                .putInt("st_games", stGames).putInt("st_wins", stWins)
                .putInt("st_explosions", stExplosions).putInt("st_strikes", stStrikes)
                .putInt("st_modules", stModules).putInt("st_best", stBest)
                .putInt("st_points", stPoints).putString("st_history", sb.toString())
                .apply();
    }

    private int unlockedStage() {
        return Math.min(GameLogic.CAMPAIGN_STAGES, Math.max(1, prefs.getInt("unlocked", 1)));
    }

    private int starsFor(int stage) { return prefs.getInt("stars_" + stage, 0); }

    private String playerName() { return prefs.getString("name", ""); }

    private static final String[] LEVEL_NAMES = {"سهل", "متوسط", "صعب", "فوضى"};
    private static final String[] LEVEL_DESCS = {
            "سهل: وقت أطول ٢٥٪ · غلطة زيادة في حدود اختيارات الموديول · موديول أقل · من غير مفاجآت ولا فوضى",
            "متوسط: وقت عادي · غلطات على حسب اختيارات كل موديول · موديولات أكثر · مفاجآت خفيفة",
            "صعب: وقت أقل ١٠٪ · نفس قاعدة الغلطات · موديول زيادة · مفاجآت أبدر",
            "فوضى: وقت أقل ١٥٪ · غلطة أقل في حدود اختيارات الموديول · موديولين زيادة وموديول فوضى · مفاجآت كتير"
    };

    private int totalStars() {
        int t = 0;
        for (int st = 1; st <= GameLogic.CAMPAIGN_STAGES; st++) t += starsFor(st);
        return t;
    }

    private boolean hasProgress() {
        return unlockedStage() > 1 || totalStars() > 0;
    }

    /** كنترول مستوى الصعوبة — نفس الشكل في الرئيسية والإعدادات، والاختيار محفوظ. */
    private View levelControl(String returnScreen) {
        LinearLayout c = card();
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout head = hrow();
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(text("الصعوبة", 19, TEXT, tBold),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(text("اختار قبل ما تبدأ", 13.5f, FAINT, tReg));
        c.addView(head, matchWrap(0, 12));
        for (int r = 0; r < 2; r++) {
            LinearLayout row = hrow();
            for (int cc = 0; cc < 2; cc++) {
                final int lv = r * 2 + cc;
                View b = segBtn(LEVEL_NAMES[lv], setLevel == lv, () -> {
                    setLevel = lv;
                    saveSettings();
                    show(returnScreen);
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (cc > 0) lp.setMarginStart(dp(6));
                row.addView(b, lp);
            }
            c.addView(row, matchWrap(0, r == 0 ? 6 : 6));
        }
        TextView d = text(LEVEL_DESCS[setLevel], 14, MUTED, tReg);
        d.setLineSpacing(0, 1.45f);
        c.addView(d, matchWrap(10, 0));
        return c;
    }

    /** يطبّق مستوى صعوبة اللاعب على إعداد مرحلة (حملة/بلا نهاية/جهاز واحد). */
    private void applyUserLevel(Setup s) {
        s.userLevel = setLevel;
        int baseModules = s.moduleCount > 0 ? s.moduleCount
                : GameLogic.moduleCountFor(s.difficulty);
        switch (setLevel) {
            case 0:
                s.difficulty = Math.max(1, s.difficulty - 1);
                s.moduleCount = Math.max("campaign".equals(s.mode) && s.stage < GameLogic.DUAL_MODULE_STAGE ? 1 : 2, baseModules - 1);
                s.time = Math.round(s.time * 1.25f / 5f) * 5;
                // الغلطات بتتحسب بعد توليد الموديولات من اختياراتها + المستوى
                s.surprises = false;
                break;
            case 2:
                s.difficulty = Math.min(GameLogic.MAX_DIFF, s.difficulty + 1);
                s.moduleCount = Math.min(7, baseModules + 1);
                s.time = Math.round(s.time * 0.90f / 5f) * 5;
                s.surpriseFrom = 2;
                break;
            case 3:
                s.difficulty = Math.max(7, Math.min(GameLogic.MAX_DIFF, s.difficulty + 2));
                s.moduleCount = Math.min(7, baseModules + 2);
                s.forceChaos = true;
                s.time = Math.round(s.time * 0.85f / 5f) * 5;
                s.surpriseFrom = 1;
                break;
            default:
                s.moduleCount = baseModules;
        }
        if (setTimePct != 0)
            s.time = Math.max(30, Math.round(s.time * (100 + setTimePct) / 100f / 5f) * 5);
        // اختيار الموديولات من التخصيص: اللعبة تختار من المتعلم عليه بس
        if (!"custom".equals(s.mode) && setModules.size() < GameLogic.MODULE_ORDER.length) {
            s.modules = new ArrayList<>(setModules);
            s.poolModules = true;
        }
    }

    /** مستوى شرح الدليل الفعلي: اختيار اللاعب، أو حسب الصعوبة لو «حسب الصعوبة». */
    private int guideLevel() {
        if (setGuide != 0) return setGuide;
        Game g = currentGame();
        int lv = g != null ? g.userLevel : setLevel;
        return lv == 0 ? 1 : lv == 1 ? 2 : 3;
    }

    private List<String> savedNames() {
        List<String> out = new ArrayList<>();
        String s = prefs.getString("names", "");
        if (!s.isEmpty()) out.addAll(Arrays.asList(s.split("\n")));
        return out;
    }

    // ------------------------------------------------------------ navigation

    private int findScrollY(View v) {
        if (v instanceof ScrollView) return ((ScrollView) v).getScrollY();
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                int y = findScrollY(g.getChildAt(i));
                if (y > 0) return y;
            }
        }
        return 0;
    }

    private void restoreScrollY(View v, int y) {
        if (v instanceof ScrollView) {
            ScrollView sv = (ScrollView) v;
            sv.post(() -> sv.scrollTo(0, y));
            return;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) restoreScrollY(g.getChildAt(i), y);
        }
    }

    private void show(String next) {
        // نفس الشاشة بتتحدث (دوسة رقم/زرار): نحافظ على مكان السكرول
        int keepScroll = next.equals(screen) && contentHolder.getChildCount() > 0
                ? findScrollY(contentHolder.getChildAt(0)) : 0;
        if (!next.equals(screen)) {
            // ضغطة زرار/ومضات من شاشة فاتت ما تتنفذش في الشاشة الجديدة
            if (pendingTap != null) { handler.removeCallbacks(pendingTap); pendingTap = null; }
            playbackGen++;
            playbackBusy = false;
        }
        String prevScreen = screen;
        screen = next;
        timerNumView = null;
        timerShowsExact = false;
        silenceView = null;
        timeBarFill = null;
        View v;
        try {
            switch (next) {
                case "home": v = scrHome(); break;
                case "campaign": v = scrCampaign(); break;
                case "stats": v = scrStats(); break;
                case "settings": v = scrSettings(); break;
                case "how": v = scrHow(); break;
                case "roles": v = scrRoles(); break;
                case "custom": v = scrCustom(); break;
                case "deviceChoice": v = scrDeviceChoice(); break;
                case "book": v = scrBook(); break;
                case "setup": v = scrSetup(); break;
                case "train": v = scrTrain(); break;
                case "room": v = scrRoom(); break;
                case "lobby": v = scrLobby(); break;
                case "play": v = scrPlay(); break;
                case "win": v = scrResult(true); break;
                case "lose": v = scrResult(false); break;
                default: v = scrHome();
            }
        } catch (Throwable t) {
            // 6.9.2: لو بناء شاشة وقع، نفضل على الشاشة اللي إحنا فيها
            // بدل ما اللاعب يلاقي نفسه بره الشاشة أو على الرئيسية
            logCrash("show:" + next, t);
            screen = prevScreen;
            toast("حصل خطأ في الشاشة دي، جرّب تاني");
            return;
        }
        contentHolder.removeAllViews();
        contentHolder.addView(v, matchParent());
        if (keepScroll > 0) restoreScrollY(v, keepScroll);
        // 6.3: من غير أنيميشن على الشاشة كلها عند كل ضغطة — كان بيجبر
        // إعادة رسم كل الـviews والظلال والخلفية وبيعلّق على أندرويد 16.
    }

    private void showSplash() {
        screen = "splash";
        LinearLayout col = vcol();
        col.setGravity(Gravity.CENTER);
        col.setBackgroundColor(BG);
        BombView bomb = new BombView(this);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(170), dp(158));
        blp.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(bomb, blp);
        TextView title = titleText(44);
        col.addView(title, matchWrap(14, 0));
        TextView sub = text("فكّوا القنبلة قبل ما الوقت يخلص", 17, MUTED, tReg);
        sub.setGravity(Gravity.CENTER);
        col.addView(sub, matchWrap(8, 0));
        contentHolder.removeAllViews();
        contentHolder.addView(col, matchParent());
        handler.postDelayed(() -> { if ("splash".equals(screen)) show("home"); }, 1100);
    }

    // ------------------------------------------------------------ shots (فرع shots بس)
    /** فتح شاشة معينة من سطر الأوامر، بنفس كود الرسم اللي في اللعبة. */
    private void shotsJump(String target) {
        try {
            makeSetup("endless", 0, 1, 1, 200, null, 3, true, "home");
            setup.count = 4;
            setup.names = new ArrayList<>(java.util.Arrays.asList(
                    "زياد", "سارة", "عمر", "مريم", "", ""));
            applyUserLevel(setup);
            if ("setup".equals(target)) { show("setup"); return; }
            if ("book".equals(target)) {
                openBook("mute", sampleBookModules(), "home", 0, true);
                return;
            }
            if ("roles".equals(target)) { show("roles"); return; }
            if ("how".equals(target)) { show("how"); return; }
            startPassGame(false);
            final Game g = game;
            if ("lock".equals(target)) {
                // شاشة القفل اللي فيها الساعة وأزرار «دوري»
                g.handoverNext = "phase";
                g.handoverTo = Math.max(0, g.players.indexOf(playerByRole(g, "deaf")));
                g.started = true;
                show("play");
                return;
            }
            if ("reveal".equals(target)) {
                g.revealIdx = 0;
                g.phase = "reveal";
                show("play");
                return;
            }
            // نفس تسلسل اللعبة الحقيقي: آخر لاعب يشوف دوره -> دور المنفّذ -> اللعب
            Player deaf = playerByRole(g, "deaf");
            g.handoverNext = "phase";
            g.handoverTo = Math.max(0, g.players.indexOf(deaf));
            g.currentPhase = "deaf";
            g.paused = false;
            g.phase = "play";
            if (!g.started) beginTimer(g);
            show("play");
            if ("win".equals(target)) {
                handler.postDelayed(() -> finishGame(g, true, ""), 1200);
            } else if ("lose".equals(target)) {
                handler.postDelayed(() -> finishGame(g, false, "strikes"), 1200);
            }
        } catch (Exception e) {
            show("home");
        }
    }

    private TextView titleText(float size) {
        TextView title = new TextView(this);
        SpannableString ts = new SpannableString("قنبلة القرود");
        ts.setSpan(new ForegroundColorSpan(TEXT), 0, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        ts.setSpan(new ForegroundColorSpan(YELLOW), 6, 12, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        title.setText(ts);
        title.setTypeface(tBold);
        title.setTextSize(size);
        title.setGravity(Gravity.CENTER);
        title.setIncludeFontPadding(true);
        return title;
    }

    /** صفحة بسكرول + تاب بار تحت (زي الرئيسية). */
    private View pageWithTabs(String activeTab, View content) {
        LinearLayout shell = vcol();
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(content);
        shell.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        shell.addView(buildTabBar(activeTab));
        return shell;
    }

    private View pageNoTabs(View content) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(content);
        return scroll;
    }

    private View buildTabBar(String active) {
        LinearLayout wrap = vcol();
        wrap.setBackgroundColor(0xFF0B0E12);
        View divider = new View(this);
        divider.setBackgroundColor(0xFF1E2630);
        wrap.addView(divider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1))));
        LinearLayout bar = hrow();
        bar.setPadding(dp(6), dp(8), dp(6), dp(10));
        bar.addView(tab("رئيسية", R.drawable.ic_home, "home", active));
        bar.addView(tab("حملة", R.drawable.ic_grid, "campaign", active));
        bar.addView(tab("تدريب", R.drawable.ic_person, "train", active));
        bar.addView(tab("إحصائيات", R.drawable.ic_chart, "stats", active));
        bar.addView(tab("إعدادات", R.drawable.ic_gear, "settings", active));
        wrap.addView(bar);
        return wrap;
    }

    private View tab(String label, int iconRes, String target, String active) {
        boolean on = target.equals(active);
        int color = on ? YELLOW : MUTED;
        LinearLayout tab = vcol();
        tab.setGravity(Gravity.CENTER);
        tab.setPadding(dp(2), dp(4), dp(2), dp(4));
        tab.setMinimumHeight(dp(56));
        tab.addView(icon(iconRes, 24, color), new LinearLayout.LayoutParams(dp(24), dp(24)));
        TextView tv = text(label, 11.5f, color, on ? tBold : tMed);
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        tv.setMaxLines(1);
        // النص يصغر لوحده بدل ما يتقص، مهما كبّر خط النظام
        tv.setAutoSizeTextTypeUniformWithConfiguration(8, 12, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        LinearLayout.LayoutParams tvLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tvLp.topMargin = dp(3);
        tab.addView(tv, tvLp);
        pressable(tab, () -> show(target));
        tab.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return tab;
    }

    private View screenHead(String title, Runnable back) {
        LinearLayout row = hrow();
        row.setGravity(Gravity.CENTER_VERTICAL);
        if (back != null) {
            FrameLayout btn = new FrameLayout(this);
            btn.setBackground(rippleBg(cardGradient(), 14, 0x33FFC400));
            btn.setElevation(dp(4));
            ImageView iv = icon(R.drawable.ic_back, 24, TEXT);
            FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(dp(24), dp(24));
            ilp.gravity = Gravity.CENTER;
            btn.addView(iv, ilp);
            pressable(btn, back);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(48), dp(48));
            blp.setMarginEnd(dp(12));
            row.addView(btn, blp);
        }
        TextView h = text(title, 30, TEXT, tBold);
        h.setIncludeFontPadding(true);
        row.addView(h);
        return row;
    }

    // ------------------------------------------------------------ widgets

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private LinearLayout vcol() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return l;
    }

    private LinearLayout hrow() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return l;
    }

    private LinearLayout.LayoutParams matchWrap(int top, int bottom) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(top);
        lp.bottomMargin = dp(bottom);
        return lp;
    }

    private LinearLayout.LayoutParams wrapWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    /**
     * كل نصوص اللعبة من هنا: Tajawal دايمًا، حد أدنى مقروء ١٤، حشو خط
     * كامل عشان الهمزة والحروف ما تتقصش من فوق/تحت، واتجاه عربي سليم
     * يربط الحروف (من غير letterSpacing على العربي).
     */
    private TextView text(String value, float size, int color, Typeface tf) {
        TextView tv = new TextView(this);
        tv.setText(value);
        tv.setTextSize(Math.max(14f, size));
        tv.setTextColor(color);
        tv.setTypeface(tf != null ? tf : tReg);
        tv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        tv.setTextDirection(View.TEXT_DIRECTION_RTL);
        tv.setIncludeFontPadding(true);
        tv.setLineSpacing(0, 1.35f);
        tv.setLetterSpacing(0f);
        return tv;
    }

    private final Map<Long, Drawable> iconCache = new HashMap<>();

    private ImageView icon(int resId, int sizeDp, int tint) {
        ImageView iv = new ImageView(this);
        long key = ((long) resId << 32) | (tint & 0xFFFFFFFFL);
        Drawable d = iconCache.get(key);
        if (d == null) {
            d = getDrawable(resId);
            if (d != null) {
                d = d.mutate();
                d.setTint(tint);
                iconCache.put(key, d);
            }
        }
        if (d != null) iv.setImageDrawable(d);
        iv.setLayoutParams(new ViewGroup.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return iv;
    }

    private GradientDrawable cardGradient() {
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM, new int[]{CARD_TOP, CARD_BOTTOM});
        bg.setCornerRadius(dp(20));
        bg.setStroke(Math.max(1, dp(1)), CARD_STROKE);
        return bg;
    }

    private GradientDrawable solidBg(int color, float radiusDp) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radiusDp));
        return bg;
    }

    private GradientDrawable gradientBg(int top, int bottom, float radiusDp, int stroke) {
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bottom});
        bg.setCornerRadius(dp(radiusDp));
        if (stroke != 0) bg.setStroke(Math.max(1, dp(1)), stroke);
        return bg;
    }

    private RippleDrawable rippleBg(GradientDrawable bg, float radiusDp, int rippleColor) {
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(dp(radiusDp));
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), bg, mask);
    }

    private LinearLayout card() {
        LinearLayout c = vcol();
        c.setPadding(dp(18), dp(16), dp(18), dp(16));
        c.setBackground(cardGradient());
        c.setElevation(dp(6));
        return c;
    }

    /** ضغط حقيقي: scale 0.98 في 110ms + اهتزاز خفيف. */
    private long lastPressVibrateAt;

    private void pressable(View view, Runnable onClick) {
        view.setClickable(true);
        view.setFocusable(true);
        view.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    if (!setReduceMotion) {
                        v.animate().cancel();
                        v.animate().scaleX(0.98f).scaleY(0.98f).setDuration(90).start();
                    }
                    long now = System.currentTimeMillis();
                    if (now - lastPressVibrateAt > 120) {
                        lastPressVibrateAt = now;
                        vibrate(10);
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().cancel();
                    v.setScaleX(1f);
                    v.setScaleY(1f);
                    break;
                default:
                    break;
            }
            return false;
        });
        if (onClick != null) view.setOnClickListener(v -> {
            try { onClick.run(); } catch (Exception ignored) {}
        });
    }

    private static final int BTN_PRIMARY = 0, BTN_DARK = 1, BTN_DANGER = 2, BTN_GREEN = 3, BTN_GHOST = 4;

    private View button(String label, int iconRes, int kind, int heightDp, Runnable onClick) {
        LinearLayout btn = hrow();
        btn.setGravity(Gravity.CENTER);
        btn.setMinimumHeight(dp(heightDp));
        btn.setPadding(dp(12), dp(8), dp(12), dp(8));
        btn.setElevation(kind == BTN_PRIMARY ? dp(12) : dp(6));
        GradientDrawable bg;
        int fg;
        switch (kind) {
            case BTN_PRIMARY:
                bg = gradientBg(0xFFFFE066, 0xFFF5A800, 20, 0xFFB97E00); fg = BG; break;
            case BTN_DANGER:
                bg = gradientBg(0xFFB91C1C, 0xFF7F1D1D, 20, 0xFFEF4444); fg = TEXT; break;
            case BTN_GREEN:
                bg = gradientBg(0xFF22C55E, 0xFF15803D, 20, 0xFF14532D); fg = TEXT; break;
            case BTN_GHOST:
                bg = gradientBg(0xFF10141A, 0xFF0C0F13, 20, CARD_STROKE); fg = MUTED; break;
            default:
                bg = cardGradient(); fg = TEXT;
        }
        btn.setBackground(rippleBg(bg, 20, kind == BTN_PRIMARY ? 0x33090B0E : 0x33FFC400));
        TextView tv = text(label, kind == BTN_PRIMARY ? 20 : 16, fg, tBold);
        tv.setGravity(Gravity.CENTER);
        // 6.9: سطر واحد والنص يصغر لوحده — كان بيكسر الكلمة في نصها
        // ("مخص / ص") مع خط النظام الكبير وبيتقص جوه الزرار
        tv.setSingleLine(true);
        tv.setMaxLines(1);
        tv.setAutoSizeTextTypeUniformWithConfiguration(kind == BTN_PRIMARY ? 12 : 9,
                kind == BTN_PRIMARY ? 20 : 16, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        tv.setPadding(dp(4), dp(2), dp(4), dp(2));
        if (kind != BTN_PRIMARY) tv.setTypeface(tMed);
        btn.addView(tv);
        if (iconRes != 0) {
            int iconSize = kind == BTN_PRIMARY ? 24 : 23;
            ImageView iv = icon(iconRes, iconSize, fg);
            LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dp(iconSize), dp(iconSize));
            ivLp.setMarginStart(dp(4));
            btn.addView(iv, ivLp);
        }
        pressable(btn, onClick);
        return btn;
    }

    private View buttonRow(View... buttons) {
        LinearLayout row = hrow();
        for (int i = 0; i < buttons.length; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.setMarginStart(dp(12));
            row.addView(buttons[i], lp);
        }
        return row;
    }

    /** شبكة أزرار متساوية: نفس العرض والارتفاع والمسافات. */
    private View equalRow(View... buttons) {
        LinearLayout row = hrow();
        for (int i = 0; i < buttons.length; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.setMarginStart(dp(12));
            row.addView(buttons[i], lp);
        }
        return row;
    }

    private View chip(String label, int iconRes, boolean on, Runnable onClick) {
        LinearLayout c = hrow();
        c.setGravity(Gravity.CENTER);
        c.setMinimumHeight(dp(48));
        c.setPadding(dp(12), dp(6), dp(12), dp(6));
        c.setElevation(dp(3));
        GradientDrawable bg = on
                ? gradientBg(YELLOW_LIGHT, YELLOW, 999, 0)
                : gradientBg(CARD_TOP, CARD_BOTTOM, 999, CARD_STROKE);
        c.setBackground(rippleBg(bg, 999, on ? 0x33090B0E : 0x33FFC400));
        int fg = on ? BG : TEXT;
        if (iconRes != 0) {
            ImageView iv = icon(iconRes, 18, fg);
            LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dp(18), dp(18));
            ivLp.setMarginEnd(dp(7));
            c.addView(iv, ivLp);
        }
        TextView tv = text(label, 16, fg, tBold);
        tv.setSingleLine(false);
        tv.setMaxLines(2);
        tv.setGravity(Gravity.CENTER);
        c.addView(tv, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (onClick != null) pressable(c, onClick);
        return c;
    }

    private TextView tag(String label, int fg, int bgColor) {
        TextView t = text(label, 14, fg, tMed);
        t.setPadding(dp(14), dp(5), dp(14), dp(5));
        t.setBackground(solidBg(bgColor, 16));
        t.setIncludeFontPadding(true);
        return t;
    }

    private TextView banner(String msg, int kind) { // 0 info 1 warn 2 good
        int fg = kind == 1 ? 0xFFFCA5A5 : kind == 2 ? 0xFF86EFAC : 0xFFBFDBFE;
        int bg = kind == 1 ? 0xFF2A1215 : kind == 2 ? 0xFF0E2417 : 0xFF101E30;
        int stroke = kind == 1 ? 0xFF7F1D1D : kind == 2 ? 0xFF14532D : 0xFF1E3A5F;
        TextView t = text(msg, 16.5f, fg, tMed);
        t.setPadding(dp(16), dp(12), dp(16), dp(12));
        t.setLineSpacing(0, 1.35f);
        GradientDrawable g = solidBg(bg, 16);
        g.setStroke(Math.max(1, dp(1)), stroke);
        t.setBackground(g);
        return t;
    }

    private FrameLayout avatarCircle(int color, int sizeDp, int iconRes, String letter) {
        FrameLayout f = new FrameLayout(this);
        GradientDrawable oval = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{lighten(color), color});
        oval.setShape(GradientDrawable.OVAL);
        f.setBackground(oval);
        f.setElevation(dp(4));
        if (iconRes != 0) {
            ImageView iv = icon(iconRes, sizeDp * 2 / 4, BG);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    dp(sizeDp * 2 / 4), dp(sizeDp * 2 / 4));
            lp.gravity = Gravity.CENTER;
            f.addView(iv, lp);
        } else if (letter != null && !letter.isEmpty()) {
            TextView tv = text(letter.substring(0, 1), sizeDp * 0.42f, BG, tBold);
            tv.setGravity(Gravity.CENTER);
            tv.setIncludeFontPadding(true);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.gravity = Gravity.CENTER;
            f.addView(tv, lp);
        }
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return f;
    }

    private int lighten(int color) {
        int r = Math.min(255, (int) (Color.red(color) * 1.25f) + 18);
        int g = Math.min(255, (int) (Color.green(color) * 1.25f) + 18);
        int b = Math.min(255, (int) (Color.blue(color) * 1.25f) + 18);
        return Color.rgb(r, g, b);
    }

    private EditText field(String hint, String value, boolean code) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setText(value);
        et.setTextSize(code ? 26 : 19);
        et.setTextColor(TEXT);
        et.setHintTextColor(FAINT);
        et.setTypeface(tBold);
        et.setSingleLine(true);
        et.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        et.setPadding(dp(18), dp(14), dp(18), dp(14));
        et.setBackground(rippleBg(cardGradient(), 16, 0x22FFC400));
        et.setElevation(dp(4));
        if (code) {
            et.setGravity(Gravity.CENTER);
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
            et.setLetterSpacing(0.35f);
        }
        return et;
    }

    private TextView label(String s) {
        TextView t = text(s, 15, MUTED, tMed);
        t.setPadding(0, 0, 0, dp(6));
        return t;
    }

    private View stepper(int value, Runnable minus, Runnable plus) {
        LinearLayout row = hrow();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(stepBtn("−", minus));
        TextView v = text(GameLogic.ar(value), 24, TEXT, tBold);
        v.setGravity(Gravity.CENTER);
        v.setIncludeFontPadding(true);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(dp(52),
                ViewGroup.LayoutParams.WRAP_CONTENT);
        row.addView(v, vlp);
        row.addView(stepBtn("+", plus));
        return row;
    }

    private View stepBtn(String s, Runnable onClick) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(rippleBg(cardGradient(), 14, 0x33FFC400));
        f.setElevation(dp(4));
        TextView tv = text(s, 26, TEXT, tBold);
        tv.setGravity(Gravity.CENTER);
        tv.setIncludeFontPadding(true);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.CENTER;
        f.addView(tv, lp);
        pressable(f, onClick);
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(50), dp(50)));
        return f;
    }

    private View switchView(boolean on) {
        FrameLayout track = new FrameLayout(this);
        GradientDrawable bg = solidBg(on ? GREEN : 0xFF2A333F, 999);
        track.setBackground(bg);
        View knob = new View(this);
        GradientDrawable k = new GradientDrawable();
        k.setShape(GradientDrawable.OVAL);
        k.setColor(Color.WHITE);
        knob.setBackground(k);
        FrameLayout.LayoutParams klp = new FrameLayout.LayoutParams(dp(24), dp(24));
        klp.gravity = Gravity.CENTER_VERTICAL | (on ? Gravity.START : Gravity.END);
        klp.setMarginStart(dp(3));
        klp.setMarginEnd(dp(3));
        track.addView(knob, klp);
        track.setLayoutParams(new LinearLayout.LayoutParams(dp(54), dp(32)));
        return track;
    }

    private View toggleRow(String title, String desc, int iconRes, boolean on, Runnable onClick) {
        LinearLayout row = hrow();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(14), 0, dp(14));
        if (iconRes != 0) {
            FrameLayout ic = new FrameLayout(this);
            ic.setBackground(solidBg(0xFF232B34, 14));
            ImageView iv = icon(iconRes, 24, YELLOW);
            FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(dp(24), dp(24));
            ilp.gravity = Gravity.CENTER;
            ic.addView(iv, ilp);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(46), dp(46));
            clp.setMarginEnd(dp(14));
            row.addView(ic, clp);
        }
        LinearLayout texts = vcol();
        texts.addView(text(title, 19, TEXT, tBold));
        TextView d = text(desc, 14.5f, MUTED, tReg);
        d.setLineSpacing(0, 1.3f);
        texts.addView(d);
        row.addView(texts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(switchView(on));
        pressable(row, onClick);
        return row;
    }

    /** بيكتب أي خطأ في ملف + logcat، بدل ما التطبيق يقفل من غير أثر. */
    void logCrash(String where, Throwable t) {
        try {
            java.io.StringWriter sw = new java.io.StringWriter();
            t.printStackTrace(new java.io.PrintWriter(sw));
            String text = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
                    java.util.Locale.US).format(new java.util.Date())
                    + "  " + where + "\n" + sw + "\n";
            android.util.Log.e("MonkeyBomb", text);
            for (java.io.File dir : new java.io.File[]{getFilesDir(), getExternalFilesDir(null)}) {
                if (dir == null) continue;
                java.io.File f = new java.io.File(dir, "crash.log");
                java.io.FileWriter w = new java.io.FileWriter(f, true);
                w.write(text);
                w.close();
            }
        } catch (Throwable ignored) {}
    }

    private void installCrashGuard() {
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, e) -> {
            logCrash("uncaught:" + thread.getName(), e);
            try {
                Intent i = new Intent(this, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(i);
            } catch (Throwable ignored) {}
            android.os.Process.killProcess(android.os.Process.myPid());
            if (prev != null) prev.uncaughtException(thread, e);
        });
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private void toastLong(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }

    private void vibrate(long ms) {
        if (!setVibrate || vibrator == null) return;
        try {
            if (vibrator.hasVibrator())
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
        } catch (Exception ignored) {}
    }

    private void vibratePattern(long[] pattern) {
        if (!setVibrate || vibrator == null) return;
        try {
            if (vibrator.hasVibrator())
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1));
        } catch (Exception ignored) {}
    }

    // ------------------------------------------------------------ sound synth

    private final java.util.concurrent.atomic.AtomicInteger liveTones =
            new java.util.concurrent.atomic.AtomicInteger();

    private void tone(double freq, double dur, double gain, double delay, double slideTo, boolean square) {
        if (!setSound) return;
        if (liveTones.get() > 6) return; // ما نغرقش الجهاز بخيوط صوت مع كل ضغطة
        final float vol = setVolume;
        liveTones.incrementAndGet();
        new Thread(() -> {
            try {
                if (delay > 0) Thread.sleep((long) (delay * 1000));
                int rate = 44100;
                int n = (int) (rate * dur);
                short[] buf = new short[n];
                double phase = 0;
                for (int i = 0; i < n; i++) {
                    double t = (double) i / rate;
                    double f = slideTo > 0 ? freq * Math.pow(slideTo / freq, t / dur) : freq;
                    phase += 2 * Math.PI * f / rate;
                    double s = square ? Math.signum(Math.sin(phase)) * 0.6 : Math.sin(phase);
                    double env = Math.min(1, i / (rate * 0.008)) * Math.pow(1 - (double) i / n, 1.6);
                    buf[i] = (short) (s * env * gain * vol * 32767);
                }
                playPcm(buf, rate);
            } catch (Exception ignored) {
            } finally { liveTones.decrementAndGet(); }
        }).start();
    }

    private void noise(double dur, double gain) {
        if (!setSound || liveTones.get() > 6) return;
        final float vol = setVolume;
        new Thread(() -> {
            try {
                int rate = 44100;
                int n = (int) (rate * dur);
                short[] buf = new short[n];
                double lp = 0;
                java.util.Random r = new java.util.Random();
                for (int i = 0; i < n; i++) {
                    double white = r.nextDouble() * 2 - 1;
                    lp += 0.08 * (white - lp);
                    double env = Math.pow(1 - (double) i / n, 1.4);
                    buf[i] = (short) (lp * 3 * env * gain * vol * 32767);
                }
                playPcm(buf, rate);
            } catch (Exception ignored) {}
        }).start();
    }

    private void playPcm(short[] buf, int rate) {
        AudioTrack track = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(new AudioFormat.Builder()
                        .setSampleRate(rate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(buf.length * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build();
        track.write(buf, 0, buf.length);
        track.play();
        handler.postDelayed(() -> {
            try { track.stop(); track.release(); } catch (Exception ignored) {}
        }, buf.length * 1000L / rate + 250);
    }

    private void sfxClick() { tone(700, 0.06, 0.10, 0, 500, false); }
    private void sfxSnip() { tone(1400, 0.06, 0.14, 0, 0, true); }
    private void sfxLever() { tone(420, 0.07, 0.12, 0, 210, true); }
    private void sfxPress() { tone(150, 0.16, 0.24, 0, 80, false); }
    private void sfxRelease() { tone(240, 0.10, 0.14, 0, 160, false); }
    private void sfxGood() { tone(660, 0.12, 0.15, 0, 0, false); tone(880, 0.16, 0.15, 0.1, 0, false); }
    private void sfxSolved() {
        tone(523, 0.18, 0.17, 0, 0, false);
        tone(659, 0.18, 0.17, 0.1, 0, false);
        tone(784, 0.22, 0.17, 0.2, 0, false);
    }
    private void sfxStrike() { tone(185, 0.32, 0.16, 0, 0, true); tone(175, 0.32, 0.14, 0.02, 0, true); }
    private void sfxTick() { tone(1150, 0.045, 0.07, 0, 0, true); }
    private void sfxSurprise() { tone(392, 0.14, 0.16, 0, 0, false); tone(311, 0.2, 0.16, 0.13, 0, false); }
    private void sfxBlackout() { tone(600, 0.35, 0.14, 0, 90, false); }
    private void sfxExplosion() { noise(1.3, 0.55); tone(90, 1.1, 0.42, 0, 34, false); }
    private void sfxWin() {
        int[] f = {523, 659, 784, 1046, 784, 1046, 1318};
        for (int i = 0; i < f.length; i++) tone(f[i], 0.34, 0.18, i * 0.13, 0, false);
    }
    private void sfxHeartbeat(double intensity) {
        tone(58, 0.14, 0.20 + 0.18 * intensity, 0, 44, false);
        tone(52, 0.12, 0.14 + 0.14 * intensity, 0.16, 40, false);
    }
    private void sfxAlarmPulse() { tone(1568, 0.10, 0.13, 0, 0, true); }
    /** فلاش لوني خفيف على فيو واحد (غلطة/حل/انفجار) — مش أنيميشن شاشة كاملة. */
    private void flashOverlay(int argb, long ms) {
        if (dangerOverlay == null || setReduceFlash) return;
        final int token = ++flashToken;
        dangerOverlay.setBackgroundColor(argb);
        handler.postDelayed(() -> {
            if (token == flashToken) {
                flashToken = 0;
                dangerOverlay.setBackgroundColor(0x00000000);
            }
        }, ms);
    }

    // ------------------------------------------------------------ home

    private View scrHome() {
        LinearLayout col = vcol();
        col.setPadding(dp(18), dp(8), dp(18), dp(14));

        BombView bomb = new BombView(this);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(104), dp(96));
        blp.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(bomb, blp);
        col.addView(titleText(34), matchWrap(0, 0));

        // كمّل الحملة: زرار أصفر كبير وسطر التقدم الحقيقي جواه
        LinearLayout cont = vcol();
        cont.setGravity(Gravity.CENTER);
        cont.setPadding(dp(16), dp(11), dp(16), dp(11));
        cont.setBackground(rippleBg(gradientBg(0xFFFFE066, 0xFFF5A800, 22, 0xFFB97E00),
                22, 0x33090B0E));
        cont.setElevation(dp(14));
        LinearLayout contTitle = hrow();
        contTitle.setGravity(Gravity.CENTER);
        TextView ct = text("كمّل الحملة", 27, BG, tBold);
        ct.setIncludeFontPadding(true);
        contTitle.addView(ct);
        ImageView play = icon(R.drawable.ic_play, 26, BG);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(dp(26), dp(26));
        plp.setMarginStart(dp(8));
        contTitle.addView(play, plp);
        cont.addView(contTitle);
        TextView contSub = text("المرحلة " + GameLogic.ar(unlockedStage()) + " من "
                + GameLogic.ar(GameLogic.CAMPAIGN_STAGES) + " · "
                + GameLogic.ar(totalStars()) + " نجمة", 15.5f, 0xFF5C4300, tMed);
        contSub.setGravity(Gravity.CENTER);
        cont.addView(contSub, matchWrap(2, 0));
        pressable(cont, () -> startCampaignStage(unlockedStage()));
        col.addView(cont, matchWrap(12, 0));

        col.addView(levelControl("home"), matchWrap(12, 0));

        // كارت اللاعب
        LinearLayout pcard = hrow();
        pcard.setGravity(Gravity.CENTER_VERTICAL);
        pcard.setPadding(dp(16), dp(12), dp(16), dp(12));
        pcard.setBackground(cardGradient());
        pcard.setElevation(dp(6));
        String name = playerName();
        pcard.addView(avatarCircle(YELLOW, 54, name.isEmpty() ? R.drawable.ic_users : 0, name));
        LinearLayout texts = vcol();
        texts.addView(text("اسم اللاعب", 14, FAINT, tReg));
        EditText nameInput = new EditText(this);
        nameInput.setHint("اسمك");
        nameInput.setText(name);
        nameInput.setTextSize(21);
        nameInput.setTextColor(TEXT);
        nameInput.setHintTextColor(FAINT);
        nameInput.setTypeface(tBold);
        nameInput.setSingleLine(true);
        nameInput.setBackground(null);
        nameInput.setPadding(0, 0, 0, 0);
        nameInput.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        nameInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                prefs.edit().putString("name", s.toString().trim()).apply();
            }
        });
        texts.addView(nameInput);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(dp(12));
        pcard.addView(texts, tlp);
        pcard.addView(tag("مرحلة " + GameLogic.ar(unlockedStage()), YELLOW, 0xFF3A2E05));
        col.addView(pcard, matchWrap(14, 0));

        // الوضع الأساسي: تلفون واحد بيتلف بين الشلة، والروم موجود زي ما هو
        col.addView(text("هتلعبوا إزاي؟", 20, TEXT, tBold), matchWrap(16, 10));
        col.addView(equalRow(
                button("تلفون واحد", R.drawable.ic_phone, BTN_PRIMARY, 66,
                        () -> show("deviceChoice")),
                button("روم", R.drawable.ic_users, BTN_DARK, 66, () -> show("room"))),
                matchWrap(0, 0));
        col.addView(text("تلفون واحد: بيتلف بينكم وكل واحد يشوف دوره لوحده. "
                + "روم: كل لاعب على موبايله على نفس الواي فاي.",
                15, MUTED, tReg), matchWrap(10, 0));
        col.addView(equalRow(
                button("بلا نهاية", R.drawable.ic_infinity, BTN_DARK, 62, () -> {
                    makeSetup("endless", 0, 1, 1, 200, null, 3, true, "home");
                    setup.moduleCount = 3;
                    applyUserLevel(setup);
                    show("setup");
                }),
                button("مخصص", R.drawable.ic_sliders, BTN_DARK, 62, () -> {
                    cuReturn = "home";
                    show("custom");
                }),
                button("الأدوار", R.drawable.ic_mask, BTN_DARK, 62,
                        () -> show("roles"))), matchWrap(12, 0));
        col.addView(equalRow(
                button("إزاي تلعب؟", R.drawable.ic_question, BTN_DARK, 62, () -> show("how")),
                button("تدريب", R.drawable.ic_target2, BTN_DARK, 62, () -> show("train"))),
                matchWrap(12, 0));

        if (hasProgress()) {
            int lastStage = Math.max(1, unlockedStage() - (totalStars() > 0 ? 1 : 0));
            if (starsFor(unlockedStage()) > 0) lastStage = unlockedStage();
            final int ls = lastStage;
            LinearLayout last = hrow();
            last.setGravity(Gravity.CENTER_VERTICAL);
            last.setPadding(dp(16), dp(12), dp(16), dp(12));
            last.setBackground(cardGradient());
            last.setElevation(dp(6));
            last.addView(icon(R.drawable.ic_clock, 28, YELLOW),
                    new LinearLayout.LayoutParams(dp(28), dp(28)));
            LinearLayout lt = vcol();
            lt.addView(text("آخر مرة", 17, TEXT, tBold));
            lt.addView(text("المرحلة " + GameLogic.ar(ls) + " · "
                    + GameLogic.ar(starsFor(ls)) + " نجمة", 14.5f, MUTED, tReg));
            LinearLayout.LayoutParams ltlp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            ltlp.setMarginStart(dp(12));
            last.addView(lt, ltlp);
            last.addView(button("كمّل", 0, BTN_GHOST, 48,
                    () -> startCampaignStage(ls)));
            col.addView(last, matchWrap(12, 0));
        }
        return pageWithTabs("home", col);
    }

    /** جهاز واحد: حملة أو مخصص. */
    private View scrDeviceChoice() {
        LinearLayout col = vcol();
        col.setPadding(dp(18), dp(14), dp(18), dp(40));
        col.addView(screenHead("تلفون واحد", () -> show("home")));
        col.addView(text("التلفون بيتلف بينكم: الوصّاف بيتكلم، صاحب الدليل "
                + "بيشاور، والمنفّذ بينفّذ. بين كل دور شاشة قفل، ومحدش يشوف دور غيره.",
                16.5f, MUTED, tReg), matchWrap(8, 18));
        LinearLayout camp = card();
        camp.addView(text("الحملة", 24, TEXT, tBold));
        camp.addView(text("المرحلة " + GameLogic.ar(unlockedStage()) + " من "
                + GameLogic.ar(GameLogic.CAMPAIGN_STAGES) + " · "
                + GameLogic.ar(totalStars()) + " نجمة · صعوبة " + LEVEL_NAMES[setLevel],
                15.5f, MUTED, tReg), matchWrap(6, 14));
        camp.addView(button("كمّل الحملة", R.drawable.ic_play, BTN_PRIMARY, 62,
                () -> startCampaignStage(unlockedStage())));
        col.addView(camp, matchWrap(0, 14));
        LinearLayout cust = card();
        cust.addView(text("مخصص", 24, TEXT, tBold));
        cust.addView(text("اختار نوع اللغز ومكوناته والوقت والصعوبة وعدد اللاعبين.",
                15.5f, MUTED, tReg), matchWrap(6, 14));
        cust.addView(button("ركّب قنبلتك", R.drawable.ic_sliders, BTN_DARK, 62, () -> {
            cuReturn = "deviceChoice";
            show("custom");
        }));
        col.addView(cust);
        return pageNoTabs(col);
    }

    private void makeSetup(String mode, int stage, int level, int difficulty, int time,
                           List<String> modules, int maxStrikes, boolean surprises, String back) {
        setup = new Setup();
        setup.mode = mode;
        setup.stage = stage;
        setup.level = level;
        setup.difficulty = difficulty;
        setup.time = time;
        setup.modules = modules;
        setup.maxStrikes = maxStrikes;
        setup.surprises = surprises;
        setup.backScreen = back;
        setup.count = Math.min(6, Math.max(3, prefs.getInt("count", 3)));
        setup.names = new ArrayList<>(savedNames());
        while (setup.names.size() < 6) setup.names.add("");
        if (setup.names.get(0).isEmpty() && !playerName().isEmpty())
            setup.names.set(0, playerName());
        // جو مختلف كل جولة، ومش نفس جو الجولة اللي فاتت
        setup.scenarioIdx = GameLogic.nextScenarioIndex(prefs.getInt("scenarioIdx", -1));
    }

    private void startCampaignStage(int stage) {
        makeSetup("campaign", stage, 0, GameLogic.campaignPuzzleDifficulty(stage),
                GameLogic.campaignTime(stage), null,
                0 /* الغلطات بتتحسب من الموديولات */, true, "campaign");
        setup.moduleCount = GameLogic.campaignModules(stage);
        applyUserLevel(setup);
        show("setup");
    }

    // ------------------------------------------------------------ how / roles

    private int roleIcon(String role) {
        switch (role) {
            case "deaf": return R.drawable.ic_earoff;
            case "mute": case "mute2": return R.drawable.ic_mouthoff;
            case "blind": return R.drawable.ic_eyeoff;
            case "watch": return R.drawable.ic_clock;
            case "electric": return R.drawable.ic_bolt;
            case "key": return R.drawable.ic_key;
            case "witness": return R.drawable.ic_eye;
            default: return R.drawable.ic_mask;
        }
    }

    private int moduleIcon(String type) {
        switch (type) {
            case "wires": return R.drawable.ic_wire;
            case "calc": return R.drawable.ic_calc;
            case "direction": return R.drawable.ic_direction;
            case "colorslider": return R.drawable.ic_colorslider;
            case "sounds": return R.drawable.ic_sound;
            case "symbols": return R.drawable.ic_symbols;
            case "piano": return R.drawable.ic_piano;
            case "memory": return R.drawable.ic_memory;
            case "simon": return R.drawable.ic_simon;
            case "morse": return R.drawable.ic_morse;
            case "maze": return R.drawable.ic_maze;
            case "switches": return R.drawable.ic_switches;
            case "counter": return R.drawable.ic_counter;
            case "button": return R.drawable.ic_button;
            case "hotbuttons": return R.drawable.ic_hot;
            case "dial": return R.drawable.ic_dial;
            case "lock": return R.drawable.ic_lock;
            case "pressure": return R.drawable.ic_pressure;
            case "sliderkeep": return R.drawable.ic_sliders;
            case "alarm": return R.drawable.ic_alarm;
            case "balance": return R.drawable.ic_balance;
            default: return R.drawable.ic_bomb;
        }
    }

    private View roleRowCard(String role, String desc, String extraTag) {
        return roleRowCard(role, desc, extraTag, false);
    }

    private View roleRowCard(String role, String desc, String extraTag, boolean withBook) {
        LinearLayout c = hrow();
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setPadding(dp(18), dp(16), dp(18), dp(16));
        c.setBackground(cardGradient());
        c.setElevation(dp(6));
        c.addView(avatarCircle(GameLogic.ROLE_COLORS.get(role), 52, roleIcon(role), null));
        LinearLayout texts = vcol();
        LinearLayout titleRow = hrow();
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.addView(text(GameLogic.ROLE_NAMES.get(role), 21, TEXT, tBold));
        if (extraTag != null) {
            TextView t = tag(extraTag, RED, 0xFF2A1215);
            LinearLayout.LayoutParams tlp = wrapWrap();
            tlp.setMarginStart(dp(8));
            titleRow.addView(t, tlp);
        }
        texts.addView(titleRow);
        TextView d = text(desc, 16.5f, MUTED, tReg);
        d.setLineSpacing(0, 1.5f);
        texts.addView(d);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(dp(14));
        c.addView(texts, tlp);
        if (withBook) {
            View bookBtn = button("كتابه", R.drawable.ic_book, BTN_GHOST, 52,
                    () -> openBook(role, sampleBookModules(), screen, 0, true));
            LinearLayout.LayoutParams blp = wrapWrap();
            blp.setMarginStart(dp(10));
            c.addView(bookBtn, blp);
        }
        return c;
    }

    private View scrHow() {
        LinearLayout col = vcol();
        col.setPadding(dp(18), dp(14), dp(18), dp(40));
        col.addView(screenHead("إزاي تلعب؟", () -> show("home")));
        col.addView(text("من ٣ لـ٦ لاعبين قاعدين مع بعض على تلفون واحد، وكل واحد له دور", 16.5f, MUTED, tReg),
                matchWrap(8, 16));
        col.addView(roleRowCard("deaf", "بس هو اللي يتكلم، يوصف القنبلة ومش بيلمسها.", null, true),
                matchWrap(0, 12));
        col.addView(roleRowCard("mute", "معاه الدليل، يسمع ويشاور بإيده.", null, true), matchWrap(0, 12));
        col.addView(roleRowCard("blind", "ساكت، شاشته رمادي، وينفّذ بالإشارة.", null, true), matchWrap(0, 12));

        LinearLayout rules = card();
        rules.addView(text("قواعد مهمة", 20, YELLOW, tBold));
        String[] lines = {
                "الغلطات المسموحة على حسب اختيارات كل موديول (٣ أسلاك = غلطتين) وبتتحسب للقنبلة كلها كمان، والرقم باين في اللعب قبل ما تغلط. كل غلطة −١٥ ثانية و٥ ثواني صمت، ومن المرحلة ١٥ قص السلك الغلط يفجّر فورًا.",
                "كلام المنفّذ أو صاحب الدليل = غلطة، دوسوا «حد اتكلم».",
                "من مرحلة ١٠: الكل يشاور، محدش يتكلم.",
                "كل لاعب يشوف دوره بزرار «شوف دوري»، والساعة تبدأ مع دور المنفّذ بس.",
                "٢١ موديول: من الكابل والآلة الحاسبة لحد موديولات الفوضى اللي بتفضل تطالب بالانتباه.",
                "كل دور له كتابه الخاص: غلاف وفهرس وجداول بحث بتتولد كل جلسة وبتتقلّب زي الكتاب الحقيقي."
        };
        for (String line : lines) {
            TextView t = text("•  " + line, 16.5f, MUTED, tReg);
            t.setLineSpacing(0, 1.5f);
            rules.addView(t, matchWrap(8, 0));
        }
        col.addView(rules, matchWrap(0, 16));

        TextView extra = text("الأساسيين خمسة: الوصّاف وصاحب الدليل والمنفّذ وأبو ساعة والكهربجي. "
                + "المخرب اختياري بمفتاح ومقفول افتراضيًا. ولو ٦ والمخرب مقفول، السادس أخرس تاني والدليل متقسم بين الاتنين. "
                + "وكل جولة ليها جو مختلف: مترو، مستشفى، سفينة… "
                + "نفس الألغاز والقواعد، والشكل والكلام بيتغيروا. وآخر الجولة كل لاعب بياخد نجوم على سرعته ودقته وهو ماسك التلفون.",
                16.5f, MUTED, tReg);
        extra.setGravity(Gravity.CENTER);
        extra.setLineSpacing(0, 1.6f);
        col.addView(extra, matchWrap(0, 16));
        col.addView(button("شوف الأدوار كلها", R.drawable.ic_users, BTN_DARK, 60,
                () -> show("roles")), matchWrap(0, 12));
        col.addView(button("فهمت، يلا بينا", R.drawable.ic_check, BTN_PRIMARY, 64,
                () -> show("campaign")));
        return pageNoTabs(col);
    }

    private View scrRoles() {
        LinearLayout col = vcol();
        col.setPadding(dp(18), dp(14), dp(18), dp(40));
        col.addView(screenHead("الأدوار", () -> show("home")));
        TextView sub = text("أول ٣ أدوار في أي لعبة، وكل لاعب زيادة بيضيف دور.\nالأدوار بتتبدل كل مرحلة.",
                16.5f, MUTED, tReg);
        sub.setGravity(Gravity.CENTER);
        sub.setLineSpacing(0, 1.5f);
        col.addView(sub, matchWrap(8, 18));
        String[] order = {"deaf", "mute", "blind", "watch", "electric", "saboteur"};
        for (String role : order) {
            String extra = "saboteur".equals(role) ? "اختياري — مقفول افتراضيًا" : null;
            col.addView(roleRowCard(role,
                    GameLogic.ROLE_SEES.get(role) + ". " + GameLogic.ROLE_DOES.get(role) + ".",
                    extra, true),
                    matchWrap(0, 12));
        }
        col.addView(button("يلا نبدأ", R.drawable.ic_play, BTN_PRIMARY, 64,
                () -> show("campaign")), matchWrap(6, 0));
        return pageNoTabs(col);
    }

    // ------------------------------------------------------------ campaign

    private View scrCampaign() {
        int un = unlockedStage();
        LinearLayout col = vcol();
        col.setPadding(dp(18), dp(12), dp(18), dp(28));

        LinearLayout head = hrow();
        head.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout back = new FrameLayout(this);
        back.setBackground(rippleBg(cardGradient(), 14, 0x33FFC400));
        back.setElevation(dp(4));
        ImageView biv = icon(R.drawable.ic_back, 24, TEXT);
        FrameLayout.LayoutParams bilp = new FrameLayout.LayoutParams(dp(24), dp(24));
        bilp.gravity = Gravity.CENTER;
        back.addView(biv, bilp);
        pressable(back, () -> show("home"));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(48), dp(48));
        blp.setMarginEnd(dp(12));
        head.addView(back, blp);
        LinearLayout ht = vcol();
        TextView h = text("الحملة", 30, TEXT, tBold);
        h.setIncludeFontPadding(true);
        ht.addView(h);
        ht.addView(text("٣٠ مرحلة بتصعب تدريجيًا لحد صعوبة ٨", 14, MUTED, tReg));
        head.addView(ht, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(tag(GameLogic.ar(un) + " / " + GameLogic.ar(30), YELLOW, 0xFF3A2E05));
        col.addView(head);

        // progress bar
        FrameLayout barTrack = new FrameLayout(this);
        barTrack.setBackground(solidBg(0xFF2A333F, 999));
        View fill = new View(this);
        fill.setBackground(solidBg(YELLOW, 999));
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(0, dp(12));
        flp.gravity = Gravity.START;
        barTrack.addView(fill, flp);
        col.addView(barTrack, matchWrap(16, 16));
        barTrack.post(() -> {
            flp.width = (int) (barTrack.getWidth() * un / 30f);
            fill.setLayoutParams(flp);
        });

        // grid 5 x 6
        for (int rowIdx = 0; rowIdx < 6; rowIdx++) {
            LinearLayout row = hrow();
            for (int c = 0; c < 5; c++) {
                int stage = rowIdx * 5 + c + 1;
                View cell = stageCell(stage, un);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(58), 1f);
                if (c > 0) lp.setMarginStart(dp(10));
                row.addView(cell, lp);
            }
            col.addView(row, matchWrap(0, 8));
        }

        LinearLayout legend = hrow();
        legend.setGravity(Gravity.CENTER);
        legend.addView(legendItem(GREEN, "خلصت"));
        legend.addView(legendItem(YELLOW, "دلوقتي"));
        legend.addView(legendItem(0xFF2A333F, "مقفولة"));
        LinearLayout bossItem = hrow();
        bossItem.setGravity(Gravity.CENTER_VERTICAL);
        bossItem.addView(icon(R.drawable.ic_bolt, 16, RED),
                new LinearLayout.LayoutParams(dp(16), dp(16)));
        TextView bt = text(" بوس", 14.5f, RED, tMed);
        bossItem.addView(bt);
        LinearLayout.LayoutParams blp2 = wrapWrap();
        blp2.setMarginStart(dp(16));
        legend.addView(bossItem, blp2);
        col.addView(legend, matchWrap(6, 18));

        int d = GameLogic.campaignDifficulty(un);
        LinearLayout info = hrow();
        info.setGravity(Gravity.CENTER_VERTICAL);
        info.setPadding(dp(20), dp(16), dp(20), dp(16));
        info.setBackground(cardGradient());
        info.setElevation(dp(6));
        info.addView(icon(R.drawable.ic_target, 32, YELLOW),
                new LinearLayout.LayoutParams(dp(32), dp(32)));
        LinearLayout it = vcol();
        it.addView(text("المرحلة " + GameLogic.ar(un) + (GameLogic.isBoss(un) ? " — بوس" : ""),
                21, TEXT, tBold));
        it.addView(text("صعوبة " + GameLogic.ar(d) + " · "
                + GameLogic.ar(GameLogic.campaignModules(un)) + " موديول · "
                + GameLogic.ar(GameLogic.campaignTime(un)) + " ثانية · "
                + "غلطات على حسب الموديولات · مستوى "
                + LEVEL_NAMES[setLevel],
                15.5f, MUTED, tReg));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ilp.setMarginStart(dp(14));
        info.addView(it, ilp);
        col.addView(info);
        col.addView(button("العب المرحلة " + GameLogic.ar(un), R.drawable.ic_play,
                BTN_PRIMARY, 64, () -> startCampaignStage(un)), matchWrap(14, 0));
        return pageWithTabs("campaign", col);
    }

    private View legendItem(int color, String label) {
        LinearLayout item = hrow();
        item.setGravity(Gravity.CENTER_VERTICAL);
        View dot = new View(this);
        dot.setBackground(solidBg(color, 4));
        item.addView(dot, new LinearLayout.LayoutParams(dp(14), dp(14)));
        TextView t = text(" " + label, 14.5f, MUTED, tMed);
        item.addView(t);
        LinearLayout.LayoutParams lp = wrapWrap();
        lp.setMarginStart(dp(16));
        item.setLayoutParams(lp);
        return item;
    }

    private View stageCell(int stage, int unlocked) {
        boolean locked = stage > unlocked;
        int stars = starsFor(stage);
        boolean boss = GameLogic.isBoss(stage);
        LinearLayout cell = vcol();
        cell.setGravity(Gravity.CENTER);
        cell.setElevation(dp(4));
        GradientDrawable bg;
        int fg;
        if (locked) {
            bg = gradientBg(0xFF141A21, 0xFF10141A, 16, CARD_STROKE);
            fg = FAINT;
        } else if (stars > 0) {
            bg = gradientBg(0xFF1D4D2E, 0xFF12351F, 16, 0xFF2F7A4A);
            fg = TEXT;
        } else {
            bg = gradientBg(YELLOW_LIGHT, YELLOW, 16, 0);
            fg = BG;
        }
        cell.setBackground(rippleBg(bg, 16, 0x33FFC400));
        if (locked) {
            cell.addView(icon(boss ? R.drawable.ic_bolt : R.drawable.ic_lock, 18,
                    boss ? RED : FAINT), new LinearLayout.LayoutParams(dp(18), dp(18)));
            TextView n = text(GameLogic.ar(stage), 16, fg, tBold);
            n.setGravity(Gravity.CENTER);
            cell.addView(n, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        } else {
            LinearLayout top = hrow();
            top.setGravity(Gravity.CENTER);
            TextView n = text(GameLogic.ar(stage), 22, fg, tBold);
            n.setIncludeFontPadding(true);
            top.addView(n);
            if (boss) {
                ImageView b = icon(R.drawable.ic_bolt, 16, RED);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(16), dp(16));
                blp.setMarginStart(dp(4));
                top.addView(b, blp);
            }
            cell.addView(top);
            if (stars > 0) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < stars; i++) sb.append("★");
                TextView st = text(sb.toString(), 13, YELLOW, tBold);
                st.setIncludeFontPadding(true);
                cell.addView(st);
            }
            pressable(cell, () -> startCampaignStage(stage));
        }
        return cell;
    }

    // ------------------------------------------------------------ custom

    private void applyPreset(String preset) {
        cuPreset = preset;
        cuModules.clear();
        switch (preset) {
            case "bombWires":
                cuModules.addAll(Arrays.asList("wires", "calc", "symbols", "switches", "button"));
                break;
            case "bombOnly":
                cuModules.addAll(Arrays.asList("button", "hotbuttons", "dial", "lock", "counter"));
                break;
            case "wiresOnly":
                cuModules.addAll(Arrays.asList("wires", "colorslider", "switches", "maze"));
                break;
            case "numbers":
                cuModules.addAll(Arrays.asList("calc", "counter", "lock", "morse"));
                break;
            default:
                cuModules.addAll(Arrays.asList("wires", "calc", "symbols"));
        }
    }

    private View scrCustom() {
        LinearLayout col = vcol();
        col.setPadding(dp(18), dp(14), dp(18), dp(40));
        col.addView(screenHead("لعبة مخصصة", () -> show(cuReturn)));
        col.addView(text("ركّب القنبلة على مزاجك: نوع اللغز ومكوناته والوقت والصعوبة.",
                16.5f, MUTED, tReg), matchWrap(8, 18));

        col.addView(text("نوع اللغز", 22, TEXT, tBold), matchWrap(0, 12));
        FlowLayout presetRow = wrapChips();
        String[][] presets = {
                {"bombWires", "قنبلة مع أسلاك"}, {"bombOnly", "قنبلة بس"},
                {"wiresOnly", "أسلاك"}, {"numbers", "أرقام"}, {"free", "اختيار حر"}};
        for (String[] p : presets) {
            presetRow.addView(chipCell(chip(p[1], R.drawable.ic_bomb,
                    p[0].equals(cuPreset), () -> {
                        if (!"free".equals(p[0])) applyPreset(p[0]);
                        else cuPreset = "free";
                        show("custom");
                    })));
        }
        col.addView(presetRow);

        col.addView(text("المكونات", 22, TEXT, tBold), matchWrap(14, 4));
        col.addView(text("اختار من ١ لـ٨ موديولات. الفوضى بتفضل تطالب بالانتباه لحد آخر لحظة.",
                14.5f, MUTED, tReg), matchWrap(0, 12));
        for (int tier = 0; tier <= 4; tier++) {
            col.addView(text(Modules62.tierName(tier), 16, YELLOW, tBold), matchWrap(6, 8));
            FlowLayout modRow = wrapChips();
            for (String type : GameLogic.MODULE_ORDER) {
                if (Modules62.tierOf(type) != tier) continue;
                modRow.addView(chipCell(chip(GameLogic.MODULE_NAMES.get(type), moduleIcon(type),
                        cuModules.contains(type), () -> {
                            cuPreset = "free";
                            if (cuModules.contains(type)) {
                                if (cuModules.size() > 1) cuModules.remove(type);
                                else toast("لازم موديول واحد على الأقل");
                            } else if (cuModules.size() >= 8) {
                                toast("٨ موديولات كفاية على قنبلة واحدة");
                            } else cuModules.add(type);
                            show("custom");
                        })));
            }
            col.addView(modRow);
        }

        col.addView(text("الوقت", 22, TEXT, tBold), matchWrap(16, 12));
        FlowLayout timeRow = wrapChips();
        for (int t : new int[]{90, 150, 210, 300, 420, 600}) {
            timeRow.addView(chipCell(chip(GameLogic.ar(t) + " ثانية", 0,
                    cuTime == t, () -> { cuTime = t; show("custom"); })));
        }
        col.addView(timeRow);

        col.addView(text("صعوبة الألغاز", 22, TEXT, tBold), matchWrap(16, 12));
        FlowLayout diffRow = wrapChips();
        for (int d = 1; d <= 8; d++) {
            final int dd = d;
            diffRow.addView(chipCell(chip(GameLogic.ar(d), 0, cuDifficulty == d,
                    () -> { cuDifficulty = dd; show("custom"); })));
        }
        col.addView(diffRow);
        col.addView(levelControl("custom"), matchWrap(14, 0));

        col.addView(text("جو الجولة", 22, TEXT, tBold), matchWrap(16, 12));
        FlowLayout scRow = wrapChips();
        scRow.addView(chipCell(chip("أوتوماتيك", R.drawable.ic_swap, cuScenario < 0, () -> {
            cuScenario = -1;
            show("custom");
        })));
        for (int i = 0; i < GameLogic.SCENARIOS.length; i++) {
            final int si = i;
            GameLogic.Scenario sc = GameLogic.SCENARIOS[i];
            scRow.addView(chipCell(chip(sc.name, R.drawable.ic_bomb, cuScenario == i, () -> {
                cuScenario = si;
                show("custom");
            })));
        }
        col.addView(scRow);
        GameLogic.Scenario picked = cuScenario >= 0 ? GameLogic.scenarioAt(cuScenario) : null;
        col.addView(text(picked == null
                        ? "الجو بيتغيّر كل جولة لوحده، ومش بيتكرر ورا بعضه."
                        : picked.place + " — " + picked.intro,
                14.5f, MUTED, tReg), matchWrap(0, 4));

        LinearLayout strikesCard = card();
        LinearLayout sr = hrow();
        sr.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout st = vcol();
        st.addView(text("الغلطات المسموحة", 20, TEXT, tBold));
        st.addView(text("بتتحسب من اختيارات كل موديول وصعوبتك (٣ أسلاك = غلطتين)، "
                + "وبتبان في اللعب على القنبلة وكل موديول قبل أول غلطة. "
                + "تجاوز مسموح الموديول أو القنبلة يفجّر.", 14.5f, MUTED, tReg));
        sr.addView(st, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        strikesCard.addView(sr);
        col.addView(strikesCard, matchWrap(14, 14));

        LinearLayout surCard = card();
        surCard.setPadding(dp(20), dp(4), dp(20), dp(4));
        surCard.addView(toggleRow("المفاجآت", "نور يقطع واهتزاز وعكس ألوان وإخفاء معلومات",
                R.drawable.ic_bolt, cuSurprises, () -> { cuSurprises = !cuSurprises; show("custom"); }));
        col.addView(surCard);

        col.addView(button("ابدأ القنبلة", R.drawable.ic_play, BTN_PRIMARY, 64, () -> {
            makeSetup("custom", 0, 0, cuDifficulty, cuTime,
                    new ArrayList<>(cuModules), cuStrikes, cuSurprises, "custom");
            if (cuScenario >= 0) setup.scenarioIdx = cuScenario; // ٦.٨: الجو المختار بإيد الفريق
            applyUserLevel(setup);
            show("setup");
        }), matchWrap(20, 0));
        return pageNoTabs(col);
    }

    private FlowLayout wrapChips() {
        return new FlowLayout(this);
    }

    private View chipCell(View chip) {
        // بيتحط في wrapChips: بنجمعهم في صفوف ٣
        ViewGroup.MarginLayoutParams lp = new ViewGroup.MarginLayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(dp(10));
        lp.bottomMargin = dp(10);
        chip.setLayoutParams(lp);
        return chip;
    }

    // ------------------------------------------------------------ setup players

    private String setupSummary(Setup s) {
        String base;
        if ("campaign".equals(s.mode))
            base = "المرحلة " + GameLogic.ar(s.stage)
                    + (GameLogic.isBoss(s.stage) ? " — بوس" : "");
        else if ("endless".equals(s.mode))
            base = "بلا نهاية · مستوى " + GameLogic.ar(s.level);
        else
            base = "مخصص";
        int mods = s.modules != null && !s.modules.isEmpty() ? s.modules.size()
                : s.moduleCount > 0 ? s.moduleCount : GameLogic.moduleCountFor(s.difficulty);
        return base + " · " + GameLogic.scenarioAt(s.scenarioIdx).name
                + " · " + LEVEL_NAMES[s.userLevel]
                + " · " + GameLogic.ar(mods) + " موديول · "
                + GameLogic.ar(s.time) + " ثانية"
                + (s.surprises ? " · مفاجآت" : " · من غير مفاجآت");
    }


    /** كارت جو الجولة في شاشة اللاعبين: سيناريو مختلف كل جولة، نفس الميكانيكا. */
    private View scenarioCard(Setup setup) {
        GameLogic.Scenario sc = GameLogic.scenarioAt(setup.scenarioIdx);
        LinearLayout c = card();
        GradientDrawable bg = cardGradient();
        bg.setStroke(Math.max(1, dp(2)), (sc.accent & 0x00FFFFFF) | 0x99000000);
        c.setBackground(bg);
        LinearLayout head = hrow();
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(icon(R.drawable.ic_bomb, 30, sc.accent),
                new LinearLayout.LayoutParams(dp(30), dp(30)));
        LinearLayout texts = vcol();
        texts.addView(text("جو الجولة: " + sc.name, 20, TEXT, tBold));
        texts.addView(text(sc.place, 14.5f, MUTED, tReg));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(dp(12));
        head.addView(texts, tlp);
        c.addView(head, matchWrap(0, 10));
        TextView intro = text(sc.intro, 16, MUTED, tReg);
        intro.setLineSpacing(0, 1.5f);
        c.addView(intro, matchWrap(0, 12));
        c.addView(button("غيّر الجو", R.drawable.ic_swap, BTN_GHOST, 52, () -> {
            setup.scenarioIdx = GameLogic.nextScenarioIndex(setup.scenarioIdx);
            show("setup");
        }));
        return c;
    }

    /** شريط جو صغير فوق شاشة اللعب/القفل — الجو باين طول الجولة. */
    private View scenarioStrip(Game g) {
        GameLogic.Scenario sc = GameLogic.scenarioAt(g.scenarioIdx);
        LinearLayout row = hrow();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(9), dp(14), dp(9));
        GradientDrawable bg = solidBg(0xFF151A20, 14);
        bg.setStroke(Math.max(1, dp(1)), (sc.accent & 0x00FFFFFF) | 0x73000000);
        row.setBackground(bg);
        row.addView(icon(R.drawable.ic_bomb, 22, sc.accent),
                new LinearLayout.LayoutParams(dp(22), dp(22)));
        TextView t = text(sc.name + " · " + sc.place, 15.5f, TEXT, tMed);
        t.setIncludeFontPadding(true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(dp(10));
        row.addView(t, tlp);
        return row;
    }

    // ------------------------------------------------------------ holder tracking (6.6)
    private Player holderPlayer(Game g) {
        if (g == null || g.holderId == null) return null;
        for (Player pl : g.players) if (g.holderId.equals(pl.id)) return pl;
        return null;
    }

    /** يقفل حساب اللي كان ماسك التلفون لحد دلوقتي. */
    private void flushHolder(Game g) {
        Player h = holderPlayer(g);
        if (h != null && g.holderSinceMs > 0)
            h.holdMs += Math.max(0, System.currentTimeMillis() - g.holderSinceMs);
        g.holderSinceMs = 0;
    }

    /** لاعب فتح دوره وبقى هو اللي ماسك التلفون من اللحظة دي. */
    private void setHolder(Game g, Player player) {
        if (g == null || player == null) return;
        if (player.id.equals(g.holderId) && g.holderSinceMs > 0) return;
        flushHolder(g);
        g.holderId = player.id;
        g.holderSinceMs = System.currentTimeMillis();
        player.opens++;
    }

    /** التلفون اتقفل/اتسلّم: محدش ماسكه لحد ما اللي بعده يفتح دوره. */
    private void clearHolder(Game g) {
        if (g == null) return;
        flushHolder(g);
        g.holderId = null;
    }

    /** تقييم آخر الجولة: نجوم كل لاعب على سرعته ودقته وهو ماسك التلفون. */
    private View playerRatingsCard(Game g) {
        flushHolder(g);
        long totalHold = 0;
        for (Player pl : g.players) totalHold += pl.holdMs;
        long fair = g.players.isEmpty() ? 0 : totalHold / g.players.size();
        List<Player> sorted = new ArrayList<>(g.players);
        sorted.sort((a, b) -> {
            int sa = GameLogic.playerStars(a.holdMs, a.holdStrikes, a.goodActions, g.won, fair);
            int sb = GameLogic.playerStars(b.holdMs, b.holdStrikes, b.goodActions, g.won, fair);
            if (sa != sb) return Integer.compare(sb, sa);
            if (a.holdStrikes != b.holdStrikes)
                return Integer.compare(a.holdStrikes, b.holdStrikes);
            return Long.compare(a.holdMs, b.holdMs);
        });
        LinearLayout c = card();
        c.addView(text("نجوم اللاعبين", 21, TEXT, tBold), matchWrap(0, 6));
        TextView how = text("النجوم على الدقة والسرعة وانت ماسك التلفون: "
                + "الوقت والغلطات اتحسبوا على صاحب الدور من لحظة ما فتحه.",
                14.5f, MUTED, tReg);
        how.setLineSpacing(0, 1.45f);
        c.addView(how, matchWrap(0, 12));
        for (Player pl : sorted) {
            int stars = GameLogic.playerStars(pl.holdMs, pl.holdStrikes,
                    pl.goodActions, g.won, fair);
            LinearLayout row = hrow();
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(8), 0, dp(8));
            row.addView(avatarCircle(GameLogic.ROLE_COLORS.get(pl.role), 46,
                    roleIcon(pl.role), null));
            LinearLayout texts = vcol();
            texts.addView(text(pl.name + " — " + GameLogic.ROLE_NAMES.get(pl.role),
                    17, TEXT, tBold));
            texts.addView(text("مسك التلفون " + GameLogic.ar(Math.round(pl.holdMs / 1000.0))
                    + " ثانية · غلطات " + GameLogic.ar(pl.holdStrikes)
                    + " · حركات صح " + GameLogic.ar(pl.goodActions), 14.5f, MUTED, tReg));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tlp.setMarginStart(dp(12));
            row.addView(texts, tlp);
            TextView starView = new TextView(this);
            SpannableString ss = new SpannableString("★★★");
            ss.setSpan(new ForegroundColorSpan(YELLOW), 0, stars,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            ss.setSpan(new ForegroundColorSpan(0xFF39434F), stars, 3,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            starView.setText(ss);
            starView.setTextSize(24);
            starView.setTypeface(tBold);
            starView.setIncludeFontPadding(true);
            row.addView(starView);
            c.addView(row);
        }
        return c;
    }

    private View scrSetup() {
        if (setup == null) return scrHome();
        LinearLayout col = vcol();
        // 6.9: البادينج تحت أكبر من الزرار الثابت، عشان آخر حاجة تتسحب وتظهر كاملة
        col.setPadding(dp(18), dp(14), dp(18), dp(110));
        col.addView(screenHead("اللاعبين", () -> show(setup.backScreen)));
        col.addView(banner(setupSummary(setup), 0), matchWrap(16, 14));

        LinearLayout countCard = card();
        LinearLayout cr = hrow();
        cr.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout ct = vcol();
        ct.addView(text("عدد اللاعبين", 19, TEXT, tBold));
        cr.addView(ct, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        cr.addView(stepper(setup.count,
                () -> { setup.count = Math.max(3, setup.count - 1); show("setup"); },
                () -> { setup.count = Math.min(6, setup.count + 1); show("setup"); }));
        countCard.addView(cr);
        TextView countNote = text("من ٣ لـ٦، والموبايل بيتلف بينكم.",
                14, MUTED, tReg);
        countNote.setLineSpacing(0, 1.4f);
        countCard.addView(countNote, matchWrap(0, 6));
        // 6.9: صفّين اتنين اتنين بدل ما الأدوار تتزنق في ٣ صفوف وتتقص عند زرار البدء
        List<String> roles = GameLogic.rolesForCount(setup.count, setSaboteur);
        LinearLayout rolesGrid = vcol();
        for (int r = 0; r < roles.size(); r += 2) {
            LinearLayout row = hrow();
            for (int c = 0; c < 2; c++) {
                int idx = r + c;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (c > 0) lp.setMarginStart(dp(10));
                if (idx < roles.size()) {
                    String role = roles.get(idx);
                    row.addView(chip(GameLogic.ROLE_NAMES.get(role), roleIcon(role),
                            false, null), lp);
                } else {
                    row.addView(new View(this), lp);
                }
            }
            rolesGrid.addView(row, matchWrap(0, 10));
        }
        countCard.addView(rolesGrid, matchWrap(10, 0));
        col.addView(countCard, matchWrap(0, 16));
        // تخصيص اللعبة: كل اختيار بيتحفظ ويرجع زي ما هو
        LinearLayout cuCard = card();
        cuCard.addView(text("تخصيص اللعبة", 20, TEXT, tBold), matchWrap(0, 4));
        cuCard.addView(text("كل تعديل بيتحفظ على الجهاز.", 14, MUTED, tReg), matchWrap(0, 12));
        cuCard.addView(text("شرح الدليل", 16, TEXT, tBold), matchWrap(0, 8));
        cuCard.addView(segRow(new String[]{"حسب الصعوبة", "مبسط", "متوسط", "بدون تلميحات"},
                setGuide, v -> { setGuide = v; saveSettings(); show("settings"); }));
        cuCard.addView(text("الوقت", 16, TEXT, tBold), matchWrap(14, 8));
        cuCard.addView(segRow(new String[]{"أقل ٢٥٪", "عادي", "أكتر ٢٥٪", "أكتر ٥٠٪"},
                setTimePct == -25 ? 0 : setTimePct == 25 ? 2 : setTimePct == 50 ? 3 : 1,
                v -> { setTimePct = new int[]{-25, 0, 25, 50}[v]; saveSettings(); show("settings"); }));
        cuCard.addView(text("الغلطات المسموحة", 16, TEXT, tBold), matchWrap(14, 8));
        cuCard.addView(segRow(new String[]{"أقل بواحدة", "عادي", "أكتر بواحدة"},
                setStrikeAdj + 1,
                v -> { setStrikeAdj = v - 1; saveSettings(); show("settings"); }));
        cuCard.addView(text("في حدود اختيارات كل موديول دايمًا (٣ أسلاك = غلطتين بالكتير).",
                14, MUTED, tReg), matchWrap(8, 0));
        cuCard.addView(text("عدد اللاعبين", 16, TEXT, tBold), matchWrap(14, 8));
        cuCard.addView(segRow(new String[]{"٣", "٤", "٥", "٦"},
                Math.min(6, Math.max(3, prefs.getInt("count", 3))) - 3,
                v -> { prefs.edit().putInt("count", v + 3).apply(); show("settings"); }));
        cuCard.addView(text("الموديولات اللي تلعبوا بيها", 16, TEXT, tBold), matchWrap(14, 4));
        cuCard.addView(text("علّم على اللي عايزه. واحد بس؟ الجولة كلها منه.",
                14, MUTED, tReg), matchWrap(0, 10));
        FlowLayout modPick = wrapChips();
        for (String type : GameLogic.MODULE_ORDER) {
            modPick.addView(chipCell(chip(GameLogic.MODULE_NAMES.get(type), moduleIcon(type),
                    setModules.contains(type), () -> {
                        if (setModules.contains(type)) {
                            if (setModules.size() > 1) setModules.remove(type);
                            else toast("لازم موديول واحد على الأقل");
                        } else setModules.add(type);
                        saveSettings(); show("settings");
                    })));
        }
        cuCard.addView(modPick);
        col.addView(cuCard, matchWrap(0, 14));

        LinearLayout sabCard = card();
        sabCard.setPadding(dp(20), dp(4), dp(20), dp(4));
        sabCard.addView(toggleRow("المخرب (خاين اختياري)",
                setup.count < 4 ? "محتاج ٤ لاعبين على الأقل، ومقفول افتراضيًا"
                        : "واحد منكم ضد الفريق سرًا، وآخر الجولة تصويت عليه",
                R.drawable.ic_mask, setSaboteur && setup.count >= 4, () -> {
                    if (setup.count < 4) { toast("المخرب محتاج ٤ لاعبين على الأقل"); return; }
                    setSaboteur = !setSaboteur; saveSettings(); show("setup");
                }));
        col.addView(sabCard, matchWrap(0, 16));
        col.addView(scenarioCard(setup), matchWrap(0, 16));

        for (int i = 0; i < setup.count; i++) {
            final int idx = i;
            col.addView(label("اللاعب " + GameLogic.ar(i + 1)));
            EditText et = field("الاسم", setup.names.get(i), false);
            et.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
                @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
                @Override public void afterTextChanged(Editable s) {
                    setup.names.set(idx, s.toString());
                }
            });
            col.addView(et, matchWrap(0, 14));
        }

        TextView note = text("الأدوار هتتوزع عشوائي وسرًا، وكل لاعب هيشوف دوره لوحده لما الموبايل يوصله.",
                14.5f, MUTED, tReg);
        note.setGravity(Gravity.CENTER);
        note.setLineSpacing(0, 1.5f);
        col.addView(note, matchWrap(2, 16));
        LinearLayout bottom = vcol();
        bottom.setPadding(dp(18), dp(8), dp(18), dp(14));
        bottom.setBackgroundColor(BG);
        bottom.addView(button("وزّع الأدوار وابدأ", R.drawable.ic_bomb, BTN_PRIMARY, 60,
                () -> startPassGame(false)));
        LinearLayout shell = vcol();
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(col);
        shell.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        shell.addView(bottom);
        return shell;
    }

    // ------------------------------------------------------------ settings

    private View scrSettings() {
        LinearLayout col = vcol();
        col.setPadding(dp(18), dp(14), dp(18), dp(40));
        col.addView(screenHead("الإعدادات", () -> show("home")));
        col.addView(text("ظبّط اللعبة على مزاجك", 16.5f, MUTED, tReg), matchWrap(8, 18));

        col.addView(levelControl("settings"), matchWrap(0, 14));

        LinearLayout c = card();
        c.setPadding(dp(20), dp(4), dp(20), dp(4));
        c.addView(toggleRow("المؤثرات الصوتية", "أسلاك ومفاتيح وعد تنازلي وانفجار",
                R.drawable.ic_sound, setSound, () -> { setSound = !setSound; saveSettings(); show("settings"); }));
        c.addView(divider());
        c.addView(toggleRow("الاهتزاز", "هزة عند اللمس وعند الغلطة",
                R.drawable.ic_vibrate, setVibrate, () -> { setVibrate = !setVibrate; saveSettings(); show("settings"); }));
        c.addView(divider());
        c.addView(toggleRow("المفاجآت", "من صعوبة ٣: نور يقطع، اهتزاز، عكس ألوان، إخفاء معلومات، تعطيل أزرار",
                R.drawable.ic_bolt, setSurprises, () -> { setSurprises = !setSurprises; saveSettings(); show("settings"); }));
        c.addView(divider());
        c.addView(toggleRow("تقليل الحركة", "من غير اهتزاز شاشة ولا انتقالات",
                R.drawable.ic_motion, setReduceMotion, () -> { setReduceMotion = !setReduceMotion; saveSettings(); show("settings"); }));
        c.addView(divider());
        c.addView(toggleRow("تقليل الوميض", "وميض أخف ونور ما يقطعش على الآخر",
                R.drawable.ic_flash, setReduceFlash, () -> { setReduceFlash = !setReduceFlash; saveSettings(); show("settings"); }));
        c.addView(divider());
        c.addView(toggleRow("رموز لعمى الألوان", "رمز على كل لون سلك ولون ذاكرة",
                R.drawable.ic_palette, setColorblind, () -> { setColorblind = !setColorblind; saveSettings(); show("settings"); }));
        col.addView(c, matchWrap(0, 14));

        LinearLayout volCard = card();
        volCard.addView(text("مستوى الصوت", 20, TEXT, tBold));
        LinearLayout vr = hrow();
        vr.setGravity(Gravity.CENTER_VERTICAL);
        vr.addView(icon(R.drawable.ic_mouthoff, 22, MUTED),
                new LinearLayout.LayoutParams(dp(22), dp(22)));
        SeekBar seek = new SeekBar(this);
        seek.setMax(100);
        seek.setProgress(Math.round(setVolume * 100));
        seek.setProgressTintList(ColorStateList.valueOf(YELLOW));
        seek.setThumbTintList(ColorStateList.valueOf(YELLOW));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                setVolume = p / 100f;
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) { saveSettings(); sfxGood(); }
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        slp.setMarginStart(dp(10));
        slp.setMarginEnd(dp(10));
        vr.addView(seek, slp);
        vr.addView(icon(R.drawable.ic_sound, 22, MUTED),
                new LinearLayout.LayoutParams(dp(22), dp(22)));
        volCard.addView(vr, matchWrap(8, 0));
        col.addView(volCard, matchWrap(0, 14));

        LinearLayout sabCard = card();
        sabCard.setPadding(dp(20), dp(4), dp(20), dp(4));
        sabCard.addView(toggleRow("المخرب (خاين اختياري)",
                "مقفول افتراضيًا ومش بيتوزع لوحده. لو فتحته، واحد من ٤–٦ هيبقى ضد الفريق سرًا وآخر الجولة تصويت عليه.",
                R.drawable.ic_mask, setSaboteur, () -> {
                    setSaboteur = !setSaboteur; saveSettings(); show("settings");
                }));
        col.addView(sabCard, matchWrap(0, 14));

        col.addView(button("تصفير التقدم والإحصائيات", R.drawable.ic_x, BTN_DANGER, 60, () -> {
            prefs.edit().remove("unlocked").apply();
            for (int s = 1; s <= 30; s++) prefs.edit().remove("stars_" + s).apply();
            stGames = stWins = stExplosions = stStrikes = stModules = stBest = stPoints = 0;
            stHistory.clear();
            saveStats();
            toast("اتصفّر التقدم والإحصائيات");
            show("settings");
        }), matchWrap(0, 14));
        TextView ver = text("قنبلة القرود · نسخة ٦.٦.٣ — أندرويد أصلي", 14, FAINT, tReg);
        ver.setGravity(Gravity.CENTER);
        col.addView(ver);
        return pageWithTabs("settings", col);
    }

    private interface SegPick { void pick(int v); }

    private View segRow(String[] labels, int sel, SegPick onPick) {
        LinearLayout row = hrow();
        row.setBackground(gradientBg(0xFF0D1116, 0xFF0D1116, 16, CARD_STROKE));
        row.setPadding(dp(5), dp(5), dp(5), dp(5));
        for (int i = 0; i < labels.length; i++) {
            final int v = i;
            View b = segBtn(labels[i], sel == i, () -> onPick.pick(v));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.setMarginStart(dp(6));
            row.addView(b, lp);
        }
        return row;
    }

    private View divider() {
        View d = new View(this);
        d.setBackgroundColor(0xFF232B34);
        d.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1))));
        return d;
    }

    private View segBtn(String label, boolean on, Runnable onClick) {
        LinearLayout b = hrow();
        b.setGravity(Gravity.CENTER);
        b.setMinimumHeight(dp(52));
        b.setPadding(dp(11), dp(8), dp(11), dp(8));
        GradientDrawable bg = on ? gradientBg(YELLOW_LIGHT, YELLOW, 14, 0)
                : gradientBg(0xFF232B34, 0xFF1A212A, 14, CARD_STROKE);
        b.setBackground(rippleBg(bg, 14, on ? 0x33090B0E : 0x33FFC400));
        TextView tv = text(label, 14, on ? BG : TEXT, tBold);
        tv.setIncludeFontPadding(true);
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        tv.setMaxLines(1);
        tv.setAutoSizeTextTypeUniformWithConfiguration(10, 14, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        b.addView(tv);
        pressable(b, onClick);
        return b;
    }

    // ------------------------------------------------------------ stats

    private View scrStats() {
        int rate = stGames > 0 ? Math.round(stWins * 100f / stGames) : 0;
        LinearLayout col = vcol();
        col.setPadding(dp(18), dp(14), dp(18), dp(40));
        col.addView(screenHead("الإحصائيات", () -> show("home")));
        col.addView(text("مشوارك مع القنابل لحد دلوقتي", 16.5f, MUTED, tReg), matchWrap(8, 18));

        col.addView(buttonRow(
                statCell(R.drawable.ic_check, GREEN, GameLogic.ar(stWins), "قنبلة اتفكت"),
                statCell(R.drawable.ic_bolt, RED, GameLogic.ar(stExplosions), "قنبلة انفجرت")),
                matchWrap(0, 12));
        col.addView(buttonRow(
                statCell(R.drawable.ic_clock, YELLOW, GameLogic.fmtClock(stBest * 1000L), "أحسن وقت متبقي"),
                statCell(R.drawable.ic_trophy, YELLOW, GameLogic.ar(stPoints), "مجموع النقاط")),
                matchWrap(0, 16));

        LinearLayout rateCard = card();
        LinearLayout rr = hrow();
        rr.addView(text("نسبة الفوز", 20, TEXT, tBold),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        rr.addView(text(GameLogic.ar(rate) + "٪", 22, GREEN, tBold));
        rateCard.addView(rr);
        FrameLayout track = new FrameLayout(this);
        track.setBackground(solidBg(0xFF2A333F, 999));
        View fill = new View(this);
        fill.setBackground(solidBg(GREEN, 999));
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(0, dp(13));
        flp.gravity = Gravity.START;
        track.addView(fill, flp);
        rateCard.addView(track, matchWrap(14, 0));
        track.post(() -> {
            flp.width = (int) (track.getWidth() * rate / 100f);
            fill.setLayoutParams(flp);
        });
        rateCard.addView(text(GameLogic.ar(stGames) + " قنبلة لعبتها · "
                + GameLogic.ar(stModules) + " موديول اتحل · " + GameLogic.ar(stStrikes) + " غلطة",
                15.5f, MUTED, tReg), matchWrap(12, 0));
        col.addView(rateCard);

        col.addView(text("آخر النتائج", 22, TEXT, tBold), matchWrap(22, 12));
        if (stHistory.isEmpty()) {
            col.addView(text("لسه مفيش نتائج، العب أول قنبلة.", 16, MUTED, tReg));
        } else {
            int shown = 0;
            for (String[] h : stHistory) {
                if (shown++ >= 4) break;
                boolean won = "1".equals(h[0]);
                LinearLayout row = hrow();
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(18), dp(14), dp(18), dp(14));
                row.setBackground(cardGradient());
                row.setElevation(dp(5));
                row.addView(tag(won ? "اتفكت" : "انفجرت",
                        won ? GREEN : RED, won ? 0xFF0E2417 : 0xFF2A1215));
                String where = "campaign".equals(h[1]) ? "مرحلة " + GameLogic.ar(h[2])
                        : "endless".equals(h[1]) ? "مستوى " + GameLogic.ar(h[2])
                        : "room".equals(h[1]) ? "روم" : "مخصص";
                TextView w = text(where, 17, TEXT, tMed);
                LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                wlp.setMarginStart(dp(12));
                row.addView(w, wlp);
                TextView clock = text(GameLogic.fmtClock(Long.parseLong(h[3])), 17, TEXT, tBold);
                clock.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
                row.addView(clock);
                col.addView(row, matchWrap(0, 12));
            }
        }
        return pageWithTabs("stats", col);
    }

    private View statCell(int iconRes, int color, String value, String labelText) {
        LinearLayout c = vcol();
        c.setGravity(Gravity.CENTER);
        c.setPadding(dp(14), dp(18), dp(14), dp(18));
        c.setBackground(cardGradient());
        c.setElevation(dp(6));
        c.addView(icon(iconRes, 32, color), new LinearLayout.LayoutParams(dp(32), dp(32)));
        TextView v = text(value, 30, TEXT, tBold);
        v.setIncludeFontPadding(true);
        v.setGravity(Gravity.CENTER);
        c.addView(v, matchWrap(8, 0));
        TextView k = text(labelText, 14.5f, MUTED, tReg);
        k.setGravity(Gravity.CENTER);
        c.addView(k);
        return c;
    }

    // ------------------------------------------------------------ module rendering

    private View ledDot(boolean lit, boolean green) {
        View v = new View(this);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(lit ? (green ? GREEN : YELLOW) : 0xFF2A333F);
        if (lit) g.setStroke(Math.max(1, dp(1)), green ? 0xFF14532D : 0xFF8A6D00);
        v.setBackground(g);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(16), dp(16)));
        return v;
    }

    private View progressDots(int total, int done) {
        LinearLayout row = hrow();
        row.setGravity(Gravity.CENTER);
        for (int i = 0; i < total; i++) {
            View d = ledDot(i < done, true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(14), dp(14));
            if (i > 0) lp.setMarginStart(dp(8));
            row.addView(d, lp);
        }
        return row;
    }

    /**
     * كارت الموديول (نسخة ١): الاسم يمين ولمبة حمرا شمال، مسامير في الأركان.
     * gray: المنفّذ. act: المنفّذ بينفّذ.
     */
    private View renderModule(GameLogic.Module m, boolean gray, boolean act,
                              boolean playback, boolean hasKey, boolean trainMode) {
        LinearLayout plate = card();
        plate.setPadding(dp(18), dp(16), dp(18), dp(18));
        LinearLayout head = hrow();
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = text(GameLogic.MODULE_NAMES.get(m.type)
                + (m.chaos ? " · فوضى" : ""), 23, TEXT, tBold);
        name.setIncludeFontPadding(true);
        head.addView(name, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (m.chaos && trainMode) {
            TextView st = tag(m.stable ? "مستقر" : "مش مستقر",
                    m.stable ? GREEN : RED, m.stable ? 0xFF0E2417 : 0xFF2A1215);
            LinearLayout.LayoutParams stlp = wrapWrap();
            stlp.setMarginEnd(dp(10));
            head.addView(st, stlp);
        }
        View lamp = new View(this);
        GradientDrawable lampBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{m.solved ? 0xFF86EFAC : 0xFFFF8A8A, m.solved ? GREEN : RED});
        lampBg.setShape(GradientDrawable.OVAL);
        lampBg.setStroke(Math.max(1, dp(1)), 0xFF0D1116);
        lamp.setBackground(lampBg);
        lamp.setElevation(dp(4));
        head.addView(lamp, new LinearLayout.LayoutParams(dp(18), dp(18)));
        plate.addView(head, matchWrap(0, 6));
        // المسموح باين قبل أول غلطة للكل (قاعدة معروفة)، والعدد الحي
        // لغير أبو ساعة ما يبانش لو أبو ساعة موجود — ده شغله هو.
        {
            Game gg = currentGame();
            int allowed = m.allowedStrikes > 0 ? m.allowedStrikes
                    : GameLogic.moduleAllowedStrikes(m, gg != null ? gg.userLevel : setLevel);
            String viewer = room != null ? room.myRole
                    : gg != null ? gg.currentPhase : null;
            boolean countVisible = trainMode || gg == null
                    || playerByRole(gg, "watch") == null || "watch".equals(viewer);
            TextView allow = text(countVisible && !trainMode
                            ? "غلطات الموديول: " + GameLogic.ar(m.strikes)
                              + " من " + GameLogic.ar(allowed) + " مسموحة"
                            : "غلطات الموديول المسموحة: " + GameLogic.ar(allowed),
                    14.5f, MUTED, tMed);
            allow.setIncludeFontPadding(true);
            plate.addView(allow, matchWrap(0, 12));
        }

        Game g = currentGame();
        if (g != null && System.currentTimeMillis() < g.hideInfoUntil && !trainMode) {
            TextView hidden = text("المعلومات اختفت شوية…", 20, MUTED, tBold);
            hidden.setGravity(Gravity.CENTER);
            plate.addView(hidden, matchWrap(26, 26));
            return plate;
        }
        if (m.solved) {
            LinearLayout done = vcol();
            done.setGravity(Gravity.CENTER);
            done.addView(icon(R.drawable.ic_check, 54, GREEN),
                    new LinearLayout.LayoutParams(dp(54), dp(54)));
            TextView t = text(GameLogic.MODULE_NAMES.get(m.type) + " اتحل", 26, TEXT, tBold);
            t.setGravity(Gravity.CENTER);
            done.addView(t, matchWrap(8, 0));
            plate.addView(done, matchWrap(20, 20));
            return plate;
        }

        switch (m.type) {
            case "wires": plate.addView(wiresView(m, gray, act)); break;
            case "button": plate.addView(bigButtonView(m, gray, act)); break;
            case "switches": plate.addView(switchesView(m, gray, act)); break;
            case "symbols": plate.addView(symbolsView(m, gray, act)); break;
            case "memory": plate.addView(memoryView(m, gray, act, playback)); break;
            case "counter": plate.addView(counterView(m, gray, act, hasKey, trainMode)); break;
            default: plate.addView(module62View(m, gray, act, playback)); break;
        }
        return plate;
    }

    /** سطر سلك: رقم واسم اللون يمين، والسلك الحقيقي ممتد شمال. */
    private View wireRow(GameLogic.Module m, int i, String colorKey, boolean gray,
                         boolean act, boolean selectable) {
        LinearLayout row = hrow();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), dp(4), dp(10), dp(4));
        boolean sel = selectable && m.selected == i && m.cutIndex != i;
        GradientDrawable bg = solidBg(sel ? 0xFF2A2408 : 0xFF0D1116, 14);
        bg.setStroke(Math.max(1, dp(1)), sel ? YELLOW : 0xFF1E2630);
        row.setBackground(rippleBg(bg, 14, 0x33FFC400));
        row.setElevation(dp(3));
        row.setMinimumHeight(dp(gray && act ? 68 : 54));

        TextView num = text(GameLogic.ar(i + 1), 16, TEXT, tBold);
        num.setGravity(Gravity.CENTER);
        num.setIncludeFontPadding(true);
        num.setBackground(solidBg(0xFF2A333F, 9));
        row.addView(num, new LinearLayout.LayoutParams(dp(30), dp(30)));

        if (!gray) {
            String nameText = (setColorblind ? GameLogic.WIRE_SYMS.get(colorKey) + " " : "")
                    + GameLogic.WIRE_NAMES.get(colorKey);
            TextView name = text(nameText, 17, TEXT, tMed);
            name.setIncludeFontPadding(true);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(dp(108),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            nlp.setMarginStart(dp(10));
            row.addView(name, nlp);
        }

        WireView wire = new WireView(this,
                gray ? GRAY_WIRE : GameLogic.WIRE_COLORS.get(colorKey),
                m.cutIndex == i, sel, i);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0,
                dp(gray && act ? 56 : 44), 1f);
        wlp.setMarginStart(dp(8));
        row.addView(wire, wlp);

        if (sel) {
            TextView t = tag("محدد", BG, YELLOW);
            LinearLayout.LayoutParams tlp = wrapWrap();
            tlp.setMarginStart(dp(8));
            row.addView(t, tlp);
        }
        if (act && selectable && m.cutIndex != i) {
            pressable(row, () -> {
                m.selected = i;
                sfxClick();
                vibrate(45);
                refreshPlay();
            });
        }
        return row;
    }

    private View wiresView(GameLogic.Module m, boolean gray, boolean act) {
        LinearLayout col = vcol();
        for (int i = 0; i < m.wires.size(); i++) {
            col.addView(wireRow(m, i, m.wires.get(i), gray, act, true),
                    matchWrap(0, i == m.wires.size() - 1 ? 0 : 8));
        }
        if (act) {
            View cutBtn = button(m.selected >= 0
                            ? "أكّد وقص السلك رقم " + GameLogic.ar(m.selected + 1)
                            : "حدد سلك الأول",
                    R.drawable.ic_wire, BTN_DANGER, 60, () -> {
                        if (m.selected < 0) { toast("حدد سلك الأول"); return; }
                        dispatchAction(m, GameLogic.Action.cut(m.selected));
                    });
            if (m.selected < 0) cutBtn.setAlpha(0.45f);
            col.addView(cutBtn, matchWrap(16, 0));
        } else if (!gray) {
            TextView note = text("لمسة تحدد السلك، والتأكيد قبل القص عند المنفّذ.",
                    14.5f, MUTED, tReg);
            note.setLineSpacing(0, 1.5f);
            col.addView(note, matchWrap(14, 0));
        }
        return col;
    }

    private long bigBtnDownAt;
    private Runnable pendingTap;
    private View bigButtonView(GameLogic.Module m, boolean gray, boolean act) {
        LinearLayout col = vcol();
        col.setGravity(Gravity.CENTER_HORIZONTAL);

        FrameLayout btn = new FrameLayout(this);
        int colr = gray ? 0xFF4A5563 : GameLogic.BUTTON_COLORS.get(m.color);
        GradientDrawable circle = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{lighten(colr), colr});
        circle.setShape(GradientDrawable.OVAL);
        circle.setStroke(dp(3), 0xFF0D1116);
        btn.setBackground(circle);
        btn.setElevation(dp(10));
        TextView word = text(gray ? "اضغط" : m.word, 34, Color.WHITE, tBold);
        word.setGravity(Gravity.CENTER);
        word.setIncludeFontPadding(true);
        word.setShadowLayer(dp(2), 0, dp(1), 0x66000000);
        FrameLayout.LayoutParams wlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wlp.gravity = Gravity.CENTER;
        btn.addView(word, wlp);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(196), dp(196));
        blp.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(btn, blp);

        if (act) {
            btn.setClickable(true);
            btn.setOnTouchListener((v, event) -> {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        bigBtnDownAt = System.currentTimeMillis();
                        v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(110).start();
                        sfxPress();
                        vibrate(30);
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        v.animate().scaleX(1f).scaleY(1f).setDuration(110).start();
                        sfxRelease();
                        double dur = (System.currentTimeMillis() - bigBtnDownAt) / 1000.0;
                        Game g = currentGame();
                        long remaining = g != null ? g.remainingMs : 60000;
                        if (dur >= 0.35) {
                            dispatchAction(m, GameLogic.Action.button("hold", dur,
                                    (int) (remaining / 1000) % 10));
                        } else if (pendingTap != null) {
                            handler.removeCallbacks(pendingTap);
                            pendingTap = null;
                            dispatchAction(m, GameLogic.Action.button("double", 0, -1));
                        } else {
                            pendingTap = () -> {
                                pendingTap = null;
                                dispatchAction(m, GameLogic.Action.button("tap", 0, -1));
                            };
                            handler.postDelayed(pendingTap, 650);
                        }
                        return true;
                    default:
                        return false;
                }
            });
            TextView note = text("ضغطة، ضغطتين، أو امسك وسيب — على حسب القاعدة",
                    14.5f, MUTED, tReg);
            note.setGravity(Gravity.CENTER);
            col.addView(note, matchWrap(16, 0));
        }
        return col;
    }

    private View switchesView(GameLogic.Module m, boolean gray, boolean act) {
        LinearLayout col = vcol();
        for (int r = 0; r < 2; r++) {
            LinearLayout row = hrow();
            for (int c = 0; c < 2; c++) {
                int i = r * 2 + c;
                LinearLayout cell = vcol();
                cell.setGravity(Gravity.CENTER);
                cell.setPadding(dp(10), dp(14), dp(10), dp(14));
                cell.setBackground(rippleBg(cardGradient(), 16, 0x33FFC400));
                cell.setElevation(dp(4));
                View lamp = new View(this);
                GradientDrawable lg = new GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        gray ? new int[]{0xFF8B96A3, GRAY_WIRE}
                                : new int[]{lighten(GameLogic.PAD_COLORS.get(m.strs[i])),
                                        GameLogic.PAD_COLORS.get(m.strs[i])});
                lg.setShape(GradientDrawable.OVAL);
                lg.setStroke(Math.max(1, dp(1)), 0xFF0D1116);
                lamp.setBackground(lg);
                lamp.setElevation(dp(4));
                cell.addView(lamp, new LinearLayout.LayoutParams(dp(22), dp(22)));
                if (!gray) {
                    TextView ln = text(GameLogic.PAD_NAMES.get(m.strs[i]), 14, MUTED, tMed);
                    ln.setGravity(Gravity.CENTER);
                    ln.setIncludeFontPadding(true);
                    cell.addView(ln, matchWrap(4, 0));
                }
                LeverView lever = new LeverView(this, m.levers[i]);
                LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(dp(48), dp(70));
                llp.topMargin = dp(8);
                llp.bottomMargin = dp(6);
                cell.addView(lever, llp);
                TextView num = text(GameLogic.ar(i + 1) + " · " + (m.levers[i] ? "فوق" : "تحت"),
                        17, TEXT, tBold);
                num.setIncludeFontPadding(true);
                cell.addView(num);
                if (act) {
                    final int idx = i;
                    pressable(cell, () -> {
                        sfxLever();
                        vibrate(40);
                        dispatchAction(m, GameLogic.Action.press(idx));
                    });
                }
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (c > 0) lp.setMarginStart(dp(12));
                row.addView(cell, lp);
            }
            col.addView(row, matchWrap(0, r == 0 ? 12 : 0));
        }
        if (act) col.addView(button("أكّد المفاتيح", R.drawable.ic_check, BTN_PRIMARY, 60,
                () -> dispatchAction(m, GameLogic.Action.press(99))), matchWrap(16, 0));
        else if (!gray) {
            TextView note = text("اوصف لون لمبة كل مفتاح واتجاهه دلوقتي.",
                    14.5f, MUTED, tReg);
            note.setGravity(Gravity.CENTER);
            col.addView(note, matchWrap(14, 0));
        }
        return col;
    }

    private View padCell(View content, int bgColor, boolean done, Runnable onClick) {
        FrameLayout cell = new FrameLayout(this);
        cell.setMinimumHeight(dp(96));
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{lighten(bgColor), bgColor});
        bg.setCornerRadius(dp(16));
        bg.setStroke(Math.max(1, dp(1)), done ? GREEN : 0xFF0D1116);
        cell.setBackground(rippleBg(bg, 16, 0x33FFFFFF));
        cell.setElevation(dp(5));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.gravity = Gravity.CENTER;
        cell.addView(content, clp);
        if (onClick != null) pressable(cell, onClick);
        return cell;
    }

    private View symbolsView(GameLogic.Module m, boolean gray, boolean act) {
        LinearLayout col = vcol();
        for (int r = 0; r < 2; r++) {
            LinearLayout row = hrow();
            for (int c = 0; c < 2; c++) {
                int i = r * 2 + c;
                String sym = m.display.get(i);
                boolean done = m.pressed.contains(sym);
                LinearLayout inner = vcol();
                inner.setGravity(Gravity.CENTER);
                TextView pos = text(GameLogic.ar(i + 1), 14, FAINT, tMed);
                pos.setGravity(Gravity.CENTER);
                pos.setIncludeFontPadding(true);
                inner.addView(pos);
                TextView s = text(gray ? "؟" : sym, 52, done ? GREEN : TEXT, tBold);
                s.setGravity(Gravity.CENTER);
                s.setIncludeFontPadding(true);
                inner.addView(s);
                View cell = padCell(inner, 0xFF1B222C, done,
                        act ? () -> dispatchAction(m, GameLogic.Action.pressSym(sym)) : null);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(118), 1f);
                if (c > 0) lp.setMarginStart(dp(12));
                row.addView(cell, lp);
            }
            col.addView(row, matchWrap(0, r == 0 ? 12 : 0));
        }
        col.addView(progressDots(4, m.progress), matchWrap(14, 0));
        return col;
    }

    private final Map<String, View> memPads = new HashMap<>();

    private View memoryView(GameLogic.Module m, boolean gray, boolean act, boolean playback) {
        LinearLayout col = vcol();
        TextView round = text("الجولة " + GameLogic.ar(Math.min(m.round + 1, m.rounds))
                + " من " + GameLogic.ar(m.rounds), 18, TEXT, tBold);
        round.setGravity(Gravity.CENTER);
        col.addView(round, matchWrap(0, 16));
        memPads.clear();
        for (int r = 0; r < 2; r++) {
            LinearLayout row = hrow();
            for (int c = 0; c < 2; c++) {
                int i = r * 2 + c;
                String colorKey = GameLogic.PAD_KEYS[i];
                View cell;
                if (gray) {
                    LinearLayout inner = vcol();
                    inner.setGravity(Gravity.CENTER);
                    TextView pos = text(GameLogic.ar(i + 1), 15, FAINT, tMed);
                    pos.setGravity(Gravity.CENTER);
                    pos.setIncludeFontPadding(true);
                    inner.addView(pos);
                    TextView p = text(GameLogic.PAD_POS[i], 15, MUTED, tMed);
                    p.setGravity(Gravity.CENTER);
                    inner.addView(p);
                    cell = padCell(inner, 0xFF232B34, false,
                            act ? () -> dispatchAction(m, GameLogic.Action.pressPad(colorKey)) : null);
                } else {
                    TextView sym = text(setColorblind ? GameLogic.PAD_SYMS.get(colorKey) : "",
                            34, 0x8C000000, tBold);
                    sym.setGravity(Gravity.CENTER);
                    sym.setIncludeFontPadding(true);
                    cell = padCell(sym, GameLogic.PAD_COLORS.get(colorKey), false,
                            act ? () -> dispatchAction(m, GameLogic.Action.pressPad(colorKey)) : null);
                    memPads.put(colorKey, cell);
                }
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(104), 1f);
                if (c > 0) lp.setMarginStart(dp(12));
                row.addView(cell, lp);
            }
            col.addView(row, matchWrap(0, r == 0 ? 12 : 0));
        }
        col.addView(progressDots(m.seqLen, m.entered.size()), matchWrap(16, 0));
        if (!gray && playback) {
            col.addView(button("شغّل الومضات", R.drawable.ic_play, BTN_PRIMARY, 58,
                    () -> playMemory(m)), matchWrap(18, 0));
        }
        return col;
    }

    private void playMemory(GameLogic.Module m) {
        if (playbackBusy || m.solved || m.round >= m.sequences.size()) return;
        playbackBusy = true;
        List<String> seq = m.sequences.get(m.round);
        Map<String, Integer> freq = new HashMap<>();
        freq.put("red", 392); freq.put("blue", 494); freq.put("green", 587); freq.put("yellow", 698);
        for (int i = 0; i < seq.size(); i++) {
            final String colorKey = seq.get(i);
            final boolean last = i == seq.size() - 1;
            handler.postDelayed(() -> {
                View pad = memPads.get(colorKey);
                if (pad != null && !setReduceFlash) {
                    pad.animate().alpha(0.25f).scaleX(1.05f).scaleY(1.05f)
                            .setDuration(120).withEndAction(() ->
                                    pad.animate().alpha(1f).scaleX(1f).scaleY(1f)
                                            .setDuration((long) (m.speedMs * 0.4)).start())
                            .start();
                }
                tone(freq.get(colorKey), 0.22, 0.16, 0, 0, false);
                vibrate(25);
                if (last) {
                    handler.postDelayed(() -> {
                        playbackBusy = false;
                        m.played = true;
                    }, (long) (m.speedMs * 0.6));
                }
            }, 350L + (long) i * m.speedMs);
        }
    }

    private View counterView(GameLogic.Module m, boolean gray, boolean act,
                             boolean hasKey, boolean trainMode) {
        LinearLayout col = vcol();
        if (!gray) {
            TextView lt = text("اللمبات المنوّرة", 16, MUTED, tBold);
            lt.setGravity(Gravity.CENTER);
            col.addView(lt, matchWrap(0, 12));
            LinearLayout lamps = hrow();
            lamps.setGravity(Gravity.CENTER);
            for (int i = 0; i < 6; i++) {
                View lamp = ledDot(i < m.lamps, false);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(22), dp(22));
                if (i > 0) lp.setMarginStart(dp(12));
                lamps.addView(lamp, lp);
            }
            col.addView(lamps, matchWrap(0, 22));
            TextView bt = text("حزمة الأسلاك", 16, MUTED, tBold);
            bt.setGravity(Gravity.CENTER);
            col.addView(bt, matchWrap(0, 8));
            for (int i = 0; i < m.bundle.size(); i++) {
                col.addView(wireRow(m, i, m.bundle.get(i), false, false, false),
                        matchWrap(0, i == m.bundle.size() - 1 ? 0 : 10));
            }
        }
        if (gray || trainMode) {
            boolean locked = hasKey && !m.unlocked;
            if (!gray) col.addView(new View(this), matchWrap(0, 18));
            TextView t = text(locked ? "العدّاد مقفول — دخّل كود الكهربجي" : "دخّل الرقم المخفي",
                    18, TEXT, tBold);
            t.setGravity(Gravity.CENTER);
            col.addView(t, matchWrap(0, 12));
            TextView display = text(m.entry.isEmpty() ? "—" : GameLogic.ar(m.entry),
                    40, YELLOW, tBold);
            display.setGravity(Gravity.CENTER);
            display.setIncludeFontPadding(true);
            display.setPadding(dp(16), dp(10), dp(16), dp(10));
            GradientDrawable dbg = solidBg(0xFF0D1116, 16);
            dbg.setStroke(Math.max(1, dp(1)), CARD_STROKE);
            display.setBackground(dbg);
            col.addView(display, matchWrap(0, 14));
            int[][] keys = {{1, 2, 3}, {4, 5, 6}, {7, 8, 9}};
            for (int[] rowKeys : keys) {
                LinearLayout row = hrow();
                row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
                for (int n : rowKeys) {
                    View key = keyBtn(GameLogic.ar(n), 0, () -> {
                        if (!act) return;
                        if (m.entry.length() < 3) m.entry += n;
                        sfxClick();
                        refreshPlay();
                    });
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(62), 1f);
                    lp.setMarginStart(dp(10));
                    lp.setMarginEnd(dp(10));
                    row.addView(key, lp);
                }
                col.addView(row, matchWrap(0, 10));
            }
            LinearLayout lastRow = hrow();
            lastRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            View clear = keyBtn("", R.drawable.ic_x, () -> {
                if (!act) return;
                m.entry = "";
                refreshPlay();
            });
            View zero = keyBtn(GameLogic.ar(0), 0, () -> {
                if (!act) return;
                if (m.entry.length() < 3) m.entry += "0";
                sfxClick();
                refreshPlay();
            });
            View confirm = keyBtn("", R.drawable.ic_check, () -> {
                if (!act) return;
                if (m.entry.isEmpty()) { toast("اكتب الرقم الأول"); return; }
                if (locked) dispatchAction(m, GameLogic.Action.code(m.entry));
                else dispatchAction(m, GameLogic.Action.value(Integer.parseInt(m.entry)));
                m.entry = "";
            });
            confirm.setBackground(rippleBg(gradientBg(0xFF22C55E, 0xFF15803D, 16, 0xFF14532D),
                    16, 0x33FFFFFF));
            for (View k : new View[]{clear, zero, confirm}) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(62), 1f);
                lp.setMarginStart(dp(10));
                lp.setMarginEnd(dp(10));
                lastRow.addView(k, lp);
            }
            col.addView(lastRow);
        }
        return col;
    }

    private View keyBtn(String label, int iconRes, Runnable onClick) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(rippleBg(cardGradient(), 16, 0x33FFC400));
        f.setElevation(dp(4));
        if (iconRes != 0) {
            ImageView iv = icon(iconRes, 28, TEXT);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(28), dp(28));
            lp.gravity = Gravity.CENTER;
            f.addView(iv, lp);
        } else {
            TextView tv = text(label, 26, TEXT, tBold);
            tv.setGravity(Gravity.CENTER);
            tv.setIncludeFontPadding(true);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.gravity = Gravity.CENTER;
            f.addView(tv, lp);
        }
        pressable(f, onClick);
        return f;
    }

    // ------------------------------------------------------------ module views 6.2

    private final Map<String, GaugeView> gaugeRefs = new HashMap<>();
    private final Map<String, TextView> chaosTextRefs = new HashMap<>();
    private DialView dialRef;
    private TextView dialTextRef;
    private GameLogic.Module dialModule;
    private double dialAngleVal;
    private final Map<String, View> simonPads = new HashMap<>();

    private View displayPlate(String big, String small) {
        LinearLayout col = vcol();
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(16), dp(16), dp(16), dp(16));
        GradientDrawable bg = gradientBg(0xFF101E14, 0xFF0A140D, 16, 0xFF1E4630);
        col.setBackground(bg);
        col.setElevation(dp(5));
        TextView t = text(big, 42, 0xFF86EFAC, tBold);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(true);
        col.addView(t);
        if (small != null) {
            TextView sm = text(small, 15, MUTED, tReg);
            sm.setGravity(Gravity.CENTER);
            col.addView(sm, matchWrap(4, 0));
        }
        return col;
    }

    private View keypad(GameLogic.Module m, boolean act, Runnable onConfirm) {
        LinearLayout col = vcol();
        TextView display = text(m.entry.isEmpty() ? "—" : GameLogic.ar(m.entry),
                40, YELLOW, tBold);
        display.setGravity(Gravity.CENTER);
        display.setIncludeFontPadding(true);
        display.setPadding(dp(16), dp(10), dp(16), dp(10));
        GradientDrawable dbg = solidBg(0xFF0D1116, 16);
        dbg.setStroke(Math.max(1, dp(1)), CARD_STROKE);
        display.setBackground(dbg);
        col.addView(display, matchWrap(0, 14));
        int[][] keys = {{1, 2, 3}, {4, 5, 6}, {7, 8, 9}};
        for (int[] rowKeys : keys) {
            LinearLayout row = hrow();
            row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            for (int n : rowKeys) {
                View key = keyBtn(GameLogic.ar(n), 0, () -> {
                    if (!act) return;
                    if (m.entry.length() < 4) m.entry += n;
                    sfxClick();
                    vibrate(30);
                    refreshPlay();
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(64), 1f);
                lp.setMarginStart(dp(6));
                lp.setMarginEnd(dp(6));
                row.addView(key, lp);
            }
            col.addView(row, matchWrap(0, 10));
        }
        LinearLayout lastRow = hrow();
        lastRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        View clear = keyBtn("", R.drawable.ic_x, () -> {
            if (!act) return;
            m.entry = "";
            refreshPlay();
        });
        View zero = keyBtn(GameLogic.ar(0), 0, () -> {
            if (!act) return;
            if (m.entry.length() < 4) m.entry += "0";
            sfxClick();
            refreshPlay();
        });
        View confirm = keyBtn("", R.drawable.ic_check, () -> {
            if (!act) return;
            if (m.entry.isEmpty()) { toast("اكتب الرقم الأول"); return; }
            onConfirm.run();
            m.entry = "";
        });
        confirm.setBackground(rippleBg(gradientBg(0xFF22C55E, 0xFF15803D, 16, 0xFF14532D),
                16, 0x33FFFFFF));
        for (View k : new View[]{clear, zero, confirm}) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(64), 1f);
            lp.setMarginStart(dp(6));
            lp.setMarginEnd(dp(6));
            lastRow.addView(k, lp);
        }
        col.addView(lastRow);
        return col;
    }

    private View dirButtons(GameLogic.Module m, boolean act) {
        LinearLayout col = vcol();
        // صليب زي الأسهم: فوق فوق، تحت تحت، يمين على اليمين، شمال على الشمال
        String[] labels = {"فوق ↑", "يمين →", "تحت ↓", "شمال ←"};
        col.addView(dirRow(m, act, new int[]{-1, 0, -1}, labels), matchWrap(0, 8));
        col.addView(dirRow(m, act, new int[]{3, -1, 1}, labels), matchWrap(0, 6));
        col.addView(dirRow(m, act, new int[]{-1, 2, -1}, labels), matchWrap(0, 6));
        return col;
    }

    private View dirRow(GameLogic.Module m, boolean act, int[] cells, String[] labels) {
        LinearLayout row = hrow();
        row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        for (int c = 0; c < 3; c++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(38), 1f);
            if (c > 0) lp.setMarginStart(dp(5));
            final int dir = cells[c];
            if (dir < 0) {
                row.addView(new View(this), lp);
            } else {
                row.addView(button(labels[dir], 0, BTN_DARK, 38,
                        act ? () -> dispatchAction(m, GameLogic.Action.act(dir)) : null), lp);
            }
        }
        return row;
    }

    private View module62View(GameLogic.Module m, boolean gray, boolean act,
                              boolean playback) {
        boolean train = "train".equals(screen);
        boolean showInfo = !gray || train;
        boolean showAct = act || train;
        LinearLayout col = vcol();
        switch (m.type) {
            case "calc": {
                if (showInfo) {
                    col.addView(displayPlate(GameLogic.ar(m.nums[0]) + "  " + m.strs[0]
                            + "  " + GameLogic.ar(m.nums[1]),
                            "اوصف الرقمين والعلامة، والعملية في الجدول"), matchWrap(0, 16));
                }
                if (gray || train) {
                    col.addView(keypad(m, showAct, () ->
                            dispatchAction(m, GameLogic.Action.value(
                                    Integer.parseInt(m.entry)))));
                }
                break;
            }
            case "direction": {
                if (showInfo) {
                    String arrow = "up".equals(m.strs[0]) ? "↑"
                            : "right".equals(m.strs[0]) ? "→"
                            : "down".equals(m.strs[0]) ? "↓" : "←";
                    FrameLayout circle = new FrameLayout(this);
                    int colr = GameLogic.PAD_COLORS.get(m.strs[1]);
                    GradientDrawable cg = new GradientDrawable(
                            GradientDrawable.Orientation.TOP_BOTTOM,
                            new int[]{lighten(colr), colr});
                    cg.setShape(GradientDrawable.OVAL);
                    cg.setStroke(dp(3), 0xFF0D1116);
                    circle.setBackground(cg);
                    circle.setElevation(dp(10));
                    TextView a = text(arrow, 72, Color.WHITE, tBold);
                    a.setGravity(Gravity.CENTER);
                    a.setIncludeFontPadding(true);
                    a.setShadowLayer(dp(2), 0, dp(1), 0x66000000);
                    FrameLayout.LayoutParams alp = new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
                    alp.gravity = Gravity.CENTER;
                    circle.addView(a, alp);
                    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(170), dp(170));
                    clp.gravity = Gravity.CENTER_HORIZONTAL;
                    col.addView(circle, clp);
                    TextView note = text("السهم " + Modules62.DIR_NAMES.get(m.strs[0])
                            + " ولونه " + GameLogic.PAD_NAMES.get(m.strs[1]),
                            17, TEXT, tBold);
                    note.setGravity(Gravity.CENTER);
                    col.addView(note, matchWrap(14, 16));
                }
                if (gray || train) col.addView(dirButtons(m, showAct));
                break;
            }
            case "colorslider": {
                if (showInfo) {
                    col.addView(displayPlate("الكود: " + m.strs[0],
                            "قول الكود، والهدف في الجدول"), matchWrap(0, 16));
                }
                String[] channels = {"أحمر", "أخضر", "أزرق"};
                int[] channelColors = {0xFFFF5252, 0xFF4ADE80, 0xFF4FA3FF};
                for (int c = 0; c < 3; c++) {
                    final int ch = c;
                    LinearLayout row = hrow();
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(dp(12), dp(8), dp(12), dp(8));
                    row.setBackground(solidBg(0xFF0D1116, 14));
                    TextView label = text(gray && !train
                            ? "سلايدر " + GameLogic.ar(c + 1) : channels[c],
                            17, gray && !train ? TEXT : channelColors[c], tBold);
                    label.setIncludeFontPadding(true);
                    row.addView(label, new LinearLayout.LayoutParams(dp(86),
                            ViewGroup.LayoutParams.WRAP_CONTENT));
                    // شريط السلايدر
                    FrameLayout track = new FrameLayout(this);
                    track.setBackground(solidBg(0xFF232B34, 999));
                    View fill = new View(this);
                    fill.setBackground(solidBg(gray && !train ? GRAY_WIRE : channelColors[c], 999));
                    FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(0, dp(16));
                    flp.gravity = Gravity.START | Gravity.CENTER_VERTICAL;
                    track.addView(fill, flp);
                    final int val = m.nums[c];
                    track.post(() -> {
                        flp.width = (int) (track.getWidth() * (val + 0.5f) / 5f);
                        fill.setLayoutParams(flp);
                    });
                    row.addView(track, new LinearLayout.LayoutParams(0, dp(28), 1f));
                    TextView v = text(GameLogic.ar(m.nums[c]), 22, TEXT, tBold);
                    v.setGravity(Gravity.CENTER);
                    v.setIncludeFontPadding(true);
                    LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(dp(40),
                            ViewGroup.LayoutParams.WRAP_CONTENT);
                    vlp.setMarginStart(dp(8));
                    row.addView(v, vlp);
                    if (showAct) {
                        row.addView(stepBtn("−", () -> dispatchAction(m,
                                GameLogic.Action.act2(ch, -1))));
                        View plus = stepBtn("+", () -> dispatchAction(m,
                                GameLogic.Action.act2(ch, 1)));
                        LinearLayout.LayoutParams plp = wrapWrap();
                        plp.setMarginStart(dp(8));
                        row.addView(plus, plp);
                    }
                    col.addView(row, matchWrap(0, 10));
                }
                if (showAct) col.addView(button("أكّد المواضع", R.drawable.ic_check,
                        BTN_PRIMARY, 60, () -> dispatchAction(m, GameLogic.Action.act(99))),
                        matchWrap(6, 0));
                break;
            }
            case "sounds": {
                if (showInfo) {
                    col.addView(displayPlate(m.strs[0], "العلامة دي بتقول الصوت الصح في الجدول"),
                            matchWrap(0, 16));
                }
                for (int r = 0; r < 2; r++) {
                    LinearLayout row = hrow();
                    for (int c = 0; c < 2; c++) {
                        int i = r * 2 + c;
                        LinearLayout inner = vcol();
                        inner.setGravity(Gravity.CENTER);
                        inner.addView(icon(R.drawable.ic_sound, 34,
                                m.selected == i ? BG : TEXT),
                                new LinearLayout.LayoutParams(dp(34), dp(34)));
                        TextView n = text("زرار " + GameLogic.ar(i + 1), 16,
                                m.selected == i ? BG : TEXT, tBold);
                        n.setGravity(Gravity.CENTER);
                        n.setIncludeFontPadding(true);
                        inner.addView(n, matchWrap(6, 0));
                        View cell = padCell(inner, m.selected == i ? YELLOW : 0xFF232B34,
                                m.selected == i, showAct ? () -> {
                                    tone(Modules62.PITCH_FREQ[m.nums[i]], 0.45, 0.2, 0, 0, false);
                                    vibrate(40);
                                    dispatchAction(m, GameLogic.Action.act(i));
                                } : null);
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(104), 1f);
                        if (c > 0) lp.setMarginStart(dp(12));
                        row.addView(cell, lp);
                    }
                    col.addView(row, matchWrap(0, r == 0 ? 12 : 0));
                }
                if (showAct) {
                    View confirm = button(m.selected >= 0
                                    ? "أكّد: الزرار " + GameLogic.ar(m.selected + 1)
                                    : "اسمع وحدد زرار الأول",
                            R.drawable.ic_check, BTN_PRIMARY, 60, () -> {
                                if (m.selected < 0) { toast("اسمع وحدد زرار الأول"); return; }
                                dispatchAction(m, GameLogic.Action.act(99));
                            });
                    if (m.selected < 0) confirm.setAlpha(0.45f);
                    col.addView(confirm, matchWrap(16, 0));
                }
                break;
            }
            case "piano": {
                if (showInfo) {
                    TextView t = text("التتابع بالألوان", 16, MUTED, tBold);
                    t.setGravity(Gravity.CENTER);
                    col.addView(t, matchWrap(0, 10));
                    LinearLayout dots = hrow();
                    dots.setGravity(Gravity.CENTER);
                    List<String> seq = m.sequences.get(0);
                    for (int i = 0; i < seq.size(); i++) {
                        View dot = new View(this);
                        GradientDrawable dg = new GradientDrawable(
                                GradientDrawable.Orientation.TOP_BOTTOM,
                                new int[]{lighten(Modules62.PIANO_COLORS.get(seq.get(i))),
                                        Modules62.PIANO_COLORS.get(seq.get(i))});
                        dg.setShape(GradientDrawable.OVAL);
                        dg.setStroke(Math.max(1, dp(1)), 0xFF0D1116);
                        dot.setBackground(dg);
                        if (i < m.progress) dot.setAlpha(0.35f);
                        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(34), dp(34));
                        if (i > 0) dlp.setMarginStart(dp(10));
                        dots.addView(dot, dlp);
                    }
                    col.addView(dots, matchWrap(0, 16));
                }
                LinearLayout keys = hrow();
                keys.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
                int[] freqs = {262, 294, 330, 392, 440};
                for (int i = 0; i < 5; i++) {
                    final int idx = i;
                    FrameLayout key = new FrameLayout(this);
                    int colr = gray && !train ? 0xFF232B34
                            : Modules62.PIANO_COLORS.get(m.strs[i]);
                    GradientDrawable kg = new GradientDrawable(
                            GradientDrawable.Orientation.TOP_BOTTOM,
                            new int[]{lighten(colr), colr});
                    kg.setCornerRadius(dp(10));
                    kg.setStroke(Math.max(1, dp(1)), 0xFF0D1116);
                    key.setBackground(rippleBg(kg, 10, 0x33FFFFFF));
                    key.setElevation(dp(6));
                    // الأرقام للأعمى/التدريب بس — الوصّاف يشوف الألوان
                    // من غير أرقام عشان التحويل يفضل شغل صاحب الدليل
                    TextView n = text(gray || train ? GameLogic.ar(i + 1) : "", 18,
                            gray && !train ? TEXT : 0xFF090B0E, tBold);
                    n.setGravity(Gravity.CENTER);
                    n.setIncludeFontPadding(true);
                    FrameLayout.LayoutParams nlp = new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
                    nlp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
                    nlp.bottomMargin = dp(10);
                    key.addView(n, nlp);
                    if (showAct) pressable(key, () -> {
                        tone(freqs[idx], 0.4, 0.18, 0, 0, false);
                        vibrate(35);
                        dispatchAction(m, GameLogic.Action.act(idx));
                    });
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(150), 1f);
                    if (i > 0) lp.setMarginStart(dp(8));
                    keys.addView(key, lp);
                }
                col.addView(keys);
                col.addView(progressDots(m.seqLen, m.progress), matchWrap(16, 0));
                break;
            }
            case "simon": {
                TextView round = text("الجولة " + GameLogic.ar(Math.min(m.round + 1, m.rounds))
                        + " من " + GameLogic.ar(m.rounds), 18, TEXT, tBold);
                round.setGravity(Gravity.CENTER);
                col.addView(round, matchWrap(0, 10));
                if (showInfo) {
                    boolean says = m.round < m.rounds && m.flags[m.round];
                    TextView saysView = text(says ? "القرد بيقول" : "القرد ما قالش",
                            24, says ? GREEN : RED, tBold);
                    saysView.setGravity(Gravity.CENTER);
                    saysView.setIncludeFontPadding(true);
                    col.addView(saysView, matchWrap(0, 14));
                }
                simonPads.clear();
                for (int r = 0; r < 2; r++) {
                    LinearLayout row = hrow();
                    for (int c = 0; c < 2; c++) {
                        int i = r * 2 + c;
                        String colorKey = GameLogic.PAD_KEYS[i];
                        View cell;
                        if (gray && !train) {
                            LinearLayout inner = vcol();
                            inner.setGravity(Gravity.CENTER);
                            TextView p = text(GameLogic.PAD_POS[i], 16, TEXT, tBold);
                            p.setGravity(Gravity.CENTER);
                            inner.addView(p);
                            cell = padCell(inner, 0xFF232B34, false,
                                    showAct ? () -> dispatchAction(m,
                                            GameLogic.Action.act(i)) : null);
                        } else {
                            TextView sym = text(setColorblind
                                    ? GameLogic.PAD_SYMS.get(colorKey) : "",
                                    34, 0x8C000000, tBold);
                            sym.setGravity(Gravity.CENTER);
                            sym.setIncludeFontPadding(true);
                            cell = padCell(sym, GameLogic.PAD_COLORS.get(colorKey), false,
                                    showAct && train ? () -> dispatchAction(m,
                                            GameLogic.Action.act(i)) : null);
                            simonPads.put(colorKey, cell);
                        }
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(104), 1f);
                        if (c > 0) lp.setMarginStart(dp(12));
                        row.addView(cell, lp);
                    }
                    col.addView(row, matchWrap(0, r == 0 ? 12 : 0));
                }
                col.addView(progressDots(Math.max(1, m.seqLen), m.entered.size()),
                        matchWrap(16, 0));
                if (showInfo) {
                    col.addView(button("شغّل الومضات", R.drawable.ic_play, BTN_PRIMARY, 58,
                            () -> playSimon(m)), matchWrap(16, 0));
                }
                break;
            }
            case "morse": {
                if (showInfo) {
                    final View lamp = new View(this);
                    GradientDrawable lg = new GradientDrawable();
                    lg.setShape(GradientDrawable.OVAL);
                    lg.setColor(0xFF232B34);
                    lg.setStroke(dp(3), 0xFF0D1116);
                    lamp.setBackground(lg);
                    lamp.setElevation(dp(8));
                    LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(dp(110), dp(110));
                    llp.gravity = Gravity.CENTER_HORIZONTAL;
                    col.addView(lamp, llp);
                    TextView note = text("اللمبة هتومض الشفرة: قصيرة نقطة وطويلة شرطة",
                            15.5f, MUTED, tReg);
                    note.setGravity(Gravity.CENTER);
                    col.addView(note, matchWrap(12, 14));
                    col.addView(button("شغّل الومضات", R.drawable.ic_flash, BTN_PRIMARY, 58,
                            () -> playMorse(m, lamp)), matchWrap(0, 16));
                }
                LinearLayout freqRow = hrow();
                freqRow.setGravity(Gravity.CENTER_VERTICAL);
                freqRow.setPadding(dp(14), dp(12), dp(14), dp(12));
                freqRow.setBackground(solidBg(0xFF0D1116, 16));
                LinearLayout ft = vcol();
                ft.addView(text("التردد الحالي", 14, FAINT, tReg));
                TextView fv = text(Modules62.FREQS[m.nums[0]], 30, YELLOW, tBold);
                fv.setIncludeFontPadding(true);
                ft.addView(fv);
                freqRow.addView(ft, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                if (showAct) {
                    freqRow.addView(stepBtn("−", () -> dispatchAction(m,
                            GameLogic.Action.act(0))));
                    View plus = stepBtn("+", () -> dispatchAction(m,
                            GameLogic.Action.act(1)));
                    LinearLayout.LayoutParams plp = wrapWrap();
                    plp.setMarginStart(dp(8));
                    freqRow.addView(plus, plp);
                }
                col.addView(freqRow);
                if (showAct) col.addView(button("ابعت على التردد ده", R.drawable.ic_check,
                        BTN_PRIMARY, 60, () -> dispatchAction(m, GameLogic.Action.act(99))),
                        matchWrap(14, 0));
                break;
            }
            case "maze": {
                final int mn = GameLogic.MAZE_N;
                // الشبكة والصليب جنب بعض عشان الأربعة أزرار يبانوا من غير سكرول
                LinearLayout row = hrow();
                row.setGravity(Gravity.CENTER_VERTICAL);
                LinearLayout grid = vcol();
                for (int y = 0; y < mn; y++) {
                    LinearLayout line = hrow();
                    line.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
                    for (int x = 0; x < mn; x++) {
                        int i = y * mn + x;
                        FrameLayout cell = new FrameLayout(this);
                        boolean isPos = i == m.nums[2];
                        boolean isTarget = i == m.nums[1];
                        int bgc = isPos ? YELLOW : 0xFF10151C;
                        GradientDrawable cg = solidBg(bgc, 8);
                        cg.setStroke(Math.max(1, dp(1)),
                                isTarget && showInfo ? GREEN : CARD_STROKE);
                        cell.setBackground(cg);
                        if (isTarget && showInfo) {
                            ImageView iv = icon(R.drawable.ic_target, 18, GREEN);
                            FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(
                                    dp(18), dp(18));
                            ilp.gravity = Gravity.CENTER;
                            cell.addView(iv, ilp);
                        }
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                                dp(38), dp(38));
                        lp.setMarginStart(dp(2));
                        lp.setMarginEnd(dp(2));
                        lp.topMargin = dp(2);
                        lp.bottomMargin = dp(2);
                        line.addView(cell, lp);
                    }
                    grid.addView(line);
                }
                row.addView(grid);
                if (gray || train) {
                    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    clp.setMarginStart(dp(10));
                    row.addView(dirButtons(m, showAct), clp);
                }
                col.addView(row);
                TextView note = text(showInfo
                        ? "النقطة الصفرا مكانكم، والهدف الأخضر آخر المتاهة."
                        : "اتحرك بالإشارة، والخريطة مع صاحب الدليل.",
                        13, MUTED, tReg);
                note.setGravity(Gravity.CENTER);
                note.setLineSpacing(0, 1.35f);
                col.addView(note, matchWrap(8, 6));
                break;
            }
            case "hotbuttons": {
                LinearLayout row = hrow();
                for (int i = 0; i < 2; i++) {
                    final int idx = i;
                    FrameLayout btn = new FrameLayout(this);
                    int colr = gray && !train ? 0xFF4A5563
                            : GameLogic.BUTTON_COLORS.get(m.strs[i]);
                    GradientDrawable cg = new GradientDrawable(
                            GradientDrawable.Orientation.TOP_BOTTOM,
                            new int[]{lighten(colr), colr});
                    cg.setShape(GradientDrawable.OVAL);
                    cg.setStroke(dp(3), 0xFF0D1116);
                    btn.setBackground(rippleBg(cg, 999, 0x33FFFFFF));
                    btn.setElevation(dp(10));
                    TextView word = text(i == 0 ? "الأول" : "التاني",
                            26, Color.WHITE, tBold);
                    word.setGravity(Gravity.CENTER);
                    word.setIncludeFontPadding(true);
                    word.setShadowLayer(dp(2), 0, dp(1), 0x66000000);
                    FrameLayout.LayoutParams wlp = new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
                    wlp.gravity = Gravity.CENTER;
                    btn.addView(word, wlp);
                    if (showAct) pressable(btn, () -> {
                        sfxPress();
                        vibrate(45);
                        dispatchAction(m, GameLogic.Action.act(idx));
                    });
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(150), 1f);
                    if (i > 0) lp.setMarginStart(dp(16));
                    row.addView(btn, lp);
                }
                col.addView(row);
                if (showInfo) {
                    TextView note = text("الأول " + GameLogic.BUTTON_NAMES.get(m.strs[0])
                            + " · التاني " + GameLogic.BUTTON_NAMES.get(m.strs[1]),
                            16, TEXT, tMed);
                    note.setGravity(Gravity.CENTER);
                    col.addView(note, matchWrap(16, 0));
                }
                break;
            }
            case "dial": {
                if (showInfo) {
                    col.addView(displayPlate("الرقم: " + GameLogic.ar(m.nums[0]),
                            "قول الرقم، وزاوية الوقف في الجدول"), matchWrap(0, 14));
                }
                DialView dial = new DialView(this);
                dial.angle = dialAngleVal;
                dial.hideNeedle = gray && !train;
                dialRef = dial;
                dialModule = m;
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(230), dp(230));
                dlp.gravity = Gravity.CENTER_HORIZONTAL;
                col.addView(dial, dlp);
                TextView angleText = text(gray && !train
                        ? "استنى صرخة «دلوقتي» ودوس وقف"
                        : "الإبرة عند " + GameLogic.ar((int) dialAngleVal) + " درجة",
                        19, TEXT, tBold);
                angleText.setGravity(Gravity.CENTER);
                angleText.setIncludeFontPadding(true);
                dialTextRef = angleText;
                col.addView(angleText, matchWrap(12, 0));
                if (showAct) col.addView(button("وقف الإبرة دلوقتي", R.drawable.ic_hand,
                        BTN_DANGER, 64, () -> dispatchAction(m,
                                GameLogic.Action.value((int) Math.round(dialAngleVal) % 360))),
                        matchWrap(14, 0));
                else {
                    TextView note = text("راقب الإبرة واصرخ «دلوقتي» عند الزاوية الصح.",
                            15.5f, MUTED, tReg);
                    note.setGravity(Gravity.CENTER);
                    col.addView(note, matchWrap(12, 0));
                }
                break;
            }
            case "lock": {
                if (showInfo) {
                    col.addView(displayPlate(m.strs[0], "العلامة دي على القفل، وكودها في الجدول"),
                            matchWrap(0, 16));
                }
                LinearLayout wheels = hrow();
                wheels.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
                for (int i = 0; i < 4; i++) {
                    final int idx = i;
                    LinearLayout wheel = vcol();
                    wheel.setGravity(Gravity.CENTER);
                    wheel.setPadding(dp(6), dp(10), dp(6), dp(10));
                    GradientDrawable wg = gradientBg(0xFF39434F, 0xFF161C24, 14, CARD_STROKE);
                    wheel.setBackground(wg);
                    wheel.setElevation(dp(6));
                    if (showAct) wheel.addView(stepBtn("+", () -> dispatchAction(m,
                            GameLogic.Action.act2(idx, 1))));
                    TextView digit = text(GameLogic.ar(m.nums[i]), 40, YELLOW, tBold);
                    digit.setGravity(Gravity.CENTER);
                    digit.setIncludeFontPadding(true);
                    wheel.addView(digit, matchWrap(6, 6));
                    if (showAct) wheel.addView(stepBtn("−", () -> dispatchAction(m,
                            GameLogic.Action.act2(idx, -1))));
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    if (i > 0) lp.setMarginStart(dp(10));
                    wheels.addView(wheel, lp);
                }
                col.addView(wheels);
                if (showAct) col.addView(button("افتح القفل", R.drawable.ic_lock,
                        BTN_PRIMARY, 60, () -> dispatchAction(m, GameLogic.Action.act(99))),
                        matchWrap(16, 0));
                break;
            }
            case "pressure": case "sliderkeep": case "balance": {
                GaugeView gauge = new GaugeView(this);
                gauge.hideZone = !train; // المدى الآمن في جدول صاحب الدليل بس
                gauge.balanceMode = "balance".equals(m.type);
                gauge.value = m.vals[0];
                gauge.lo = m.nums[0];
                gauge.hi = "balance".equals(m.type) ? m.nums[0] : m.nums[1];
                gaugeRefs.put(m.id, gauge);
                LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(170));
                col.addView(gauge, glp);
                TextView valueText = text(gray && !train
                        ? "حرّك بالإشارة اللي توصلك" : chaosValueText(m), 19,
                        train ? (m.stable ? GREEN : RED) : TEXT, tBold);
                valueText.setGravity(Gravity.CENTER);
                valueText.setIncludeFontPadding(true);
                if (!gray || train) chaosTextRefs.put(m.id, valueText);
                col.addView(valueText, matchWrap(8, 0));
                if (showAct) {
                    String minus = "pressure".equals(m.type) ? "فرّغ −"
                            : "balance".equals(m.type) ? "وزن شمال" : "قلل −";
                    String plus = "pressure".equals(m.type) ? "ضخ +"
                            : "balance".equals(m.type) ? "وزن يمين" : "زوّد +";
                    col.addView(buttonRow(
                            button(minus, 0, BTN_DARK, 64, () -> dispatchAction(m,
                                    GameLogic.Action.act2(0, -1))),
                            button(plus, 0, BTN_DARK, 64, () -> dispatchAction(m,
                                    GameLogic.Action.act2(0, 1)))),
                            matchWrap(14, 0));
                }
                TextView note = text("فوضى: لازم يفضل مستقر لحد ما القنبلة كلها تتفك.",
                        14.5f, MUTED, tReg);
                note.setGravity(Gravity.CENTER);
                col.addView(note, matchWrap(12, 0));
                break;
            }
            case "alarm": {
                TextView big = text(gray && !train ? "استنى الإشارة"
                        : GameLogic.ar((int) Math.ceil(m.vals[0])),
                        gray && !train ? 34 : 72,
                        m.vals[0] <= 6 ? RED : YELLOW, tBold);
                big.setGravity(Gravity.CENTER);
                big.setIncludeFontPadding(true);
                if (!gray || train) chaosTextRefs.put(m.id, big);
                col.addView(big);
                TextView note = text(gray && !train
                        ? "دوس إسكات لما الفريق يشاور لك، لا بدري ولا متأخر."
                        : "ثانية ويرن. الإسكات في عتبة جدول صاحب الدليل، بدري غلطة.",
                        16, MUTED, tReg);
                note.setGravity(Gravity.CENTER);
                col.addView(note, matchWrap(4, 16));
                if (showAct) col.addView(button("سكّت الإنذار", R.drawable.ic_alarm,
                        BTN_DANGER, 64, () -> dispatchAction(m, GameLogic.Action.act(0))));
                break;
            }
            default:
                col.addView(text(GameLogic.MODULE_NAMES.get(m.type), 18, TEXT, tBold));
        }
        return col;
    }

    private String chaosValueText(GameLogic.Module m) {
        switch (m.type) {
            case "pressure":
                return "الضغط " + GameLogic.ar(Math.round(m.vals[0]));
            case "sliderkeep":
                return "القيمة " + GameLogic.ar(Math.round(m.vals[0]));
            case "balance":
                return "مايل " + (m.vals[0] > 0 ? "يمين" : m.vals[0] < 0 ? "شمال" : "في النص")
                        + " · الميل " + GameLogic.ar(Math.round(Math.abs(m.vals[0])));
            default:
                return "";
        }
    }

    private void playSimon(GameLogic.Module m) {
        if (playbackBusy || m.solved || m.round >= m.sequences.size()) return;
        playbackBusy = true;
        List<String> seq = m.sequences.get(m.round);
        Map<String, Integer> freq = new HashMap<>();
        freq.put("red", 392); freq.put("blue", 494); freq.put("green", 587); freq.put("yellow", 698);
        for (int i = 0; i < seq.size(); i++) {
            final String colorKey = seq.get(i);
            final boolean last = i == seq.size() - 1;
            handler.postDelayed(() -> {
                View pad = simonPads.get(colorKey);
                if (pad != null && !setReduceFlash) {
                    pad.animate().alpha(0.25f).scaleX(1.05f).scaleY(1.05f)
                            .setDuration(120).withEndAction(() ->
                                    pad.animate().alpha(1f).scaleX(1f).scaleY(1f)
                                            .setDuration(220).start())
                            .start();
                }
                tone(freq.get(colorKey), 0.22, 0.16, 0, 0, false);
                vibrate(25);
                if (last) handler.postDelayed(() -> playbackBusy = false, 350);
            }, 350L + i * 620L);
        }
    }

    private void playMorse(GameLogic.Module m, View lamp) {
        if (playbackBusy) return;
        playbackBusy = true;
        String pattern = m.strs[1] != null ? m.strs[1] : "";
        long at = 300;
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c == ' ') { at += 420; continue; }
            final long dur = c == '-' ? 480 : 170;
            final long start = at;
            handler.postDelayed(() -> {
                GradientDrawable lg = new GradientDrawable();
                lg.setShape(GradientDrawable.OVAL);
                lg.setColor(setReduceFlash ? 0xFFFFD23F : YELLOW);
                lg.setStroke(dp(3), 0xFF0D1116);
                lamp.setBackground(lg);
                tone(880, dur / 1000.0, 0.14, 0, 0, false);
            }, start);
            handler.postDelayed(() -> {
                GradientDrawable lg = new GradientDrawable();
                lg.setShape(GradientDrawable.OVAL);
                lg.setColor(0xFF232B34);
                lg.setStroke(dp(3), 0xFF0D1116);
                lamp.setBackground(lg);
            }, start + dur);
            at += dur + 170;
        }
        handler.postDelayed(() -> playbackBusy = false, at + 200);
    }

    // ------------------------------------------------------------ manual book

    /** موديولات دليل الدور: لو فيه أخرس تاني، الدليل متقسم فردي/زوجي. */
    private List<GameLogic.Module> visibleModules(Game g, String role) {
        if (g == null) return new ArrayList<>();
        boolean split = playerByRole(g, "mute2") != null;
        if (!split || (!"mute".equals(role) && !"mute2".equals(role)))
            return g.modules;
        List<GameLogic.Module> out = new ArrayList<>();
        int parity = "mute".equals(role) ? 0 : 1;
        for (int i = parity; i < g.modules.size(); i += 2) out.add(g.modules.get(i));
        return out.isEmpty() ? g.modules : out;
    }

    /** كتاب الدور جوه شاشة اللعب: بيفتح على الموديول الحالي وبيتقلّب. */
    private View manualBook(Game g, String role) {
        List<GameLogic.Module> visible = visibleModules(g, role);
        boolean sameBomb = bookModules != null && bookModules.size() == visible.size();
        if (sameBomb) {
            for (int i = 0; i < visible.size(); i++)
                if (!bookModules.get(i).id.equals(visible.get(i).id)) sameBomb = false;
        }
        if (!sameBomb || !role.equals(bookRole)) {
            bookRole = role;
            bookSample = false;
            int sel = 0;
            for (int i = 0; i < visible.size(); i++)
                if (g.modules.indexOf(visible.get(i)) == g.selectedIdx) sel = i;
            bookSpread = 2 + sel;
        }
        bookModules = visible;
        bookRefresh = this::refreshPlay;
        return bookView();
    }

    private View bookIndexRow(String title, int iconRes, int pageNum, boolean on, Runnable onClick) {
        LinearLayout row = hrow();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(54));
        row.setPadding(dp(14), dp(8), dp(14), dp(8));
        GradientDrawable bg = solidBg(on ? 0xFF2A2408 : 0xFF10151C, 14);
        bg.setStroke(Math.max(1, dp(1)), on ? YELLOW : CARD_STROKE);
        row.setBackground(rippleBg(bg, 14, 0x33FFC400));
        row.addView(icon(iconRes, 20, on ? YELLOW : MUTED),
                new LinearLayout.LayoutParams(dp(20), dp(20)));
        TextView t = text(title, 17, on ? YELLOW : TEXT, tBold);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(dp(12));
        row.addView(t, tlp);
        row.addView(text("صفحة " + GameLogic.ar(pageNum), 14, on ? YELLOW : FAINT, tReg));
        pressable(row, onClick);
        return row;
    }

    /**
     * شاشة الدور المبسطة 6.4: ٣ سطور بس — انت مين، بتعمل إيه، ممنوع إيه —
     * بلون وأيقونة الدور. تفاصيل الدليل الكاملة في تاب تاني (roleTabs).
     */
    private View roleHero(Game g, String role, String playerName) {
        int color = GameLogic.ROLE_COLORS.get(role);
        LinearLayout col = vcol();
        LinearLayout head = hrow();
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(avatarCircle(color, 64, roleIcon(role), null));
        LinearLayout titles = vcol();
        TextView name = text("انت " + GameLogic.ROLE_NAMES.get(role), 30, TEXT, tBold);
        name.setIncludeFontPadding(true);
        titles.addView(name);
        if (playerName != null && !playerName.isEmpty())
            titles.addView(text(playerName, 16, color, tBold));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(dp(14));
        head.addView(titles, tlp);
        col.addView(head, matchWrap(0, 16));

        String does = GameLogic.ROLE_DOES.get(role) + ".";
        if (g != null && "electric".equals(role))
            does += " رقمك السرّي " + GameLogic.ar(g.electricSecret)
                    + "، وقطبية الموديول الحالي " + electricPolarityText(g, g.selectedIdx)
                    + " وبتتبدل كل موديول. كود قفل العدّاد " + GameLogic.ar(g.keyCode) + ".";
        if (g != null && "key".equals(role))
            does += " كود قفل العدّاد " + GameLogic.ar(g.keyCode) + ".";
        col.addView(roleLine(R.drawable.ic_check, GREEN, "بتعمل إيه", does),
                matchWrap(0, 12));
        col.addView(roleLine(R.drawable.ic_x, RED, "ممنوع",
                GameLogic.ROLE_NO.get(role) + "."));
        return col;
    }

    private View roleLine(int iconRes, int color, String label, String body) {
        LinearLayout row = hrow();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(14), dp(16), dp(14));
        GradientDrawable bg = solidBg(0xFF10151C, 16);
        bg.setStroke(Math.max(1, dp(1)), CARD_STROKE);
        row.setBackground(bg);
        row.addView(icon(iconRes, 26, color),
                new LinearLayout.LayoutParams(dp(26), dp(26)));
        LinearLayout texts = vcol();
        texts.addView(text(label, 15, color, tBold));
        TextView b = text(body, 18, TEXT, tMed);
        b.setLineSpacing(0, 1.45f);
        texts.addView(b);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginStart(dp(12));
        row.addView(texts, lp);
        return row;
    }

    /** تابات شاشة الدور: «دوري» المبسطة و«الدليل الكامل» بتفاصيله. */
    private View roleTabs(Game g, String role, String playerName) {
        LinearLayout col = vcol();
        LinearLayout tabs = hrow();
        tabs.setBackground(gradientBg(0xFF0D1116, 0xFF0D1116, 16, CARD_STROKE));
        tabs.setPadding(dp(5), dp(5), dp(5), dp(5));
        View t1 = segBtn("دوري", !roleGuideTab,
                () -> { roleGuideTab = false; show("play"); });
        View t2 = segBtn("الدليل الكامل", roleGuideTab,
                () -> { roleGuideTab = true; show("play"); });
        tabs.addView(t1, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp2.setMarginStart(dp(6));
        tabs.addView(t2, lp2);
        col.addView(tabs, matchWrap(0, 14));
        if (roleGuideTab) {
            col.addView(manualBook(g, role));
        } else {
            LinearLayout heroCard = card();
            heroCard.addView(roleHero(g, role, playerName));
            col.addView(heroCard);
        }
        return col;
    }

    /** شريط فوق في شاشة اللعب: لون وأيقونة الدور واسمه في سطر واحد. */
    private View roleTopBar(String playerName, String role, String tagText, Game g) {
        int color = GameLogic.ROLE_COLORS.get(role);
        LinearLayout bar = hrow();
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(14), dp(10), dp(14), dp(10));
        bar.setMinimumHeight(dp(60));
        GradientDrawable bg = solidBg(0xFF10151C, 16);
        bg.setStroke(Math.max(2, dp(2)), color);
        bar.setBackground(bg);
        bar.setElevation(dp(6));
        bar.addView(avatarCircle(color, 44, roleIcon(role), null));
        String line = GameLogic.ROLE_NAMES.get(role)
                + (playerName != null && !playerName.isEmpty() ? " · " + playerName : "")
                + (tagText != null && !tagText.isEmpty() ? " · " + tagText : "");
        TextView t = text(line, 19, TEXT, tBold);
        t.setIncludeFontPadding(true);
        t.setMaxLines(2);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginStart(dp(12));
        bar.addView(t, lp);
        if (g != null) {
            View guideBtn = button("دليلي", R.drawable.ic_book, BTN_GHOST, 52,
                    () -> openBook(role, visibleModules(g, role), "play", 2,
                            false));
            LinearLayout.LayoutParams glp = wrapWrap();
            glp.setMarginStart(dp(10));
            bar.addView(guideBtn, glp);
        }
        return bar;
    }

    private View seeBox(boolean good, String body) {
        LinearLayout box = vcol();
        box.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable bg = solidBg(good ? 0xFF0E2417 : 0xFF2A1215, 16);
        bg.setStroke(Math.max(1, dp(1)), good ? 0xFF14532D : 0xFF7F1D1D);
        box.setBackground(bg);
        LinearLayout head = hrow();
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(icon(good ? R.drawable.ic_eye : R.drawable.ic_x, 20,
                good ? GREEN : RED), new LinearLayout.LayoutParams(dp(20), dp(20)));
        TextView t = text(good ? " بتشوف" : " ممنوع", 17, good ? GREEN : RED, tBold);
        head.addView(t);
        box.addView(head);
        TextView b = text(body, 15.5f, MUTED, tReg);
        b.setLineSpacing(0, 1.5f);
        box.addView(b, matchWrap(6, 0));
        return box;
    }

    private View secretView(Game g, String role) {
        if (g == null) return null;
        if ("electric".equals(role)) {
            LinearLayout col = vcol();
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView l = text("رقمك السرّي", 15, MUTED, tReg);
            l.setGravity(Gravity.CENTER);
            col.addView(l);
            TextView big = text(GameLogic.ar(g.electricSecret), 56, YELLOW, tBold);
            big.setGravity(Gravity.CENTER);
            big.setIncludeFontPadding(true);
            col.addView(big);
            TextView parity = text("قطبية الموديول الحالي " + electricPolarityText(g, g.selectedIdx)
                    + " وبتتبدل كل موديول · كود القفل " + GameLogic.ar(g.keyCode), 18, TEXT, tBold);
            parity.setGravity(Gravity.CENTER);
            col.addView(parity);
            return col;
        }
        if ("key".equals(role)) {
            LinearLayout col = vcol();
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView l = text("كود قفل العدّاد", 15, MUTED, tReg);
            l.setGravity(Gravity.CENTER);
            col.addView(l);
            TextView big = text(GameLogic.ar(g.keyCode), 56, YELLOW, tBold);
            big.setGravity(Gravity.CENTER);
            big.setIncludeFontPadding(true);
            col.addView(big);
            return col;
        }
        if ("witness".equals(role))
            return banner("معاك تلميحين في المرحلة، كل تلميح بثمن ١٠ ثواني.", 0);
        if ("saboteur".equals(role))
            return banner("إنت ضد الفريق سرًا. ضلّلهم من غير ما تتعرف، ولو القنبلة انفجرت تكسب لوحدك.", 1);
        return null;
    }

    // ------------------------------------------------------------ role books 6.2

    private String bookRole;
    private String bookReturn = "home";
    private List<GameLogic.Module> bookModules;
    private int bookSpread;
    private boolean bookSample;
    private FrameLayout bookContainer;
    private Runnable bookRefresh;

    private static final int PAPER = 0xFFF3E5C3;
    private static final int PAPER_DARK = 0xFFE7D3A8;
    private static final int INK = 0xFF2A2118;
    private static final int INK_MUTED = 0xFF6B5B45;
    private static final int INK_RED = 0xFF9A3412;

    private List<GameLogic.Module> sampleBookModules() {
        List<GameLogic.Module> out = new ArrayList<>();
        for (String type : GameLogic.MODULE_ORDER)
            out.add(GameLogic.generate(type, 4));
        return out;
    }

    private void openBook(String role, List<GameLogic.Module> modules,
                          String returnScreen, int startSpread, boolean sample) {
        bookRole = role;
        bookModules = modules;
        bookReturn = returnScreen;
        bookSpread = startSpread;
        bookSample = sample;
        show("book");
    }

    private int bookSpreadCount() {
        return 2 + (bookModules != null ? bookModules.size() : 0);
    }

    private View scrBook() {
        LinearLayout col = vcol();
        col.setPadding(dp(14), dp(14), dp(14), dp(24));
        col.addView(screenHead("دليل " + GameLogic.ROLE_NAMES.get(bookRole),
                () -> show(bookReturn)));
        if (bookSample) {
            TextView note = text("جداول الكتاب ده تجريبية، وفي اللعبة بتتولد من جديد كل جلسة.",
                    14, MUTED, tReg);
            note.setGravity(Gravity.CENTER);
            col.addView(note, matchWrap(8, 4));
        }
        bookRefresh = () -> show("book");
        col.addView(bookView(), matchWrap(10, 0));
        return pageNoTabs(col);
    }

    /** الكتاب: غلاف، صفحة الدور، فهرس، وبعدين سبريد لكل موديول. تقليب فعلي. */
    private View bookView() {
        LinearLayout wrap = vcol();
        bookContainer = new FrameLayout(this);
        bookContainer.setCameraDistance(dp(6000));
        bookContainer.addView(bookSpreadView(bookSpread));
        // سحب للتقليب
        final float[] downX = new float[1];
        bookContainer.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) downX[0] = e.getX();
            if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                float dx = e.getX() - downX[0];
                if (dx > dp(60)) flipBook(-1);
                else if (dx < -dp(60)) flipBook(1);
            }
            return true;
        });
        wrap.addView(bookContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout nav = hrow();
        nav.setGravity(Gravity.CENTER_VERTICAL);
        View prev = button("اللي قبلها", 0, BTN_GHOST, 52, () -> flipBook(-1));
        if (bookSpread <= 0) prev.setAlpha(0.4f);
        nav.addView(prev, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView pg = text(bookSpread == 0 ? "الغلاف"
                        : "صفحة " + GameLogic.ar(bookSpread * 2) + "–"
                        + GameLogic.ar(bookSpread * 2 + 1),
                15, MUTED, tMed);
        pg.setGravity(Gravity.CENTER);
        nav.addView(pg, new LinearLayout.LayoutParams(dp(110),
                ViewGroup.LayoutParams.WRAP_CONTENT));
        View next = button(bookSpread == 0 ? "افتح الكتاب" : "اللي بعدها", 0,
                BTN_PRIMARY, 52, () -> flipBook(1));
        if (bookSpread >= bookSpreadCount() - 1) next.setAlpha(0.4f);
        nav.addView(next, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        wrap.addView(nav, matchWrap(14, 0));
        return wrap;
    }

    private void flipBook(int dir) {
        int target = bookSpread + dir;
        if (target < 0 || target >= bookSpreadCount()) return;
        if (setReduceMotion || bookContainer == null) {
            bookSpread = target;
            if (bookRefresh != null) bookRefresh.run();
            return;
        }
        sfxClick();
        vibrate(20);
        bookContainer.animate().rotationY(dir > 0 ? -88f : 88f).setDuration(190)
                .withEndAction(() -> {
                    bookSpread = target;
                    if (bookRefresh != null) bookRefresh.run();
                    if (bookContainer != null) {
                        bookContainer.setRotationY(dir > 0 ? 88f : -88f);
                        bookContainer.animate().rotationY(0f).setDuration(190).start();
                    }
                }).start();
    }

    private View bookSpreadView(int spread) {
        if (spread == 0) return bookCoverView();
        LinearLayout book = hrow();
        book.setPadding(dp(6), dp(10), dp(6), dp(10));
        book.setBackground(gradientBg(0xFF1B222C, 0xFF0D1116, 18, CARD_STROKE));
        book.setElevation(dp(12));
        if (spread >= 2) { // صفحة واحدة لكل موديول: قاعدة + شغلك + الجدول
            book.addView(bookModulePage(bookModules.get(spread - 2)),
                    new LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            return book;
        }
        book.addView(bookRolePage(), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        View spine = new View(this);
        spine.setBackground(gradientBg(0xFFC9AE7C, 0xFF8A6D3B, 0, 0));
        book.addView(spine, new LinearLayout.LayoutParams(dp(7),
                ViewGroup.LayoutParams.MATCH_PARENT));
        book.addView(bookIndexPage(), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return book;
    }
    private LinearLayout paperPage(int pageNum) {
        LinearLayout page = vcol();
        page.setPadding(dp(14), dp(16), dp(14), dp(12));
        page.setMinimumHeight(dp(430));
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFFFBF3DC, PAPER, PAPER_DARK});
        bg.setCornerRadius(dp(10));
        page.setBackground(bg);
        page.setElevation(dp(3));
        return page;
    }

    private void addPageNum(LinearLayout page, int pageNum) {
        View spacer = new View(this);
        page.addView(spacer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        TextView n = text("صفحة " + GameLogic.ar(pageNum), 13, INK_MUTED, tMed);
        page.addView(n, matchWrap(10, 0));
    }

    private TextView paperText(String s, float size, int color, Typeface tf) {
        TextView t = text(s, size, color, tf);
        t.setLineSpacing(0, 1.5f);
        return t;
    }

    private View bookCoverView() {
        LinearLayout cover = vcol();
        cover.setGravity(Gravity.CENTER_HORIZONTAL);
        cover.setPadding(dp(22), dp(26), dp(22), dp(26));
        cover.setMinimumHeight(dp(520));
        GradientDrawable bg = gradientBg(0xFF161C24, 0xFF0A0D11, 20, 0xFF39434F);
        cover.setBackground(bg);
        cover.setElevation(dp(14));

        LinearLayout frame = vcol();
        frame.setGravity(Gravity.CENTER_HORIZONTAL);
        frame.setPadding(dp(18), dp(22), dp(18), dp(22));
        GradientDrawable frameBg = solidBg(0x00000000, 16);
        frameBg.setStroke(dp(2), YELLOW);
        frame.setBackground(frameBg);

        TextView top = text("قنبلة القرود", 17, YELLOW, tBold);
        top.setGravity(Gravity.CENTER);
        frame.addView(top);
        BombView bomb = new BombView(this);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(120), dp(110));
        blp.gravity = Gravity.CENTER_HORIZONTAL;
        blp.topMargin = dp(10);
        frame.addView(bomb, blp);
        TextView title = text("دليل\n" + GameLogic.ROLE_NAMES.get(bookRole), 40, TEXT, tBold);
        title.setGravity(Gravity.CENTER);
        title.setLineSpacing(0, 1.15f);
        title.setIncludeFontPadding(true);
        frame.addView(title, matchWrap(8, 0));
        TextView sub = text(bookCoverSub(bookRole), 16, MUTED, tReg);
        sub.setGravity(Gravity.CENTER);
        sub.setLineSpacing(0, 1.55f);
        frame.addView(sub, matchWrap(12, 0));

        FrameLayout stamp = new FrameLayout(this);
        GradientDrawable stampBg = new GradientDrawable();
        stampBg.setShape(GradientDrawable.OVAL);
        stampBg.setColor(0x00000000);
        stampBg.setStroke(dp(2), YELLOW, dp(6), dp(5));
        stamp.setBackground(stampBg);
        stamp.setRotation(-8);
        TextView stampText = text("ختم\nالفريق\nالرسمي", 15, YELLOW, tBold);
        stampText.setGravity(Gravity.CENTER);
        stampText.setLineSpacing(0, 1.25f);
        FrameLayout.LayoutParams stlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stlp.gravity = Gravity.CENTER;
        stamp.addView(stampText, stlp);
        LinearLayout.LayoutParams stampLp = new LinearLayout.LayoutParams(dp(104), dp(104));
        stampLp.gravity = Gravity.CENTER_HORIZONTAL;
        stampLp.topMargin = dp(20);
        frame.addView(stamp, stampLp);

        TextView foot = text("دليل تكتيكي ميداني", 14.5f, FAINT, tReg);
        foot.setGravity(Gravity.CENTER);
        frame.addView(foot, matchWrap(16, 0));

        cover.addView(frame, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return cover;
    }

    private String bookCoverSub(String role) {
        switch (role) {
            case "blind": return "إنت اللي بتنفّذ بإيدك";
            case "deaf": return "إنت اللي بتوصف القنبلة";
            case "mute": case "mute2": return "الجدول معاك، شاور بس";
            case "watch": return "الوقت والغلطات معاك لوحدك";
            case "electric": return "رقمك بيغيّر الحل";
            case "saboteur": return "ضلّلهم من غير ما تتعرف";
            default: return "كل دور له شغل لازم";
        }
    }
    private View bookRolePage() {
        LinearLayout page = paperPage(2);
        page.addView(paperText("دورك", 13, INK_RED, tBold));
        page.addView(paperText(GameLogic.ROLE_NAMES.get(bookRole), 26, INK, tBold),
                matchWrap(2, 10));
        page.addView(paperText("بتعمل إيه: " + GameLogic.ROLE_DOES.get(bookRole) + ".",
                16, INK, tReg), matchWrap(0, 10));
        page.addView(paperText("معاك إيه: " + GameLogic.ROLE_SEES.get(bookRole) + ".",
                16, INK, tReg), matchWrap(0, 10));
        page.addView(paperText(GameLogic.ROLE_NO.get(bookRole) + ".",
                16, INK_RED, tBold), matchWrap(0, 10));
        Game g = currentGame();
        if (g != null && "electric".equals(bookRole)) {
            page.addView(paperText("رقمك: " + GameLogic.ar(g.electricSecret)
                    + " · الكود: " + GameLogic.ar(g.keyCode), 19, INK_RED, tBold),
                    matchWrap(0, 8));
            page.addView(paperText("الموديول ده: " + electricPolarityText(g, g.selectedIdx)
                    + "، وبتتبدل كل موديول.", 15, INK, tReg), matchWrap(0, 8));
        }
        if ("watch".equals(bookRole))
            page.addView(paperText("معاك تجميد ٥ ثواني مرة واحدة.", 15, INK, tReg),
                    matchWrap(0, 8));
        if ("saboteur".equals(bookRole))
            page.addView(paperText("معاك خربطة سرية مرة واحدة: −١٠ ثواني.", 15, INK, tReg),
                    matchWrap(0, 8));
        addPageNum(page, 2);
        return page;
    }
    private View bookIndexPage() {
        LinearLayout page = paperPage(3);
        page.addView(paperText("الفهرس", 26, INK, tBold), matchWrap(2, 10));
        if (bookModules != null) {
            for (int i = 0; i < bookModules.size(); i++) {
                GameLogic.Module m = bookModules.get(i);
                addIndexRow(page, GameLogic.MODULE_NAMES.get(m.type)
                        + (m.solved ? " ✓" : ""), i + 4, i + 2);
            }
        }
        page.addView(paperText("الجدول بيتغير كل جولة.", 15, INK, tBold),
                matchWrap(14, 0));
        page.addView(paperText("الغلطة: −١٥ ثانية و٥ ثواني صمت.", 15, INK, tReg),
                matchWrap(6, 0));
        addPageNum(page, 3);
        return page;
    }
    private void addIndexRow(LinearLayout page, String title, int pageNum, int spread) {
        LinearLayout row = hrow();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(4), dp(7), dp(4), dp(7));
        TextView t = paperText(title, 16, INK, tBold);
        t.setSingleLine(false);
        t.setMaxLines(2);
        row.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1.6f));
        TextView dots = paperText("· · · · · ·", 13, INK_MUTED, tReg);
        dots.setGravity(Gravity.CENTER);
        dots.setSingleLine(true);
        row.addView(dots, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView pn = paperText(GameLogic.ar(pageNum), 16, INK, tBold);
        pn.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        pn.setSingleLine(true);
        row.addView(pn, new LinearLayout.LayoutParams(dp(44),
                ViewGroup.LayoutParams.WRAP_CONTENT));
        pressable(row, () -> {
            bookSpread = spread;
            if (bookRefresh != null) bookRefresh.run();
        });
        page.addView(row);
    }

    private String simpleExplain(String role, String type) {
        String rule;
        switch (type) {
            case "wires": rule = "اقص سلك واحد بس، والجدول يقول أنهي."; break;
            case "calc": rule = "احسب الرقمين، واكتب الناتج."; break;
            case "direction": rule = "دوس الاتجاه الصح، ولون السهم هو المفتاح."; break;
            case "colorslider": rule = "حرّك السلايدرات للأرقام اللي الكود يقولها."; break;
            case "sounds": rule = "اسمع الأصوات، واختار الصوت الصح."; break;
            case "symbols": rule = "دوس الرموز بالترتيب اللي في الجدول."; break;
            case "piano": rule = "اعزف الألوان بأرقام مفاتيحها."; break;
            case "memory": rule = "كل لون يلمع، دوس اللون اللي الجدول يقوله."; break;
            case "simon": rule = "كرر الألوان بعد تبديلها، واعكس لو ما قالش."; break;
            case "morse": rule = "اعرف الكلمة من الومضات، وابعت ترددها."; break;
            case "maze": rule = "وصّل النقطة للهدف من غير ما تخبط."; break;
            case "switches": rule = "حط كل مفتاح فوق أو تحت حسب لون لمبته."; break;
            case "counter": rule = "اكتب الرقم اللي يطلع من اللمبات والأسلاك الحمرا."; break;
            case "button": rule = "دوس أو امسك الزرار حسب لونه وكلمته."; break;
            case "hotbuttons": rule = "دوس زرار واحد بس، ولون الأول يقول أنهي."; break;
            case "dial": rule = "وقّف الإبرة على الزاوية الصح."; break;
            case "lock": rule = "ظبّط القفل على الكود وافتحه."; break;
            case "pressure": rule = "خلّي المؤشر في الأخضر لحد الآخر."; break;
            case "sliderkeep": rule = "خلّي القيمة في المدى لحد الآخر."; break;
            case "alarm": rule = "سكّت الإنذار في لحظته، لا بدري ولا متأخر."; break;
            case "balance": rule = "خلّي الميزان متوازن لحد الآخر."; break;
            default: rule = "اعمل اللي الجدول يقوله.";
        }
        String blindLine, deafLine, muteLine;
        switch (type) {
            case "wires":
                blindLine = "المنفّذ بيحس بالأسلاك وبيقص اللي يتقاله رقمه.";
                deafLine = "الوصّاف بيشوف ألوان الأسلاك وبيقول أول لون والعدد.";
                muteLine = "صاحب الدليل بيدور على أول سلك والعدد وبيشاور على الرقم.";
                break;
            case "calc":
                blindLine = "المنفّذ بيحس بالكيباد وبيكتب الناتج اللي يسمعه.";
                deafLine = "الوصّاف بيشوف الرقمين والعلامة وبيقولهم.";
                muteLine = "صاحب الدليل بيدور على العلامة وبيشاور على الناتج.";
                break;
            case "direction":
                blindLine = "المنفّذ بيحس بأزرار الاتجاهات وبيدوس اللي يتقاله.";
                deafLine = "الوصّاف بيشوف لون السهم واتجاهه وبيقولهم.";
                muteLine = "صاحب الدليل بيدور على لون السهم وبيشاور على الاتجاه.";
                break;
            case "colorslider":
                blindLine = "المنفّذ بيحس بالسلايدرات وبيظبط كل واحد على رقمه.";
                deafLine = "الوصّاف بيشوف الكود وبيقوله زي ما هو.";
                muteLine = "صاحب الدليل بيدور على الكود وبيشاور على المواضع.";
                break;
            case "sounds":
                blindLine = "المنفّذ بيسمع الأصوات وبيختار اللي يتوصف له.";
                deafLine = "الوصّاف بيشوف العلامة وبيقولها.";
                muteLine = "صاحب الدليل بيدور على العلامة وبيشاور على الصوت الصح.";
                break;
            case "symbols":
                blindLine = "المنفّذ بيحس بأزرار الرموز وبيدوس بالترتيب اللي يسمعه.";
                deafLine = "الوصّاف بيشوف الرموز وبيوصف شكل كل واحد.";
                muteLine = "صاحب الدليل بيدور على عمود الرموز وبيشاور من فوق لتحت.";
                break;
            case "piano":
                blindLine = "المنفّذ بيحس بالمفاتيح المرقمة وبيدوس الأرقام بالترتيب.";
                deafLine = "الوصّاف بيشوف تتابع الألوان وبيقوله بالترتيب.";
                muteLine = "صاحب الدليل بيدور على كل لون وبيشاور على رقم مفتاحه.";
                break;
            case "memory":
                blindLine = "المنفّذ بيحس بأزرار الألوان وبيدوس اللي يتقاله.";
                deafLine = "الوصّاف بيشوف اللون اللي ومض وبيقوله.";
                muteLine = "صاحب الدليل بيدور على اللون اللي ومض وبيشاور على الضغطة.";
                break;
            case "simon":
                blindLine = "المنفّذ بيحس بأزرار الألوان وبيكرر التتابع اللي يسمعه.";
                deafLine = "الوصّاف بيشوف الومضات وقال ولا ما قالش وبيقولهم.";
                muteLine = "صاحب الدليل بيبدّل الألوان من الجدول وبيشاور على الترتيب.";
                break;
            case "morse":
                blindLine = "المنفّذ بيحس بعجلة التردد وبيظبطها ويدوس إرسال.";
                deafLine = "الوصّاف بيشوف الومضات نقطة وشرطة وبيقولها بالترتيب.";
                muteLine = "صاحب الدليل بيعرف الكلمة وبيدور عليها وبيشاور على التردد.";
                break;
            case "maze":
                blindLine = "المنفّذ بيحس بأزرار الاتجاهات وبيتحرك خطوة خطوة.";
                deafLine = "الوصّاف بيشوف النقطة والهدف وبيقول مكانهم.";
                muteLine = "صاحب الدليل بيشوف الخريطة وبيوجّه بعيد عن الحوائط.";
                break;
            case "switches":
                blindLine = "المنفّذ بيحس بالمفاتيح وبيظبطها فوق وتحت ويأكد.";
                deafLine = "الوصّاف بيشوف ألوان اللمبات وبيقولها بالترتيب.";
                muteLine = "صاحب الدليل بيدور على لون كل لمبة وبيشاور فوق ولا تحت.";
                break;
            case "counter":
                blindLine = "المنفّذ بيحس بالكيباد وبيكتب الرقم اللي يسمعه.";
                deafLine = "الوصّاف بيشوف عدد اللمبات والأسلاك الحمرا وبيقولهم.";
                muteLine = "صاحب الدليل بيدور على الصف والعمود وبيشاور على الرقم.";
                break;
            case "button":
                blindLine = "المنفّذ بيحس بالزرار الكبير وبيدوس أو يمسك زي ما يتقاله.";
                deafLine = "الوصّاف بيشوف لون الزرار وكلمته وبيقولهم.";
                muteLine = "صاحب الدليل بيدور على اللون والكلمة وبيشاور تدوس إزاي.";
                break;
            case "hotbuttons":
                blindLine = "المنفّذ بيحس بالزرارين وبيدوس اللي يتقاله بس.";
                deafLine = "الوصّاف بيشوف لون الزرار الأول وبيقوله.";
                muteLine = "صاحب الدليل بيدور على اللون وبيشاور الصح الأول ولا التاني.";
                break;
            case "dial":
                blindLine = "المنفّذ بيحس بالقرص وبيدوس وقف لما يتقاله.";
                deafLine = "الوصّاف بيشوف رقم القرص والإبرة وبيقولهم.";
                muteLine = "صاحب الدليل بيدور على الرقم وبيشاور على زاوية الوقف.";
                break;
            case "lock":
                blindLine = "المنفّذ بيحس بعجلات القفل وبيظبط الكود اللي يسمعه.";
                deafLine = "الوصّاف بيشوف العلامة وبيقولها.";
                muteLine = "صاحب الدليل بيدور على العلامة وبيشاور على الكود.";
                break;
            case "pressure":
                blindLine = "المنفّذ بيحس بالصمام وبيضخ ويفرّغ عشان يثبّت المؤشر.";
                deafLine = "الوصّاف بيشوف المؤشر وبيقول يضخ ولا يفرّغ.";
                muteLine = "صاحب الدليل معاه المدى الآمن وبيشاور يضخ ولا يفرّغ.";
                break;
            case "sliderkeep":
                blindLine = "المنفّذ بيحس بالسلايدر وبيفضل يرجّعه جوه المدى.";
                deafLine = "الوصّاف بيشوف القيمة وبيقول يزود ولا ينقص.";
                muteLine = "صاحب الدليل معاه المدى المطلوب وبيشاور يزوّد ولا يقلل.";
                break;
            case "alarm":
                blindLine = "المنفّذ بيحس بزرار الإسكات وبيدوسه على إشارة الفريق بس.";
                deafLine = "الوصّاف بيشوف العدّاد وبيعدّ بصوت عالي.";
                muteLine = "صاحب الدليل معاه عتبة الإسكات وبيشاور في لحظتها.";
                break;
            case "balance":
                blindLine = "المنفّذ بيحس بالميزان وبيحط الوزن عكس الميل.";
                deafLine = "الوصّاف بيشوف الميل وبيقول الوزن يتحط فين.";
                muteLine = "صاحب الدليل معاه حد الميل الآمن وبيشاور على ناحية الوزن.";
                break;
            default:
                blindLine = "المنفّذ بينفّذ بإيده.";
                deafLine = "الوصّاف بيوصف اللي شايفه.";
                muteLine = "صاحب الدليل بيقرأ الجدول ويشاور.";
        }
        String roleLine;
        switch (role) {
            case "blind": roleLine = blindLine; break;
            case "deaf": roleLine = deafLine; break;
            case "mute": roleLine = muteLine; break;
            case "watch": roleLine = "أبو ساعة: قول الوقت والغلطات وحذّر الفريق."; break;
            case "electric": roleLine = "الكهربجي: قول زوجي ولا فردي، رقمك بيغيّر الحل."; break;
            case "key": roleLine = "كود الكهربجي ممكن يفتح. " + deafLine; break;
            case "saboteur": roleLine = "المخرب: ضلّلهم من غير ما تتعرف."; break;
            case "mute2": roleLine = muteLine; break;
            default: roleLine = muteLine; break;
        }
        return rule + "\n" + roleLine;
    }

    private View explainBoxText(String one) {
        LinearLayout box = vcol();
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        GradientDrawable bg = solidBg(0x33FFC400, 12);
        bg.setStroke(Math.max(1, dp(1)), 0xFFB97E00);
        box.setBackground(bg);
        box.addView(paperText(one, 15, INK, tBold));
        return box;
    }

    private View explainBox(String role, String type) {
        LinearLayout box = vcol();
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        GradientDrawable bg = solidBg(0x33FFC400, 12);
        bg.setStroke(Math.max(1, dp(1)), 0xFFB97E00);
        box.setBackground(bg);
        box.addView(paperText(simpleExplain(role, type), 15, INK, tBold));
        return box;
    }

    private View bookModulePage(GameLogic.Module m) {
        int idx = bookModules.indexOf(m);
        LinearLayout page = paperPage(idx + 4);
        page.addView(paperText(GameLogic.MODULE_NAMES.get(m.type), 24, INK, tBold),
                matchWrap(0, 8));
        if ("symbols".equals(m.type) || "maze".equals(m.type)) {
            // الدليل بيبدأ بسطر واحد «تعمل إيه» وبعده الجدول/الخريطة على طول
            String one = simpleExplain(bookRole, m.type).split("\n")[0];
            page.addView(explainBoxText(one), matchWrap(0, 10));
        } else {
            page.addView(explainBox(bookRole, m.type), matchWrap(0, 10));
        }
        Game gg = currentGame();
        int allowed = m.allowedStrikes > 0 ? m.allowedStrikes
                : GameLogic.moduleAllowedStrikes(m, gg != null ? gg.userLevel : setLevel,
                        setStrikeAdj);
        page.addView(paperText("مسموح تغلط هنا " + GameLogic.ar(allowed) + " مرة.",
                15, INK_RED, tBold), matchWrap(0, 10));
        int gl = guideLevel(); // ١ مبسط: خطوة زيادة · ٢ متوسط · ٣ بدون تلميحات
        boolean showTable = "mute".equals(bookRole) || "mute2".equals(bookRole)
                || "saboteur".equals(bookRole);
        if (showTable && m.tableHead != null) {
            if (isShortLookup(m)) {
                // جدول عمودين = «لو شفت كذا؟ اعمل كذا» بخط كبير، من غير جدول
                for (String[] row : m.tableRows) {
                    if (row == null || row.length < 2) continue;
                    String seen = row[0] == null ? "" : row[0].trim();
                    String act = row[1] == null ? "" : row[1].trim();
                    if (seen.isEmpty() || act.isEmpty()) continue;
                    page.addView(paperText("لو شفت " + seen + "؟ " + act + ".",
                            18, INK, tReg), matchWrap(0, 7));
                }
                if (gl == 1 && m.tableNote != null)
                    page.addView(paperText(m.tableNote, 15, INK, tReg), matchWrap(10, 0));
            } else if ("maze".equals(m.type)) {
                // الخريطة مرسومة: مربعات ممرات وحيطان مليانة، مش نقط
                MazeMapView map = new MazeMapView(this, m);
                LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                mlp.gravity = Gravity.CENTER_HORIZONTAL;
                page.addView(map, mlp);
                page.addView(paperText("■ حيطة · الدايرة الصفرا البداية · الحلقة الخضرا الهدف. "
                        + "مكان اللاعب بيوصفه الوصّاف.", 15, INK, tReg), matchWrap(10, 0));
            } else {
                page.addView(paperTable(m, "symbols".equals(m.type) ? 1.6f : 1f));
                if (gl == 1 && m.tableNote != null)
                    page.addView(paperText(m.tableNote, 15, INK, tReg), matchWrap(10, 0));
            }
        } else if (gl == 1) {
            String[] steps = roleModuleLines(bookRole, m.type);
            if (steps.length > 0)
                page.addView(paperText("خطوة تساعدك: " + steps[0], 15, INK, tReg),
                        matchWrap(0, 0));
            if ("deaf".equals(bookRole))
                page.addView(paperText("مثال: " + deafExampleLine(m.type), 15, INK, tReg),
                        matchWrap(8, 0));
        }
        addPageNum(page, idx + 4);
        return page;
    }
    /** جدول عمودين بس: يتحوّل سطور قصيرة بدل ما يتعرض كجدول. */
    private boolean isShortLookup(GameLogic.Module m) {
        return m.tableHead != null && m.tableHead.length == 2 && !m.tableRows.isEmpty();
    }

    private View paperTable(GameLogic.Module m) { return paperTable(m, 1f); }

    private View paperTable(GameLogic.Module m, float scale) {
        LinearLayout table = vcol();
        table.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        GradientDrawable border = solidBg(0xFFFBF3DC, 10);
        border.setStroke(Math.max(1, dp(1)), 0xFFB49B6B);
        table.setBackground(border);
        table.setPadding(dp(4), dp(4), dp(4), dp(4));
        table.addView(paperTableRow(m.tableHead, true, -1, scale));
        for (int i = 0; i < m.tableRows.size(); i++)
            table.addView(paperTableRow(m.tableRows.get(i), false, i, scale));
        return table;
    }

    private View paperTableRow(String[] cells, boolean head, int rowIdx) {
        return paperTableRow(cells, head, rowIdx, 1f);
    }

    private View paperTableRow(String[] cells, boolean head, int rowIdx, float scale) {
        LinearLayout row = hrow();
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int cols = cells.length;
        // خط يصغر مع عدد الأعمدة عشان مفيش رقم يتقطع أو يتلف
        float size = (cols >= 7 ? 14f : cols >= 5 ? 14.5f : cols == 4 ? 15f : 16f) * scale;
        boolean mazeRow = cols == 1 && cells[0] != null
                && (cells[0].contains("\u25a0") || cells[0].contains("\u25a1"));
        for (int i = 0; i < cols; i++) {
            String v = cells[i] == null ? "" : cells[i];
            TextView cell = paperText(v, head ? size : size + 0.5f,
                    head ? Color.WHITE : INK, tBold);
            cell.setLineSpacing(0, 1.15f);
            cell.setIncludeFontPadding(true);
            if (mazeRow) {
                cell.setTypeface(Typeface.MONOSPACE);
                cell.setTextSize(17);
                cell.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
                cell.setGravity(Gravity.CENTER);
            } else if (i == 0 && cols > 1) {
                // عمود العنوان على اليمين (بداية RTL) ومحاذاته ثابتة في كل الصفوف
                cell.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            } else {
                cell.setGravity(Gravity.CENTER);
            }
            cell.setSingleLine(false);
            cell.setMaxLines(3);
            cell.setPadding(dp(cols >= 6 ? 3 : 6), dp(8), dp(cols >= 6 ? 3 : 6), dp(8));
            cell.setMinimumHeight(dp(40));
            int bg = head ? 0xFF6B5B45
                    : (rowIdx % 2 == 0 ? 0x1FB49B6B : 0x0AB49B6B);
            cell.setBackground(solidBg(bg, 6));
            // عرض ثابت النسبة: عمود العنوان أوسع، وباقي الأعمدة متساوية تمامًا
            float weight = cols == 1 ? 1f : i == 0 ? (cols >= 5 ? 1.9f : 1.5f) : 1f;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.MATCH_PARENT, weight);
            lp.setMarginStart(dp(1));
            lp.setMarginEnd(dp(1));
            lp.topMargin = dp(1);
            lp.bottomMargin = dp(1);
            row.addView(cell, lp);
        }
        return row;
    }

    // ------------------------------------------------------------ book content

    private String[] roleModuleLines(String role, String type) {
        if ("blind".equals(role)) return blindLines(type);
        if ("deaf".equals(role)) return deafLines(type);
        if ("mute".equals(role) || "mute2".equals(role)) return muteLines(type);
        switch (role) {
            case "watch":
                return new String[]{"راقب الوقت وانت الفريق شغال على الموديول ده.",
                        "أعلن الوقت كل ما يعدي نص المرحلة."};
            case "electric":
                if ("counter".equals(type))
                    return new String[]{"قطبيتك بتتبدل كل موديول. لو فردية في الموديول ده، الناتج يزيد ١."};
                if ("button".equals(type))
                    return new String[]{"قطبيتك بتتبدل كل موديول. لو فردية هنا، مدة المسك تزيد نص ثانية."};
                return new String[]{"رقمك مش بيأثر على الموديول ده، راقب بس."};
            case "key":
                if ("counter".equals(type))
                    return new String[]{"العدّاد مقفول بكودك، وصّله للأعمى بالإشارة."};
                return new String[]{"كودك للعدّاد بس، ساعد بالمراقبة هنا."};
            case "saboteur":
                return new String[]{"ضلّل الفريق في الموديول ده من غير ما تتعرف.",
                        "غلطة واحدة منهم تقربك من المكسب."};
            default:
                return new String[]{"لو الفريق وقف هنا خالص، ده وقت تلميح من التلميحين (بثمن ١٠ ثواني)."};
        }
    }

    private String[] blindLines(String type) {
        switch (type) {
            case "wires": return new String[]{"حدد السلك باللمس، هيهتز تأكيدًا.",
                    "استنى إشارة صاحب الدليل، وبعدين دوس تأكيد القص."};
            case "calc": return new String[]{"اكتب الناتج اللي الفريق يقوله على الكيباد.",
                    "راجع الرقم قبل علامة الصح."};
            case "direction": return new String[]{"دوس الاتجاه اللي يتشاور لك عليه."};
            case "colorslider": return new String[]{"حرّك كل سلايدر بـ+ و− للرقم المطلوب.",
                    "وبعدين دوس تأكيد المواضع."};
            case "sounds": return new String[]{"دوس كل زرار واسمع صوته قبل الاختيار.",
                    "اختار الصوت المطلوب وأكّد."};
            case "symbols": return new String[]{"دوس الرموز بالأماكن اللي تتشاور لك عليها بالترتيب."};
            case "piano": return new String[]{"دوس المفاتيح المرقمة بالترتيب اللي يتقال لك."};
            case "memory": return new String[]{"دوس الألوان بالأماكن: فوق يمين، فوق شمال، تحت يمين، تحت شمال."};
            case "simon": return new String[]{"كرر الومضات بالأماكن اللي الفريق يقولها."};
            case "morse": return new String[]{"ظبّط التردد بـ+ و− وبعدين دوس ابعت."};
            case "maze": return new String[]{"اتحرك خطوة خطوة بالإشارة، الحيطة غلطة."};
            case "switches": return new String[]{"حط كل مفتاح فوق أو تحت زي ما يتشاور لك.",
                    "وبعدين دوس تأكيد المفاتيح."};
            case "counter": return new String[]{"دخّل كود الكهربجي الأول لو مقفول.",
                    "وبعدين اكتب الرقم المخفي."};
            case "button": return new String[]{"ضغطة، ضغطتين، أو مسك وسيب، على حسب الإشارة.",
                    "مساحة لمسك أكبر، ركز في مدة المسك."};
            case "hotbuttons": return new String[]{"دوس الزرار اللي يتشاور لك عليه، واحد بس صح."};
            case "dial": return new String[]{"استنى صرخة «دلوقتي» ودوس وقف الإبرة فورًا."};
            case "lock": return new String[]{"ظبّط الأربع عجلات على الكود وبعدين افتح القفل."};
            case "pressure": return new String[]{"ضخ أو فرّغ على إشارة الفريق، المدى مش عندك."};
            case "sliderkeep": return new String[]{"زوّد وقلل على إشارة الفريق، المدى مش عندك."};
            case "alarm": return new String[]{"سكّت الإنذار على إشارة الفريق بس، لا بدري ولا متأخر."};
            case "balance": return new String[]{"حط الوزن على إشارة الفريق، حد الميل مش عندك."};
            default: return new String[]{"نفّذ بالإشارة."};
        }
    }

    private String[] deafLines(String type) {
        switch (type) {
            case "wires": return new String[]{"اوصف عدد الأسلاك ولون كل سلك بالترتيب من فوق.",
                    "أول سلك وعدد الأسلاك هما مفتاح الجدول."};
            case "calc": return new String[]{"اوصف الرقمين والعلامة اللي بينهم بالظبط."};
            case "direction": return new String[]{"اوصف اتجاه السهم ولونه."};
            case "colorslider": return new String[]{"اوصف الكود وموضع كل سلايدر ملون دلوقتي."};
            case "sounds": return new String[]{"اوصف العلامة اللي على اللوحة، والمنفّذ هيسمع الأصوات."};
            case "symbols": return new String[]{"اوصف الرموز الأربعة وأماكنها بدقة."};
            case "piano": return new String[]{"اوصف تتابع الألوان بالترتيب."};
            case "memory": return new String[]{"شغّل الومضات واوصف الألوان بالترتيب."};
            case "simon": return new String[]{"قول القرد قال ولا ما قالش، واوصف الومضات بالترتيب."};
            case "morse": return new String[]{"شغّل الومضات واوصف القصير والطويل بالترتيب."};
            case "maze": return new String[]{"اوصف مكان النقطة والهدف، والخريطة مع صاحب الدليل."};
            case "switches": return new String[]{"اوصف لون لمبة كل مفتاح واتجاهه دلوقتي."};
            case "counter": return new String[]{"اوصف عدد اللمبات وعدد الأسلاك الحمرا."};
            case "button": return new String[]{"اوصف لون الزرار وكلمته بالظبط."};
            case "hotbuttons": return new String[]{"اوصف لون الزرار الأول والتاني بالترتيب."};
            case "dial": return new String[]{"اوصف الرقم اللي على القرص، وراقب الإبرة واصرخ عند الزاوية."};
            case "lock": return new String[]{"اوصف العلامة اللي على القفل."};
            case "pressure": case "sliderkeep": case "balance":
                return new String[]{"قول الرقم واتجاه حركته، والمدى الآمن عند صاحب الدليل."};
            case "alarm": return new String[]{"عدّ العدّاد بصوت عالي، والعتبة عند صاحب الدليل."};
            default: return new String[]{"اوصف اللي شايفه بالتفصيل."};
        }
    }

    private String deafExampleLine(String type) {
        switch (type) {
            case "wires": return "«٤ أسلاك: أحمر، أزرق، أصفر، أبيض»";
            case "calc": return "«٢٧ نجمة ٩»";
            case "direction": return "«سهم فوق ولونه أخضر»";
            case "button": return "«زرار أزرق مكتوب استنى و٣ لمبات»";
            case "counter": return "«٥ لمبات و٢ سلك أحمر»";
            case "morse": return "«قصيرة، طويلة، قصيرة»";
            default: return "اوصف الألوان والأعداد والأماكن بالترتيب، من غير الحل.";
        }
    }

    private String[] muteLines(String type) {
        switch (type) {
            case "wires": return new String[]{"بص على أول سلك في الكابل، ودور على لونه في السطور.",
                    "شاور على رقم السلك اللي في سطره."};
            case "calc": return new String[]{"العلامة بتقول العملية من الجدول.",
                    "احسب وشاور بالناتج."};
            case "direction": return new String[]{"لون السهم بيقول تدوس فين بالنسبة لاتجاهه."};
            case "colorslider": return new String[]{"الكود هو الصف، والأعمدة مواضع السلايدرات."};
            case "sounds": return new String[]{"العلامة بتقول درجة الصوت الصح."};
            case "symbols": return new String[]{"دور على العمود اللي فيه الرموز الأربعة.",
                    "شاور عليهم من فوق لتحت."};
            case "piano": return new String[]{"كل لون له رقم مفتاح في الجدول."};
            case "memory": return new String[]{"كل ومضة تقابلها ضغطة لون تاني من الجدول."};
            case "simon": return new String[]{"القرد قال: نفس الترتيب. ما قالش: اعكسه.",
                    "وبعدين بدّل كل لون من الجدول."};
            case "morse": return new String[]{"فك الشفرة من الومضات، ودور على الكلمة وترددها."};
            case "maze": return new String[]{"الخريطة معاك، وجّه المنفّذ خطوة خطوة للهدف."};
            case "switches": return new String[]{"كل مفتاح فوق أو تحت حسب لون لمبته."};
            case "counter": return new String[]{"عدّ اللمبات اللي نوّرت، ودور على عددها في السطور.",
                    "الرقم اللي في سطره هو اللي يتكتب. الكهربجي معاكم؟ زود ١."};
            case "button": return new String[]{"بص على الكلمة اللي على الزرار، ودور على سطرها."};
            case "hotbuttons": return new String[]{"لون الزرار الأول بيقول الصح الأول ولا التاني."};
            case "dial": return new String[]{"الرقم بيقول زاوية الوقف، والوصّاف يصرخ."};
            case "lock": return new String[]{"بص على العلامة اللي على القفل، والكود في سطرها."};
            case "pressure": case "sliderkeep": case "balance":
                return new String[]{"المدى الآمن في جدولك إنت بس، والرقم عند الوصّاف.",
                        "شاور بالاتجاه لحد ما يفضل جوه المدى لآخر لحظة."};
            case "alarm": return new String[]{"عتبة الإسكات في جدولك إنت بس.",
                    "شاور في لحظة العتبة، بدري غلطة ومتأخر غلطة."};
            default: return new String[]{"اقرأ الجدول وشاور بالحل."};
        }
    }

    // ------------------------------------------------------------ training

    private Train ensureTrain() {
        if (train == null) train = new Train();
        if (train.m == null || !train.m.type.equals(train.type)) {
            train.m = GameLogic.generate(train.type, train.d);
            if ("counter".equals(train.type)) train.m.unlocked = true;
            train.msg = "";
            train.msgKind = "";
        }
        return train;
    }

    private View scrTrain() {
        Train t = ensureTrain();
        LinearLayout col = vcol();
        col.setPadding(dp(18), dp(14), dp(18), dp(40));
        col.addView(screenHead("التدريب", () -> show("home")));
        col.addView(text("اتدرب لوحدك: الموديول والدليل قدامك، من غير وقت ولا غلطات بتتحسب.",
                16, MUTED, tReg), matchWrap(8, 16));

        LinearLayout tabs = hrow();
        for (String type : GameLogic.MODULE_ORDER) {
            View c = chip(GameLogic.MODULE_NAMES.get(type), moduleIcon(type),
                    t.type.equals(type), () -> { t.type = type; t.m = null; t.manualPage = null; show("train"); });
            LinearLayout.LayoutParams lp = wrapWrap();
            lp.setMarginEnd(dp(8));
            c.setLayoutParams(lp);
            tabs.addView(c);
        }
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.addView(tabs);
        col.addView(hsv, matchWrap(0, 14));

        col.addView(buttonRow(
                segBtn("سهل · ١", t.d == 1, () -> { t.d = 1; t.m = null; show("train"); }),
                segBtn("متوسط · ٤", t.d == 4, () -> { t.d = 4; t.m = null; show("train"); }),
                segBtn("فوضى · ٨", t.d == 8, () -> { t.d = 8; t.m = null; show("train"); })),
                matchWrap(0, 16));

        if (!t.msg.isEmpty()) {
            int kind = "good".equals(t.msgKind) ? 2 : "warn".equals(t.msgKind) ? 1 : 0;
            col.addView(banner(t.msg, kind), matchWrap(0, 14));
        }
        col.addView(renderModule(t.m, false, true, "memory".equals(t.type), false, true));

        // كتاب التدريب: كتاب صاحب الدليل بجداول الموديول الحالي
        if (bookRole == null || !"mute".equals(bookRole) || bookModules == null
                || bookModules.isEmpty() || bookModules.get(0) != t.m) {
            bookRole = "mute";
            bookModules = new ArrayList<>();
            bookModules.add(t.m);
            for (String type : GameLogic.MODULE_ORDER)
                if (!type.equals(t.type)) bookModules.add(GameLogic.generate(type, t.d));
            bookSample = false;
            bookSpread = 2;
        }
        bookRefresh = () -> show("train");
        col.addView(bookView(), matchWrap(16, 16));

        col.addView(button("لغز جديد", R.drawable.ic_swap, BTN_DARK, 60,
                () -> { t.m = null; show("train"); }));
        return pageNoTabs(col);
    }

    // ------------------------------------------------------------ game core

    private Game currentGame() {
        if (room != null && "play".equals(room.phase)) return room.game;
        return game;
    }

    private Player playerByRole(Game g, String role) {
        if (g == null) return null;
        for (Player p : g.players) if (role.equals(p.role)) return p;
        return null;
    }

    private String playerNameForRole(Game g, String role) {
        Player p = playerByRole(g, role);
        return p != null ? p.name : "";
    }

    private boolean hasCodeHolder(Game g) {
        // 6.9: كان بينادي نفسه (StackOverflowError) — أي جولة من غير الكهربجي
        // (٣ أو ٤ لاعبين) كانت بتوقّع التطبيق أول ما شاشة اللعب تترسم
        return playerByRole(g, "electric") != null || playerByRole(g, "key") != null;
    }

    private String electricPolarityText(Game g, int moduleIdx) {
        return GameLogic.electricOddForModule(g.electricSecret, moduleIdx) ? "فردية" : "زوجية";
    }

    private GameLogic.Ctx gameCtx(Game g) {
        int idx = g.modules.isEmpty() ? 0
                : Math.max(0, Math.min(g.selectedIdx, g.modules.size() - 1));
        return gameCtx(g, idx);
    }

    private GameLogic.Ctx gameCtx(Game g, GameLogic.Module m) {
        return gameCtx(g, Math.max(0, g.modules.indexOf(m)));
    }

    private GameLogic.Ctx gameCtx(Game g, int moduleIdx) {
        return new GameLogic.Ctx(
                playerByRole(g, "electric") != null
                        && GameLogic.electricOddForModule(g.electricSecret, moduleIdx),
                hasCodeHolder(g) ? g.keyCode : null,
                g.difficulty);
    }

    /** أبو ساعة: تجميد المؤقت ٥ ثواني مرة واحدة. */
    private boolean useFreeze(Game g) {
        if (g == null || g.finished || !g.started || g.freezeUsed
                || playerByRole(g, "watch") == null) return false;
        g.freezeUsed = true;
        g.freezeUntil = System.currentTimeMillis() + GameLogic.WATCH_FREEZE_SEC * 1000L;
        toast("أبو ساعة جمّد المؤقت ٥ ثواني");
        vibratePattern(new long[]{70, 50, 70});
        if (room != null && room.isHost) broadcastState();
        return true;
    }

    /** المخرب: خربطة سرية مرة واحدة تنقص ١٠ ثواني. */
    private boolean useSabotage(Game g) {
        if (g == null || g.finished || !g.started || g.sabotageUsed
                || playerByRole(g, "saboteur") == null) return false;
        g.sabotageUsed = true;
        g.remainingMs = Math.max(0, g.remainingMs
                - GameLogic.SABOTEUR_SABOTAGE_SEC * 1000L);
        if (room != null && room.isHost) broadcastState();
        if (g.remainingMs <= 0) finishGame(g, false, "time");
        return true;
    }

    /** تلميح بثمن وقت (احتياطي، مش دور أساسي). بيرجع نص التلميح أو null. */
    private String useHint(Game g) {
        if (g == null || g.finished || g.hintsLeft <= 0) return null;
        for (GameLogic.Module mm : g.modules) {
            if (!mm.solved) {
                g.hintsLeft--;
                g.hintUsed = g.hintsLeft <= 0;
                if (g.started) g.remainingMs = Math.max(0, g.remainingMs
                        - GameLogic.WITNESS_HINT_COST_SEC * 1000L);
                String hint = GameLogic.moduleHint(mm, gameCtx(g, mm));
                if (room != null && room.isHost) broadcastState();
                if (g.remainingMs <= 0 && g.started) finishGame(g, false, "time");
                return hint;
            }
        }
        return null;
    }

    private Game newGame(Setup s, List<Player> players) {
        Game g = new Game();
        g.mode = s.mode;
        g.stage = s.stage;
        g.level = s.level;
        g.difficulty = s.difficulty;
        g.timeSec = s.time;
        g.remainingMs = s.time * 1000L;
        g.maxStrikes = s.maxStrikes;
        List<String> roles = new ArrayList<>();
        for (Player p : players) roles.add(p.role);
        int wantModules = s.moduleCount;
        if (roles.contains("mute2")) wantModules = Math.max(2, wantModules);
        if (s.poolModules && roles.contains("electric") && s.modules != null
                && !s.modules.contains("counter") && !s.modules.contains("button")) {
            // الكهربجي مالوش شغل من غير عدّاد/زرار: يبقى أخرس تاني يقسم الدليل
            for (Player p : players) if ("electric".equals(p.role)) p.role = "mute2";
            roles = new ArrayList<>();
            for (Player p : players) roles.add(p.role);
            wantModules = Math.max(2, wantModules);
        }
        g.modules = GameLogic.generateBomb(s.difficulty, s.modules, roles, wantModules, s.poolModules);
        if (s.forceChaos) {
            boolean hasChaos = false;
            for (GameLogic.Module m : g.modules) if (m.chaos) hasChaos = true;
            if (!hasChaos && g.modules.size() > 1 && !s.poolModules) {
                String chaosType = Modules62.CHAOS[GameLogic.RNG.nextInt(Modules62.CHAOS.length)];
                g.modules.set(g.modules.size() - 1, GameLogic.generate(chaosType, s.difficulty));
            }
        }
        if (s.userLevel == 0) {
            for (int i = 0; i < g.modules.size(); i++)
                if (g.modules.get(i).chaos && !s.poolModules)
                    g.modules.set(i, GameLogic.generate("calc", s.difficulty));
        }
        g.userLevel = s.userLevel;
        // 6.6.2: مسموح كل موديول من اختياراته، وحد القنبلة من حجم موديولاتها
        for (GameLogic.Module m : g.modules) {
            m.strikes = 0;
            m.allowedStrikes = GameLogic.moduleAllowedStrikes(m, s.userLevel, setStrikeAdj);
        }
        g.maxStrikes = GameLogic.bombAllowedStrikes(g.modules, s.userLevel, setStrikeAdj);
        g.surpriseFrom = s.surpriseFrom;
        g.players = players;
        g.electricSecret = 10 + GameLogic.RNG.nextInt(90);
        g.keyCode = String.valueOf(10 + GameLogic.RNG.nextInt(90));
        g.surprisesOn = s.surprises;
        g.deafSilent = "campaign".equals(s.mode) && s.stage >= 10;
        g.setup = s;
        g.scenarioIdx = s.scenarioIdx;
        return g;
    }

    private void startPassGame(boolean rotate) {
        List<Player> players = new ArrayList<>();
        Setup s;
        if (rotate && game != null) {
            List<String> roles = new ArrayList<>();
            for (Player p : game.players) roles.add(p.role);
            roles.add(0, roles.remove(roles.size() - 1));
            for (int i = 0; i < game.players.size(); i++)
                players.add(new Player(game.players.get(i).id, game.players.get(i).name, roles.get(i)));
            // مرحلة/مستوى جديد لو اتجهز setup جديد، وإلا نفس الجولة تاني
            s = setup != null && setup != game.setup ? setup : game.setup;
            s.count = players.size();
            s.scenarioIdx = GameLogic.nextScenarioIndex(game.scenarioIdx);
        } else {
            s = setup;
            List<String> roles = GameLogic.rolesForCount(s.count, setSaboteur);
            java.util.Collections.shuffle(roles, GameLogic.RNG);
            for (int i = 0; i < s.count; i++) {
                String name = s.names.get(i).trim();
                if (name.isEmpty()) name = "لاعب " + GameLogic.ar(i + 1);
                players.add(new Player("p" + i, name, roles.get(i)));
            }
            prefs.edit().putInt("count", s.count)
                    .putString("names", String.join("\n", s.names)).apply();
        }
        prefs.edit().putInt("scenarioIdx", s.scenarioIdx).apply();
        game = newGame(s, players);
        game.phase = "handover";
        game.handoverTo = 0;
        game.handoverNext = "reveal";
        room = null;
        show("play");
    }

    private void beginTimer(Game g) {
        g.started = true;
        scheduleSurprise(g);
    }

    private void scheduleSurprise(Game g) {
        if (!g.surprisesOn || !setSurprises || g.difficulty < 3) {
            g.nextSurpriseAt = 0;
            return;
        }
        int secs = g.difficulty >= 6
                ? 12 + GameLogic.RNG.nextInt(9)
                : 25 + GameLogic.RNG.nextInt(16);
        g.nextSurpriseAt = System.currentTimeMillis() + secs * 1000L;
    }

    private String inputLocked(Game g) {
        long now = System.currentTimeMillis();
        if (now < g.silenceUntil)
            return "صمت… لسه " + GameLogic.ar((int) Math.ceil((g.silenceUntil - now) / 1000.0)) + " ثواني";
        if (now < g.lockUntil)
            return "الأزرار قفلة… لسه " + GameLogic.ar((int) Math.ceil((g.lockUntil - now) / 1000.0)) + " ثواني";
        return null;
    }

    private void applyStrike(Game g) { applyStrike(g, null); }

    /** غلطة على القنبلة، وعلى الموديول نفسه لو جت منه. تجاوز أي مسموح يفجّر. */
    private void applyStrike(Game g, GameLogic.Module module) {
        if (g.finished) return;
        g.strikes++;
        if (module != null) module.strikes++;
        Player holder = room == null ? holderPlayer(g) : null;
        if (holder != null) holder.holdStrikes++;
        Player actor = playerByRole(g, "blind");
        String who = holder != null
                ? holder.name + " (" + GameLogic.ROLE_NAMES.get(holder.role) + ")"
                : actor != null ? actor.name + " (المنفّذ، اللي بينفّذ)" : "الفريق";
        String hint = GameLogic.avoidHint(
                module != null ? module.type : g.lastStrikeType);
        g.strikeLog.add(who + ": " + (g.lastWrong.isEmpty() ? "غلطة" : g.lastWrong)
                + " — تتفادى إزاي: " + hint);
        if (g.started) g.remainingMs = Math.max(0,
                g.remainingMs - GameLogic.STRIKE_PENALTY_SEC * 1000L);
        g.silenceUntil = System.currentTimeMillis() + 5000;
        stStrikes++;
        saveStats();
        sfxStrike();
        vibrate(90);
        tone(98, 0.4, 0.22, 0, 55, false);
        flashOverlay(0x55FF2222, 260);
        if (!setReduceMotion) shakeScreen();
        vibratePattern(new long[]{160, 60, 160, 60, 220});
        toast(g.started ? "غلطة: −١٥ ثانية و٥ ثواني صمت" : "غلطة: ٥ ثواني صمت");
        boolean moduleBlown = module != null && module.allowedStrikes > 0
                && module.strikes > module.allowedStrikes;
        if (moduleBlown || g.strikes > g.maxStrikes) {
            finishGame(g, false, "strikes"); return;
        }
        if (g.remainingMs <= 0) { finishGame(g, false, "time"); return; }
        if (room != null && room.isHost) {
            broadcastState();
            sendViews();
        }
        refreshPlay();
    }

    private void finishGame(Game g, boolean won, String reason) {
        if (g.finished) return;
        clearHolder(g);
        g.finished = true;
        g.won = won;
        g.loseReason = reason == null ? "" : reason;
        int solvedCount = 0;
        for (GameLogic.Module m : g.modules) if (m.solved) solvedCount++;
        stGames++;
        stModules += solvedCount;
        if (won) {
            stWins++;
            int remSec = (int) (g.remainingMs / 1000);
            if (remSec > stBest) stBest = remSec;
            g.score = remSec * 10 + g.difficulty * 100 + (g.strikes == 0 ? 500 : 0);
            // ٦.٨: نجوم الفريق بتتحسب في كل الأوضاع، والحفظ في الـprefs للمراحل بس
            g.stars = g.strikes == 0 ? 3 : g.strikes == 1 ? 2 : 1;
            if (g.stars == 3 && remSec < 15) g.stars = 2;
            if ("campaign".equals(g.mode)) {
                if (starsFor(g.stage) < g.stars)
                    prefs.edit().putInt("stars_" + g.stage, g.stars).apply();
                if (g.stage >= unlockedStage() && g.stage < GameLogic.CAMPAIGN_STAGES)
                    prefs.edit().putInt("unlocked", g.stage + 1).apply();
            }
            sfxWin();
            flashOverlay(0x334ADE80, 500);
            vibratePattern(new long[]{80, 60, 80, 60, 160, 60, 220});
        } else {
            stExplosions++;
            sfxExplosion();
            noise(0.7, 0.4);
            tone(65, 1.4, 0.3, 0.05, 30, false);
            flashOverlay(0x88FF3300, 650);
            vibratePattern(new long[]{350, 80, 300, 80, 450});
            if (!setReduceMotion) shakeScreen();
        }
        stPoints += g.score;
        stHistory.add(0, new String[]{won ? "1" : "0", g.mode,
                String.valueOf("endless".equals(g.mode) ? g.level : g.stage),
                String.valueOf(Math.max(0, g.remainingMs))});
        while (stHistory.size() > 8) stHistory.remove(stHistory.size() - 1);
        saveStats();
        if (room != null && room.isHost) {
            room.phase = "result";
            broadcastResult();
        }
        show(won ? "win" : "lose");
    }

    private long chaosStableSince;
    private boolean checkWin(Game g) {
        boolean hasNormal = false;
        for (GameLogic.Module m : g.modules) {
            if (m.chaos) { if (!m.stable) { chaosStableSince = 0; return false; } }
            else { hasNormal = true; if (!m.solved) return false; }
        }
        if (!hasNormal) {
            // قنبلة فوضى بس: لازم تفضل مستقرة ١٥ ثانية، مش فوز فوري
            long now = System.currentTimeMillis();
            if (chaosStableSince == 0) { chaosStableSince = now; return false; }
            if (now - chaosStableSince < 15000) return false;
        }
        chaosStableSince = 0;
        finishGame(g, true, "");
        return true;
    }

    private boolean allNormalSolved(Game g) {
        for (GameLogic.Module m : g.modules) if (!m.chaos && !m.solved) return false;
        return true;
    }

    private void shakeScreen() {
        contentHolder.animate().translationX(dp(10)).setDuration(60)
                .withEndAction(() -> contentHolder.animate().translationX(dp(-10)).setDuration(60)
                        .withEndAction(() -> contentHolder.animate().translationX(dp(7)).setDuration(60)
                                .withEndAction(() -> contentHolder.animate().translationX(0)
                                        .setDuration(60).start()).start()).start()).start();
    }

    private void triggerSurprise(Game g) {
        String[] kinds = {"blackout", "shake", "invert", "hide", "lock"};
        String kind = kinds[GameLogic.RNG.nextInt(kinds.length)];
        applySurpriseVisual(g, kind);
        if ("lock".equals(kind)) g.lockUntil = System.currentTimeMillis() + 5000;
        if (room != null && room.isHost) {
            room.host.broadcast("surprise", RoomNet.fields("kind", kind));
            broadcastState();
        }
        scheduleSurprise(g);
        refreshPlay();
    }

    private void applySurpriseVisual(Game g, String kind) {
        Map<String, String> msgs = new HashMap<>();
        msgs.put("blackout", "النور قطع");
        msgs.put("shake", "اهتزاز");
        msgs.put("invert", "الألوان اتعكست");
        msgs.put("hide", "المعلومات اختفت شوية");
        msgs.put("lock", "الأزرار قفلت ٥ ثواني");
        toast("مفاجأة: " + msgs.get(kind));
        switch (kind) {
            case "blackout":
                sfxBlackout();
                blackoutOverlay.setVisibility(View.VISIBLE);
                handler.postDelayed(() -> blackoutOverlay.setVisibility(View.GONE),
                        setReduceFlash ? 1800 : 4000);
                break;
            case "shake":
                sfxSurprise();
                vibratePattern(new long[]{200, 80, 200, 80, 200});
                if (!setReduceMotion) shakeScreen();
                break;
            case "invert":
                sfxSurprise();
                if (!setReduceFlash) {
                    ColorMatrix cm = new ColorMatrix(new float[]{
                            -1, 0, 0, 0, 255,
                            0, -1, 0, 0, 255,
                            0, 0, -1, 0, 255,
                            0, 0, 0, 1, 0});
                    Paint paint = new Paint();
                    paint.setColorFilter(new ColorMatrixColorFilter(cm));
                    root.setLayerType(View.LAYER_TYPE_HARDWARE, paint);
                    handler.postDelayed(() -> root.setLayerType(View.LAYER_TYPE_NONE, null), 5000);
                }
                break;
            case "hide":
                sfxSurprise();
                g.hideInfoUntil = System.currentTimeMillis() + 6000;
                handler.postDelayed(this::refreshPlay, 6100);
                break;
            default:
                sfxSurprise();
        }
        vibrate(150);
    }

    /** حركة على موديول — محلي (جهاز واحد / تدريب / هوست) أو إرسال للهوست من عميل روم. */
    private void dispatchAction(GameLogic.Module m, GameLogic.Action action) {
        if ("train".equals(screen)) {
            Train t = ensureTrain();
            GameLogic.Result res = GameLogic.applyAction(m, action,
                    new GameLogic.Ctx(false, null, t.d));
            moduleSfx(m);
            vibrate(40);
            if ("solved".equals(res.result)) {
                t.msg = "صح، الموديول اتحل. جرّب لغز جديد أو صعوبة أعلى.";
                t.msgKind = "good";
                sfxSolved();
            } else if ("wrong".equals(res.result)) {
                t.msg = "غلط، راجع الدليل وحاول تاني. التلميح: "
                        + GameLogic.moduleHint(m, new GameLogic.Ctx(false, null, t.d));
                t.msgKind = "warn";
                sfxStrike();
            } else if ("progress".equals(res.result)) {
                t.msg = res.msg != null ? res.msg : "صح، كمّل.";
                t.msgKind = "good";
                sfxGood();
            } else {
                t.msg = res.msg != null ? res.msg : "";
                t.msgKind = "info";
            }
            show("train");
            return;
        }
        Game g = currentGame();
        if (g == null || g.finished) return;
        String locked = inputLocked(g);
        if (locked != null) { toast(locked); return; }
        if (room != null && !room.isHost) {
            sendActionToHost(m, action);
            moduleSfx(m);
            vibrate(40);
            return;
        }
        doModuleAction(g, m, action);
    }

    private void moduleSfx(GameLogic.Module m) {
        switch (m.type) {
            case "wires": sfxSnip(); break;
            case "switches": sfxLever(); break;
            case "button": sfxRelease(); break;
            default: sfxClick();
        }
    }

    /** مراحل متقدمة: قص السلك الغلط يفجّر فورًا (حملة من ١٥، غيرها صعوبة ٦+). */
    private boolean advancedStage(Game g) {
        return "campaign".equals(g.mode)
                ? g.stage >= GameLogic.ADVANCED_STAGE
                : g.difficulty >= GameLogic.ADVANCED_DIFFICULTY;
    }

    /** موديولين شغالين مع بعض من المرحلة ٣ (غير الحملة: صعوبة ٣+). */
    private boolean dualModules(Game g) {
        boolean on = "campaign".equals(g.mode)
                ? g.stage >= GameLogic.DUAL_MODULE_STAGE
                : g.difficulty >= 3;
        if (!on) return false;
        int open = 0;
        for (GameLogic.Module m : g.modules) if (!m.solved) open++;
        return open >= 2;
    }

    /** الموديول التاني الشغال مع المختار (أقرب واحد لسه ما اتحلش). */
    private GameLogic.Module secondModule(Game g) {
        if (!dualModules(g)) return null;
        for (int k = 1; k <= g.modules.size(); k++) {
            GameLogic.Module cand = g.modules.get((g.selectedIdx + k) % g.modules.size());
            if (!cand.solved) return cand;
        }
        return null;
    }

    private void doModuleAction(Game g, GameLogic.Module m, GameLogic.Action action) {
        String locked = inputLocked(g);
        if (locked != null) { toast(locked); return; }
        GameLogic.Result res = GameLogic.applyAction(m, action, gameCtx(g, m));
        moduleSfx(m);
        vibrate(40);
        if ("solved".equals(res.result)) {
            if (room == null && holderPlayer(g) != null) holderPlayer(g).goodActions++;
            sfxSolved();
            flashOverlay(0x334ADE80, 220);
            vibratePattern(new long[]{60, 40, 60});
            g.lastWrong = "";
            toast(GameLogic.MODULE_NAMES.get(m.type) + " اتحل");
            if (checkWin(g)) return;
            if (allNormalSolved(g))
                toast("فضلت الفوضى: ثبّتوها كلها في نفس اللحظة");
            // انتقال أوتوماتيك للي بعده اللي لسه ما اتحلش (الفوضى آخر حاجة)
            int next = -1;
            for (int k = 1; k <= g.modules.size(); k++) {
                int idx = (g.selectedIdx + k) % g.modules.size();
                GameLogic.Module cand = g.modules.get(idx);
                if (!cand.chaos && !cand.solved) { next = idx; break; }
            }
            if (next < 0) {
                for (int k = 1; k <= g.modules.size(); k++) {
                    int idx = (g.selectedIdx + k) % g.modules.size();
                    if (!g.modules.get(idx).solved) { next = idx; break; }
                }
            }
            if (next >= 0) g.selectedIdx = next;
            g.manualPage = -2;
            if (room == null && "blind".equals(g.currentPhase)) {
                clearHolder(g);
                g.currentPhase = "deaf";
                g.phase = "handover";
                g.handoverTo = g.players.indexOf(playerByRole(g, "deaf"));
                g.handoverNext = "phase";
            }
            if (room != null && room.isHost) { broadcastState(); sendViews(); }
            refreshPlay();
        } else if ("wrong".equals(res.result)) {
            g.lastStrikeType = m.type;
            g.lastWrong = res.msg != null ? res.msg : "غلطة";
            // 6.4: في المتقدم قص السلك الغلط يفجّر فورًا، قبلها غلطة عادية
            if ("wires".equals(m.type) && advancedStage(g)) {
                if (room == null && holderPlayer(g) != null) holderPlayer(g).holdStrikes++;
                g.strikeLog.add("المنفّذ قص سلك غلط في الكابل، فانفجرت فورًا "
                        + "(مرحلة متقدمة). كان يتفادى بمراجعة أول سلك والعدد في الجدول قبل القص.");
                stStrikes++;
                saveStats();
                sfxStrike();
                finishGame(g, false, "wire");
                return;
            }
            applyStrike(g, m);
        } else if ("progress".equals(res.result)) {
            if (room == null && holderPlayer(g) != null) holderPlayer(g).goodActions++;
            if (!m.chaos) g.lastWrong = "";
            sfxGood();
            if (m.chaos && checkWin(g)) return;
            if (res.msg != null) toast(res.msg);
            if (room != null && room.isHost) { broadcastState(); sendViews(); }
            refreshPlay();
        } else {
            if (res.msg != null) toast(res.msg);
            refreshPlay();
        }
    }

    private void refreshPlay() {
        if ("play".equals(screen)) show("play");
        else if ("train".equals(screen)) show("train");
    }

    private void quitGame() {
        if (room != null) { leaveRoom(); return; }
        if (game != null) clearHolder(game);
        game = null;
        show("home");
    }

    // ------------------------------------------------------------ tick

    private long lastTickAt = System.currentTimeMillis();
    private long lastBroadcastAt;
    private long nextPulseAt, nextMusicAt;
    private int musicStep;
    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            handler.postDelayed(this, 200);
            long now = System.currentTimeMillis();
            long dt = now - lastTickAt;
            lastTickAt = now;
            if ("train".equals(screen) && train != null && train.m != null
                    && train.m.chaos && !train.m.solved) {
                Modules62.tickChaos(train.m, dt / 1000.0);
                GaugeView gauge = gaugeRefs.get(train.m.id);
                if (gauge != null) { gauge.value = train.m.vals[0]; gauge.invalidate(); }
                TextView ct = chaosTextRefs.get(train.m.id);
                if (ct != null) {
                    if ("alarm".equals(train.m.type)) {
                        ct.setText(GameLogic.ar((int) Math.ceil(train.m.vals[0])));
                        ct.setTextColor(train.m.vals[0] <= 6 ? RED : YELLOW);
                    } else {
                        ct.setText(chaosValueText(train.m));
                        ct.setTextColor(train.m.stable ? GREEN : RED);
                    }
                }
            }
            Game g = currentGame();
            if (g == null || !g.started || g.finished) return;
            boolean authority = room == null || room.isHost;
            // الوقت بيقف بس في لفة توزيع الأدوار، وبيشتغل في التسليم واللعب
            boolean frozen = now < g.freezeUntil || "reveal".equals(g.phase) || g.paused;
            // عميل روم مش أبو ساعة: الوقت مقنّع (-١) وما يتحسبش محليًا
            if (!frozen && g.remainingMs >= 0)
                g.remainingMs = Math.max(0, g.remainingMs - dt);
            int sec = (int) Math.ceil(g.remainingMs / 1000.0);
            if (sec <= 30 && sec > 0 && !g.warned30) {
                g.warned30 = true;
                sfxSurprise();
                vibratePattern(new long[]{150, 60, 150});
                toast("آخر ٣٠ ثانية");
            }
            // تنبيهات أبو ساعة المجدولة: من غير رقم يتسرب لغيره
            if (playerByRole(g, "watch") != null && g.remainingMs >= 0
                    && (sec == 60 || sec == 30 || sec == 10)
                    && sec != g.lastWatchAlertSec) {
                g.lastWatchAlertSec = sec;
                toast("تنبيه أبو ساعة: افتح دورك وأعلن الوقت");
                vibratePattern(new long[]{90, 60, 90});
            }
            if (sec <= 10 && sec > 0 && sec != g.lastTickSec) {
                g.lastTickSec = sec;
                sfxTick();
            }
            // فوضى حية + قرص التدوير + نبض آخر ٣٠ ثانية
            if (authority && !frozen) {
                for (GameLogic.Module m : g.modules) {
                    if (!m.chaos) continue;
                    int event = Modules62.tickChaos(m, dt / 1000.0);
                    if (event == 1) {
                        g.lastWrong = "الإنذار رن وانتو مش مسكّتينه";
                        g.lastStrikeType = m.type;
                        applyStrike(g, m);
                        return;
                    }
                }
                if (checkWin(g)) return;
            }
            for (GameLogic.Module m : g.modules) {
                if (!m.chaos) continue;
                GaugeView gauge = gaugeRefs.get(m.id);
                if (gauge != null) { gauge.value = m.vals[0]; gauge.invalidate(); }
                TextView ct = chaosTextRefs.get(m.id);
                if (ct != null) {
                    if ("alarm".equals(m.type)) {
                        ct.setText(GameLogic.ar((int) Math.ceil(m.vals[0])));
                        ct.setTextColor(m.vals[0] <= 6 ? RED : YELLOW);
                    } else {
                        ct.setText(chaosValueText(m));
                        ct.setTextColor("train".equals(screen)
                                ? (m.stable ? GREEN : RED) : TEXT);
                    }
                }
            }
            if (dialRef != null && dialModule != null && !dialModule.solved) {
                dialAngleVal = (dialAngleVal + dialModule.nums[1] * dt / 1000.0) % 360;
                dialRef.angle = dialAngleVal;
                dialRef.invalidate();
                if (dialTextRef != null && dialTextRef.getText().toString().startsWith("الإبرة"))
                    dialTextRef.setText("الإبرة عند "
                            + GameLogic.ar((int) dialAngleVal) + " درجة");
            }
            if (sec <= 30 && sec > 0) {
                if (timerNumView != null && !setReduceMotion && !setReduceFlash) {
                    float scale = 1f + 0.06f * (float) Math.abs(Math.sin(now / 220.0));
                    timerNumView.setScaleX(scale);
                    timerNumView.setScaleY(scale);
                }
                if (sec % 10 == 0 && sec != g.lastWarnSec) {
                    g.lastWarnSec = sec;
                    vibrate(70);
                }
            } else if (timerNumView != null) {
                timerNumView.setScaleX(1f);
                timerNumView.setScaleY(1f);
            }
            updateTimerViews(g, now);
            tensionTick(g, now);
            if (!authority) return;
            if (g.nextSurpriseAt > 0 && now >= g.nextSurpriseAt) triggerSurprise(g);
            if (authority && g.remainingMs <= 0) { finishGame(g, false, "time"); return; }
            if (room != null && room.isHost && now - lastBroadcastAt > 500) {
                lastBroadcastAt = now;
                broadcastState();
            }
        }
    };

    /**
     * إحساس الجولة 6.5: نبض وموسيقى خلفية واحمرار بيتصاعدوا مع الخطر،
     * ومتدرجين بمستوى الصعوبة (سهل أهدى ومتأخر، فوضى متوتر من بدري).
     * كله خفيف: نغمات مركبة بسقف الخيوط الحالي وفيو احمرار واحد.
     */
    private void tensionTick(Game g, long now) {
        if (g.remainingMs < 0) return; // وقت مقنّع عند عميل مش أبو ساعة
        if (!g.started || g.finished || !"play".equals(screen)) {
            if (dangerOverlay != null && flashToken == 0)
                dangerOverlay.setBackgroundColor(0x00000000);
            return;
        }
        double frac = g.timeSec > 0 ? g.remainingMs / (g.timeSec * 1000.0) : 1;
        int lv = g.userLevel; // ٠ سهل .. ٣ فوضى
        double danger = Math.max(0, Math.min(1,
                (1 - frac) * (0.55 + lv * 0.22) + (g.remainingMs <= 30000 ? 0.35 : 0)
                        + (g.remainingMs <= 10000 ? 0.35 : 0)));
        // احمرار آخر الثواني (أبدر وأقوى في الصعب، أخف مع تقليل الوميض)
        long redFrom = lv >= 3 ? 20000 : lv == 2 ? 15000 : lv == 1 ? 10000 : 7000;
        if (dangerOverlay != null && g.remainingMs <= redFrom && g.remainingMs > 0) {
            double pulse = 0.5 + 0.5 * Math.sin(now / (g.remainingMs <= 5000 ? 130.0 : 240.0));
            int alpha = (int) ((setReduceFlash ? 26 : 58) * (0.45 + 0.55 * pulse)
                    * (1 - g.remainingMs / (double) redFrom * 0.5));
            dangerOverlay.setBackgroundColor((alpha << 24) | 0xFF1A00);
        } else if (dangerOverlay != null && flashToken == 0) {
            dangerOverlay.setBackgroundColor(0x00000000);
        }
        // نبض قلب يسرع: سهل يبدأ متأخر، فوضى من أول الجولة
        long pulseEvery = g.remainingMs <= 5000 ? 520
                : g.remainingMs <= 10000 ? 760
                : g.remainingMs <= 30000 ? 1150
                : lv >= 3 ? 1900 : lv == 2 ? 2600 : 0;
        if (pulseEvery > 0 && now >= nextPulseAt) {
            nextPulseAt = now + pulseEvery;
            sfxHeartbeat(danger);
            if (g.remainingMs <= 10000) sfxAlarmPulse();
            if (g.remainingMs <= 5000) vibrate(45);
        }
        // خلفية صوتية: نغمات واطية متقطعة، إيقاعها ونغمتها يعلى مع الخطر
        long musicEvery = lv == 0 && frac > 0.45 ? 0
                : danger > 0.75 ? 620 : danger > 0.5 ? 920
                : danger > 0.3 ? 1350 : 1900;
        if (musicEvery > 0 && now >= nextMusicAt) {
            nextMusicAt = now + musicEvery;
            int[] bass = {110, 110, 131, 98, 110, 110, 147, 98};
            int[] tense = {220, 233, 220, 262, 220, 233, 311, 262};
            int note = danger > 0.55 ? tense[musicStep % tense.length]
                    : bass[musicStep % bass.length];
            musicStep++;
            tone(note, 0.32, 0.045 + danger * 0.05, 0, 0, false);
            if (danger > 0.7) tone(note * 2, 0.16, 0.028, 0.08, 0, true);
        }
    }

    private void updateTimerViews(Game g, long now) {
        if (timerNumView != null && timerShowsExact && g.remainingMs >= 0) {
            timerNumView.setText(GameLogic.fmtClock(g.remainingMs));
            timerNumView.setTextColor(g.remainingMs <= 30000 ? RED : YELLOW);
        }
        if (timeBarFill != null && timeBarTotalSec > 0 && timerShowsExact
                && g.remainingMs >= 0) {
            // scale بدل تغيير layout كل tick (كان بيجبر قياس ورسم الشاشة كلها)
            float frac = Math.max(0f, Math.min(1f,
                    g.remainingMs / (timeBarTotalSec * 1000f)));
            timeBarFill.setPivotX(0f);
            timeBarFill.setScaleX(frac);
            int want = g.remainingMs <= 30000 ? RED : YELLOW;
            Object tag = timeBarFill.getTag();
            if (tag == null || (Integer) tag != want) {
                timeBarFill.setTag(want);
                timeBarFill.setBackground(solidBg(want, 999));
            }
        }
        if (silenceView != null) {
            if (now < g.freezeUntil) {
                silenceView.setText("المؤقت مجمّد… "
                        + GameLogic.ar((int) Math.ceil((g.freezeUntil - now) / 1000.0)));
                silenceView.setVisibility(View.VISIBLE);
            } else if (now < g.silenceUntil) {
                silenceView.setText("غلطة: −١٥ ثانية و٥ ثواني صمت… "
                        + GameLogic.ar((int) Math.ceil((g.silenceUntil - now) / 1000.0)));
                silenceView.setVisibility(View.VISIBLE);
            } else if (now < g.lockUntil) {
                silenceView.setText("الأزرار قفلة… "
                        + GameLogic.ar((int) Math.ceil((g.lockUntil - now) / 1000.0)));
                silenceView.setVisibility(View.VISIBLE);
            } else if (silenceView.getVisibility() == View.VISIBLE) {
                silenceView.setVisibility(View.GONE);
                refreshPlay();
            }
        }
    }

    // ------------------------------------------------------------ play screens

    private View scrPlay() {
        if (room != null && "play".equals(room.phase)) return scrPlayRoom();
        if (game == null) return scrHome();
        Game g = game;
        switch (g.phase) {
            case "handover": return scrHandover(g);
            case "reveal": return scrReveal(g);
            case "peek": return scrPeek(g);
            case "peekSelf": {
                String r = g.peekRole != null ? g.peekRole : g.currentPhase;
                return scrPeekSelf(g, r, playerNameForRole(g, r));
            }
            default: return scrPlayPass(g);
        }
    }

    private View scrHandover(Game g) {
        Player to = g.players.get(g.handoverTo);
        LinearLayout col = vcol();
        col.setGravity(Gravity.CENTER);
        col.setBackgroundColor(0xFF000000);
        col.setPadding(dp(24), dp(24), dp(24), dp(24));

        FrameLayout circle = new FrameLayout(this);
        GradientDrawable cg = solidBg(CARD, 999);
        cg.setStroke(Math.max(1, dp(1)), CARD_STROKE);
        circle.setBackground(cg);
        ImageView hand = icon(R.drawable.ic_hand, 64, YELLOW);
        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(dp(64), dp(64));
        hlp.gravity = Gravity.CENTER;
        circle.addView(hand, hlp);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(64), dp(64));
        clp.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(circle, clp);

        col.addView(scenarioStrip(g), matchWrap(0, 8));
        TextView title = text("سلّم الموبايل\nللي بعده", 22, TEXT, tBold);
        title.setGravity(Gravity.CENTER);
        title.setLineSpacing(0, 1.25f);
        col.addView(title, matchWrap(12, 0));
        // 6.9.1: في شاشة القفل السطر ده مكرر وبيدفع الساعة تحت الشاشة
        if (!"phase".equals(g.handoverNext)) {
            TextView sub = text("متبصش على الشاشة وانت بتسلّم.\nالدور اللي جاي سرّي لصاحبه بس.",
                    14.5f, MUTED, tReg);
            sub.setGravity(Gravity.CENTER);
            sub.setLineSpacing(0, 1.55f);
            col.addView(sub, matchWrap(8, 0));
        }

        LinearLayout chain = hrow();
        chain.setGravity(Gravity.CENTER);
        for (int i = 0; i < g.players.size(); i++) {
            Player p = g.players.get(i);
            boolean done = "reveal".equals(g.handoverNext) && i < g.handoverTo;
            boolean cur = i == g.handoverTo;
            int color = done ? GREEN : cur ? YELLOW : 0xFF2A333F;
            FrameLayout av = avatarCircle(color, cur ? 46 : 38,
                    done ? R.drawable.ic_check : 0, done ? null : p.name);
            if (cur) av.setElevation(dp(10));
            chain.addView(av);
            if (i < g.players.size() - 1) {
                View link = new View(this);
                link.setBackground(solidBg(CARD_STROKE, 999));
                LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(dp(30), dp(4));
                llp.gravity = Gravity.CENTER_VERTICAL;
                chain.addView(link, llp);
            }
        }
        col.addView(chain, matchWrap(10, 0));

        TextView turn = new TextView(this);
        SpannableString ts = new SpannableString("الدور على " + to.name);
        ts.setSpan(new ForegroundColorSpan(YELLOW), 10, ts.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        turn.setText(ts);
        turn.setTextSize(20);
        turn.setTextColor(TEXT);
        turn.setTypeface(tReg);
        turn.setGravity(Gravity.CENTER);
        col.addView(turn, matchWrap(10, 6));

        String btnLabel;
        int btnKind;
        int btnIcon;
        if ("reveal".equals(g.handoverNext) || "peek".equals(g.handoverNext)) {
            btnLabel = "أنا " + to.name + " — شوف دوري";
            btnKind = BTN_GREEN;
            btnIcon = R.drawable.ic_eye;
        } else {
            btnLabel = "أنا " + to.name + "، جاهز";
            btnKind = BTN_PRIMARY;
            btnIcon = R.drawable.ic_hand;
        }
        col.addView(button(btnLabel, btnIcon, btnKind, 64, () -> {
            setHolder(g, to);
            if ("reveal".equals(g.handoverNext)) {
                roleGuideTab = false;
                g.revealIdx = g.handoverTo;
                g.phase = "reveal";
            } else if ("peek".equals(g.handoverNext)) {
                g.phase = "peek";
            } else {
                g.paused = false;
                g.phase = "play";
                if (!g.started) beginTimer(g);
            }
            show("play");
        }));
        TextView note = text(g.paused ? "الساعة واقفة — دوس لما تكونوا جاهزين"
                : g.started ? "الساعة شغالة، سلّم بسرعة"
                : "الساعة واقفة لحد ما تبدأ الجولة", 14.5f, MUTED, tReg);
        note.setGravity(Gravity.CENTER);
        col.addView(note, matchWrap(10, 0));
        // المؤقت شغال في القفل، بس الرقم لأبو ساعة بس لو موجود
        boolean watchPresent = playerByRole(g, "watch") != null;
        TextView clock = text(watchPresent ? "--:--" : GameLogic.fmtClock(g.remainingMs), 32,
                g.started && !watchPresent && g.remainingMs <= 30000 ? RED : YELLOW, tBold);
        timerShowsExact = !watchPresent;
        clock.setGravity(Gravity.CENTER);
        clock.setIncludeFontPadding(true);
        clock.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        timerNumView = clock;
        col.addView(clock, matchWrap(10, 0));
        // أي لاعب يقدر يفتح دوره تاني لو نساه — من القفل وبيرجع للقفل
        if ("phase".equals(g.handoverNext)) {
            TextView again = text("نسيت دورك؟ افتحه لوحدك:", 15, MUTED, tReg);
            again.setGravity(Gravity.CENTER);
            col.addView(again, matchWrap(18, 10));
            LinearLayout row = hrow();
            row.setGravity(Gravity.CENTER);
            for (Player pl : g.players) {
                View b = button("دوري · " + pl.name, R.drawable.ic_lock, BTN_GHOST, 54, () -> {
                    setHolder(g, pl);
                    roleGuideTab = false;
                    peekFromLock = true;
                    g.peekRole = pl.role;
                    g.phase = "peekSelf";
                    show("play");
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.setMarginEnd(dp(8));
                row.addView(b, lp);
            }
            HorizontalScrollView hsv = new HorizontalScrollView(this);
            hsv.setHorizontalScrollBarEnabled(false);
            hsv.addView(row);
            col.addView(hsv);
        }
        // 6.9: على شاشة ٣٦٠×٦٤٠ الساعة وسطر «نسيت دورك؟» كانوا بيتزقوا بره الشاشة
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(col);
        return sv;
    }

    private View scrReveal(Game g) {
        Player p = g.players.get(g.revealIdx);
        boolean last = g.revealIdx >= g.players.size() - 1;
        LinearLayout col = vcol();
        col.setPadding(dp(18), dp(20), dp(18), dp(40));
        TextView head = text("دورك في المرحلة دي يا " + p.name + " — محدش يبص",
                16, MUTED, tReg);
        head.setGravity(Gravity.CENTER);
        col.addView(head, matchWrap(0, 14));
        col.addView(scenarioStrip(g), matchWrap(0, 12));
        TextView intro = text(GameLogic.scenarioAt(g.scenarioIdx).intro, 15.5f, MUTED, tReg);
        intro.setGravity(Gravity.CENTER);
        intro.setLineSpacing(0, 1.5f);
        col.addView(intro, matchWrap(0, 14));
        col.addView(roleTabs(g, p.role, p.name), matchWrap(0, 14));
        TextView note = text("الأدوار بتتبدل كل مرحلة.", 14.5f, MUTED, tReg);
        note.setGravity(Gravity.CENTER);
        col.addView(note, matchWrap(0, 14));
        col.addView(button(last ? "شفت دوري، جاهز" : "شفت دوري، سلّم اللي بعده",
                R.drawable.ic_check, BTN_PRIMARY, 64, () -> {
                    clearHolder(g);
                    if (last) {
                        g.currentPhase = "deaf";
                        g.phase = "handover";
                        g.handoverTo = g.players.indexOf(playerByRole(g, "deaf"));
                        g.handoverNext = "phase";
                    } else {
                        g.phase = "handover";
                        g.handoverTo = g.revealIdx + 1;
                        g.handoverNext = "reveal";
                    }
                    show("play");
                }), matchWrap(0, 12));
        TextView confirm = text("أكّد " + GameLogic.ar(g.revealIdx + 1) + " من "
                + GameLogic.ar(g.players.size()) + " — والساعة هتبدأ مع دور المنفّذ",
                14.5f, MUTED, tReg);
        confirm.setGravity(Gravity.CENTER);
        col.addView(confirm);
        return pageNoTabs(col);
    }

    private View miniRoles(Game g, String myRole) {
        LinearLayout grid = vcol();
        List<Player> others = new ArrayList<>();
        for (Player p : g.players) if (!p.role.equals(myRole)) others.add(p);
        for (int r = 0; r < others.size(); r += 2) {
            LinearLayout row = hrow();
            for (int c = 0; c < 2 && r + c < others.size(); c++) {
                Player p = others.get(r + c);
                boolean hidden = "saboteur".equals(p.role) || "witness".equals(p.role);
                LinearLayout cell = hrow();
                cell.setGravity(Gravity.CENTER_VERTICAL);
                cell.setPadding(dp(14), dp(12), dp(14), dp(12));
                cell.setBackground(cardGradient());
                cell.setElevation(dp(4));
                cell.addView(icon(hidden ? R.drawable.ic_lock : roleIcon(p.role), 28,
                        hidden ? MUTED : GameLogic.ROLE_COLORS.get(p.role)),
                        new LinearLayout.LayoutParams(dp(28), dp(28)));
                LinearLayout texts = vcol();
                texts.addView(text(p.name, 14, MUTED, tReg));
                texts.addView(text(hidden ? "دوره سرّي" : GameLogic.ROLE_SHORT.get(p.role),
                        17, TEXT, tBold));
                LinearLayout.LayoutParams tlp = wrapWrap();
                tlp.setMarginStart(dp(10));
                cell.addView(texts, tlp);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (c > 0) lp.setMarginStart(dp(12));
                row.addView(cell, lp);
            }
            grid.addView(row, matchWrap(0, 12));
        }
        return grid;
    }

    private View extraRolesCard() {
        LinearLayout c = card();
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView t = text("أدوار إضافية لو العدد زاد لحد ٦", 14.5f, MUTED, tReg);
        t.setGravity(Gravity.CENTER);
        c.addView(t, matchWrap(0, 12));
        FlowLayout row = wrapChips();
        for (String r : new String[]{"watch", "electric"}) {
            row.addView(chipCell(chip(GameLogic.ROLE_NAMES.get(r), roleIcon(r), false, null)));
        }
        row.addView(chipCell(chip("المخرب (اختياري)", R.drawable.ic_eye, false, null)));
        c.addView(row);
        return c;
    }

    /** كارت الساعة (نسخة ١): الرقم شمال، «الوقت اللي فاضل» يمين،
     *  مربعات الغلطات تحت شمال، وشريط تقدم بعرض الكارت. */
    /** شريط علوي واحد صغير: الدور والجو والوقت والغلطات، من غير ما ياخد مساحة اللعبة. */
    private View playTopStrip(Game g, Player player, String role, String tagText,
                              boolean showTimer) {
        int color = GameLogic.ROLE_COLORS.get(role);
        LinearLayout card = card();
        card.setPadding(dp(12), dp(9), dp(12), dp(9));
        GradientDrawable bg = solidBg(0xFF10151C, 14);
        bg.setStroke(Math.max(2, dp(2)), color);
        card.setBackground(bg);

        LinearLayout row = hrow();
        row.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(row);

        row.addView(avatarCircle(color, 34, roleIcon(role), null));

        LinearLayout texts = vcol();
        // 6.9.1: الدور والاسم في سطر، والتعليمة + رقم الموديول في السطر اللي تحته
        String line = GameLogic.ROLE_NAMES.get(role)
                + (player != null && player.name != null && !player.name.isEmpty()
                        ? " · " + player.name : "");
        TextView name = text(line, 15.5f, TEXT, tBold);
        name.setSingleLine(true);
        name.setMaxLines(1);
        name.setAutoSizeTextTypeUniformWithConfiguration(10, 15, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        texts.addView(name);
        GameLogic.Scenario sc = GameLogic.scenarioAt(g.scenarioIdx);
        int solved = 0;
        for (GameLogic.Module mm : g.modules) if (mm.solved) solved++;
        TextView sub = text((tagText != null && !tagText.isEmpty() ? tagText + " · " : "")
                + "موديول " + GameLogic.ar(Math.min(solved + 1, g.modules.size()))
                + "/" + GameLogic.ar(g.modules.size()), 12.5f, MUTED, tReg);
        sub.setSingleLine(true);
        sub.setMaxLines(1);
        sub.setAutoSizeTextTypeUniformWithConfiguration(9, 12, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        texts.addView(sub);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(dp(10));
        row.addView(texts, tlp);

        // 6.9.1: الساعة والغلطات فوق بعض في عمود واحد بدل ما يزنقوا اسم الدور
        boolean low = g.remainingMs <= 30000 && g.started;
        LinearLayout right = vcol();
        right.setGravity(Gravity.CENTER);
        TextView timer = text(showTimer ? GameLogic.fmtClock(g.remainingMs) : "--:--",
                21, !g.started || !showTimer ? FAINT : low ? RED : YELLOW, tBold);
        timer.setIncludeFontPadding(true);
        timer.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        timer.setGravity(Gravity.CENTER);
        timerNumView = timer;
        timerShowsExact = showTimer;
        right.addView(timer);
        TextView st = text("غلطات " + GameLogic.ar(g.strikes) + "/"
                + GameLogic.ar(g.maxStrikes), 11.5f, g.strikes > 0 ? RED : MUTED, tMed);
        st.setGravity(Gravity.CENTER);
        st.setSingleLine(true);
        right.addView(st);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.setMarginStart(dp(10));
        row.addView(right, rlp);
        return card;
    }

    private View timerCard(Game g, boolean showTimer) {
        LinearLayout col = vcol();
        int solved = 0;
        for (GameLogic.Module m : g.modules) if (m.solved) solved++;
        String where = "campaign".equals(g.mode)
                ? "المرحلة " + GameLogic.ar(g.stage) + " · صعوبة: " + LEVEL_NAMES[g.userLevel]
                : "endless".equals(g.mode) ? "بلا نهاية · مستوى " + GameLogic.ar(g.level)
                : "room".equals(g.mode) ? "روم · صعوبة: " + LEVEL_NAMES[g.userLevel]
                : "مخصص · صعوبة: " + LEVEL_NAMES[g.userLevel];
        TextView head = text(where + " · موديول "
                + GameLogic.ar(Math.min(solved + 1, g.modules.size()))
                + " من " + GameLogic.ar(g.modules.size()), 15, MUTED, tMed);
        head.setGravity(Gravity.CENTER);
        col.addView(head, matchWrap(0, 10));

        LinearLayout card = card();
        card.setPadding(dp(18), dp(14), dp(18), dp(16));
        boolean low = g.remainingMs <= 30000 && g.started;
        LinearLayout row1 = hrow();
        row1.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        row1.setGravity(Gravity.CENTER_VERTICAL);
        TextView timer = text(showTimer ? GameLogic.fmtClock(g.remainingMs) : "--:--",
                56, !g.started || !showTimer ? FAINT : low ? RED : YELLOW, tBold);
        timer.setIncludeFontPadding(true);
        timer.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        timerNumView = timer;
        timerShowsExact = showTimer;
        row1.addView(timer);
        LinearLayout labels = vcol();
        labels.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView label = text(showTimer ? "الوقت اللي فاضل" : "أبو ساعة بس اللي شايف الوقت",
                16, MUTED, tReg);
        label.setGravity(Gravity.END);
        labels.addView(label);
        if (low && showTimer) {
            TextView warn = text("آخر ٣٠ ثانية: نبض وتنبيه", 14.5f, RED, tBold);
            warn.setGravity(Gravity.END);
            labels.addView(warn, matchWrap(2, 0));
        }
        if (!g.started) {
            TextView wait = text("الساعة هتبدأ مع دور المنفّذ", 14.5f, YELLOW, tBold);
            wait.setGravity(Gravity.END);
            labels.addView(wait, matchWrap(2, 0));
        }
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        llp.setMarginStart(dp(14));
        row1.addView(labels, llp);
        card.addView(row1);

        LinearLayout row2 = hrow();
        row2.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        row2.setGravity(Gravity.CENTER_VERTICAL);
        boolean showStrikes = showTimer || playerByRole(g, "watch") == null;
        if (showStrikes) {
            LinearLayout boxes = hrow();
            boxes.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            for (int i = 0; i < g.maxStrikes; i++) {
                View box = new View(this);
                GradientDrawable bg = solidBg(i < g.strikes ? RED : 0xFF232B34, 8);
                if (i >= g.strikes) bg.setStroke(Math.max(1, dp(1)), CARD_STROKE);
                box.setBackground(bg);
                box.setElevation(dp(3));
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(30), dp(30));
                if (i > 0) blp.setMarginStart(dp(7));
                boxes.addView(box, blp);
            }
            row2.addView(boxes);
        }
        TextView strikesLabel = text(showStrikes
                ? "الغلطات " + GameLogic.ar(g.strikes) + " من "
                  + GameLogic.ar(g.maxStrikes) + " مسموحة للقنبلة"
                : "مسموح القنبلة " + GameLogic.ar(g.maxStrikes)
                  + " غلطة · العدد مع أبو ساعة", 14.5f, MUTED, tReg);
        strikesLabel.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        slp.setMarginStart(dp(12));
        strikesLabel.setGravity(Gravity.END);
        row2.addView(strikesLabel, slp);
        card.addView(row2, matchWrap(10, 0));

        FrameLayout track = new FrameLayout(this);
        track.setBackground(solidBg(0xFF2A333F, 999));
        View fill = new View(this);
        fill.setBackground(solidBg(!g.started ? FAINT : low ? RED : YELLOW, 999));
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(0, dp(9));
        flp.gravity = Gravity.START;
        track.addView(fill, flp);
        timeBarFill = fill;
        timeBarTotalSec = g.timeSec;
        card.addView(track, matchWrap(14, 0));
        track.post(() -> {
            flp.width = showTimer ? (int) (track.getWidth()
                    * Math.max(0, g.remainingMs) / (g.timeSec * 1000f)) : 0;
            fill.setLayoutParams(flp);
        });

        TextView silence = banner("", 1);
        silence.setVisibility(View.GONE);
        silenceView = silence;
        card.addView(silence, matchWrap(12, 0));
        col.addView(card);
        return col;
    }

    /** كارت الدور (نسخة ١): دايرة اللون شمال وزر «دليلي» يفتح كتاب الدور. */
    private View roleStrip(String playerName, String role, String tagText) {
        return roleStrip(playerName, role, tagText, currentGame());
    }

    private View roleStrip(String playerName, String role, String tagText, Game g) {
        LinearLayout card = hrow();
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(18), dp(14), dp(18), dp(14));
        GradientDrawable bg = cardGradient();
        bg.setStroke(Math.max(1, dp(1)),
                (GameLogic.ROLE_COLORS.get(role) & 0x00FFFFFF) | 0x73000000);
        card.setBackground(bg);
        card.setElevation(dp(6));
        LinearLayout texts = vcol();
        texts.addView(text("دورك دلوقتي — " + playerName, 14.5f, MUTED, tReg));
        TextView name = text(GameLogic.ROLE_NAMES.get(role), 24, TEXT, tBold);
        name.setIncludeFontPadding(true);
        texts.addView(name);
        card.addView(texts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (tagText != null && !tagText.isEmpty()) {
            TextView t = tag(tagText, BG, YELLOW);
            LinearLayout.LayoutParams tlp = wrapWrap();
            tlp.setMarginEnd(dp(10));
            card.addView(t, tlp);
        }
        if (g != null) {
            View guideBtn = button("دليلي", R.drawable.ic_book, BTN_GHOST, 48,
                    () -> openBook(role, visibleModules(g, role), "play", 3,
                            false));
            LinearLayout.LayoutParams glp = wrapWrap();
            glp.setMarginEnd(dp(10));
            card.addView(guideBtn, glp);
        }
        card.addView(avatarCircle(GameLogic.ROLE_COLORS.get(role), 52, roleIcon(role), null));
        return card;
    }

    private View moduleTabs(Game g) {
        LinearLayout row = hrow();
        for (int i = 0; i < g.modules.size(); i++) {
            GameLogic.Module m = g.modules.get(i);
            final int idx = i;
            View c = chip(GameLogic.MODULE_NAMES.get(m.type)
                            + (m.solved || (m.chaos && m.stable) ? " ✓" : ""),
                    m.solved || (m.chaos && m.stable)
                            ? R.drawable.ic_check : moduleIcon(m.type),
                    g.selectedIdx == i, () -> {
                        g.selectedIdx = idx;
                        g.manualPage = -2;
                        refreshPlay();
                    });
            if (m.solved && g.selectedIdx != i) c.setAlpha(0.55f);
            LinearLayout.LayoutParams lp = wrapWrap();
            lp.setMarginEnd(dp(8));
            c.setLayoutParams(lp);
            row.addView(c);
        }
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.addView(row);
        return hsv;
    }

    /** الموديول التاني تحت الأول لما الاتنين شغالين مع بعض (من مرحلة ٣). */
    private View secondModuleView(Game g, String role) {
        GameLogic.Module m2 = secondModule(g);
        if (m2 == null) return null;
        LinearLayout wrap = vcol();
        TextView h = text("والموديول ده شغال معاه في نفس الوقت: "
                + GameLogic.MODULE_NAMES.get(m2.type), 17, YELLOW, tBold);
        h.setIncludeFontPadding(true);
        wrap.addView(h, matchWrap(16, 10));
        if ("mute".equals(role) || "mute2".equals(role) || "witness".equals(role) || "saboteur".equals(role)) {
            wrap.addView(explainBox(role, m2.type), matchWrap(0, 10));
            int idx2 = g.modules.indexOf(m2);
            boolean split = playerByRole(g, "mute2") != null;
            boolean mine = !split || "witness".equals(role) || "saboteur".equals(role)
                    || ("mute".equals(role) && idx2 % 2 == 0)
                    || ("mute2".equals(role) && idx2 % 2 == 1);
            if (mine && m2.tableHead != null) wrap.addView(paperTable(m2));
            else wrap.addView(banner("جدول الموديول ده مع صاحب الدليل التاني.", 0));
        } else if ("blind".equals(role)) {
            wrap.addView(renderModule(m2, true, true, false,
                    hasCodeHolder(g), false));
        } else {
            wrap.addView(renderModule(m2, false, false, "memory".equals(m2.type),
                    hasCodeHolder(g), false));
        }
        return wrap;
    }

    private View scrPlayPass(Game g) {
        String phaseRole = g.currentPhase;
        Player player = playerByRole(g, phaseRole);
        GameLogic.Module m = g.modules.get(g.selectedIdx);
        boolean hasWatch = playerByRole(g, "watch") != null;

        LinearLayout col = vcol();
        col.setPadding(dp(18), dp(14), dp(18), dp(40));
        String tagText = "deaf".equals(phaseRole)
                ? (g.deafSilent ? "شاور بس" : "إنت بس تتكلم")
                : "mute".equals(phaseRole) ? "شاور بس" : "إنت اللي تنفّذ";
        col.addView(playTopStrip(g, player, phaseRole, tagText, !hasWatch), matchWrap(0, 10));
        col.addView(moduleTabs(g), matchWrap(4, 14));
        if (!g.lastWrong.isEmpty())
            col.addView(banner(g.lastWrong, 1), matchWrap(0, 14));

        View body;
        if ("deaf".equals(phaseRole)) {
            body = renderModule(m, false, false, "memory".equals(m.type),
                    hasCodeHolder(g), false);
        } else if ("mute".equals(phaseRole)) {
            body = manualBook(g, "mute");
        } else {
            body = renderModule(m, true, true, false,
                    hasCodeHolder(g), false);
        }
        col.addView(body);
        View second = secondModuleView(g, phaseRole);
        if (second != null) col.addView(second);
        View spacer = new View(this);
        col.addView(spacer, matchWrap(14, 0));

        String nextRole = "deaf".equals(phaseRole) ? "mute"
                : "mute".equals(phaseRole) ? "blind" : "deaf";
        Player nextPlayer = playerByRole(g, nextRole);
        // الكلام مسموح للوصّاف بس، وأول مرحلتين تدريب الكلام فيهم للكل
        boolean talkCounted = g.stage > 2 && !"deaf".equals(phaseRole);
        View talkButton = talkCounted
                ? button("حد اتكلم", R.drawable.ic_mouthoff, BTN_DANGER, 60, () -> {
                    if (System.currentTimeMillis() < g.silenceUntil) {
                        toast("لسه في صمت، استنوا شوية");
                        return;
                    }
                    g.lastWrong = "حد اتكلم وهو ممنوع";
                    applyStrike(g);
                })
                : new View(this);
        col.addView(buttonRow(
                talkButton,
                button("شوف دوري", R.drawable.ic_eye, BTN_GREEN, 60, () -> {
                    roleGuideTab = false;
                    g.phase = "peekSelf";
                    show("play");
                }),
                button("إيقاف", R.drawable.ic_lock, BTN_GHOST, 60, () -> {
                    g.paused = true;
                    Player holder = playerByRole(g, g.currentPhase);
                    g.handoverTo = holder == null ? 0 : Math.max(0, g.players.indexOf(holder));
                    g.handoverNext = "phase";
                    g.phase = "handover";
                    show("play");
                })), matchWrap(0, 12));
        col.addView(button("سلّم ل" + nextPlayer.name, R.drawable.ic_hand,
                BTN_PRIMARY, 64, () -> {
                    clearHolder(g);
                    g.currentPhase = nextRole;
                    g.phase = "handover";
                    g.handoverTo = g.players.indexOf(nextPlayer);
                    g.handoverNext = "phase";
                    show("play");
                }), matchWrap(0, 12));

        List<String> peekRoles = new ArrayList<>();
        for (String r : new String[]{"watch", "electric", "mute2", "saboteur"})
            if (playerByRole(g, r) != null) peekRoles.add(r);
        if (!peekRoles.isEmpty()) {
            LinearLayout row = hrow();
            for (String r : peekRoles) {
                View b = button(GameLogic.ROLE_NAMES.get(r), roleIcon(r), BTN_GHOST, 52, () -> {
                    clearHolder(g);
                    g.peekRole = r;
                    g.returnPhase = g.currentPhase;
                    g.phase = "handover";
                    g.handoverTo = g.players.indexOf(playerByRole(g, r));
                    g.handoverNext = "peek";
                    show("play");
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.setMarginEnd(dp(8));
                row.addView(b, lp);
            }
            HorizontalScrollView hsv = new HorizontalScrollView(this);
            hsv.setHorizontalScrollBarEnabled(false);
            hsv.addView(row);
            col.addView(hsv, matchWrap(0, 12));
        }
        col.addView(button("انسحاب", 0, BTN_GHOST, 52, this::quitGame));
        return pageNoTabs(col);
    }

    private View scrPeekSelf(Game g, String role, String name) {
        LinearLayout col = vcol();
        col.setPadding(dp(18), dp(20), dp(18), dp(40));
        col.addView(roleTabs(g, role, name), matchWrap(0, 16));
        col.addView(button(peekFromLock ? "خلصت — اقفل وسلّم" : "شفت دوري، ارجع للعب",
                R.drawable.ic_check, BTN_PRIMARY, 64,
                () -> {
                    if (room != null) {
                        room.roleStage = 2;
                    } else if (peekFromLock) {
                        peekFromLock = false;
                        clearHolder(g);
                        g.phase = "handover";
                        g.handoverNext = "phase";
                    } else {
                        g.phase = "play";
                    }
                    show("play");
                }));
        return pageNoTabs(col);
    }

    private View scrPeek(Game g) {
        String role = g.peekRole;
        Player player = playerByRole(g, role);
        LinearLayout col = vcol();
        col.setPadding(dp(18), dp(20), dp(18), dp(40));
        TextView head = text(player.name + " — " + GameLogic.ROLE_NAMES.get(role),
                16, MUTED, tReg);
        head.setGravity(Gravity.CENTER);
        col.addView(head, matchWrap(0, 14));

        if ("watch".equals(role)) {
            LinearLayout c = card();
            c.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView l = text("الوقت المتبقي", 15, MUTED, tReg);
            l.setGravity(Gravity.CENTER);
            c.addView(l);
            TextView big = text(GameLogic.fmtClock(g.remainingMs), 64,
                    g.remainingMs <= 30000 && g.started ? RED : TEXT, tBold);
            big.setGravity(Gravity.CENTER);
            big.setIncludeFontPadding(true);
            big.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            timerNumView = big;
            timerShowsExact = true;
            c.addView(big);
            LinearLayout boxes = hrow();
            boxes.setGravity(Gravity.CENTER);
            for (int i = 0; i < g.maxStrikes; i++) {
                TextView box = text("✕", 17, i < g.strikes ? Color.WHITE : FAINT, tBold);
                box.setGravity(Gravity.CENTER);
                box.setIncludeFontPadding(true);
                box.setBackground(solidBg(i < g.strikes ? RED : 0xFF232B34, 10));
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(34), dp(34));
                if (i > 0) blp.setMarginStart(dp(7));
                boxes.addView(box, blp);
            }
            c.addView(boxes, matchWrap(14, 0));
            TextView note = text("الغلطات " + GameLogic.ar(g.strikes) + " من "
                    + GameLogic.ar(g.maxStrikes) + " مسموحة للقنبلة. أعلن الوقت والغلطات للفريق وحذّرهم.",
                    15.5f, MUTED, tReg);
            note.setGravity(Gravity.CENTER);
            c.addView(note, matchWrap(12, 0));
            col.addView(c, matchWrap(0, 16));
            View freezeBtn = button(g.freezeUsed ? "التجميد اتستخدم"
                            : "تجميد ٥ ثواني (مرة واحدة)",
                    R.drawable.ic_clock, BTN_PRIMARY, 60, () -> {
                        if (!g.started) { toast("الساعة لسه ما بدأتش"); return; }
                        if (useFreeze(g)) show("play");
                    });
            if (g.freezeUsed) freezeBtn.setAlpha(0.45f);
            col.addView(freezeBtn, matchWrap(0, 14));
        } else if ("electric".equals(role) || "key".equals(role)) {
            LinearLayout heroCard = card();
            heroCard.addView(roleHero(g, role, player.name));
            col.addView(heroCard, matchWrap(0, 16));
        } else {
            LinearLayout heroCard = card();
            heroCard.addView(roleHero(g, role, player.name));
            col.addView(heroCard, matchWrap(0, 14));
            col.addView(moduleTabs(g), matchWrap(0, 14));
            GameLogic.Module m = g.modules.get(g.selectedIdx);
            col.addView(renderModule(m, false, false, false,
                    hasCodeHolder(g), false), matchWrap(0, 14));
            col.addView(manualBook(g, role), matchWrap(0, 14));
            if ("witness".equals(role)) {
                View hintBtn = button(g.hintsLeft <= 0 ? "التلميحين خلصوا"
                                : "استخدم تلميح (بثمن ١٠ ثواني) — فاضل " + GameLogic.ar(g.hintsLeft),
                        R.drawable.ic_eye, BTN_PRIMARY, 60, () -> {
                            String hint = useHint(g);
                            if (hint != null) toastLong(hint);
                            show("play");
                        });
                if (g.hintsLeft <= 0) hintBtn.setAlpha(0.45f);
                col.addView(hintBtn, matchWrap(0, 14));
            }
            if ("saboteur".equals(role)) {
                View sabBtn = button(g.sabotageUsed ? "الخربطة اتستخدمت"
                                : "خربطة سرية −١٠ ثواني (مرة)",
                        R.drawable.ic_mask, BTN_DANGER, 60, () -> {
                            if (!g.started) { toast("الساعة لسه ما بدأتش"); return; }
                            if (useSabotage(g)) {
                                toast("اتعملت… محدش يعرف مين");
                                show("play");
                            }
                        });
                if (g.sabotageUsed) sabBtn.setAlpha(0.45f);
                col.addView(sabBtn, matchWrap(0, 14));
            }
        }
        col.addView(button("خلصت — رجّع الموبايل", R.drawable.ic_hand, BTN_PRIMARY, 64,
                () -> {
                    clearHolder(g);
                    g.currentPhase = g.returnPhase;
                    g.phase = "handover";
                    g.handoverTo = g.players.indexOf(playerByRole(g, g.returnPhase));
                    g.handoverNext = "phase";
                    show("play");
                }));
        return pageNoTabs(col);
    }

    // ------------------------------------------------------------ result

    private Game resultGame() {
        if (room != null && "result".equals(room.phase)) return room.game;
        return game;
    }

    private View voteCard(Game g) {
        Player sab = playerByRole(g, "saboteur");
        if (sab == null) return null;
        LinearLayout c = card();
        c.addView(text("تصويت آخر المرحلة", 21, TEXT, tBold), matchWrap(0, 6));
        if (g.votePick != null) {
            boolean right = g.votePick.equals(sab.name);
            c.addView(text(right
                    ? "كشفتوه، المخرب كان " + sab.name + " فعلًا."
                    : "غلط، المخرب كان " + sab.name + ".", 17, MUTED, tReg));
        } else {
            c.addView(text("مين كان المخرب؟ صوّتوا مع بعض ودوسوا اسمه.", 15.5f, MUTED, tReg),
                    matchWrap(0, 14));
            LinearLayout row = hrow();
            for (Player p : g.players) {
                View ch = chip(p.name, 0, false, () -> {
                    g.votePick = p.name;
                    show(g.won ? "win" : "lose");
                });
                LinearLayout.LayoutParams lp = wrapWrap();
                lp.setMarginEnd(dp(8));
                lp.bottomMargin = dp(8);
                ch.setLayoutParams(lp);
                row.addView(ch);
            }
            HorizontalScrollView hsv = new HorizontalScrollView(this);
            hsv.setHorizontalScrollBarEnabled(false);
            hsv.addView(row);
            c.addView(hsv);
        }
        return c;
    }

    private void resultButtons(LinearLayout col, Game g) {
        if (room != null && "result".equals(room.phase)) {
            if (room.isHost) {
                col.addView(button("جولة جديدة — الأدوار هتتبدل", R.drawable.ic_play,
                        BTN_PRIMARY, 64, () -> startRoomGame(true)), matchWrap(0, 12));
            } else {
                col.addView(banner("استنى الهوست يبدأ جولة جديدة…", 0), matchWrap(0, 12));
            }
            col.addView(button("اخرج من الروم", 0, BTN_GHOST, 52, this::leaveRoom));
            return;
        }
        // نفس اللاعبين فورًا، والأدوار بتلف
        col.addView(button("العبوا تاني — نفس اللاعبين", R.drawable.ic_play,
                BTN_PRIMARY, 64, () -> {
                    Setup s = setup != null ? setup : new Setup();
                    s.count = g.players.size();
                    s.names = new ArrayList<>();
                    for (Player p : g.players) s.names.add(p.name);
                    setup = s;
                    startPassGame(true);
                }), matchWrap(0, 12));
        if (g.won && "campaign".equals(g.mode) && g.stage < GameLogic.CAMPAIGN_STAGES) {
            col.addView(button("المرحلة اللي بعدها (" + GameLogic.ar(g.stage + 1) + ")",
                    R.drawable.ic_play, BTN_GREEN, 64, () -> {
                        int stage = g.stage + 1;
                        Setup s = new Setup();
                        s.mode = "campaign";
                        s.stage = stage;
                        s.difficulty = GameLogic.campaignPuzzleDifficulty(stage);
                        s.time = GameLogic.campaignTime(stage);
                        s.maxStrikes = 0 /* الغلطات بتتحسب من الموديولات */;
                        s.moduleCount = GameLogic.campaignModules(stage);
                        s.surprises = true;
                        applyUserLevel(s);
                        s.count = g.players.size();
                        s.names = new ArrayList<>();
                        for (Player p : g.players) s.names.add(p.name);
                        setup = s;
                        startPassGame(true);
                    }), matchWrap(0, 12));
        } else if (g.won && "endless".equals(g.mode)) {
            col.addView(button("المستوى اللي بعده (" + GameLogic.ar(g.level + 1) + ")",
                    R.drawable.ic_infinity, BTN_GREEN, 64, () -> {
                        int level = g.level + 1;
                        int d = Math.min(GameLogic.MAX_DIFF, 1 + (level - 1) / 2);
                        Setup s = new Setup();
                        s.mode = "endless";
                        s.level = level;
                        s.difficulty = d;
                        s.time = GameLogic.TIMES[d - 1];
                        s.maxStrikes = 3;
                        s.surprises = true;
                        applyUserLevel(s);
                        s.count = g.players.size();
                        s.names = new ArrayList<>();
                        for (Player p : g.players) s.names.add(p.name);
                        setup = s;
                        startPassGame(true);
                    }), matchWrap(0, 12));
        }
        col.addView(button(g.won ? "العب تاني — الأدوار هتتبدل" : "حاولوا تاني — الأدوار هتتبدل",
                R.drawable.ic_swap, g.won ? BTN_DARK : BTN_DANGER, 60,
                () -> startPassGame(true)), matchWrap(0, 12));
        col.addView(button("الرئيسية", R.drawable.ic_home, BTN_GHOST, 52, () -> {
            game = null;
            show("home");
        }));
    }

    private View scrResult(boolean won) {
        Game g = resultGame();
        if (g == null) return scrHome();
        LinearLayout col = vcol();
        col.setPadding(dp(18), dp(24), dp(18), dp(20));
        Player sab = playerByRole(g, "saboteur");

        if (won) {
            FrameLayout badge = new FrameLayout(this);
            GradientDrawable bg = solidBg(0xFF0E2417, 999);
            bg.setStroke(dp(2), GREEN);
            badge.setBackground(bg);
            ImageView iv = icon(R.drawable.ic_trophy, 58, GREEN);
            FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(dp(58), dp(58));
            ilp.gravity = Gravity.CENTER;
            badge.addView(iv, ilp);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(96), dp(96));
            blp.gravity = Gravity.CENTER_HORIZONTAL;
            col.addView(badge, blp);
            if (!setReduceMotion) {
                badge.setScaleX(0.6f); badge.setScaleY(0.6f);
                badge.post(() -> badge.animate().scaleX(1f).scaleY(1f)
                        .setDuration(420).start());
            }
            TextView title = new TextView(this);
            SpannableString ts = new SpannableString("القنبلة اتفكت");
            ts.setSpan(new ForegroundColorSpan(GREEN), 8, 13, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            title.setText(ts);
            title.setTextSize(34);
            title.setTextColor(TEXT);
            title.setTypeface(tBold);
            title.setGravity(Gravity.CENTER);
            title.setIncludeFontPadding(true);
            col.addView(title, matchWrap(12, 0));
            String where = "campaign".equals(g.mode) ? "مرحلة " + GameLogic.ar(g.stage) + " خلصت"
                    : "endless".equals(g.mode) ? "المستوى " + GameLogic.ar(g.level) + " خلص"
                    : "القنبلة خلصت";
            TextView sub = text(where + (g.strikes == 0 ? " من غير ولا غلطة"
                    : " بـ" + GameLogic.ar(g.strikes) + " غلطة")
                    + (sab != null ? "، والمخرب كان " + sab.name : "") + ".",
                    16.5f, MUTED, tReg);
            sub.setGravity(Gravity.CENTER);
            col.addView(sub, matchWrap(8, 0));
            if (g.stars > 0) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < 3; i++) sb.append("★");
                TextView stars = new TextView(this);
                SpannableString ss = new SpannableString(sb.toString());
                ss.setSpan(new ForegroundColorSpan(YELLOW), 0, g.stars,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                ss.setSpan(new ForegroundColorSpan(0xFF39434F), g.stars, 3,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                stars.setText(ss);
                stars.setTextSize(34);
                stars.setTypeface(tBold);
                stars.setGravity(Gravity.CENTER);
                stars.setLetterSpacing(0.2f);
                col.addView(stars, matchWrap(10, 0));
                col.addView(text("نجوم الفريق — ٣ من غير ولا غلطة، ٢ بغلطة واحدة، ١ بأكتر",
                        13.5f, FAINT, tReg), matchWrap(4, 0));
            }
            col.addView(buttonRow(
                    statCell(R.drawable.ic_clock, GREEN, GameLogic.fmtClock(g.remainingMs), "الوقت اللي فاضل"),
                    statCell(R.drawable.ic_x, RED, GameLogic.ar(g.strikes), "الغلطات")),
                    matchWrap(14, 12));
            int remSec = (int) (g.remainingMs / 1000);
            LinearLayout points = card();
            points.addView(text("النقاط", 21, TEXT, tBold), matchWrap(0, 6));
            points.addView(pointsRow("فك القنبلة × الصعوبة",
                    GameLogic.ar(g.difficulty * 100), TEXT));
            points.addView(pointsRow("ثواني فاضلة × ١٠",
                    "+" + GameLogic.ar(remSec * 10), TEXT));
            points.addView(pointsRow("من غير غلطات",
                    g.strikes == 0 ? "+٥٠٠" : "٠", GREEN));
            LinearLayout total = hrow();
            total.setPadding(0, dp(10), 0, 0);
            total.addView(text("المجموع", 19, TEXT, tBold),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            total.addView(text(GameLogic.ar(g.score), 29, YELLOW, tBold));
            points.addView(total);
            col.addView(points, matchWrap(0, 16));
        } else {
            FrameLayout bombWrap = new FrameLayout(this);
            BombView bomb = new BombView(this);
            FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(dp(150), dp(140));
            blp.gravity = Gravity.CENTER;
            bombWrap.addView(bomb, blp);
            FrameLayout boltBadge = avatarCircle(RED, 56, R.drawable.ic_bolt, null);
            FrameLayout.LayoutParams bbp = new FrameLayout.LayoutParams(dp(56), dp(56));
            bbp.gravity = Gravity.TOP | Gravity.END;
            bombWrap.addView(boltBadge, bbp);
            LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(dp(190), dp(150));
            wlp.gravity = Gravity.CENTER_HORIZONTAL;
            col.addView(bombWrap, wlp);
            if (!setReduceMotion) {
                bombWrap.post(() -> bombWrap.animate().translationX(dp(8))
                        .setDuration(55).withEndAction(() -> bombWrap.animate()
                                .translationX(dp(-8)).setDuration(55)
                                .withEndAction(() -> bombWrap.animate().translationX(0)
                                        .setDuration(55).start()).start()).start());
            }
            TextView title = new TextView(this);
            SpannableString ts = new SpannableString("القنبلة انفجرت");
            ts.setSpan(new ForegroundColorSpan(RED), 8, 14, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            title.setText(ts);
            title.setTextSize(38);
            title.setTextColor(TEXT);
            title.setTypeface(tBold);
            title.setGravity(Gravity.CENTER);
            title.setIncludeFontPadding(true);
            col.addView(title, matchWrap(10, 0));
            String reason = "wire".equals(g.loseReason)
                    ? "قصيتوا سلك غلط في مرحلة متقدمة، فانفجرت فورًا."
                    : "strikes".equals(g.loseReason)
                    ? "عدّيتوا الغلطات المسموحة (القنبلة " + GameLogic.ar(g.maxStrikes) + ")"
                    + (!g.lastStrikeType.isEmpty()
                    ? "، وآخر غلطة كانت في " + GameLogic.MODULE_NAMES.get(g.lastStrikeType) : "") + "."
                    : "الوقت خلص قبل ما تخلصوا.";
            TextView sub = text(reason + (sab != null ? " المخرب " + sab.name + " كسب لوحده." : ""),
                    16.5f, MUTED, tReg);
            sub.setGravity(Gravity.CENTER);
            col.addView(sub, matchWrap(8, 0));

            LinearLayout solution = card();
            GradientDrawable sbg = cardGradient();
            sbg.setStroke(Math.max(1, dp(1)), 0xFF7F1D1D);
            solution.setBackground(sbg);
            solution.addView(text("كان الحل الصح إيه؟", 22, TEXT, tBold), matchWrap(0, 12));
            for (GameLogic.Module m : g.modules) {
                LinearLayout row = hrow();
                row.setPadding(0, dp(8), 0, dp(8));
                row.addView(icon(m.solved ? R.drawable.ic_check : R.drawable.ic_x, 24,
                        m.solved ? GREEN : RED), new LinearLayout.LayoutParams(dp(24), dp(24)));
                TextView t = text(GameLogic.moduleSolutionText(m, gameCtx(g, m))
                        + (m.solved ? "  (اتحل)" : ""), 16.5f, TEXT, tReg);
                t.setLineSpacing(0, 1.5f);
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                tlp.setMarginStart(dp(10));
                row.addView(t, tlp);
                solution.addView(row);
            }
            solution.addView(text("الأدوار كانت مع مين؟", 20, TEXT, tBold), matchWrap(18, 8));
            for (Player p : g.players) {
                LinearLayout row = hrow();
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(0, dp(6), 0, dp(6));
                row.addView(icon(roleIcon(p.role), 22, GameLogic.ROLE_COLORS.get(p.role)),
                        new LinearLayout.LayoutParams(dp(22), dp(22)));
                TextView t = text(" " + p.name + " — " + GameLogic.ROLE_NAMES.get(p.role),
                        16.5f, MUTED, tReg);
                row.addView(t);
                solution.addView(row);
            }
            col.addView(solution, matchWrap(22, 16));
            int solved = 0;
            for (GameLogic.Module m : g.modules) if (m.solved) solved++;
            col.addView(buttonRow(
                    statCell(R.drawable.ic_target, YELLOW,
                            GameLogic.ar(solved) + " / " + GameLogic.ar(g.modules.size()), "وصلتوا لحد موديول"),
                    statCell(R.drawable.ic_trophy, YELLOW, GameLogic.ar(solved * 100), "النقاط")),
                    matchWrap(0, 16));
        }

        GameLogic.Scenario sc = GameLogic.scenarioAt(g.scenarioIdx);
        LinearLayout scCard = card();
        GradientDrawable scBg = cardGradient();
        scBg.setStroke(Math.max(1, dp(2)), (sc.accent & 0x00FFFFFF) | 0x99000000);
        scCard.setBackground(scBg);
        scCard.addView(text(sc.name + " · " + sc.place, 19, TEXT, tBold), matchWrap(0, 6));
        TextView scLine = text(won ? sc.winLine : sc.loseLine, 16, MUTED, tReg);
        scLine.setLineSpacing(0, 1.5f);
        scCard.addView(scLine);
        col.addView(scCard, matchWrap(0, 16));
        if (room == null) col.addView(playerRatingsCard(g), matchWrap(0, 16));
        if (!g.strikeLog.isEmpty()) {
            LinearLayout log = card();
            log.addView(text("الغلطات حصلت فين؟", 21, TEXT, tBold), matchWrap(0, 10));
            for (String entry : g.strikeLog) {
                TextView e = text("• " + entry, 16, MUTED, tReg);
                e.setLineSpacing(0, 1.5f);
                log.addView(e, matchWrap(0, 8));
            }
            log.addView(text("كل غلطة جنبها سطر تتفادى إزاي — راجعوه قبل الجولة الجاية.",
                    15.5f, YELLOW, tMed), matchWrap(4, 0));
            col.addView(log, matchWrap(0, 16));
        }
        View vote = voteCard(g);
        if (vote != null) col.addView(vote, matchWrap(0, 16));
        resultButtons(col, g);
        return pageNoTabs(col);
    }

    private View pointsRow(String label, String value, int valueColor) {
        LinearLayout row = hrow();
        row.setPadding(0, dp(7), 0, dp(7));
        row.addView(text(label, 16, MUTED, tReg),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(text(value, 17, valueColor, tBold));
        return row;
    }

    // ------------------------------------------------------------ room screens

    private View scrRoom() {
        if (room != null && "lobby".equals(room.phase)) return scrLobby();
        if (room != null && "play".equals(room.phase)) return scrPlayRoom();
        LinearLayout col = vcol();
        col.setPadding(dp(18), dp(14), dp(18), dp(40));
        col.addView(screenHead("روم موبايلات", () -> show("home")));
        col.addView(banner("كل لاعب على موبايله، من ٣ لـ٦ لاعبين، على نفس الواي فاي. "
                + "اقعدوا مع بعض: الوصّاف بيتكلم، وصاحب الدليل بيشاور، والمنفّذ بينفذ. مفيش شات.", 0),
                matchWrap(16, 16));
        col.addView(label("اسمك"));
        EditText nameEt = field("الاسم", playerName(), false);
        col.addView(nameEt, matchWrap(0, 16));
        col.addView(button("اعمل روم", R.drawable.ic_users, BTN_PRIMARY, 64, () -> {
            String name = nameEt.getText().toString().trim();
            if (name.isEmpty()) name = "لاعب ١";
            prefs.edit().putString("name", name).apply();
            createRoom(name);
        }), matchWrap(0, 16));
        LinearLayout orRow = hrow();
        orRow.setGravity(Gravity.CENTER_VERTICAL);
        View l1 = new View(this);
        l1.setBackgroundColor(CARD_STROKE);
        orRow.addView(l1, new LinearLayout.LayoutParams(0, Math.max(1, dp(1)), 1f));
        TextView or = text("  أو  ", 15, FAINT, tReg);
        orRow.addView(or);
        View l2 = new View(this);
        l2.setBackgroundColor(CARD_STROKE);
        orRow.addView(l2, new LinearLayout.LayoutParams(0, Math.max(1, dp(1)), 1f));
        col.addView(orRow, matchWrap(0, 16));
        col.addView(label("كود الروم"));
        EditText codeEt = field("ABCDE", "", true);
        col.addView(codeEt, matchWrap(0, 16));
        col.addView(button("ادخل الروم", R.drawable.ic_wifi, BTN_DARK, 60, () -> {
            String name = nameEt.getText().toString().trim();
            if (name.isEmpty()) name = "لاعب";
            prefs.edit().putString("name", name).apply();
            joinRoom(name, codeEt.getText().toString());
        }), matchWrap(0, 16));
        if (room != null && room.error != null && !room.error.isEmpty())
            col.addView(banner(room.error, 1), matchWrap(0, 16));
        TextView note = text("الاتصال مباشر بين الموبايلات على نفس الواي فاي أو هوت سبوت من موبايل الهوست. "
                + "الكود بيحمل عنوان الهوست على الشبكة المحلية.", 14.5f, MUTED, tReg);
        note.setGravity(Gravity.CENTER);
        note.setLineSpacing(0, 1.55f);
        col.addView(note);
        return pageNoTabs(col);
    }

    private View scrLobby() {
        LinearLayout col = vcol();
        col.setPadding(dp(18), dp(14), dp(18), dp(40));
        LinearLayout head = hrow();
        head.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout back = new FrameLayout(this);
        back.setBackground(rippleBg(cardGradient(), 14, 0x33FFC400));
        back.setElevation(dp(4));
        ImageView biv = icon(R.drawable.ic_back, 24, TEXT);
        FrameLayout.LayoutParams bilp = new FrameLayout.LayoutParams(dp(24), dp(24));
        bilp.gravity = Gravity.CENTER;
        back.addView(biv, bilp);
        pressable(back, this::leaveRoom);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(48), dp(48));
        blp.setMarginEnd(dp(12));
        head.addView(back, blp);
        LinearLayout ht = vcol();
        TextView h = text("الروم", 30, TEXT, tBold);
        h.setIncludeFontPadding(true);
        ht.addView(h);
        ht.addView(text("كل واحد على موبايله، من ٣ لـ٦ لاعبين", 14, MUTED, tReg));
        head.addView(ht, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(tag("متصل", GREEN, 0xFF0E2417));
        col.addView(head);

        LinearLayout codeCard = card();
        codeCard.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView cl = text("كود الدخول", 15, MUTED, tReg);
        cl.setGravity(Gravity.CENTER);
        codeCard.addView(cl);
        TextView code = text(room.code, 52, YELLOW, tBold);
        code.setGravity(Gravity.CENTER);
        code.setIncludeFontPadding(true);
        code.setLetterSpacing(0.3f);
        code.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        codeCard.addView(code, matchWrap(4, 10));
        codeCard.addView(button("انسخ الكود", R.drawable.ic_copy, BTN_GHOST, 52, () -> {
            android.content.ClipboardManager cm =
                    (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("room", room.code));
            toast("اتنسخ الكود");
        }));
        col.addView(codeCard, matchWrap(16, 16));

        col.addView(text("اللاعبين  " + GameLogic.ar(room.players.size()) + " من " + GameLogic.ar(6),
                22, TEXT, tBold), matchWrap(0, 12));
        for (int i = 0; i < room.players.size(); i++) {
            Player p = room.players.get(i);
            LinearLayout row = hrow();
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(18), dp(12), dp(18), dp(12));
            row.setBackground(cardGradient());
            row.setElevation(dp(5));
            if (!p.connected) row.setAlpha(0.5f);
            row.addView(avatarCircle(PLAYER_COLORS[i % PLAYER_COLORS.length], 46, 0, p.name));
            LinearLayout texts = vcol();
            texts.addView(text(p.name, 19, TEXT, tBold));
            texts.addView(text(p.isHost ? "الهوست" : p.connected ? "متصل" : "فصل",
                    14, MUTED, tReg));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tlp.setMarginStart(dp(12));
            row.addView(texts, tlp);
            if (p.isHost) row.addView(tag("هوست", BG, YELLOW));
            col.addView(row, matchWrap(0, 12));
        }

        if (room.isHost) {
            LinearLayout modeCard = card();
            modeCard.addView(label("نوع اللعبة"));
            modeCard.addView(buttonRow(
                    segBtn("حملة", "campaign".equals(room.mode), () -> {
                        room.mode = "campaign";
                        broadcastLobby();
                        show("lobby");
                    }),
                    segBtn("مخصص", "custom".equals(room.mode), () -> {
                        room.mode = "custom";
                        broadcastLobby();
                        show("lobby");
                    })));
            if ("campaign".equals(room.mode)) {
                LinearLayout sr = hrow();
                sr.setGravity(Gravity.CENTER_VERTICAL);
                LinearLayout st = vcol();
                st.addView(text("المرحلة", 19, TEXT, tBold));
                st.addView(text("من ١ لـ" + GameLogic.ar(unlockedStage())
                        + " (اللي فتحتها)", 14, MUTED, tReg));
                sr.addView(st, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                sr.addView(stepper(room.stage,
                        () -> { room.stage = Math.max(1, room.stage - 1);
                                broadcastLobby(); show("lobby"); },
                        () -> { room.stage = Math.min(unlockedStage(), room.stage + 1);
                                broadcastLobby(); show("lobby"); }));
                modeCard.addView(sr, matchWrap(14, 0));
                modeCard.addView(text("المرحلة " + GameLogic.ar(room.stage) + ": "
                        + GameLogic.ar(GameLogic.campaignModules(room.stage)) + " موديول · "
                        + GameLogic.ar(GameLogic.campaignTime(room.stage)) + " ثانية · "
                        + "غلطات على حسب الموديولات",
                        14.5f, MUTED, tReg), matchWrap(10, 0));
            } else {
                modeCard.addView(text("نوع اللغز", 16, TEXT, tBold), matchWrap(14, 8));
                FlowLayout presetRow = wrapChips();
                String[][] presets = {
                        {"bombWires", "قنبلة مع أسلاك"}, {"bombOnly", "قنبلة بس"},
                        {"wiresOnly", "أسلاك"}, {"numbers", "أرقام"}, {"free", "اختيار حر"}};
                for (String[] p : presets) {
                    presetRow.addView(chipCell(chip(p[1], R.drawable.ic_bomb,
                            p[0].equals(cuPreset), () -> {
                                if (!"free".equals(p[0])) applyPreset(p[0]);
                                else cuPreset = "free";
                                broadcastLobby();
                                show("lobby");
                            })));
                }
                modeCard.addView(presetRow);
                modeCard.addView(text("المكونات (١–٨)", 16, TEXT, tBold), matchWrap(8, 8));
                for (int tier = 0; tier <= 4; tier++) {
                    FlowLayout modRow = wrapChips();
                    for (String type : GameLogic.MODULE_ORDER) {
                        if (Modules62.tierOf(type) != tier) continue;
                        modRow.addView(chipCell(chip(GameLogic.MODULE_NAMES.get(type),
                                moduleIcon(type), cuModules.contains(type), () -> {
                                    cuPreset = "free";
                                    if (cuModules.contains(type)) {
                                        if (cuModules.size() > 1) cuModules.remove(type);
                                        else toast("لازم موديول واحد على الأقل");
                                    } else if (cuModules.size() >= 8) {
                                        toast("٨ موديولات كفاية");
                                    } else cuModules.add(type);
                                    broadcastLobby();
                                    show("lobby");
                                })));
                    }
                    modeCard.addView(modRow);
                }
                modeCard.addView(text("الوقت", 16, TEXT, tBold), matchWrap(8, 8));
                FlowLayout timeRow = wrapChips();
                for (int t : new int[]{90, 150, 210, 300, 420, 600}) {
                    timeRow.addView(chipCell(chip(GameLogic.ar(t) + " ثانية", 0,
                            cuTime == t, () -> {
                                cuTime = t;
                                broadcastLobby();
                                show("lobby");
                            })));
                }
                modeCard.addView(timeRow);
                modeCard.addView(text("صعوبة الألغاز", 16, TEXT, tBold), matchWrap(8, 8));
                FlowLayout diffRow = wrapChips();
                for (int d = 1; d <= 8; d++) {
                    final int dd = d;
                    diffRow.addView(chipCell(chip(GameLogic.ar(d), 0, cuDifficulty == d,
                            () -> {
                                cuDifficulty = dd;
                                room.difficulty = dd;
                                broadcastLobby();
                                show("lobby");
                            })));
                }
                modeCard.addView(diffRow);
            }
            col.addView(modeCard, matchWrap(6, 14));
            LinearLayout sabCard = card();
            sabCard.setPadding(dp(20), dp(4), dp(20), dp(4));
            sabCard.addView(toggleRow("المخرب (خاين اختياري)",
                    "مقفول افتراضيًا. لو فتحته، واحد من ٤–٦ هيبقى ضد الفريق سرًا.",
                    R.drawable.ic_mask, setSaboteur, () -> {
                        setSaboteur = !setSaboteur; saveSettings();
                        broadcastLobby(); show("lobby");
                    }));
            col.addView(sabCard, matchWrap(0, 14));
            col.addView(levelControl("lobby"), matchWrap(0, 14));
            int connected = 0;
            for (Player p : room.players) if (p.connected) connected++;
            final int connectedFinal = connected;
            View startBtn = button(connected >= 3
                            ? "ابدأ اللعبة — وزّع الأدوار"
                            : "استنى " + GameLogic.ar(3 - connected) + " لاعبين كمان",
                    R.drawable.ic_bomb, BTN_PRIMARY, 64, () -> {
                        if (connectedCount() >= 3) startRoomGame(false);
                        else toast("لازم ٣ لاعبين على الأقل");
                    });
            if (connected < 3) startBtn.setAlpha(0.5f);
            col.addView(startBtn);
        } else {
            col.addView(banner("استنى الهوست يبدأ اللعبة… "
                    + ("campaign".equals(room.mode)
                            ? "حملة مرحلة " + GameLogic.ar(room.stage)
                            : "مخصص · " + GameLogic.ar(cuModules.size()) + " موديول")
                    + " · صعوبة " + LEVEL_NAMES[setLevel], 0), matchWrap(6, 0));
        }
        return pageNoTabs(col);
    }

    private int connectedCount() {
        int n = 0;
        for (Player p : room.players) if (p.connected) n++;
        return n;
    }

    private View scrPlayRoom() {
        Game g = room.game;
        String role = room.myRole;
        if (g == null || role == null) {
            LinearLayout col = vcol();
            col.setGravity(Gravity.CENTER);
            col.setPadding(dp(24), dp(24), dp(24), dp(24));
            TextView t = text("بنجهز القنبلة…", 22, MUTED, tBold);
            t.setGravity(Gravity.CENTER);
            col.addView(t);
            return col;
        }
        if (room.roleStage == 0) {
            LinearLayout col = vcol();
            col.setPadding(dp(18), dp(30), dp(18), dp(20));
            LinearLayout cover = card();
            cover.setGravity(Gravity.CENTER_HORIZONTAL);
            cover.setPadding(dp(20), dp(28), dp(20), dp(28));
            BombView bomb = new BombView(this);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(130), dp(120));
            blp.gravity = Gravity.CENTER_HORIZONTAL;
            cover.addView(bomb, blp);
            TextView title = text("دورك جاهز يا " + room.myName, 34, TEXT, tBold);
            title.setGravity(Gravity.CENTER);
            cover.addView(title, matchWrap(14, 0));
            TextView sub = text("الدور مستخبي لحد ما تدوس بنفسك.\nمحدش يبص في موبايل غيره.",
                    16, MUTED, tReg);
            sub.setGravity(Gravity.CENTER);
            sub.setLineSpacing(0, 1.55f);
            cover.addView(sub, matchWrap(12, 0));
            col.addView(cover, matchWrap(0, 16));
            col.addView(button("شوف دوري", R.drawable.ic_eye, BTN_GREEN, 64, () -> {
                roleGuideTab = false;
                room.roleStage = 1;
                show("play");
            }), matchWrap(0, 12));
            TextView note = text("الساعة هتبدأ لما المنفّذ يبقى جاهز ويبدأ دوره",
                    14.5f, MUTED, tReg);
            note.setGravity(Gravity.CENTER);
            col.addView(note);
            return pageNoTabs(col);
        }
        if (room.roleStage == 1) {
            LinearLayout col = vcol();
            col.setPadding(dp(18), dp(20), dp(18), dp(40));
            TextView head = text("دورك في المرحلة دي يا " + room.myName, 16, MUTED, tReg);
            head.setGravity(Gravity.CENTER);
            col.addView(head, matchWrap(0, 14));
            col.addView(roleTabs(g, role, room.myName), matchWrap(0, 14));
            col.addView(button("blind".equals(role)
                            ? "شفت دوري، جاهز — شغّل الساعة" : "شفت دوري، جاهز",
                    R.drawable.ic_check, BTN_PRIMARY, 64, () -> {
                        room.roleStage = 2;
                        if ("blind".equals(role) && !g.started) {
                            if (room.isHost) {
                                beginTimer(g);
                                broadcastState();
                            } else {
                                room.clientConn.send("blind-ready", RoomNet.fields());
                            }
                        }
                        show("play");
                    }), matchWrap(0, 12));
            TextView note = text("الساعة هتبدأ مع دور المنفّذ", 14.5f, MUTED, tReg);
            note.setGravity(Gravity.CENTER);
            col.addView(note);
            return pageNoTabs(col);
        }
        if (room.roleStage == 3) {
            return scrPeekSelf(g, role, room.myName);
        }

        GameLogic.Module m = g.modules.get(g.selectedIdx);
        boolean hasWatch = playerByRole(g, "watch") != null;
        boolean showTimer = "watch".equals(role) || !hasWatch;
        LinearLayout col = vcol();
        col.setPadding(dp(18), dp(14), dp(18), dp(40));
        String tagText = "deaf".equals(role) ? (g.deafSilent ? "شاور بس" : "إنت بس تتكلم")
                : "mute".equals(role) ? "شاور بس"
                : "blind".equals(role) ? "إنت اللي تنفّذ" : "";
        col.addView(roleTopBar(room.myName, role, tagText, g), matchWrap(0, 12));
        col.addView(timerCard(g, showTimer));
        if ("watch".equals(role)) {
            View freezeBtn = button(g.freezeUsed ? "التجميد اتستخدم"
                            : "تجميد ٥ ثواني (مرة واحدة)",
                    R.drawable.ic_clock, BTN_PRIMARY, 58, () -> {
                        if (!g.started) { toast("الساعة لسه ما بدأتش"); return; }
                        if (room.isHost) { if (useFreeze(g)) show("play"); }
                        else room.clientConn.send("freeze", RoomNet.fields());
                    });
            if (g.freezeUsed) freezeBtn.setAlpha(0.45f);
            col.addView(freezeBtn, matchWrap(12, 0));
        }
        if ("saboteur".equals(role)) {
            View sabBtn = button(g.sabotageUsed ? "الخربطة اتستخدمت"
                            : "خربطة سرية −١٠ ثواني (مرة)",
                    R.drawable.ic_mask, BTN_DANGER, 58, () -> {
                        if (!g.started) { toast("الساعة لسه ما بدأتش"); return; }
                        if (room.isHost) { if (useSabotage(g)) show("play"); }
                        else {
                            room.clientConn.send("sabotage", RoomNet.fields());
                            toast("اتعملت… محدش يعرف مين");
                        }
                    });
            if (g.sabotageUsed) sabBtn.setAlpha(0.45f);
            col.addView(sabBtn, matchWrap(12, 0));
        }
        boolean progressRole = "watch".equals(role) || "electric".equals(role) || "key".equals(role);
        if (!progressRole) col.addView(moduleTabs(g), matchWrap(4, 14));

        View body;
        if ("deaf".equals(role) || "saboteur".equals(role)) {
            LinearLayout wrap = vcol();
            wrap.addView(renderModule(m, false, false, "memory".equals(m.type),
                    hasCodeHolder(g), false));
            if ("saboteur".equals(role)) wrap.addView(manualBook(g, role), matchWrap(14, 0));
            body = wrap;
        } else if ("witness".equals(role)) {
            LinearLayout wrap = vcol();
            wrap.addView(renderModule(m, false, false, false,
                    hasCodeHolder(g), false));
            wrap.addView(manualBook(g, role), matchWrap(14, 0));
            View hintBtn = button(g.hintsLeft <= 0 ? "التلميحين خلصوا"
                            : "استخدم تلميح (بثمن ١٠ ثواني) — فاضل " + GameLogic.ar(g.hintsLeft),
                    R.drawable.ic_eye, BTN_PRIMARY, 60, () -> {
                        if (g.hintsLeft <= 0) return;
                        if (room.isHost) {
                            String hint = useHint(g);
                            if (hint != null) toastLong(hint);
                        } else {
                            room.clientConn.send("hint", RoomNet.fields());
                        }
                        refreshPlay();
                    });
            if (g.hintsLeft <= 0) hintBtn.setAlpha(0.45f);
            wrap.addView(hintBtn, matchWrap(14, 0));
            body = wrap;
        } else if ("mute".equals(role) || "mute2".equals(role)) {
            body = manualBook(g, role);
        } else if ("blind".equals(role)) {
            body = renderModule(m, true, true, false,
                    hasCodeHolder(g), false);
        } else {
            LinearLayout wrap = vcol();
            if (!"watch".equals(role)) {
                LinearLayout heroCard = card();
                heroCard.addView(roleHero(g, role, room.myName));
                wrap.addView(heroCard, matchWrap(0, 14));
            }
            LinearLayout progress = card();
            progress.addView(text("تقدم الفريق", 21, TEXT, tBold), matchWrap(0, 12));
            for (GameLogic.Module x : g.modules) {
                LinearLayout row = hrow();
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(0, dp(8), 0, dp(8));
                row.addView(icon(x.solved ? R.drawable.ic_check : moduleIcon(x.type), 24,
                        x.solved ? GREEN : MUTED), new LinearLayout.LayoutParams(dp(24), dp(24)));
                TextView t = text(GameLogic.MODULE_NAMES.get(x.type), 17, TEXT, tBold);
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                tlp.setMarginStart(dp(10));
                row.addView(t, tlp);
                row.addView(tag(x.solved ? "اتحل" : "لسه",
                        x.solved ? GREEN : MUTED, x.solved ? 0xFF0E2417 : 0xFF232B34));
                progress.addView(row);
            }
            if ("watch".equals(role)) {
                progress.addView(text("أعلن الوقت كل شوية، وحذّرهم قبل ما يخلص.",
                        15.5f, MUTED, tReg), matchWrap(12, 0));
            }
            wrap.addView(progress);
            body = wrap;
        }
        col.addView(body);
        if (!progressRole) {
            View second = secondModuleView(g, role);
            if (second != null) col.addView(second);
        }
        if (!g.lastWrong.isEmpty())
            col.addView(banner(g.lastWrong, 1), matchWrap(14, 0));
        View spacer = new View(this);
        col.addView(spacer, matchWrap(14, 0));
        col.addView(buttonRow(
                button("حد اتكلم", R.drawable.ic_mouthoff, BTN_DANGER, 60, () -> {
                    if (System.currentTimeMillis() < g.silenceUntil) {
                        toast("لسه في صمت، استنوا شوية");
                        return;
                    }
                    if (room.isHost) { g.lastWrong = "حد اتكلم وهو ممنوع"; applyStrike(g); }
                    else room.clientConn.send("talked", RoomNet.fields());
                }),
                button("شوف دوري", R.drawable.ic_eye, BTN_GREEN, 60, () -> {
                    roleGuideTab = false;
                    room.roleStage = 3;
                    show("play");
                })), matchWrap(0, 12));
        col.addView(button("اخرج من الروم", 0, BTN_GHOST, 52, this::leaveRoom));
        return pageNoTabs(col);
    }

    // ------------------------------------------------------------ room protocol

    private String myPlayerId() {
        String id = prefs.getString("playerId", null);
        if (id == null) {
            id = "p" + UUID.randomUUID().toString().substring(0, 8);
            prefs.edit().putString("playerId", id).apply();
        }
        return id;
    }

    private void createRoom(String name) {
        String ip = RoomNet.localIp();
        String code = RoomNet.codeForIp(ip);
        if (code == null) {
            toast("مش لاقي شبكة واي فاي محلية. وصّل الموبايل بواي فاي أو شغّل الهوت سبوت وجرّب تاني");
            return;
        }
        room = new Room();
        room.isHost = true;
        room.code = code;
        room.myName = name;
        room.myId = myPlayerId();
        Player me = new Player(room.myId, name, null);
        me.isHost = true;
        room.players.add(me);
        room.host = new RoomNet.Host();
        try {
            room.host.start(hostListener);
        } catch (Exception e) {
            room.error = "مقدرتش أفتح الروم: " + e.getMessage();
            room = null;
            toast(room != null ? room.error : "مقدرتش أفتح الروم");
            show("room");
            return;
        }
        show("lobby");
    }

    private void joinRoom(String name, String code) {
        String myIp = RoomNet.localIp();
        String hostIp = RoomNet.ipForCode(code, myIp);
        if (hostIp == null) {
            toast(myIp == null
                    ? "مش لاقي شبكة واي فاي محلية. وصّل الموبايل بنفس واي فاي الهوست"
                    : "الكود مش مظبوط، راجعه وجرّب تاني");
            return;
        }
        room = new Room();
        room.isHost = false;
        room.code = code.trim().toUpperCase();
        room.myName = name;
        room.myId = myPlayerId();
        toast("بنتصل بالروم…");
        new Thread(() -> {
            try {
                RoomNet.Conn conn = RoomNet.connect(hostIp, clientListener);
                handler.post(() -> {
                    if (room == null) { conn.close(); return; }
                    room.clientConn = conn;
                    conn.send("join", RoomNet.fields("id", room.myId, "name", room.myName));
                });
            } catch (Exception e) {
                handler.post(() -> {
                    if (room != null) {
                        room.error = "مفيش روم بالكود ده، أو مش على نفس الواي فاي. جرّبوا واي فاي واحد أو هوت سبوت من موبايل الهوست";
                        String err = room.error;
                        room = null;
                        toast(err);
                        show("room");
                    }
                });
            }
        }).start();
    }

    private void leaveRoomQuiet() {
        if (room == null) return;
        if (room.host != null) room.host.stop();
        if (room.clientConn != null) room.clientConn.close();
        room = null;
    }

    private void leaveRoom() {
        leaveRoomQuiet();
        game = null;
        show("home");
    }

    private final RoomNet.Listener hostListener = new RoomNet.Listener() {
        @Override
        public void onMessage(RoomNet.Conn conn, String type, Map<String, String> f) {
            handler.post(() -> hostOnMessage(conn, type, f));
        }

        @Override
        public void onDisconnect(RoomNet.Conn conn) {
            handler.post(() -> {
                if (room == null || !room.isHost) return;
                for (Player p : room.players) {
                    if (p.id.equals(conn.playerId)) {
                        p.connected = false;
                        toast(p.name + " فصل");
                    }
                }
                broadcastLobby();
                if ("lobby".equals(screen)) show("lobby");
            });
        }

        @Override
        public void onError(String message) {
            handler.post(() -> toast(message));
        }
    };

    private final RoomNet.Listener clientListener = new RoomNet.Listener() {
        @Override
        public void onMessage(RoomNet.Conn conn, String type, Map<String, String> f) {
            handler.post(() -> clientOnMessage(type, f));
        }

        @Override
        public void onDisconnect(RoomNet.Conn conn) {
            handler.post(() -> {
                if (room != null && !room.isHost) {
                    toast("الاتصال بالهوست اتقطع");
                    leaveRoom();
                }
            });
        }

        @Override
        public void onError(String message) {
            handler.post(() -> toast(message));
        }
    };

    private Player roomPlayer(String id) {
        if (room == null) return null;
        for (Player p : room.players) if (p.id.equals(id)) return p;
        return null;
    }

    private void hostOnMessage(RoomNet.Conn conn, String type, Map<String, String> f) {
        if (room == null || !room.isHost) return;
        switch (type) {
            case "join": {
                String id = f.get("id");
                Player existing = roomPlayer(id);
                if (existing == null && "play".equals(room.phase)) {
                    conn.send("error", RoomNet.fields("msg", "اللعبة بدأت خلاص، استنى الجولة الجاية"));
                    return;
                }
                if (existing == null && room.players.size() >= 6) {
                    conn.send("error", RoomNet.fields("msg", "الروم كاملة"));
                    return;
                }
                if (existing == null) {
                    String name = f.getOrDefault("name", "لاعب");
                    if (name.length() > 14) name = name.substring(0, 14);
                    String base = name;
                    int n = 2;
                    while (nameTaken(name)) name = base + " " + GameLogic.ar(n++);
                    existing = new Player(id, name, null);
                    room.players.add(existing);
                }
                existing.connected = true;
                conn.playerId = id;
                broadcastLobby();
                if ("play".equals(room.phase) && game != null && existing.role != null)
                    sendViewTo(existing, conn);
                if ("lobby".equals(screen)) show("lobby");
                break;
            }
            case "action": {
                if (game == null || game.finished) return;
                Player sender = roomPlayer(conn.playerId);
                if (sender == null || !"blind".equals(sender.role)) return;
                GameLogic.Module m = moduleById(game, f.get("moduleId"));
                if (m != null) doModuleAction(game, m, decodeAction(f, m));
                break;
            }
            case "talked":
                if (game != null && !game.finished
                        && System.currentTimeMillis() >= game.silenceUntil)
                    applyStrike(game);
                break;
            case "blind-ready": {
                Player sender = roomPlayer(conn.playerId);
                if (sender != null && "blind".equals(sender.role)
                        && game != null && !game.started && !game.finished) {
                    beginTimer(game);
                    broadcastState();
                    refreshPlay();
                }
                break;
            }
            case "hint": {
                Player sender = roomPlayer(conn.playerId);
                if (sender != null && "witness".equals(sender.role)
                        && game != null && game.hintsLeft > 0 && !game.finished) {
                    String hint = useHint(game);
                    if (hint != null)
                        conn.send("hintMsg", RoomNet.fields("msg", hint));
                    broadcastState();
                }
                break;
            }
            case "freeze": {
                Player sender = roomPlayer(conn.playerId);
                if (sender != null && "watch".equals(sender.role) && game != null)
                    useFreeze(game);
                break;
            }
            case "sabotage": {
                Player sender = roomPlayer(conn.playerId);
                if (sender != null && "saboteur".equals(sender.role) && game != null)
                    useSabotage(game);
                break;
            }
        }
    }

    private boolean nameTaken(String name) {
        for (Player p : room.players) if (p.name.equals(name)) return true;
        return false;
    }

    private GameLogic.Module moduleById(Game g, String id) {
        for (GameLogic.Module m : g.modules) if (m.id.equals(id)) return m;
        return null;
    }

    private void broadcastLobby() {
        if (room == null || !room.isHost) return;
        room.host.broadcast("lobby", RoomNet.fields(
                "players", encodePlayers(room.players, false),
                "difficulty", String.valueOf(room.difficulty),
                "mode", room.mode,
                "stage", String.valueOf(room.stage),
                "level", LEVEL_NAMES[setLevel],
                "modules", String.valueOf(cuModules.size()),
                "time", String.valueOf(cuTime),
                "code", room.code,
                "saboteur", setSaboteur ? "1" : "0"));
    }

    private String encodePlayers(List<Player> players, boolean withRoles) {
        StringBuilder sb = new StringBuilder();
        for (Player p : players) {
            if (sb.length() > 0) sb.append(';');
            sb.append(p.id).append(':').append(enc(p.name)).append(':')
                    .append(p.isHost ? "1" : "0").append(':')
                    .append(p.connected ? "1" : "0").append(':')
                    .append(withRoles && p.role != null ? p.role : "");
        }
        return sb.toString();
    }

    private List<Player> decodePlayers(String s) {
        List<Player> out = new ArrayList<>();
        if (s == null || s.isEmpty()) return out;
        for (String row : s.split(";")) {
            String[] p = row.split(":", -1);
            if (p.length < 5) continue;
            Player pl = new Player(p[0], dec(p[1]), p[4].isEmpty() ? null : p[4]);
            pl.isHost = "1".equals(p[2]);
            pl.connected = "1".equals(p[3]);
            out.add(pl);
        }
        return out;
    }

    private String enc(String s) {
        try { return java.net.URLEncoder.encode(s, "UTF-8"); }
        catch (Exception e) { return s; }
    }

    private String dec(String s) {
        try { return java.net.URLDecoder.decode(s, "UTF-8"); }
        catch (Exception e) { return s; }
    }

    private void startRoomGame(boolean rotate) {
        List<Player> active = new ArrayList<>();
        for (Player p : room.players) if (p.connected) active.add(p);
        Setup s = new Setup();
        if ("campaign".equals(room.mode)) {
            s.mode = "campaign";
            s.stage = room.stage;
            s.difficulty = GameLogic.campaignPuzzleDifficulty(room.stage);
            s.time = GameLogic.campaignTime(room.stage);
            s.maxStrikes = 0;
            s.moduleCount = GameLogic.campaignModules(room.stage);
        } else {
            s.mode = "custom";
            s.difficulty = cuDifficulty;
            s.time = cuTime;
            s.maxStrikes = cuStrikes;
            s.modules = new ArrayList<>(cuModules);
        }
        s.surprises = cuSurprises;
        applyUserLevel(s);
        s.count = active.size();
        List<String> roles;
        if (rotate && game != null) {
            roles = new ArrayList<>();
            for (Player p : game.players) roles.add(p.role);
            roles.add(0, roles.remove(roles.size() - 1));
            // لو عدد اللاعبين اتغير، وزّع من جديد
            if (roles.size() != active.size()) {
                roles = GameLogic.rolesForCount(active.size(), setSaboteur);
                java.util.Collections.shuffle(roles, GameLogic.RNG);
            }
        } else {
            roles = GameLogic.rolesForCount(active.size(), setSaboteur);
            java.util.Collections.shuffle(roles, GameLogic.RNG);
        }
        List<Player> players = new ArrayList<>();
        for (int i = 0; i < active.size(); i++) {
            Player p = active.get(i);
            p.role = roles.get(i);
            players.add(new Player(p.id, p.name, roles.get(i)));
        }
        game = newGame(s, players);
        game.phase = "play";
        room.game = game;
        room.myRole = players.get(0).role;
        room.phase = "play";
        room.roleStage = 0;
        sendViews();
        broadcastState();
        show("play");
    }

    /** بيانات كل دور لوحده — محدش يستقبل حل غيره.
     *  الصيغة: id;type;solved;progress;difficulty;chaos;stable;payload
     *  payload حقول مفصولة بـ~ حسب الدور. */
    private String encodeModuleFor(GameLogic.Module m, String role, int moduleIdx) {
        StringBuilder sb = new StringBuilder();
        boolean watchPresent = game != null && playerByRole(game, "watch") != null;
        int shownModuleStrikes = (!watchPresent || "watch".equals(role)) ? m.strikes : -1;
        sb.append(m.id).append(';').append(m.type).append(';')
                .append(m.solved ? 1 : 0).append(';').append(m.progress).append(';')
                .append(m.difficulty).append(';').append(m.chaos ? 1 : 0).append(';')
                .append(m.stable ? 1 : 0).append(';')
                .append(m.allowedStrikes).append(';').append(shownModuleStrikes);
        boolean full = "deaf".equals(role) || "witness".equals(role) || "saboteur".equals(role);
        if (full) {
            sb.append(';').append(moduleState(m, false));
        } else if ("mute".equals(role) || "mute2".equals(role)) {
            boolean split = game != null && playerByRole(game, "mute2") != null;
            boolean mine = !split || ("mute".equals(role) && moduleIdx % 2 == 0)
                    || ("mute2".equals(role) && moduleIdx % 2 == 1);
            if (mine) sb.append(';').append(moduleTable(m));
        } else if ("blind".equals(role)) {
            sb.append(';').append(moduleState(m, true));
        }
        return sb.toString();
    }

    private String joinInts(int[] a) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < a.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(a[i]);
        }
        return sb.toString();
    }

    private String joinDoubles(double[] a) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < a.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(a[i]);
        }
        return sb.toString();
    }

    /** أرقام آمنة لكل دور: الهدف/المدى/العملية ما تتسربش في البروتوكول. */
    private int[] safeNums(GameLogic.Module m, String role) {
        int[] out = new int[m.nums.length];
        boolean full = "witness".equals(role) || "saboteur".equals(role);
        if (full) return m.nums.clone();
        switch (m.type) {
            case "colorslider": out[0] = m.nums[0]; out[1] = m.nums[1]; out[2] = m.nums[2]; break;
            case "lock": for (int i = 0; i < 4; i++) out[i] = m.nums[i]; break;
            case "morse": out[0] = m.nums[0]; break;
            case "maze": out[1] = m.nums[1]; out[2] = m.nums[2]; break;
            case "calc": if ("deaf".equals(role)) { out[0] = m.nums[0]; out[1] = m.nums[1]; } break;
            case "dial": out[1] = m.nums[1]; if ("deaf".equals(role)) out[0] = m.nums[0]; break;
            default: break; // فوضى/أصوات/غيرها: المدى والترتيب مش بيتبعتوا
        }
        return out;
    }

    private String moduleState(GameLogic.Module m, boolean blindMask) {
        StringBuilder sb = new StringBuilder();
        sb.append(joinInts(safeNums(m, blindMask ? "blind" : "deaf"))).append('~')
                .append(joinDoubles(m.vals)).append('~');
        for (int i = 0; i < m.strs.length; i++) {
            if (i > 0) sb.append(',');
            String v = m.strs[i];
            if (blindMask) v = "x";
            sb.append(enc(v == null ? "" : v));
        }
        sb.append('~');
        if (blindMask) {
            for (int i = 0; i < m.flags.length; i++) sb.append('0');
        } else {
            sb.append(bools(m.flags));
        }
        sb.append('~');
        if (blindMask) {
            List<String> dummy = new ArrayList<>();
            for (int i = 0; i < m.wires.size(); i++) dummy.add("white");
            sb.append(String.join(",", dummy));
        } else {
            sb.append(String.join(",", m.wires));
        }
        sb.append('~').append(blindMask ? "" : String.join(",", m.bundle));
        sb.append('~');
        if (blindMask) {
            List<String> dummy = new ArrayList<>();
            for (int i = 0; i < m.display.size(); i++) dummy.add("pos" + i);
            sb.append(String.join(",", dummy)).append('~').append(m.pressed.size());
        } else {
            sb.append(String.join(",", m.display)).append('~')
                    .append(String.join(",", m.pressed));
        }
        sb.append('~').append(blindMask ? "" : encodeSeqs(m.sequences));
        sb.append('~').append(blindMask ? "" : encodeMap(m.map));
        sb.append('~').append(blindMask ? "red" : (m.color == null ? "" : m.color));
        sb.append('~').append(blindMask ? "" : enc(m.word == null ? "" : m.word));
        sb.append('~').append(blindMask ? 0 : m.lamps);
        sb.append('~').append(m.cutIndex);
        sb.append('~').append(m.round).append('~').append(m.rounds)
                .append('~').append(m.seqLen).append('~').append(m.speedMs)
                .append('~').append(m.entered.size());
        sb.append('~').append(bools(m.levers));
        sb.append('~').append(m.unlocked ? 1 : 0);
        sb.append('~').append(m.selected);
        return sb.toString();
    }

    private String moduleTable(GameLogic.Module m) {
        StringBuilder sb = new StringBuilder();
        if (m.tableHead != null) {
            for (int i = 0; i < m.tableHead.length; i++) {
                if (i > 0) sb.append(',');
                sb.append(enc(m.tableHead[i]));
            }
        }
        sb.append('~');
        for (int r = 0; r < m.tableRows.size(); r++) {
            if (r > 0) sb.append('/');
            String[] row = m.tableRows.get(r);
            for (int i = 0; i < row.length; i++) {
                if (i > 0) sb.append(',');
                sb.append(enc(row[i]));
            }
        }
        sb.append('~').append(enc(m.tableNote == null ? "" : m.tableNote));
        sb.append('~').append(encodeMap(m.map));
        sb.append('~').append(m.round).append('~').append(m.rounds)
                .append('~').append(m.seqLen);
        return sb.toString();
    }

    private String bools(boolean[] a) {
        StringBuilder sb = new StringBuilder();
        for (boolean b : a) sb.append(b ? '1' : '0');
        return sb.toString();
    }

    private boolean[] parseBools(String s, int n) {
        boolean[] out = new boolean[n];
        for (int i = 0; i < Math.min(n, s.length()); i++) out[i] = s.charAt(i) == '1';
        return out;
    }

    private String encodeMap(Map<String, String> map) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : map.entrySet()) {
            if (sb.length() > 0) sb.append(',');
            sb.append(e.getKey()).append(':').append(e.getValue());
        }
        return sb.toString();
    }

    private Map<String, String> decodeMap(String s) {
        Map<String, String> out = new HashMap<>();
        if (s == null || s.isEmpty()) return out;
        for (String pair : s.split(",")) {
            String[] kv = pair.split(":");
            if (kv.length == 2) out.put(kv[0], kv[1]);
        }
        return out;
    }

    private String encodeSeqs(List<List<String>> seqs) {
        StringBuilder sb = new StringBuilder();
        for (List<String> seq : seqs) {
            if (sb.length() > 0) sb.append('/');
            sb.append(String.join(",", seq));
        }
        return sb.toString();
    }

    private GameLogic.Module decodeModule(String s, String role) {
        String[] p = s.split(";", -1);
        GameLogic.Module m = new GameLogic.Module();
        m.id = p[0];
        m.type = p[1];
        m.solved = "1".equals(p[2]);
        m.progress = Integer.parseInt(p[3]);
        m.difficulty = Integer.parseInt(p[4]);
        if (p.length > 6) {
            m.chaos = "1".equals(p[5]);
            m.stable = "1".equals(p[6]);
        }
        if (p.length > 8) {
            m.allowedStrikes = Integer.parseInt(p[7]);
            m.strikes = Math.max(0, Integer.parseInt(p[8]));
        }
        if (p.length <= 9) return m;
        String[] f = p[9].split("~", -1);
        boolean full = "deaf".equals(role) || "witness".equals(role) || "saboteur".equals(role);
        if ("mute".equals(role) || "mute2".equals(role)) {
            if (!f[0].isEmpty()) {
                String[] head = f[0].split(",", -1);
                m.tableHead = new String[head.length];
                for (int i = 0; i < head.length; i++) m.tableHead[i] = dec(head[i]);
            }
            if (f.length > 1 && !f[1].isEmpty()) {
                for (String rowStr : f[1].split("/", -1)) {
                    String[] cells = rowStr.split(",", -1);
                    String[] row = new String[cells.length];
                    for (int i = 0; i < cells.length; i++) row[i] = dec(cells[i]);
                    m.tableRows.add(row);
                }
            }
            if (f.length > 2) m.tableNote = dec(f[2]);
            if (f.length > 3) m.map = decodeMap(f[3]);
            if (f.length > 6) {
                m.round = Integer.parseInt(f[4]);
                m.rounds = Integer.parseInt(f[5]);
                m.seqLen = Integer.parseInt(f[6]);
            }
            return m;
        }
        if (!full && !"blind".equals(role)) return m;
        // حالة كاملة أو مقنّعة للأعمى
        String[] nums = f[0].split(",", -1);
        for (int i = 0; i < Math.min(nums.length, m.nums.length); i++)
            m.nums[i] = Integer.parseInt(nums[i]);
        String[] vals = f[1].split(",", -1);
        for (int i = 0; i < Math.min(vals.length, m.vals.length); i++)
            m.vals[i] = Double.parseDouble(vals[i]);
        String[] strs = f[2].split(",", -1);
        for (int i = 0; i < Math.min(strs.length, m.strs.length); i++)
            m.strs[i] = dec(strs[i]);
        m.flags = parseBools(f[3], m.flags.length);
        if (!f[4].isEmpty()) m.wires = new ArrayList<>(Arrays.asList(f[4].split(",")));
        if (!f[5].isEmpty()) m.bundle = new ArrayList<>(Arrays.asList(f[5].split(",")));
        if (!f[6].isEmpty()) m.display = new ArrayList<>(Arrays.asList(f[6].split(",")));
        if ("blind".equals(role)) {
            int pressedCount = Integer.parseInt(f[7]);
            for (int i = 0; i < pressedCount; i++) m.pressed.add("pos" + i);
        } else if (!f[7].isEmpty()) {
            m.pressed = new ArrayList<>(Arrays.asList(f[7].split(",")));
        }
        if (!f[8].isEmpty()) {
            for (String seq : f[8].split("/"))
                m.sequences.add(new ArrayList<>(Arrays.asList(seq.split(","))));
        }
        m.map = decodeMap(f[9]);
        m.color = f[10].isEmpty() ? null : f[10];
        m.word = dec(f[11]);
        m.lamps = Integer.parseInt(f[12]);
        m.cutIndex = Integer.parseInt(f[13]);
        m.round = Integer.parseInt(f[14]);
        m.rounds = Integer.parseInt(f[15]);
        m.seqLen = Integer.parseInt(f[16]);
        m.speedMs = Integer.parseInt(f[17]);
        int enteredCount = Integer.parseInt(f[18]);
        for (int i = 0; i < enteredCount; i++) m.entered.add("red");
        m.levers = parseBools(f[19], 4);
        m.unlocked = "1".equals(f[20]);
        m.selected = Integer.parseInt(f[21]);
        return m;
    }

    private long maskedRemaining(Game g, String role) {
        boolean watchPresent = playerByRole(g, "watch") != null;
        return (!watchPresent || "watch".equals(role)) ? g.remainingMs : -1;
    }

    private int maskedStrikes(Game g, String role) {
        boolean watchPresent = playerByRole(g, "watch") != null;
        return (!watchPresent || "watch".equals(role)) ? g.strikes : -1;
    }

    private int maskedModuleStrikes(Game g, GameLogic.Module m, String role) {
        boolean watchPresent = playerByRole(g, "watch") != null;
        return (!watchPresent || "watch".equals(role)) ? m.strikes : -1;
    }

    private Map<String, String> viewFields(Player player) {
        Game g = game;
        StringBuilder mods = new StringBuilder();
        for (int i = 0; i < g.modules.size(); i++) {
            if (mods.length() > 0) mods.append('|');
            mods.append(enc(encodeModuleFor(g.modules.get(i), player.role, i)));
        }
        return RoomNet.fields(
                "role", player.role,
                "difficulty", String.valueOf(g.difficulty),
                "players", encodePlayersFor(g.players, player),
                "modules", mods.toString(),
                "electricSecret", "electric".equals(player.role) ? String.valueOf(g.electricSecret) : "0",
                "keyCode", ("electric".equals(player.role) || "key".equals(player.role))
                        ? g.keyCode : "",
                "maxStrikes", String.valueOf(g.maxStrikes),
                "remainingMs", String.valueOf(maskedRemaining(g, player.role)),
                "strikes", String.valueOf(maskedStrikes(g, player.role)),
                "started", g.started ? "1" : "0",
                "timeSec", String.valueOf(g.timeSec),
                "hintUsed", g.hintUsed ? "1" : "0",
                "hintsLeft", String.valueOf(g.hintsLeft),
                "freezeUsed", g.freezeUsed ? "1" : "0",
                "sabotageUsed", g.sabotageUsed ? "1" : "0",
                "freezeFor", String.valueOf(Math.max(0,
                        g.freezeUntil - System.currentTimeMillis())),
                "deafSilent", g.deafSilent ? "1" : "0",
                "selectedIdx", String.valueOf(g.selectedIdx),
                "userLevel", String.valueOf(g.userLevel),
                "lastWrong", enc(g.lastWrong),
                "mode", g.mode,
                "stage", String.valueOf(g.stage));
    }

    /** دور المخرب ما يتسربش لغير صاحبها في بيانات الروم. */
    private String encodePlayersFor(List<Player> players, Player viewer) {
        StringBuilder sb = new StringBuilder();
        for (Player p : players) {
            if (sb.length() > 0) sb.append(';');
            boolean secret = "witness".equals(p.role) || "saboteur".equals(p.role);
            String role = p.role == null ? "" : (secret && !p.id.equals(viewer.id) ? "" : p.role);
            sb.append(p.id).append(':').append(enc(p.name)).append(':')
                    .append(p.isHost ? "1" : "0").append(':')
                    .append(p.connected ? "1" : "0").append(':').append(role);
        }
        return sb.toString();
    }

    private void sendViewTo(Player player, RoomNet.Conn conn) {
        conn.send("view", viewFields(player));
    }

    private void sendViews() {
        if (room == null || !room.isHost || game == null) return;
        for (RoomNet.Conn conn : room.host.conns()) {
            Player p = roomPlayer(conn.playerId);
            if (p != null && p.role != null) sendViewTo(p, conn);
        }
    }

    private void broadcastState() {
        if (room == null || !room.isHost || game == null) return;
        Game g = game;
        for (RoomNet.Conn conn : room.host.conns()) {
            Player viewer = roomPlayer(conn.playerId);
            String vrole = viewer != null ? viewer.role : "";
            StringBuilder mods = new StringBuilder();
            for (GameLogic.Module m : g.modules) {
                if (mods.length() > 0) mods.append('|');
                boolean seesValue = "deaf".equals(vrole) || "blind".equals(vrole)
                        || "witness".equals(vrole) || "saboteur".equals(vrole);
                mods.append(m.id).append(';').append(m.solved ? 1 : 0).append(';')
                        .append(m.progress).append(';').append(m.round).append(';')
                        .append(m.entered.size()).append(';').append(m.pressed.size()).append(';')
                        .append(bools(m.levers)).append(';').append(m.cutIndex).append(';')
                        .append(m.unlocked ? 1 : 0).append(';')
                        .append(m.stable ? 1 : 0).append(';')
                        .append(seesValue ? m.vals[0] : 0).append(';')
                        .append(joinInts(safeNums(m, vrole))).append(';').append(m.selected)
                        .append(';').append(maskedModuleStrikes(g, m, vrole))
                        .append(';').append(m.allowedStrikes);
            }
            conn.send("state", RoomNet.fields(
                "remainingMs", String.valueOf(maskedRemaining(g, vrole)),
                "strikes", String.valueOf(maskedStrikes(g, vrole)),
                "started", g.started ? "1" : "0",
                "silenceFor", String.valueOf(Math.max(0,
                        g.silenceUntil - System.currentTimeMillis())),
                "lockFor", String.valueOf(Math.max(0,
                        g.lockUntil - System.currentTimeMillis())),
                "hintUsed", g.hintUsed ? "1" : "0",
                "hintsLeft", String.valueOf(g.hintsLeft),
                "freezeUsed", g.freezeUsed ? "1" : "0",
                "sabotageUsed", g.sabotageUsed ? "1" : "0",
                "freezeFor", String.valueOf(Math.max(0,
                        g.freezeUntil - System.currentTimeMillis())),
                "selectedIdx", String.valueOf(g.selectedIdx),
                "lastWrong", enc(g.lastWrong),
                "modules", mods.toString()));
        }
    }

    private void broadcastResult() {
        Game g = game;
        StringBuilder mods = new StringBuilder();
        for (GameLogic.Module m : g.modules) {
            if (mods.length() > 0) mods.append('|');
            mods.append(m.id).append(';').append(m.type).append(';')
                    .append(m.solved ? 1 : 0).append(';')
                    .append(enc(GameLogic.moduleSolutionText(m, gameCtx(g, m))));
        }
        room.host.broadcast("result", RoomNet.fields(
                "won", g.won ? "1" : "0",
                "loseReason", g.loseReason,
                "remainingMs", String.valueOf(g.remainingMs),
                "strikes", String.valueOf(g.strikes),
                "maxStrikes", String.valueOf(g.maxStrikes),
                "score", String.valueOf(g.score),
                "difficulty", String.valueOf(g.difficulty),
                "lastStrikeType", g.lastStrikeType,
                "players", encodePlayers(g.players, true),
                "modules", mods.toString()));
    }

    private void sendActionToHost(GameLogic.Module m, GameLogic.Action action) {
        room.clientConn.send("action", RoomNet.fields(
                "moduleId", m.id,
                "kind", action.kind,
                "index", String.valueOf(action.index),
                "text", action.text == null ? "" : action.text,
                "duration", String.valueOf(action.duration),
                "releaseDigit", String.valueOf(action.releaseDigit),
                "value2", String.valueOf(action.value2)));
    }

    private GameLogic.Action decodeAction(Map<String, String> f, GameLogic.Module m) {
        GameLogic.Action a = new GameLogic.Action();
        a.kind = f.getOrDefault("kind", "");
        a.index = Integer.parseInt(f.getOrDefault("index", "-1"));
        a.text = f.getOrDefault("text", "");
        a.duration = Double.parseDouble(f.getOrDefault("duration", "0"));
        a.releaseDigit = Integer.parseInt(f.getOrDefault("releaseDigit", "-1"));
        a.value2 = Integer.parseInt(f.getOrDefault("value2", "0"));
        if ("symbols".equals(m.type) && a.text.startsWith("pos")) {
            int pos = Integer.parseInt(a.text.substring(3));
            if (pos >= 0 && pos < m.display.size()) a.text = m.display.get(pos);
        }
        return a;
    }

    private void clientOnMessage(String type, Map<String, String> f) {
        if (room == null || room.isHost) return;
        switch (type) {
            case "lobby":
                room.players = decodePlayers(f.get("players"));
                room.difficulty = Integer.parseInt(f.getOrDefault("difficulty", "3"));
                room.mode = f.getOrDefault("mode", "campaign");
                room.stage = Integer.parseInt(f.getOrDefault("stage", "1"));
                room.code = f.getOrDefault("code", room.code);
                setSaboteur = "1".equals(f.getOrDefault("saboteur", "0"));
                if ("lobby".equals(room.phase)) show("lobby");
                break;
            case "view": {
                boolean first = !"play".equals(room.phase);
                room.myRole = f.get("role");
                Game g = new Game();
                g.mode = "room";
                g.difficulty = Integer.parseInt(f.getOrDefault("difficulty", "3"));
                g.players = decodePlayers(f.get("players"));
                g.electricSecret = Integer.parseInt(f.getOrDefault("electricSecret", "0"));
                g.keyCode = f.getOrDefault("keyCode", "");
                g.maxStrikes = Integer.parseInt(f.getOrDefault("maxStrikes", "3"));
                g.remainingMs = Long.parseLong(f.getOrDefault("remainingMs", "0"));
                g.strikes = Integer.parseInt(f.getOrDefault("strikes", "0"));
                g.started = "1".equals(f.get("started"));
                g.timeSec = Integer.parseInt(f.getOrDefault("timeSec", "180"));
                g.hintUsed = "1".equals(f.get("hintUsed"));
                g.hintsLeft = Integer.parseInt(f.getOrDefault("hintsLeft",
                        String.valueOf(GameLogic.WITNESS_HINTS)));
                g.freezeUsed = "1".equals(f.get("freezeUsed"));
                g.sabotageUsed = "1".equals(f.get("sabotageUsed"));
                g.freezeUntil = System.currentTimeMillis()
                        + Long.parseLong(f.getOrDefault("freezeFor", "0"));
                g.deafSilent = "1".equals(f.get("deafSilent"));
                g.selectedIdx = Integer.parseInt(f.getOrDefault("selectedIdx", "0"));
                g.userLevel = Integer.parseInt(f.getOrDefault("userLevel", "1"));
                g.lastWrong = dec(f.getOrDefault("lastWrong", ""));
                g.mode = f.getOrDefault("mode", "room");
                g.stage = Integer.parseInt(f.getOrDefault("stage", "0"));
                g.phase = "play";
                String mods = f.getOrDefault("modules", "");
                // نحافظ على تحديد السلك وإدخال العدّاد المحليين عند المنفّذ
                Map<String, Integer> localSelected = new HashMap<>();
                Map<String, String> localEntry = new HashMap<>();
                if (room.game != null) {
                    for (GameLogic.Module old : room.game.modules) {
                        localSelected.put(old.id, old.selected);
                        localEntry.put(old.id, old.entry);
                    }
                    g.manualPage = room.game.manualPage;
                    g.hideInfoUntil = room.game.hideInfoUntil;
                    g.silenceUntil = room.game.silenceUntil;
                    g.lockUntil = room.game.lockUntil;
                    g.warned30 = room.game.warned30;
                }
                for (String encMod : mods.split("\\|")) {
                    GameLogic.Module m = decodeModule(dec(encMod), room.myRole);
                    if (localSelected.containsKey(m.id)) m.selected = localSelected.get(m.id);
                    if (localEntry.containsKey(m.id)) m.entry = localEntry.get(m.id);
                    g.modules.add(m);
                }
                room.game = g;
                room.phase = "play";
                if (first) room.roleStage = 0;
                show("play");
                break;
            }
            case "state": {
                Game g = room.game;
                if (g == null) break;
                boolean structural = false;
                long remaining = Long.parseLong(f.getOrDefault("remainingMs", "0"));
                int strikes = Integer.parseInt(f.getOrDefault("strikes", "0"));
                boolean started = "1".equals(f.get("started"));
                if (strikes != g.strikes || started != g.started) structural = true;
                g.remainingMs = remaining;
                g.strikes = strikes;
                g.started = started;
                g.silenceUntil = System.currentTimeMillis()
                        + Long.parseLong(f.getOrDefault("silenceFor", "0"));
                g.lockUntil = System.currentTimeMillis()
                        + Long.parseLong(f.getOrDefault("lockFor", "0"));
                g.hintUsed = "1".equals(f.get("hintUsed"));
                g.hintsLeft = Integer.parseInt(f.getOrDefault("hintsLeft",
                        String.valueOf(GameLogic.WITNESS_HINTS)));
                g.freezeUsed = "1".equals(f.get("freezeUsed"));
                g.sabotageUsed = "1".equals(f.get("sabotageUsed"));
                g.freezeUntil = System.currentTimeMillis()
                        + Long.parseLong(f.getOrDefault("freezeFor", "0"));
                g.lastWrong = dec(f.getOrDefault("lastWrong", ""));
                // تبويب الموديول اختيار محلي لكل جهاز، مش بيتمزامن من الهوست
                String mods = f.getOrDefault("modules", "");
                for (String row : mods.split("\\|")) {
                    String[] p = row.split(";", -1);
                    if (p.length < 9) continue;
                    GameLogic.Module m = moduleById(g, p[0]);
                    if (m == null) continue;
                    boolean solved = "1".equals(p[1]);
                    int progress = Integer.parseInt(p[2]);
                    if (solved != m.solved || progress != m.progress) structural = true;
                    m.solved = solved;
                    m.progress = progress;
                    m.round = Integer.parseInt(p[3]);
                    int enteredCount = Integer.parseInt(p[4]);
                    while (m.entered.size() > enteredCount) m.entered.remove(m.entered.size() - 1);
                    while (m.entered.size() < enteredCount) m.entered.add("red");
                    int pressedCount = Integer.parseInt(p[5]);
                    if (pressedCount != m.pressed.size()) structural = true;
                    m.levers = parseBools(p[6], 4);
                    m.cutIndex = Integer.parseInt(p[7]);
                    m.unlocked = "1".equals(p[8]);
                    if (p.length > 12) {
                        boolean stable = "1".equals(p[9]);
                        if (stable != m.stable) structural = true;
                        m.stable = stable;
                        m.vals[0] = Double.parseDouble(p[10]);
                        String[] nums = p[11].split(",", -1);
                        for (int ni = 0; ni < Math.min(nums.length, m.nums.length); ni++)
                            m.nums[ni] = Integer.parseInt(nums[ni]);
                        m.selected = Integer.parseInt(p[12]);
                    }
                    if (p.length > 14) {
                        int ms = Integer.parseInt(p[13]);
                        if (ms >= 0) m.strikes = ms;
                        m.allowedStrikes = Integer.parseInt(p[14]);
                    }
                }
                if (structural && "play".equals(screen)) show("play");
                break;
            }
            case "surprise":
                if (room.game != null) {
                    String kind = f.getOrDefault("kind", "shake");
                    if ("lock".equals(kind))
                        room.game.lockUntil = System.currentTimeMillis() + 5000;
                    applySurpriseVisual(room.game, kind);
                    refreshPlay();
                }
                break;
            case "hintMsg":
                if (room.game != null && room.game.hintsLeft > 0) room.game.hintsLeft--;
                toastLong(f.getOrDefault("msg", ""));
                refreshPlay();
                break;
            case "result": {
                Game g = new Game();
                g.mode = "room";
                g.won = "1".equals(f.get("won"));
                g.finished = true;
                g.loseReason = f.getOrDefault("loseReason", "");
                g.remainingMs = Long.parseLong(f.getOrDefault("remainingMs", "0"));
                g.strikes = Integer.parseInt(f.getOrDefault("strikes", "0"));
                g.maxStrikes = Integer.parseInt(f.getOrDefault("maxStrikes", "3"));
                g.score = Integer.parseInt(f.getOrDefault("score", "0"));
                g.difficulty = Integer.parseInt(f.getOrDefault("difficulty", "3"));
                g.lastStrikeType = f.getOrDefault("lastStrikeType", "");
                g.players = decodePlayers(f.get("players"));
                String mods = f.getOrDefault("modules", "");
                for (String row : mods.split("\\|")) {
                    String[] p = row.split(";", -1);
                    if (p.length < 4) continue;
                    GameLogic.Module m = new GameLogic.Module();
                    m.id = p[0];
                    m.type = p[1];
                    m.solved = "1".equals(p[2]);
                    m.solutionText = dec(p[3]);
                    g.modules.add(m);
                }
                room.game = g;
                room.phase = "result";
                if (g.won) { sfxWin(); vibratePattern(new long[]{80, 60, 80, 60, 160}); }
                else { sfxExplosion(); vibratePattern(new long[]{300, 80, 300}); }
                show(g.won ? "win" : "lose");
                break;
            }
            case "error":
                toast(f.getOrDefault("msg", "حصلت مشكلة"));
                leaveRoom();
                break;
        }
    }

    // ------------------------------------------------------------ custom views

    /** شبكة خلفية خفيفة زي المعرض. */
    static class GridBackgroundView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private Bitmap cached;
        private int cachedW, cachedH;

        GridBackgroundView(Context context) {
            super(context);
            paint.setColor(0xFF12181F);
            paint.setStrokeWidth(1f);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            // الخلفية ثابتة: تترسم مرة واحدة وتتخزن، مش مع كل إعادة رسم
            if (cached == null || cachedW != w || cachedH != h) {
                if (cached != null) cached.recycle();
                cached = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(cached);
                float step = 34f * getResources().getDisplayMetrics().density;
                for (float x = 0; x <= w; x += step) c.drawLine(x, 0, x, h, paint);
                for (float y = 0; y <= h; y += step) c.drawLine(0, y, w, y, paint);
                cachedW = w; cachedH = h;
            }
            canvas.drawBitmap(cached, 0, 0, null);
        }
    }

    /** ذراع مفتاح مرسوم Canvas. */
    static class LeverView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean up;

        LeverView(Context context, boolean up) {
            super(context);
            this.up = up;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            float cx = w / 2f;
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(0, 0, 0, h,
                    0xFF232B34, 0xFF12171E, Shader.TileMode.CLAMP));
            RectF slot = new RectF(cx - w * 0.30f, h * 0.04f, cx + w * 0.30f, h * 0.96f);
            canvas.drawRoundRect(slot, w * 0.3f, w * 0.3f, paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(0xFF3D4957);
            paint.setStrokeWidth(w * 0.05f);
            canvas.drawRoundRect(slot, w * 0.3f, w * 0.3f, paint);
            float knobY = up ? h * 0.24f : h * 0.76f;
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new RadialGradient(cx - w * 0.1f, knobY - h * 0.06f, w * 0.55f,
                    new int[]{0xFF5A6878, 0xFF232B34}, new float[]{0f, 1f},
                    Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, knobY, w * 0.30f, paint);
            paint.setShader(null);
            paint.setColor(up ? 0xFF4ADE80 : 0xFFFFC400);
            canvas.drawCircle(cx, knobY, w * 0.11f, paint);
        }
    }

    /** القنبلة بوش قرد — رسم Canvas كامل. */
    static class BombView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        BombView(Context context) { super(context); }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            float cx = w / 2f;
            float cy = h * 0.56f;
            float r = Math.min(w, h) * 0.40f;

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(0xFF8B96A3);
            paint.setStrokeWidth(r * 0.07f);
            Path fuse = new Path();
            fuse.moveTo(cx + r * 0.10f, cy - r * 1.02f);
            fuse.cubicTo(cx + r * 0.16f, cy - r * 1.28f,
                    cx + r * 0.52f, cy - r * 1.30f,
                    cx + r * 0.72f, cy - r * 1.16f);
            canvas.drawPath(fuse, paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFFFFC400);
            float sx = cx + r * 0.78f, sy = cy - r * 1.20f;
            Path spark = new Path();
            for (int i = 0; i < 8; i++) {
                double a = Math.PI * i / 4.0;
                float ox = sx + (float) Math.cos(a) * r * 0.20f;
                float oy = sy + (float) Math.sin(a) * r * 0.20f;
                double a2 = a + Math.PI / 8.0;
                float ix = sx + (float) Math.cos(a2) * r * 0.08f;
                float iy = sy + (float) Math.sin(a2) * r * 0.08f;
                if (i == 0) spark.moveTo(ox, oy); else spark.lineTo(ox, oy);
                spark.lineTo(ix, iy);
            }
            spark.close();
            canvas.drawPath(spark, paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new RadialGradient(cx, cy + r * 1.02f, r * 1.05f,
                    new int[]{0x66000000, 0x00000000}, new float[]{0f, 1f},
                    Shader.TileMode.CLAMP));
            canvas.drawOval(new RectF(cx - r * 1.05f, cy + r * 0.86f,
                    cx + r * 1.05f, cy + r * 1.18f), paint);
            paint.setShader(null);
            drawEar(canvas, cx - r * 1.02f, cy - r * 0.08f, r * 0.30f);
            drawEar(canvas, cx + r * 1.02f, cy - r * 0.08f, r * 0.30f);

            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(cx, cy - r * 1.12f, cx, cy - r * 0.82f,
                    0xFF46525F, 0xFF232B34, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(new RectF(cx - r * 0.34f, cy - r * 1.12f,
                    cx + r * 0.34f, cy - r * 0.80f), r * 0.10f, r * 0.10f, paint);
            paint.setShader(null);

            paint.setShader(new RadialGradient(cx - r * 0.35f, cy - r * 0.45f, r * 1.55f,
                    new int[]{0xFF4A5766, 0xFF232C36, 0xFF12171E},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, r, paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(0xFF3D4957);
            paint.setStrokeWidth(r * 0.045f);
            canvas.drawCircle(cx, cy, r - r * 0.02f, paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF5A6878);
            for (int i = 0; i < 6; i++) {
                double a = Math.PI * (0.15 + i * 0.34);
                canvas.drawCircle(cx + (float) Math.cos(a) * r * 0.88f,
                        cy + (float) Math.sin(a) * r * 0.88f, r * 0.045f, paint);
            }

            paint.setShader(new RadialGradient(cx, cy - r * 0.78f, r * 0.30f,
                    new int[]{0xCCFF5252, 0x00FF5252}, new float[]{0f, 1f},
                    Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy - r * 0.78f, r * 0.30f, paint);
            paint.setShader(null);
            paint.setColor(0xFFFF5252);
            canvas.drawCircle(cx, cy - r * 0.78f, r * 0.09f, paint);
            paint.setColor(0xFFFFF3C4);
            canvas.drawCircle(cx - r * 0.03f, cy - r * 0.81f, r * 0.035f, paint);

            paint.setShader(new RadialGradient(cx, cy - r * 0.10f, r * 0.85f,
                    new int[]{0xFFF2C894, 0xFFE0AC76}, new float[]{0f, 1f},
                    Shader.TileMode.CLAMP));
            canvas.drawOval(new RectF(cx - r * 0.58f, cy - r * 0.52f,
                    cx + r * 0.58f, cy + r * 0.62f), paint);
            paint.setShader(null);
            paint.setColor(0xFFF6D9B8);
            canvas.drawOval(new RectF(cx - r * 0.38f, cy + r * 0.10f,
                    cx + r * 0.38f, cy + r * 0.58f), paint);
            paint.setColor(0xFF090B0E);
            canvas.drawOval(new RectF(cx - r * 0.30f, cy - r * 0.34f,
                    cx - r * 0.12f, cy - r * 0.08f), paint);
            canvas.drawOval(new RectF(cx + r * 0.12f, cy - r * 0.34f,
                    cx + r * 0.30f, cy - r * 0.08f), paint);
            paint.setColor(Color.WHITE);
            canvas.drawCircle(cx - r * 0.24f, cy - r * 0.28f, r * 0.035f, paint);
            canvas.drawCircle(cx + r * 0.18f, cy - r * 0.28f, r * 0.035f, paint);
            paint.setColor(0xFF090B0E);
            canvas.drawCircle(cx - r * 0.11f, cy + r * 0.26f, r * 0.045f, paint);
            canvas.drawCircle(cx + r * 0.11f, cy + r * 0.26f, r * 0.045f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(r * 0.055f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawArc(new RectF(cx - r * 0.22f, cy + r * 0.22f,
                    cx + r * 0.22f, cy + r * 0.52f), 25f, 130f, false, paint);
            paint.setStyle(Paint.Style.FILL);
        }

        private void drawEar(Canvas canvas, float x, float y, float r) {
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new RadialGradient(x, y, r * 1.4f,
                    new int[]{0xFF39434F, 0xFF161C24}, new float[]{0f, 1f},
                    Shader.TileMode.CLAMP));
            canvas.drawCircle(x, y, r, paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(0xFF3D4957);
            paint.setStrokeWidth(r * 0.14f);
            canvas.drawCircle(x, y, r, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFFE8B98A);
            canvas.drawCircle(x, y, r * 0.52f, paint);
        }
    }


    /** سلك حقيقي Canvas: سمك ولمعة وانحناء وملمس وأطراف توصيل معدنية. */
    static class WireView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int color;
        private final boolean cut, selected;
        private final int seed;

        WireView(Context context, int color, boolean cut, boolean selected, int seed) {
            super(context);
            this.color = color;
            this.cut = cut;
            this.selected = selected;
            this.seed = seed;
        }

        private int shade(int c, float f) {
            return Color.rgb(Math.min(255, (int) (Color.red(c) * f)),
                    Math.min(255, (int) (Color.green(c) * f)),
                    Math.min(255, (int) (Color.blue(c) * f)));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            float cy = h / 2f;
            float thick = Math.min(h * 0.42f, w * 0.055f + h * 0.30f);
            float sag = h * (0.08f + ((seed * 37) % 5) * 0.045f);
            float phase = (seed * 53 % 7) * 0.35f;
            float x0 = w * 0.055f, x1 = w * 0.945f;

            // ظل السلك
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(0x55000000);
            paint.setStrokeWidth(thick);
            Path shadow = new Path();
            shadow.moveTo(x0, cy + thick * 0.55f);
            shadow.cubicTo(w * 0.35f, cy + sag + thick * 0.55f,
                    w * 0.65f, cy - sag * 0.6f + thick * 0.55f, x1, cy + thick * 0.55f);
            canvas.drawPath(shadow, paint);

            if (selected) {
                paint.setColor(0x55FFC400);
                paint.setStrokeWidth(thick * 1.9f);
                Path glow = new Path();
                glow.moveTo(x0, cy);
                glow.cubicTo(w * 0.35f, cy + sag, w * 0.65f, cy - sag * 0.6f, x1, cy);
                canvas.drawPath(glow, paint);
            }

            // جسم السلك بتدرج عمودي (إضاءة من فوق)
            paint.setAlpha(255);
            paint.setShader(new LinearGradient(0, cy - thick / 2f, 0, cy + thick / 2f,
                    new int[]{shade(color, 1.65f), shade(color, 1.18f), shade(color, 0.55f)},
                    new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            paint.setStrokeWidth(thick);
            if (!cut) {
                Path body = new Path();
                body.moveTo(x0, cy);
                body.cubicTo(w * 0.35f, cy + sag, w * 0.65f, cy - sag * 0.6f, x1, cy);
                canvas.drawPath(body, paint);
                // لمعة طولية
                paint.setShader(null);
                paint.setColor(0x8CFFFFFF);
                paint.setStrokeWidth(thick * 0.28f);
                Path shine = new Path();
                shine.moveTo(x0 + thick * 0.4f, cy - thick * 0.22f);
                shine.cubicTo(w * 0.35f, cy + sag - thick * 0.22f,
                        w * 0.65f, cy - sag * 0.6f - thick * 0.22f,
                        x1 - thick * 0.4f, cy - thick * 0.22f);
                canvas.drawPath(shine, paint);
                // ملمس مطاطي: خطوط رفيعة مائلة + نقط خفيفة على العازل
                paint.setColor(0x14000000);
                paint.setStrokeWidth(Math.max(1f, thick * 0.07f));
                for (float fx = 0.14f; fx < 0.9f; fx += 0.06f) {
                    float px = w * fx;
                    float py = cy + (float) Math.sin(fx * Math.PI * 1.6 + phase) * sag * 0.55f;
                    canvas.drawLine(px, py - thick * 0.42f, px + thick * 0.35f,
                            py + thick * 0.42f, paint);
                }
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0x0D000000);
                for (float fx = 0.12f; fx < 0.92f; fx += 0.045f) {
                    float px = w * fx;
                    float py = cy + (float) Math.sin(fx * Math.PI * 1.6 + phase) * sag * 0.55f
                            + ((int) (fx * 100) % 3 - 1) * thick * 0.18f;
                    canvas.drawCircle(px, py, thick * 0.045f, paint);
                }
                paint.setStyle(Paint.Style.STROKE);
                // ظل داخلي على الحافة التحتانية
                paint.setColor(0x55000000);
                paint.setStrokeWidth(thick * 0.22f);
                Path innerShadow = new Path();
                innerShadow.moveTo(x0 + thick * 0.3f, cy + thick * 0.34f);
                innerShadow.cubicTo(w * 0.35f, cy + sag + thick * 0.34f,
                        w * 0.65f, cy - sag * 0.6f + thick * 0.34f,
                        x1 - thick * 0.3f, cy + thick * 0.34f);
                canvas.drawPath(innerShadow, paint);
            } else {
                // مقصوص: نصين مرتخيين مايلين لتحت وأطراف نحاس مكشوفة
                float gapX = w * 0.52f;
                Path left = new Path();
                left.moveTo(x0, cy);
                left.cubicTo(w * 0.25f, cy + sag * 1.4f, gapX - w * 0.12f,
                        cy + h * 0.30f, gapX - w * 0.05f, cy + h * 0.34f);
                canvas.drawPath(left, paint);
                Path right = new Path();
                right.moveTo(gapX + w * 0.05f, cy + h * 0.30f);
                right.cubicTo(gapX + w * 0.14f, cy + h * 0.26f, w * 0.75f,
                        cy + sag * 0.8f, x1, cy);
                canvas.drawPath(right, paint);
                paint.setShader(null);
                // شعيرات نحاس طالعة من الطرفين
                paint.setColor(0xFFD98E4A);
                paint.setStrokeWidth(Math.max(1.2f, thick * 0.10f));
                for (int k = -2; k <= 2; k++) {
                    canvas.drawLine(gapX - w * 0.05f, cy + h * 0.34f + k * thick * 0.10f,
                            gapX - w * 0.012f, cy + h * 0.38f + k * thick * 0.20f, paint);
                    canvas.drawLine(gapX + w * 0.05f, cy + h * 0.30f + k * thick * 0.10f,
                            gapX + w * 0.012f, cy + h * 0.26f + k * thick * 0.20f, paint);
                }
                paint.setColor(0xFFF0B26B);
                paint.setStrokeWidth(thick * 0.16f);
                canvas.drawLine(gapX - w * 0.05f, cy + h * 0.34f,
                        gapX - w * 0.02f, cy + h * 0.36f, paint);
                canvas.drawLine(gapX + w * 0.05f, cy + h * 0.30f,
                        gapX + w * 0.02f, cy + h * 0.28f, paint);
            }
            paint.setShader(null);

            // أطراف توصيل معدنية (crimp) على الناحيتين
            drawTerminal(canvas, x0 - thick * 0.55f, cy, thick);
            drawTerminal(canvas, x1 - thick * 0.55f, cy, thick);
        }

        private void drawTerminal(Canvas canvas, float x, float cy, float thick) {
            float tw = thick * 1.15f, th = thick * 1.25f;
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(x, cy - th / 2f, x, cy + th / 2f,
                    new int[]{0xFFD7DEE6, 0xFF8B96A3, 0xFF46525F},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(new RectF(x, cy - th / 2f, x + tw, cy + th / 2f),
                    thick * 0.28f, thick * 0.28f, paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(0xFF232B34);
            paint.setStrokeWidth(Math.max(1f, thick * 0.08f));
            canvas.drawLine(x + tw * 0.38f, cy - th / 2f, x + tw * 0.38f, cy + th / 2f, paint);
            canvas.drawLine(x + tw * 0.68f, cy - th / 2f, x + tw * 0.68f, cy + th / 2f, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xCCFFFFFF);
            canvas.drawRoundRect(new RectF(x + tw * 0.12f, cy - th * 0.38f,
                    x + tw * 0.30f, cy - th * 0.12f), thick * 0.1f, thick * 0.1f, paint);
        }
    }

    /** عدّاد دائري بزجاج وإبرة ومنطقة خضرا (ضغط/سلايدر/توازن). */
    static class GaugeView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        double value;      // ٠..١٠٠ أو ميل
        double lo, hi;     // المنطقة الآمنة
        boolean balanceMode;
        boolean hideZone;  // 6.5: المدى مع صاحب الدليل بس

        GaugeView(Context context) { super(context); }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            float cx = w / 2f, cy = h * 0.92f, r = Math.min(w * 0.46f, h * 0.88f);
            // جسم معدني
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new RadialGradient(cx, cy, r * 1.15f,
                    new int[]{0xFF39434F, 0xFF161C24}, new float[]{0f, 1f},
                    Shader.TileMode.CLAMP));
            canvas.drawArc(new RectF(cx - r, cy - r, cx + r, cy + r), 180, 180, true, paint);
            paint.setShader(null);
            paint.setColor(0xFFF3E9D2);
            canvas.drawArc(new RectF(cx - r * 0.88f, cy - r * 0.88f,
                    cx + r * 0.88f, cy + r * 0.88f), 180, 180, true, paint);
            // المنطقة الآمنة
            double a0 = hideZone ? 180 : balanceMode ? 270 - hi * 1.5 : 180 + lo * 1.8;
            double a1 = hideZone ? 180 : balanceMode ? 270 + hi * 1.5 : 180 + hi * 1.8;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(r * 0.13f);
            paint.setColor(hideZone ? 0xFF8B96A3 : 0xFF4ADE80);
            canvas.drawArc(new RectF(cx - r * 0.76f, cy - r * 0.76f,
                    cx + r * 0.76f, cy + r * 0.76f),
                    (float) a0, (float) (a1 - a0), false, paint);
            if (hideZone) {
                paint.setColor(0xFF8B96A3);
                canvas.drawArc(new RectF(cx - r * 0.76f, cy - r * 0.76f,
                        cx + r * 0.76f, cy + r * 0.76f), 180, 180, false, paint);
            } else {
                paint.setColor(0xFFFF5252);
                canvas.drawArc(new RectF(cx - r * 0.76f, cy - r * 0.76f,
                        cx + r * 0.76f, cy + r * 0.76f), 180, (float) (a0 - 180), false, paint);
                canvas.drawArc(new RectF(cx - r * 0.76f, cy - r * 0.76f,
                        cx + r * 0.76f, cy + r * 0.76f), (float) a1, (float) (360 - a1), false, paint);
            }
            // شرطات
            paint.setColor(0xFF39434F);
            paint.setStrokeWidth(Math.max(1.5f, r * 0.02f));
            for (int i = 0; i <= 10; i++) {
                double ang = Math.toRadians(180 + i * 18);
                float x1 = cx + (float) Math.cos(ang) * r * 0.84f;
                float y1 = cy + (float) Math.sin(ang) * r * 0.84f;
                float x2 = cx + (float) Math.cos(ang) * r * 0.70f;
                float y2 = cy + (float) Math.sin(ang) * r * 0.70f;
                canvas.drawLine(x1, y1, x2, y2, paint);
            }
            // الإبرة
            double va = balanceMode ? 270 + value * 1.5 : 180 + value * 1.8;
            double rad = Math.toRadians(va);
            boolean safe = balanceMode ? Math.abs(value) <= hi : value >= lo && value <= hi;
            paint.setColor(hideZone ? 0xFFB45309 : safe ? 0xFF15803D : 0xFFB91C1C);
            paint.setStrokeWidth(r * 0.045f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawLine(cx, cy, cx + (float) Math.cos(rad) * r * 0.72f,
                    cy + (float) Math.sin(rad) * r * 0.72f, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new RadialGradient(cx - r * 0.03f, cy - r * 0.03f, r * 0.12f,
                    new int[]{0xFFD7DEE6, 0xFF46525F}, new float[]{0f, 1f},
                    Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, r * 0.09f, paint);
            paint.setShader(null);
            // لمعة زجاج
            paint.setColor(0x33FFFFFF);
            canvas.drawArc(new RectF(cx - r * 0.82f, cy - r * 0.82f,
                    cx + r * 0.30f, cy + r * 0.10f), 180, 80, true, paint);
        }
    }

    /** قرص التدوير: إبرة بتلف ودرجات. */
    static class DialView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        double angle;
        boolean hideNeedle; // المنفّذ ما يشوفش الإبرة، يستنى الصرخة

        DialView(Context context) { super(context); }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            float cx = w / 2f, cy = h / 2f, r = Math.min(w, h) * 0.46f;
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new RadialGradient(cx - r * 0.3f, cy - r * 0.3f, r * 1.5f,
                    new int[]{0xFF39434F, 0xFF161C24}, new float[]{0f, 1f},
                    Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, r, paint);
            paint.setShader(null);
            paint.setColor(0xFFF3E9D2);
            canvas.drawCircle(cx, cy, r * 0.86f, paint);
            paint.setStyle(Paint.Style.STROKE);
            for (int i = 0; i < 24; i++) {
                double ang = Math.toRadians(i * 15 - 90);
                boolean major = i % 6 == 0;
                paint.setColor(major ? 0xFFB91C1C : 0xFF8B96A3);
                paint.setStrokeWidth(major ? r * 0.035f : r * 0.018f);
                float r1 = r * 0.82f, r2 = r * (major ? 0.66f : 0.74f);
                canvas.drawLine(cx + (float) Math.cos(ang) * r1, cy + (float) Math.sin(ang) * r1,
                        cx + (float) Math.cos(ang) * r2, cy + (float) Math.sin(ang) * r2, paint);
            }
            double rad = Math.toRadians(angle - 90);
            if (!hideNeedle) {
            paint.setColor(0xFFFFC400);
            paint.setStrokeWidth(r * 0.055f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawLine(cx, cy, cx + (float) Math.cos(rad) * r * 0.74f,
                    cy + (float) Math.sin(rad) * r * 0.74f, paint);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new RadialGradient(cx - r * 0.04f, cy - r * 0.04f, r * 0.16f,
                    new int[]{0xFFD7DEE6, 0xFF46525F}, new float[]{0f, 1f},
                    Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, r * 0.11f, paint);
            paint.setShader(null);
            paint.setColor(0x2EFFFFFF);
            canvas.drawArc(new RectF(cx - r * 0.80f, cy - r * 0.80f,
                    cx + r * 0.25f, cy + r * 0.05f), 180, 80, true, paint);
        }
    }

    /** صف chips بيلف على سطور (بديل Flexbox من غير مكتبات). */
    static class FlowLayout extends ViewGroup {
        FlowLayout(Context context) {
            super(context);
            setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            int maxW = MeasureSpec.getSize(widthSpec);
            int x = 0, y = 0, rowH = 0;
            int childWidthSpec = MeasureSpec.makeMeasureSpec(maxW, MeasureSpec.AT_MOST);
            int childHeightSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                measureChild(child, childWidthSpec, childHeightSpec);
                MarginLayoutParams lp = (MarginLayoutParams) child.getLayoutParams();
                int cw = child.getMeasuredWidth() + lp.leftMargin + lp.rightMargin;
                int ch = child.getMeasuredHeight() + lp.topMargin + lp.bottomMargin;
                if (x + cw > maxW && x > 0) {
                    x = 0;
                    y += rowH;
                    rowH = 0;
                }
                x += cw;
                rowH = Math.max(rowH, ch);
            }
            setMeasuredDimension(maxW, y + rowH);
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int maxW = r - l;
            int x = 0, y = 0, rowH = 0;
            boolean rtl = getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                MarginLayoutParams lp = (MarginLayoutParams) child.getLayoutParams();
                int cw = child.getMeasuredWidth() + lp.leftMargin + lp.rightMargin;
                int ch = child.getMeasuredHeight() + lp.topMargin + lp.bottomMargin;
                if (x + cw > maxW && x > 0) {
                    x = 0;
                    y += rowH;
                    rowH = 0;
                }
                int left = rtl ? maxW - x - cw + lp.leftMargin : x + lp.leftMargin;
                int top = y + lp.topMargin;
                child.layout(left, top, left + child.getMeasuredWidth(),
                        top + child.getMeasuredHeight());
                x += cw;
                rowH = Math.max(rowH, ch);
            }
        }

        @Override
        public LayoutParams generateLayoutParams(AttributeSet attrs) {
            return new MarginLayoutParams(getContext(), attrs);
        }

        @Override
        protected LayoutParams generateDefaultLayoutParams() {
            return new MarginLayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        }

        @Override
        protected boolean checkLayoutParams(LayoutParams p) {
            return p instanceof MarginLayoutParams;
        }
    }
}
