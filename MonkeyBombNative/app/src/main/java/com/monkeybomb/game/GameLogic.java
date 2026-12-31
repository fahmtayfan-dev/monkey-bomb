package com.monkeybomb.game;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * قواعد لعبة «قنبلة القرود» — نفس قواعد نسخة الويب بالظبط.
 * كلاس نقي من غير أي اعتماد على أندرويد عشان يتختبر بـJava لوحده.
 */
public final class GameLogic {
    private GameLogic() {}

    public static final int[] TIMES = {180, 150, 200, 190, 240, 220, 200, 200};
    public static final int MAX_DIFF = 8;
    public static final int CAMPAIGN_STAGES = 30;

    public static final String[] ROLE_ORDER = {"deaf", "mute", "blind", "watch", "electric", "key"};
    public static final String[] MODULE_ORDER = {
            "wires", "calc", "direction", "colorslider",
            "sounds", "symbols", "piano", "memory",
            "simon", "morse", "maze", "switches", "counter",
            "button", "hotbuttons", "dial", "lock",
            "pressure", "sliderkeep", "alarm", "balance"};

    public static final Map<String, String> ROLE_NAMES = new LinkedHashMap<>();
    public static final Map<String, String> ROLE_SHORT = new LinkedHashMap<>();
    public static final Map<String, Integer> ROLE_COLORS = new LinkedHashMap<>();
    public static final Map<String, String> ROLE_SEES = new LinkedHashMap<>();
    public static final Map<String, String> ROLE_DOES = new LinkedHashMap<>();
    public static final Map<String, String> ROLE_NO = new LinkedHashMap<>();
    public static final Map<String, String> MODULE_NAMES = new LinkedHashMap<>();

    /** مقاس شبكة المتاهة (٤×٤). */
    public static final int MAZE_N = 4;

    public static final String[] WIRE_KEYS = {"red", "darkred", "blue", "lightblue", "yellow", "white"};
    public static final Map<String, String> WIRE_NAMES = new LinkedHashMap<>();
    public static final Map<String, Integer> WIRE_COLORS = new LinkedHashMap<>();
    public static final Map<String, String> WIRE_SYMS = new LinkedHashMap<>();

    public static final String[] PAD_KEYS = {"red", "blue", "green", "yellow"};
    public static final Map<String, String> PAD_NAMES = new LinkedHashMap<>();
    public static final Map<String, Integer> PAD_COLORS = new LinkedHashMap<>();
    public static final Map<String, String> PAD_SYMS = new LinkedHashMap<>();
    public static final String[] PAD_POS = {"فوق على اليمين", "فوق على الشمال", "تحت على اليمين", "تحت على الشمال"};

    // ٣ عواميد × ٦ رسومات كبيرة سهلة التسمية، والرسومات بتتكرر بين العواميد،
    // وأي عمودين بينهم ٣ رسومات على الأكثر — فأربعة رموز بيتلاقوا في عمود واحد بس.
    public static final String[][] SYMBOL_COLUMNS = {
            {"\uD83C\uDF4C", "\uD83C\uDF19", "\uD83D\uDD11", "\u2764\uFE0F", "\uD83D\uDC1F", "\u2B50"},
            {"\uD83C\uDF4C", "\uD83D\uDD11", "\uD83C\uDF88", "\uD83D\uDC0D", "\uD83C\uDFB5", "\u26A1"},
            {"\uD83C\uDF19", "\u2764\uFE0F", "\uD83C\uDF4E", "\uD83C\uDF88", "\uD83D\uDC0D", "\u26A1"}
    };

    public static final String[] BUTTON_KEYS = {"red", "blue", "yellow", "green"};
    public static final Map<String, String> BUTTON_NAMES = new LinkedHashMap<>();
    public static final Map<String, Integer> BUTTON_COLORS = new LinkedHashMap<>();
    public static final String[] BUTTON_WORDS = {"اضغط", "امسك", "استنى", "فجّر"};

    static {
        ROLE_NAMES.put("deaf", "الوصّاف");
        ROLE_NAMES.put("mute", "صاحب الدليل");
        ROLE_NAMES.put("mute2", "صاحب الدليل");
        ROLE_NAMES.put("blind", "المنفّذ");
        ROLE_NAMES.put("watch", "أبو ساعة");
        ROLE_NAMES.put("electric", "الكهربجي");
        ROLE_NAMES.put("key", "الكهربجي");
        ROLE_NAMES.put("witness", "المخرب");
        ROLE_NAMES.put("saboteur", "المخرب");
        ROLE_SHORT.put("deaf", "الوصّاف");
        ROLE_SHORT.put("mute", "صاحب الدليل");
        ROLE_SHORT.put("mute2", "صاحب الدليل");
        ROLE_SHORT.put("blind", "المنفّذ");
        ROLE_SHORT.put("watch", "أبو ساعة");
        ROLE_SHORT.put("electric", "الكهربجي");
        ROLE_SHORT.put("key", "الكهربجي");
        ROLE_SHORT.put("witness", "المخرب");
        ROLE_SHORT.put("saboteur", "المخرب");
        ROLE_COLORS.put("deaf", 0xFFFFC400);
        ROLE_COLORS.put("mute", 0xFF4FA3FF);
        ROLE_COLORS.put("mute2", 0xFF38BDF8);
        ROLE_COLORS.put("blind", 0xFFC7D0DA);
        ROLE_COLORS.put("watch", 0xFF4ADE80);
        ROLE_COLORS.put("electric", 0xFFFF9F43);
        ROLE_COLORS.put("key", 0xFFFFD93D);
        ROLE_COLORS.put("witness", 0xFF7DD3FC);
        ROLE_COLORS.put("saboteur", 0xFFFF5252);
        ROLE_SEES.put("deaf", "شايف القنبلة بألوانها ورموزها");
        ROLE_SEES.put("mute", "معاه دليل التفكيك والقواعد كلها");
        ROLE_SEES.put("mute2", "معاه دليل الموديولات الزوجية بس");
        ROLE_SEES.put("blind", "شاشته رمادية: أماكن الأجزاء بس، من غير ألوان");
        ROLE_SEES.put("watch", "شايف الوقت والغلطات لوحده");
        ROLE_SEES.put("electric", "معاه رقم سرّي، زوجي ولا فردي");
        ROLE_SEES.put("key", "معاه كود قفل العدّاد");
        ROLE_SEES.put("witness", "شايف كل حاجة: القنبلة والدليل");
        ROLE_SEES.put("saboteur", "شايف القنبلة، وعارف إنه ضد الفريق");
        ROLE_DOES.put("deaf", "يتكلم ويوصف اللي شايفه");
        ROLE_DOES.put("mute", "يسمع، يدور في الجدول، ويشاور");
        ROLE_DOES.put("mute2", "يسمع، يدور في جداول الموديولات الزوجية، ويشاور");
        ROLE_DOES.put("blind", "هو بس اللي ينفّذ: يقص ويضغط ويبدّل");
        ROLE_DOES.put("watch", "شايف الوقت والغلطات لوحده، ويحذّر الفريق");
        ROLE_DOES.put("electric", "معاه الرقم والكود اللي بيغيّروا الحل");
        ROLE_DOES.put("key", "يدّي الكود للأعمى لما يوصلوا للعدّاد");
        ROLE_DOES.put("witness", "معاه تلميحين في المرحلة، كل تلميح بثمن ١٠ ثواني");
        ROLE_DOES.put("saboteur", "يضلّل الفريق سرًا، ولو انفجرت يكسب");
        ROLE_NO.put("deaf", "ممنوع يلمس القنبلة");
        ROLE_NO.put("mute", "ممنوع يتكلم");
        ROLE_NO.put("mute2", "ممنوع يتكلم");
        ROLE_NO.put("blind", "ممنوع يتكلم، وممنوع يبص على شاشة غيره");
        ROLE_NO.put("watch", "ممنوع يلمس القنبلة أو يقول الحل");
        ROLE_NO.put("electric", "ممنوع يلمس القنبلة");
        ROLE_NO.put("key", "ممنوع يلمس القنبلة");
        ROLE_NO.put("witness", "ممنوع يقول الحل من نفسه برّه التلميحين");
        ROLE_NO.put("saboteur", "لو اتكشف يخسر");

        MODULE_NAMES.put("wires", "الكابل");
        MODULE_NAMES.put("calc", "الآلة الحاسبة");
        MODULE_NAMES.put("direction", "الاتجاه");
        MODULE_NAMES.put("colorslider", "سلايدر اللون");
        MODULE_NAMES.put("sounds", "لوحة الأصوات");
        MODULE_NAMES.put("symbols", "الرموز");
        MODULE_NAMES.put("piano", "البيانو");
        MODULE_NAMES.put("memory", "ذاكرة الألوان");
        MODULE_NAMES.put("simon", "قرد بيقول");
        MODULE_NAMES.put("morse", "مورس");
        MODULE_NAMES.put("maze", "المتاهة");
        MODULE_NAMES.put("switches", "المفاتيح");
        MODULE_NAMES.put("counter", "العدّاد");
        MODULE_NAMES.put("button", "الأزرار");
        MODULE_NAMES.put("hotbuttons", "الأزرار السخنة");
        MODULE_NAMES.put("dial", "التدوير");
        MODULE_NAMES.put("lock", "القفل");
        MODULE_NAMES.put("pressure", "الضغط");
        MODULE_NAMES.put("sliderkeep", "السلايدر");
        MODULE_NAMES.put("alarm", "الإنذار");
        MODULE_NAMES.put("balance", "التوازن");

        WIRE_NAMES.put("red", "أحمر");       WIRE_COLORS.put("red", 0xFFFF5252);       WIRE_SYMS.put("red", "●");
        WIRE_NAMES.put("darkred", "أحمر غامق"); WIRE_COLORS.put("darkred", 0xFF8E2434); WIRE_SYMS.put("darkred", "◆");
        WIRE_NAMES.put("blue", "أزرق");       WIRE_COLORS.put("blue", 0xFF2F6FDE);      WIRE_SYMS.put("blue", "■");
        WIRE_NAMES.put("lightblue", "أزرق فاتح"); WIRE_COLORS.put("lightblue", 0xFF7FC4FF); WIRE_SYMS.put("lightblue", "▲");
        WIRE_NAMES.put("yellow", "أصفر");     WIRE_COLORS.put("yellow", 0xFFFFC400);    WIRE_SYMS.put("yellow", "★");
        WIRE_NAMES.put("white", "أبيض");      WIRE_COLORS.put("white", 0xFFEDF1F5);     WIRE_SYMS.put("white", "○");

        PAD_NAMES.put("red", "أحمر");    PAD_COLORS.put("red", 0xFFFF5252);    PAD_SYMS.put("red", "●");
        PAD_NAMES.put("blue", "أزرق");   PAD_COLORS.put("blue", 0xFF4FA3FF);   PAD_SYMS.put("blue", "■");
        PAD_NAMES.put("green", "أخضر");  PAD_COLORS.put("green", 0xFF4ADE80);  PAD_SYMS.put("green", "▲");
        PAD_NAMES.put("yellow", "أصفر"); PAD_COLORS.put("yellow", 0xFFFFC400); PAD_SYMS.put("yellow", "★");

        BUTTON_NAMES.put("red", "أحمر");    BUTTON_COLORS.put("red", 0xFFE53935);
        BUTTON_NAMES.put("blue", "أزرق");   BUTTON_COLORS.put("blue", 0xFF1E6FEB);
        BUTTON_NAMES.put("yellow", "أصفر"); BUTTON_COLORS.put("yellow", 0xFFE6A800);
        BUTTON_NAMES.put("green", "أخضر");  BUTTON_COLORS.put("green", 0xFF1E9E57);
    }

    public static String ar(Object n) {
        String s = String.valueOf(n);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c > '0' && c <= '9') b.append((char) ('٠' + (c - '0')));
            else if (c == '0') b.append('٠');
            else if (c == '.') b.append('٫');
            else b.append(c);
        }
        return b.toString();
    }

    /** الساعة بنفس الأرقام العربية (٠١٢…) زي باقي اللعبة كلها — شكل واحد ثابت. */
    public static String fmtClock(long ms) {
        long sec = Math.max(0, (long) Math.ceil(ms / 1000.0));
        long m = sec / 60, ss = sec % 60;
        return ar(m) + ":" + ar(ss < 10 ? "0" + ss : String.valueOf(ss));
    }

    // توازن 6.4: غلطة = −١٥ ثانية، وقص سلك غلط يفجّر فورًا في المتقدم بس.
    public static final int STRIKE_PENALTY_SEC = 15;
    public static final int ADVANCED_STAGE = 15;      // حملة: من المرحلة ١٥
    public static final int ADVANCED_DIFFICULTY = 6;  // غير الحملة: صعوبة ٦+
    public static final int DUAL_MODULE_STAGE = 3;    // موديولين مع بعض من مرحلة ٣

    // منحنى الحملة المتوازن: الصعوبة من اللغز (عدد الموديولات وعمق القواعد)،
    // والوقت سخي وبيزيد مع الموديولات عشان مفيش مرحلة مستحيلة بالساعة.
    // كل مرحلة: صعوبة لغز، عدد موديولات، ثواني، غلطات مسموحة.
    public static final int[] STAGE_DIFF = {
            1,1,1, 2,2,2, 3,3,3,3, 4,4,4,4, 5,5,5,5, 6,6,6,6, 7,7,7,7, 8,8,8,8};
    // 6.4: موديول واحد في ١–٢ (تعليم)، واتنين شغالين مع بعض من مرحلة ٣،
    // والوقت أقل ~١٢٪ من 6.3 (أقل من سقف ٢٠٪) عشان الجولة تتوافق من
    // أول أو تاني محاولة لمجموعة عادية — لا سهلة ولا مستحيلة.
    public static final int[] STAGE_MODULES = {
            1,1,2, 2,3,2, 3,3,3,3, 3,3,3,4, 4,4,4,4, 4,5,4,4, 5,5,5,5, 5,6,6,6};
    public static final int[] STAGE_TIME = {
            150,155,160, 160,190,165, 190,195,200,230, 210,215,220,240,
            270,240,245,250, 265,305,275,275, 295,300,345,310, 315,345,350,385};

    public static int campaignDifficulty(int stage) {
        return STAGE_DIFF[Math.max(1, Math.min(CAMPAIGN_STAGES, stage)) - 1];
    }

    /** صعوبة توليد الألغاز: البوس (كل ٥) لغزه أعمق بدرجة، مع وقت وغلطات يعوّضوا. */
    public static int campaignPuzzleDifficulty(int stage) {
        int d = campaignDifficulty(stage);
        return isBoss(stage) ? Math.min(MAX_DIFF, d + 1) : d;
    }

    public static int campaignModules(int stage) {
        return STAGE_MODULES[Math.max(1, Math.min(CAMPAIGN_STAGES, stage)) - 1];
    }

    public static int campaignTime(int stage) {
        return STAGE_TIME[Math.max(1, Math.min(CAMPAIGN_STAGES, stage)) - 1];
    }

    // ------------------------------------------------------------ 6.6.2 strikes
    /**
     * الغلطات المسموحة بتتحسب من حجم الموديول نفسه، مش رقم ثابت:
     * الأساس = عدد الاختيارات المتاحة ناقص واحد (٣ أسلاك = غلطتين،
     * ٦ أسلاك = ٥)، بحد أقصى ٥ للموديول. مستوى اللاعب: سهل (٠) +١،
     * فوضى/وحشي (٣) −١، ومتوسط/صعب زي الأساس — وبشرط ما ينزلش تحت ١
     * ولا يعدّي عدد الاختيارات ناقص واحد. «المسموح» يعني الغلطة اللي
     * بعده هي اللي تفجّر: الانفجار عند تجاوز المسموح، مش عنده.
     */
    public static final int MAX_MODULE_STRIKES = 2;
    public static final int MAX_BOMB_STRIKES = 3;

    /** عدد الاختيارات الحقيقية قدام اللاعب في نقطة قرار الموديول. */
    public static int moduleChoices(Module m) {
        if (m == null) return 2;
        switch (m.type) {
            case "wires": return m.wires.isEmpty() ? typeChoices(m.type, m.difficulty)
                    : Math.max(2, m.wires.size());
            case "symbols": return m.display.isEmpty() ? 4 : Math.max(2, m.display.size());
            case "counter": return m.bundle.isEmpty() ? 5 : Math.max(2, m.bundle.size());
            default: return typeChoices(m.type, m.difficulty);
        }
    }

    /** اختيارات نوع موديول عند صعوبة لغز معينة (للمعاينة والجداول). */
    public static int typeChoices(String type, int d) {
        switch (type) {
            case "wires": return Math.min(4 + Math.max(1, d) / 2, 6); // ٤..٦ أسلاك
            case "colorslider": return 6;   // ٦ أكواد
            case "piano": return 5;         // ٥ مفاتيح
            case "morse": return 6;         // ٦ كلمات/ترددات
            case "lock": return 6;          // ٦ علامات
            case "counter": return 5;       // حزمة ٥ أسلاك
            case "hotbuttons": return 2;    // زرارين
            case "pressure": case "sliderkeep": case "alarm": case "balance":
                return 2;                   // اتجاهين/قرار ثنائي
            default: return 4;              // calc/direction/sounds/symbols/memory/
                                            // simon/maze/switches/button/dial
        }
    }

    public static int allowedStrikesForChoices(int choices, int userLevel) {
        return allowedStrikesForChoices(choices, userLevel, 0);
    }

    /** تعديل التخصيص ±١ يفضل محبوس في [١، الاختيارات ناقص واحد]. */
    public static int allowedStrikesForChoices(int choices, int userLevel, int adj) {
        int cap = Math.max(1, Math.min(MAX_MODULE_STRIKES, choices - 1));
        int base = cap;
        if (userLevel == 0) base += 1;       // سهل
        else if (userLevel == 3) base -= 1;  // فوضى/وحشي
        base += Math.max(-1, Math.min(1, adj));
        return Math.max(1, Math.min(cap, base));
    }

    public static int moduleAllowedStrikes(Module m, int userLevel) {
        return allowedStrikesForChoices(moduleChoices(m), userLevel, 0);
    }

    public static int moduleAllowedStrikes(Module m, int userLevel, int adj) {
        return allowedStrikesForChoices(moduleChoices(m), userLevel, adj);
    }

    /**
     * حد القنبلة كلها من حجم موديولاتها الشغالة: متوسط مسموح
     * الموديولات + واحد لكل موديولين زيادة، بحد أقصى ٦ — فالقنبلة
     * الصغيرة حدها صغير، والكبيرة حدها أكبر بس مش مفتوح. وده فوق
     * حد كل موديول لوحده: تجاوز أي حد فيهم يفجّر.
     */
    public static int bombAllowedStrikes(List<Module> modules, int userLevel) {
        return bombAllowedStrikes(modules, userLevel, 0);
    }

    public static int bombAllowedStrikes(List<Module> modules, int userLevel, int adj) {
        if (modules == null || modules.isEmpty()) return 1;
        int sum = 0;
        for (Module m : modules) sum += moduleAllowedStrikes(m, userLevel, adj);
        int avg = (int) Math.round(sum / (double) modules.size());
        int allowed = avg + (modules.size() - 1) / 2;
        return Math.max(1, Math.min(MAX_BOMB_STRIKES, Math.min(sum, allowed)));
    }

    public static boolean isBoss(int stage) { return stage % 5 == 0; }

    public static int moduleCountFor(int d) {
        return new int[]{2, 2, 3, 3, 4, 4, 5, 6}[d - 1];
    }

    /**
     * التوزيع النهائي: خمسة أساسيين (الوصّاف، صاحب الدليل، المنفّذ، أبو ساعة،
     * الكهربجي) والمخرب اختياري مقفول افتراضيًا ومش بيتوزع تلقائي.
     * ٦ والمخرب مقفول: أخرس تاني، والدليل متقسم بين الاتنين
     * (الأول الموديولات الفردية والتاني الزوجية) فمفيش حد بيتفرج.
     * المخرب محتاج ٤ على الأقل عشان التلاتة الأساسيين يفضلوا موجودين.
     */
    public static List<String> rolesForCount(int n, boolean saboteurOn) {
        List<String> core = new ArrayList<>(Arrays.asList(
                "deaf", "mute", "blind", "watch", "electric"));
        List<String> r = new ArrayList<>();
        int count = Math.max(3, Math.min(6, n));
        if (saboteurOn && count >= 4) {
            for (int i = 0; i < count - 1; i++) r.add(core.get(i));
            r.add("saboteur");
        } else {
            for (int i = 0; i < Math.min(count, core.size()); i++) r.add(core.get(i));
            if (count == 6) r.add("mute2");
        }
        return r;
    }

    /** قطبية الكهربجي بتتبدل كل موديول: موديول ١ زي الرقم، ٢ عكسه، وهكذا. */
    public static boolean electricOddForModule(int secret, int moduleIndex) {
        return ((secret + Math.max(0, moduleIndex)) & 1) == 1;
    }

    public static final int WATCH_FREEZE_SEC = 5;
    public static final int WITNESS_HINTS = 2;
    public static final int WITNESS_HINT_COST_SEC = 10;
    public static final int SABOTEUR_SABOTAGE_SEC = 10;

    // ------------------------------------------------------------ 6.6 scenarios
    /** سيناريو جولة: جو وكلام ولون مميز بس — نفس الميكانيكا والقواعد بالحرف. */
    public static class Scenario {
        public final String id, name, place, intro, winLine, loseLine;
        public final int accent;
        Scenario(String id, String name, String place, String intro,
                 String winLine, String loseLine, int accent) {
            this.id = id; this.name = name; this.place = place; this.intro = intro;
            this.winLine = winLine; this.loseLine = loseLine; this.accent = accent;
        }
    }

    public static final Scenario[] SCENARIOS = {
            new Scenario("metro", "مترو الأنفاق", "عربية مترو زحمة",
                    "القنبلة تحت كرسي في عربية مترو، والمحطة الجاية قربت. فكّوها قبل ما الأبواب تفتح.",
                    "المترو وصل المحطة والكل نزل بأمان.", "المترو وقف بين المحطات والدنيا ضلمت.", 0xFF4FA3FF),
            new Scenario("hospital", "المستشفى", "عنبر الطوارئ",
                    "جهاز غريب بيعدّ تنازلي جنب سرير في الطوارئ. فكّوه بهدوء ومن غير ما تخوّفوا العنبر.",
                    "العنبر هدى، والجهاز بقى خردة ساكتة.", "إنذار المستشفى ضرب والعنبر اتفضّى.", 0xFF4ADE80),
            new Scenario("ship", "السفينة", "سطح سفينة في البحر",
                    "صندوق بيطنّ على سطح السفينة والموج بيخبط. فكّوه قبل ما المينا يبان.",
                    "السفينة كمّلت طريقها والبحر هادي.", "السفينة وقفت في نص البحر تستنى النجدة.", 0xFF38BDF8),
            new Scenario("airport", "المطار", "صالة المغادرة",
                    "شنطة مهجورة بتعدّ في صالة المغادرة. فكّوها قبل إعلان الرحلة الجاية.",
                    "الصالة رجعت طبيعية والرحلة طلعت في معادها.", "الصالة اتفضّت والرحلات كلها اتأجلت.", 0xFFFF9F43),
            new Scenario("train", "القطار الليلي", "عربية نوم في قطار ليلي",
                    "حقيبة بتلمع في عربية النوم والقطار ماشي في الضلمة. فكّوها قبل الفجر.",
                    "القطار وصل مع أول نور والكل صاحي سالم.", "القطار وقف في الصحرا لحد ما النهار طلع.", 0xFFC084FC),
            new Scenario("tower", "البرج", "سطح برج عالي",
                    "جهاز مربوط فوق البرج والهوا شديد. فكّوه قبل ما المدينة تصحى.",
                    "المدينة صحيت على يوم عادي، وده أحلى خبر.", "البرج اتقفل والشارع اللي تحته اتفضّى.", 0xFFFFD93D),
    };

    public static Scenario scenarioAt(int idx) {
        int n = SCENARIOS.length;
        return SCENARIOS[((idx % n) + n) % n];
    }

    /** سيناريو الجولة الجاية: مختلف عن اللي فات دايمًا. */
    public static int nextScenarioIndex(int previous) {
        if (SCENARIOS.length < 2) return 0;
        int idx;
        do { idx = RNG.nextInt(SCENARIOS.length); } while (idx == previous);
        return idx;
    }

    // ------------------------------------------------------------ 6.6 player rating
    /**
     * نجوم لاعب آخر الجولة من سرعته ودقته وهو ماسك التلفون.
     * fairHoldMs = نصيبه العادل من وقت مسك التلفون (المجموع ÷ عدد اللاعبين).
     */
    public static int playerStars(long holdMs, int strikes, int goodActions,
                                  boolean won, long fairHoldMs) {
        int stars = 3;
        if (strikes == 1) stars = Math.min(stars, 2);
        else if (strikes == 2) stars = Math.min(stars, 1);
        else if (strikes >= 3) stars = 0;
        if (!won) stars = Math.min(stars, 2);
        if (fairHoldMs > 0) {
            double ratio = holdMs / (double) fairHoldMs;
            if (ratio > 2.5) stars--;                    // مسك التلفون أطول بكتير من نصيبه
            else if (ratio > 1.8 && goodActions == 0) stars--; // وقت طويل من غير حركة صح
            else if (ratio > 1.8 && strikes > 0) stars--;      // بطء وغلطات مع بعض
        }
        return Math.max(0, Math.min(3, stars));
    }

    // ------------------------------------------------------------ extra roles active
    /** آليات الأدوار الزيادة مفعّلة بعد موافقة زياد (6.6.1). */
    public static final boolean EXTRA_ROLE_MECHANICS_ENABLED = true;
    public static final String[] PREPARED_EXTRA_ROLE_MECHANICS = {
            "watch: تنبيهات وقت مجدولة وزر تجميد ٥ ثواني مرة واحدة",
            "electric: قطبية بتتبدل كل موديول بدل رقم ثابت، ومعاه كود قفل العدّاد",
            "witness: تلميحين بثمن ١٠ ثواني للتلميح",
            "saboteur: خربطة سرية مرة واحدة تنقص ١٠ ثواني + تصويت آخر المرحلة",
    };

    // ------------------------------------------------------------ module model

    /** سطر «تتفادى إزاي» لكل نوع موديول — بيتحط جنب الغلطة في شاشة آخر الجولة. */
    public static String avoidHint(String type) {
        if (type == null || type.isEmpty()) return "راجعوا القاعدة قبل التنفيذ، ومتتحركوش قبل ما الكل يوافق.";
        switch (type) {
            case "wires": return "اقروا جدول الأسلاك بصوت عالي قبل القص، واتأكدوا من آخر سطر فيه.";
            case "calc": return "الحساب على الورق خطوة خطوة، مش في الدماغ.";
            case "direction": return "اتفقوا على اتجاه مرجعي واحد قبل أول حركة.";
            case "colorslider": return "قارنوا اللون بالجدول مش بالإحساس، وسيبوا السلايدر يثبت.";
            case "sounds": return "اسمعوا المقطع مرتين قبل ما تختاروا، والوصّاف يقول الترتيب.";
            case "symbols": return "ابدأوا من عمود واحد وحددوا الرمز بصوت عالي قبل الضغط.";
            case "piano": return "اكتبوا النغمة الأول، وبعدها اضربوها بالترتيب.";
            case "memory": return "كرروا الترتيب بعد كل جولة، ومتضغطوش من الذاكرة.";
            case "simon": return "واحد بس يراقب الأنوار ويقول الترتيب، والباقي يسكت.";
            case "morse": return "اقروا النقاط والشرطات من الشمال لليمين، سطر واحد كل مرة.";
            case "maze": return "حركة واحدة كل مرة، وقولوا الاتجاه قبل ما تلمسوا.";
            case "switches": return "اكتبوا ترتيب الروافع على ورقة قبل ما تلمسوها.";
            case "counter": return "واحد بس يعدّ اللمبات اللي نوّرت بصوت عالي، والباقي يتابع معاه.";
            case "button": return "بصوا على الكلمة اللي على الزرار، والحركة اللي في سطرها.";
            case "hotbuttons": return "اقروا الجدول من فوق لتحت، ومتضغطوش على التاني.";
            case "dial": return "لفة واحدة كل مرة، واتأكدوا من الرقم قبل اللي بعده.";
            case "lock": return "الكود رقم رقم، والتأكيد بعد آخر رقم بس.";
            case "pressure": return "افهموا المطلوب قبل ما تلمسوا، مفيش وقت للتجربة.";
            case "sliderkeep": return "ثبتوا الرقم بالزرار مش بالسحب السريع.";
            case "alarm": return "الإنذار لازم حد ماسكه طول الوقت.";
            case "balance": return "وزّعوا الأوزان على مهل، مش كله على ناحية.";
            default: return "راجعوا القاعدة قبل التنفيذ، ومتتحركوش قبل ما الكل يوافق.";
        }
    }

    public static class Module {
        public String id;
        public String type;
        public boolean solved;
        public int progress;
        public int difficulty;
        // wires
        public List<String> wires = new ArrayList<>();
        public int solution = -1;
        public int cutIndex = -1;
        public int selected = -1;
        // button
        public String color;
        public String word;
        public int lamps;
        // switches
        public boolean[] lampState = new boolean[4];
        public boolean[] levers = new boolean[4];
        public List<Integer> sequence = new ArrayList<>();
        // symbols
        public int column;
        public List<String> display = new ArrayList<>();
        public List<String> symbolSequence = new ArrayList<>();
        public List<String> pressed = new ArrayList<>();
        // memory
        public int rounds;
        public int seqLen;
        public int speedMs;
        public Map<String, String> map = new LinkedHashMap<>();
        public int round;
        public boolean played;
        public List<String> entered = new ArrayList<>();
        public List<List<String>> sequences = new ArrayList<>();
        // counter
        public List<String> bundle = new ArrayList<>();
        public int reds;
        public boolean unlocked;
        public String entry = "";
        public String solutionText;
        // ٦.٢: حقول عامة للموديولات الجديدة + جدول بحث الجلسة
        public int[] nums = new int[20];
        public double[] vals = new double[10];
        public String[] strs = new String[10];
        public boolean[] flags = new boolean[40];
        public String[] tableHead;
        public List<String[]> tableRows = new ArrayList<>();
        public String tableNote;
        public boolean chaos;
        public boolean stable;
        public int strikes;        // غلطات الموديول ده لوحده
        public int allowedStrikes; // مسموح الموديول (بيتحسب عند توليد القنبلة)
    }

    public static class Ctx {
        public boolean electricOdd;
        public String keyCode;
        public int difficulty;
        public Ctx(boolean electricOdd, String keyCode, int difficulty) {
            this.electricOdd = electricOdd;
            this.keyCode = keyCode;
            this.difficulty = difficulty;
        }
    }

    public static class Action {
        public String kind;      // cut / tap / double / hold / press / pressSym / pressPad / code / value
        public int index = -1;
        public String text;
        public double duration;
        public int releaseDigit = -1;
        public int value2;
        public static Action cut(int i) { Action a = new Action(); a.kind = "cut"; a.index = i; return a; }
        public static Action button(String kind, double duration, int releaseDigit) {
            Action a = new Action(); a.kind = kind; a.duration = duration; a.releaseDigit = releaseDigit; return a;
        }
        public static Action press(int i) { Action a = new Action(); a.kind = "press"; a.index = i; return a; }
        public static Action pressSym(String s) { Action a = new Action(); a.kind = "pressSym"; a.text = s; return a; }
        public static Action pressPad(String c) { Action a = new Action(); a.kind = "pressPad"; a.text = c; return a; }
        public static Action code(String c) { Action a = new Action(); a.kind = "code"; a.text = c; return a; }
        public static Action value(int v) { Action a = new Action(); a.kind = "value"; a.index = v; return a; }
        public static Action act(int index) { Action a = new Action(); a.kind = "act"; a.index = index; return a; }
        public static Action act2(int index, int value2) {
            Action a = new Action(); a.kind = "act"; a.index = index; a.value2 = value2; return a;
        }
    }

    public static class Result {
        public String result; // solved / progress / wrong / reject
        public String msg;
        public Result(String result, String msg) { this.result = result; this.msg = msg; }
    }

    // ------------------------------------------------------------ generators

    static int moduleSeq = 0;
    public static final Random RNG = new Random();

    private static Module base(String type, int d) {
        Module m = new Module();
        m.id = "m" + (++moduleSeq);
        m.type = type;
        m.difficulty = d;
        return m;
    }

    private static <T> T pick(T[] arr) { return arr[RNG.nextInt(arr.length)]; }
    private static int ri(int lo, int hi) { return lo + RNG.nextInt(hi - lo + 1); }

    private static int countColor(List<String> wires, String c) {
        int n = 0;
        for (String w : wires) if (w.equals(c)) n++;
        return n;
    }

    /** الأسلاك: ٦ قواعد بالأولوية — أول قاعدة تنطبق تكسب. */
    public static int wireRuleIndex(List<String> wires) {
        if (countColor(wires, "darkred") > 1) return 0;
        if ("yellow".equals(wires.get(wires.size() - 1))) return 1;
        if (countColor(wires, "blue") > 2) return 2;
        if (countColor(wires, "white") == 0) return 3;
        if (countColor(wires, "red") == 1 && countColor(wires, "yellow") == 1) return 4;
        return 5;
    }

    public static int wireSolution(List<String> wires) {
        int r = wireRuleIndex(wires);
        if (r == 0) return wires.indexOf("darkred");
        if (r == 1) return 0;
        if (r == 2) return wires.lastIndexOf("blue");
        if (r == 3) return 1;
        if (r == 4) return wires.indexOf("yellow");
        return wires.size() - 1;
    }

    public static int wireConditionsTrue(List<String> wires) {
        boolean[] conds = {
                countColor(wires, "darkred") > 1,
                "yellow".equals(wires.get(wires.size() - 1)),
                countColor(wires, "blue") > 2,
                countColor(wires, "white") == 0,
                countColor(wires, "red") == 1 && countColor(wires, "yellow") == 1,
                true
        };
        int n = 0;
        for (boolean c : conds) if (c) n++;
        return n;
    }

    /** عدد سطور قاعدة الموديول حسب الصعوبة: سهل ٢، متوسط ٣، صعب ٤. الدليل بيفضل قصير. */
    public static int ruleRows(int d) {
        return d <= 3 ? 2 : d <= 5 ? 3 : 4;
    }

    /** لو سطر الإجابة طلع الأول، نبعّده — عشان صاحب الدليل ميعرفش الحل من أول نظرة. */
    public static void demoteRow(Module m, String key) {
        if (m.tableRows.size() < 2 || key == null) return;
        String[] first = m.tableRows.get(0);
        if (first[0] != null && first[0].trim().equals(key)) {
            int j = 1 + RNG.nextInt(m.tableRows.size() - 1);
            Collections.swap(m.tableRows, 0, j);
        }
    }

    /**
     * يبني قاعدة بُعد واحد في الدليل: عمودين، صفوف ٢/٣/٤ حسب الصعوبة،
     * السطر الصح موجود دايمًا ومش الأول، والباقي سطور تشتّت.
     */
    public static void ruleTable(Module m, int d, String head, String answerHead,
                                 List<String[]> pool, int correctIdx) {
        int rows = Math.max(1, Math.min(ruleRows(d), pool.size()));
        List<Integer> rest = new ArrayList<>();
        for (int i = 0; i < pool.size(); i++) if (i != correctIdx) rest.add(i);
        Collections.shuffle(rest, RNG);
        List<Integer> chosen = new ArrayList<>();
        chosen.add(correctIdx);
        for (int i = 0; i < rows - 1 && i < rest.size(); i++) chosen.add(rest.get(i));
        Collections.shuffle(chosen, RNG);
        if (chosen.size() > 1 && chosen.get(0) == correctIdx)
            Collections.swap(chosen, 0, 1);
        m.tableHead = new String[]{head, answerHead};
        m.tableRows.clear();
        for (int i : chosen) m.tableRows.add(pool.get(i));
    }

    /** الكابل: قاعدة بُعد واحد (لون أول سلك ← رقم السلك)، ٤ سطور بالكتير. */
    public static Module genWires(int d) {
        int n = Math.min(4 + d / 2, 6); // 6.4: سلك زيادة عن 6.3 في كل صعوبة
        List<String> wires = new ArrayList<>();
        for (int i = 0; i < n; i++) wires.add(pick(WIRE_KEYS));
        Module m = base("wires", d);
        m.wires = wires;
        int rows = ruleRows(d);
        String firstKey = wires.get(0);
        List<String> others = new ArrayList<>();
        for (String k : WIRE_KEYS) if (!k.equals(firstKey)) others.add(k);
        Collections.shuffle(others, RNG);
        List<String> ruleKeys = new ArrayList<>();
        ruleKeys.add(firstKey);
        for (int i = 0; i < rows - 1; i++) ruleKeys.add(others.get(i));
        List<Integer> nums = new ArrayList<>();
        for (int i = 1; i <= n; i++) nums.add(i);
        Collections.shuffle(nums, RNG);
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < rows; i++) order.add(i);
        do { Collections.shuffle(order, RNG); } while (rows > 1 && order.get(0) == 0);
        m.tableHead = new String[]{"أول سلك", "يتقص رقم"};
        for (int i : order)
            m.tableRows.add(new String[]{"أول سلك " + WIRE_NAMES.get(ruleKeys.get(i)),
                    "اقص رقم " + ar(nums.get(i))});
        m.tableNote = "بص على أول سلك في الكابل، ودور على لونه في السطور، واقص الرقم اللي في سطره.";
        m.solution = nums.get(0) - 1;
        return m;
    }

    public static class ButtonSolution {
        public String kind; // tap / double / digit / hold
        public double seconds;
        public int digit;
    }

    public static final String[] BUTTON_ACTIONS =
            {"ضغطة واحدة", "ضغطتين", "مسك ٣ ثواني", "مسك وسيب على ٤"};

    /** الأزرار: قاعدة بُعد واحد (الكلمة ← الحركة). */
    public static ButtonSolution buttonSolution(Module m, boolean electricOdd) {
        ButtonSolution s = new ButtonSolution();
        String cell = m.strs[0] != null ? m.strs[0] : "ضغطة واحدة";
        double extra = electricOdd ? 0.5 : 0;
        if (cell.startsWith("ضغطتين")) s.kind = "double";
        else if (cell.startsWith("مسك وسيب")) { s.kind = "digit"; s.digit = 4; }
        else if (cell.startsWith("مسك")) { s.kind = "hold"; s.seconds = 3 + extra; }
        else s.kind = "tap";
        return s;
    }

    /** الأزرار: قاعدة بُعد واحد (الكلمة اللي على الزرار ← الحركة)، ٤ سطور بالكتير. */
    public static Module genButton(int d) {
        Module m = base("button", d);
        m.color = pick(BUTTON_KEYS);
        m.word = pick(BUTTON_WORDS);
        m.lamps = ri(0, 4);
        int rows = ruleRows(d);
        List<String> acts = new ArrayList<>(Arrays.asList(BUTTON_ACTIONS));
        Collections.shuffle(acts, RNG);
        List<String> rest = new ArrayList<>();
        for (String w : BUTTON_WORDS) if (!w.equals(m.word)) rest.add(w);
        Collections.shuffle(rest, RNG);
        List<String> words = new ArrayList<>();
        words.add(m.word);
        for (int i = 0; i < rows - 1; i++) words.add(rest.get(i));
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < rows; i++) order.add(i);
        do { Collections.shuffle(order, RNG); } while (rows > 1 && order.get(0) == 0);
        m.tableHead = new String[]{"الكلمة على الزرار", "الحركة"};
        for (int i : order)
            m.tableRows.add(new String[]{"الكلمة " + words.get(i), acts.get(i)});
        m.tableNote = "بص على الكلمة اللي على الزرار، والحركة اللي في سطرها.";
        m.strs[0] = acts.get(0);
        return m;
    }

    public static List<Integer> switchSequence(Module m) {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < 4; i++) if (m.lampState[i]) order.add(i);
        for (int i = 0; i < 4; i++) if (!m.lampState[i]) order.add(i);
        List<Integer> seq = new ArrayList<>(order);
        if (m.difficulty >= 5) seq.add(order.get(0));
        if (m.difficulty >= 7) seq.add(order.get(3));
        return seq;
    }

    /** المفاتيح: كل مفتاح لمبته بلون، والجدول يقول فوق ولا تحت. */
    public static Module genSwitches(int d) {
        Module m = base("switches", d);
        int rows = ruleRows(d);
        List<String> cols = new ArrayList<>(Arrays.asList(PAD_KEYS));
        Collections.shuffle(cols, RNG);
        List<String> used = new ArrayList<>(cols.subList(0, rows));
        List<String> dirs = new ArrayList<>();
        for (int i = 0; i < rows; i++) dirs.add(RNG.nextBoolean() ? "فوق" : "تحت");
        List<String[]> pool = new ArrayList<>();
        for (int i = 0; i < rows; i++) {
            pool.add(new String[]{PAD_NAMES.get(used.get(i)), dirs.get(i)});
            m.map.put(used.get(i), dirs.get(i));
        }
        ruleTable(m, d, "لون اللمبة", "المفتاح", pool, 0);
        m.tableNote = "بص على لون لمبة المفتاح، ودور على لونه، واطلع أو نزّل زي سطره.";
        for (int i = 0; i < 4; i++) {
            m.strs[i] = used.get(RNG.nextInt(used.size()));
            m.lampState[i] = true;
            m.flags[i] = "فوق".equals(m.map.get(m.strs[i]));
            m.levers[i] = RNG.nextBoolean();
        }
        // على الأقل مفتاح واحد غلط في البداية عشان يبقى في شغل
        boolean allRight = true;
        for (int i = 0; i < 4; i++) if (m.levers[i] != m.flags[i]) allRight = false;
        if (allRight) m.levers[0] = !m.levers[0];
        demoteRow(m, PAD_NAMES.get(m.strs[0]));
        m.sequence = switchSequence(m);
        return m;
    }

    private static boolean allTrue(boolean[] a) { for (boolean b : a) if (!b) return false; return true; }
    private static boolean allFalse(boolean[] a) { for (boolean b : a) if (b) return false; return true; }

    public static Module genSymbols(int d) {
        Module m = base("symbols", d);
        int cols = SYMBOL_COLUMNS.length;
        m.column = ri(0, cols - 1);
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < SYMBOL_COLUMNS[m.column].length; i++) idx.add(i);
        // الأربعة اللي هتظهر: عمود واحد بس فيه كلهم، فالحل واحد
        List<Integer> chosen = null;
        for (int attempt = 0; attempt < 40 && chosen == null; attempt++) {
            List<Integer> sh = new ArrayList<>(idx);
            Collections.shuffle(sh, RNG);
            List<Integer> cand = new ArrayList<>(sh.subList(0, 4));
            boolean unique = true;
            for (int c = 0; c < cols && unique; c++) {
                if (c == m.column) continue;
                int hits = 0;
                for (int i : cand)
                    if (Arrays.asList(SYMBOL_COLUMNS[c])
                            .contains(SYMBOL_COLUMNS[m.column][i])) hits++;
                if (hits >= 4) unique = false;
            }
            if (unique) chosen = cand;
        }
        if (chosen == null) chosen = new ArrayList<>(idx.subList(0, 4));
        List<Integer> displayIdx = new ArrayList<>(chosen);
        Collections.shuffle(displayIdx, RNG);
        for (int i : displayIdx) m.display.add(SYMBOL_COLUMNS[m.column][i]);
        // الترتيب المطلوب = ترتيب العمود من فوق لتحت
        List<Integer> sorted = new ArrayList<>(chosen);
        Collections.sort(sorted);
        for (int i : sorted) m.symbolSequence.add(SYMBOL_COLUMNS[m.column][i]);
        // جدول الجلسة: الأعمدة بترتيب عشوائي كل جلسة
        List<Integer> colOrder = new ArrayList<>();
        for (int c = 0; c < cols; c++) colOrder.add(c);
        Collections.shuffle(colOrder, RNG);
        m.tableHead = new String[]{"العمود ١", "العمود ٢", "العمود ٣"};
        for (int r = 0; r < 6; r++) {
            String[] row = new String[cols];
            for (int c = 0; c < cols; c++) row[c] = SYMBOL_COLUMNS[colOrder.get(c)][r];
            m.tableRows.add(row);
        }
        m.tableNote = "دور على عمود الرموز الأربعة، ودوس من فوق لتحت.";
        return m;
    }

    public static Module genMemory(int d) {
        Module m = base("memory", d);
        m.rounds = d <= 2 ? 3 : d <= 4 ? 4 : d <= 6 ? 5 : 6;
        m.seqLen = 3 + (d >= 5 ? 1 : 0) + (d >= 7 ? 1 : 0);
        m.speedMs = Math.max(420, 920 - d * 62);
        int rows = ruleRows(d);
        List<String> all = new ArrayList<>(Arrays.asList(PAD_KEYS));
        Collections.shuffle(all, RNG);
        List<String> used = new ArrayList<>(all.subList(0, rows));
        Map<String, String> map;
        do {
            List<String> sh = new ArrayList<>(used);
            Collections.shuffle(sh, RNG);
            map = new LinkedHashMap<>();
            for (int i = 0; i < used.size(); i++) map.put(used.get(i), sh.get(i));
        } while (isIdentity(map));
        m.map = map;
        for (int r = 0; r < m.rounds; r++) {
            List<String> seq = new ArrayList<>();
            for (int i = 0; i < m.seqLen; i++) seq.add(used.get(RNG.nextInt(used.size())));
            m.sequences.add(seq);
        }
        List<String[]> pool = new ArrayList<>();
        for (String c : used)
            pool.add(new String[]{PAD_NAMES.get(c),
                    PAD_NAMES.get(map.get(c)) + " (" + PAD_POS[Arrays.asList(PAD_KEYS).indexOf(map.get(c))] + ")"});
        ruleTable(m, d, "اللون اللي ومض", "تدوس", pool, 0);
        demoteRow(m, PAD_NAMES.get(m.sequences.get(0).get(0)));
        m.tableNote = "كل ومضة = ضغطة لون تاني من السطور.";
        return m;
    }

    private static boolean isIdentity(Map<String, String> map) {
        for (Map.Entry<String, String> e : map.entrySet()) {
            if (!e.getKey().equals(e.getValue())) return false;
        }
        return true;
    }

    public static List<String> memoryExpected(Module m) {
        List<String> out = new ArrayList<>();
        for (String c : m.sequences.get(m.round)) out.add(m.map.get(c));
        return out;
    }

    /** العدّاد: قاعدة بُعد واحد (عدد اللمبات ← الرقم)، ٤ سطور بالكتير. */
    public static Module genCounter(int d) {
        Module m = base("counter", d);
        int rows = ruleRows(d);
        m.lamps = ri(2, 6);
        for (int i = 0; i < 5; i++) m.bundle.add(pick(WIRE_KEYS));
        m.reds = countColor(m.bundle, "red") + countColor(m.bundle, "darkred");
        List<Integer> rest = new ArrayList<>();
        for (int l = 2; l <= 6; l++) if (l != m.lamps) rest.add(l);
        Collections.shuffle(rest, RNG);
        List<Integer> lamps = new ArrayList<>();
        lamps.add(m.lamps);
        for (int i = 0; i < rows - 1; i++) lamps.add(rest.get(i));
        // أرقام مختلفة كلها، فالحل واحد ومفيهوش لبس
        List<Integer> vals = new ArrayList<>();
        for (int v = 1; v <= 9; v++) vals.add(v);
        Collections.shuffle(vals, RNG);
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < rows; i++) order.add(i);
        do { Collections.shuffle(order, RNG); } while (rows > 1 && order.get(0) == 0);
        m.tableHead = new String[]{"اللمبات", "اكتب"};
        for (int i : order)
            m.tableRows.add(new String[]{"اللمبات نوّرت " + ar(lamps.get(i)),
                    "اكتب " + ar(vals.get(i))});
        m.tableNote = "عدّ اللمبات اللي نوّرت، واكتب الرقم اللي في سطره. الكهربجي معاكم؟ زود ١.";
        m.nums[0] = vals.get(0);
        return m;
    }

    public static int counterValue(Module m, boolean electricOdd) {
        return m.nums[0] + (electricOdd ? 1 : 0);
    }

    public static Module generate(String type, int d) {
        switch (type) {
            case "wires": return genWires(d);
            case "button": return genButton(d);
            case "switches": return genSwitches(d);
            case "symbols": return genSymbols(d);
            case "memory": return genMemory(d);
            case "counter": return genCounter(d);
            default: {
                Module m = Modules62.generate(type, d);
                return m != null ? m : genWires(d);
            }
        }
    }

    /** تجميعة الموديولات المتاحة عند صعوبة لغز معينة — تدرج ناعم. */
    public static List<String> poolFor(int d) {
        List<String> pool = new ArrayList<>(Arrays.asList(
                "wires", "calc", "direction", "colorslider"));
        if (d >= 2) pool.addAll(Arrays.asList("sounds", "symbols"));
        if (d >= 3) pool.addAll(Arrays.asList("piano", "memory"));
        if (d >= 4) pool.addAll(Arrays.asList("switches", "maze"));
        if (d >= 5) pool.addAll(Arrays.asList("simon", "morse", "counter"));
        if (d >= 6) pool.addAll(Arrays.asList("button", "hotbuttons", "dial", "lock"));
        if (d >= 7) pool.addAll(Arrays.asList(Modules62.CHAOS));
        return pool;
    }

    public static List<String> chooseModuleTypes(int d, List<String> selected, List<String> roles) {
        return chooseModuleTypes(d, selected, roles, 0);
    }

    public static List<String> chooseModuleTypes(int d, List<String> selected,
                                                 List<String> roles, int countOverride) {
        return chooseModuleTypes(d, selected, roles, countOverride, false);
    }

    /** pool=true: selected مجموعة اختيار، اللعبة تختار منها بس (وتكرر لو واحد). */
    public static List<String> chooseModuleTypes(int d, List<String> selected,
                                                 List<String> roles, int countOverride,
                                                 boolean pool) {
        List<String> types;
        if (pool && selected != null && !selected.isEmpty()) {
            List<String> bag = new ArrayList<>();
            for (String t : MODULE_ORDER) if (selected.contains(t)) bag.add(t);
            int count = countOverride > 0 ? Math.max(1, Math.min(8, countOverride))
                    : moduleCountFor(d);
            types = new ArrayList<>();
            while (types.size() < count) {
                List<String> round = new ArrayList<>(bag);
                Collections.shuffle(round, RNG);
                for (String t : round) {
                    if (types.size() >= count) break;
                    if (!types.isEmpty() && types.get(types.size() - 1).equals(t)
                            && bag.size() > 1) continue;
                    types.add(t);
                }
            }
            return types;
        }
        if (selected != null && !selected.isEmpty()) {
            types = new ArrayList<>();
            for (String t : MODULE_ORDER) if (selected.contains(t)) types.add(t);
            if (types.size() > 8) types = new ArrayList<>(types.subList(0, 8));
        } else {
            int count = countOverride > 0 ? Math.max(1, Math.min(8, countOverride))
                    : moduleCountFor(d);
            List<String> bag2 = poolFor(d);
            bag2.remove("wires");
            Collections.shuffle(bag2, RNG);
            types = new ArrayList<>();
            types.add("wires");
            int chaosMax = d >= 8 ? 2 : d >= 7 ? 1 : 0;
            int chaosCount = 0;
            for (String t : bag2) {
                if (types.size() >= count) break;
                if (Modules62.isChaos(t)) {
                    if (chaosCount >= chaosMax) continue;
                    chaosCount++;
                }
                types.add(t);
            }
            // الفوضى ما تبقاش كل القنبلة: لازم موديول عادي على الأقل غير الكابل
            if (roles != null && (roles.contains("key") || roles.contains("electric")) && !types.contains("counter")) {
                if (types.size() >= 8) types.set(types.size() - 1, "counter");
                else if (types.size() < count || count >= 3) {
                    if (types.size() >= count) types.set(types.size() - 1, "counter");
                    else types.add("counter");
                }
            }
            if (roles != null && roles.contains("electric")
                    && !types.contains("button") && !types.contains("counter")) {
                if (types.size() >= count) types.set(types.size() - 1, "button");
                else types.add("button");
            }
        }
        return types;
    }

    public static List<Module> generateBomb(int d, List<String> selected, List<String> roles) {
        return generateBomb(d, selected, roles, 0);
    }

    /** countOverride > 0 يفرض عدد الموديولات (توازن مراحل / مستوى صعوبة اللاعب). */
    public static List<Module> generateBomb(int d, List<String> selected, List<String> roles,
                                            int countOverride) {
        return generateBomb(d, selected, roles, countOverride, false);
    }

    public static List<Module> generateBomb(int d, List<String> selected, List<String> roles,
                                            int countOverride, boolean pool) {
        List<String> types = freshBomb(chooseModuleTypes(d, selected, roles, countOverride, pool),
                d, selected, pool, roles);
        List<Module> out = new ArrayList<>();
        for (String t : types) out.add(generate(t, d));
        return out;
    }

    // ------------------------------------------------------------ مفيش تكرار
    /** آخر مرة ظهر فيها كل موديول، عشان الألعاب تلف كلها قبل ما أي واحدة ترجع. */
    private static final Map<String, Integer> lastSeen = new LinkedHashMap<>();
    private static int bombCounter;
    private static List<String> lastBombTypes = new ArrayList<>();

    /** يشيل أي موديول متكرر في نفس القنبلة، ويضمن إن التشكيلة مش زي اللي قبلها. */
    static List<String> freshBomb(List<String> types, int d, List<String> selected, boolean pool,
                                  List<String> roles) {
        List<String> out = new ArrayList<>();
        for (String t : types) if (!out.contains(t)) out.add(t);
        if (out.isEmpty()) out.add("wires");

        // نفس التشكيلة مرتين ورا بعض: بدّل آخر موديول بواحد ما ظهرش قريب
        boolean sameSet = new java.util.HashSet<>(out).equals(new java.util.HashSet<>(lastBombTypes));
        if (!sameSet) {
            lastBombTypes = new ArrayList<>(out);
        } else {
            int at = swapIndex(out, roles);
            String swap = leastRecentlySeen(out, d, selected, pool);
            if (at >= 0 && swap != null) {
                out.set(at, swap);
                lastBombTypes = new ArrayList<>(out);
            }
        }
        bombCounter++;
        for (String t : out) lastSeen.put(t, bombCounter);
        return out;
    }

    /** آخر موديول ينفع نبدّله من غير ما نكسر شغل دور موجود. */
    private static int swapIndex(List<String> out, List<String> roles) {
        boolean needsCounter = roles != null && (roles.contains("key") || roles.contains("electric"));
        boolean needsButton = roles != null && roles.contains("electric");
        for (int i = out.size() - 1; i >= 0; i--) {
            String t = out.get(i);
            if (needsCounter && "counter".equals(t)) continue;
            if (needsButton && "button".equals(t)) continue;
            if ("wires".equals(t) && out.size() > 1) continue;
            return i;
        }
        return -1;
    }

    /** أقدم موديول ممكن نحطه بدل واحد موجود، أو null لو مفيش بديل. */
    private static String leastRecentlySeen(List<String> in, int d, List<String> selected, boolean pool) {
        List<String> candidates = new ArrayList<>();
        if (pool && selected != null && !selected.isEmpty()) {
            for (String t : MODULE_ORDER) if (selected.contains(t)) candidates.add(t);
        } else {
            candidates.addAll(poolFor(d));
        }
        String best = null;
        int bestAge = -1;
        for (String t : candidates) {
            if (in.contains(t)) continue;
            int age = bombCounter - lastSeen.getOrDefault(t, 0);
            if (age > bestAge) { bestAge = age; best = t; }
        }
        return best;
    }

    /** للمعاينة والاختبار: تصفير عدّاد اللفة. */
    public static void resetRotation() {
        lastSeen.clear();
        lastBombTypes = new ArrayList<>();
        bombCounter = 0;
    }

    // ------------------------------------------------------------ actions

    public static Result applyAction(Module m, Action action, Ctx ctx) {
        if (m.solved) return new Result("reject", "الموديول ده اتحل خلاص");
        switch (m.type) {
            case "wires": {
                if (action.index < 0 || action.index >= m.wires.size())
                    return new Result("reject", null);
                if (action.index == m.cutIndex)
                    return new Result("reject", "السلك ده مقطوع خلاص، خرج من اللعب");
                if (action.index == m.solution) {
                    m.solved = true;
                    m.cutIndex = action.index;
                    return new Result("solved", null);
                }
                m.cutIndex = action.index;
                return new Result("wrong", "قصيت سلك غلط في الكابل (رقم " + ar(action.index + 1) + ")، راجعوا لون أول سلك وسطره في الدليل");
            }
            case "button": {
                ButtonSolution sol = buttonSolution(m, ctx.electricOdd);
                boolean ok;
                switch (sol.kind) {
                    case "tap": ok = "tap".equals(action.kind); break;
                    case "double": ok = "double".equals(action.kind); break;
                    case "digit": ok = "hold".equals(action.kind) && action.releaseDigit == sol.digit; break;
                    default: {
                        double tol = m.difficulty >= 6 ? 0.3 : 0.45;
                        ok = "hold".equals(action.kind) && Math.abs(action.duration - sol.seconds) <= tol;
                    }
                }
                if (ok) { m.solved = true; return new Result("solved", null); }
                String why;
                if ("digit".equals(sol.kind) && "hold".equals(action.kind))
                    why = "سيبت الزرار في الرقم الغلط";
                else if ("hold".equals(sol.kind) && "hold".equals(action.kind))
                    why = "مدة مسك الزرار غلط";
                else
                    why = "حركة الزرار غلط: راجع اللون والكلمة";
                return new Result("wrong", why);
            }
            case "switches": {
                if (action.index >= 0 && action.index < 4) {
                    m.levers[action.index] = !m.levers[action.index];
                    return new Result("progress", null);
                }
                int wrongCount = 0;
                for (int i = 0; i < 4; i++) if (m.levers[i] != m.flags[i]) wrongCount++;
                if (wrongCount == 0) { m.solved = true; return new Result("solved", null); }
                return new Result("wrong", "في " + ar(wrongCount)
                        + " مفتاح في الاتجاه الغلط، راجعوا ألوان اللمبات");
            }
            case "symbols": {
                if (m.progress >= m.symbolSequence.size())
                    return new Result("reject", null);
                if (action.text != null && action.text.equals(m.symbolSequence.get(m.progress))) {
                    m.pressed.add(action.text);
                    m.progress++;
                    if (m.progress >= m.symbolSequence.size()) {
                        m.solved = true;
                        return new Result("solved", null);
                    }
                    return new Result("progress", null);
                }
                m.progress = 0;
                m.pressed.clear();
                return new Result("wrong", "رمز غلط، ترتيب الرموز بيبدأ من الأول");
            }
            case "memory": {
                if (m.round >= m.sequences.size())
                    return new Result("reject", null);
                List<String> expected = memoryExpected(m);
                if (action.text != null && action.text.equals(expected.get(m.entered.size()))) {
                    m.entered.add(action.text);
                    if (m.entered.size() >= expected.size()) {
                        m.round++;
                        m.entered.clear();
                        m.played = false;
                        if (m.round >= m.rounds) {
                            m.solved = true;
                            return new Result("solved", null);
                        }
                        return new Result("progress", "جولة خلصت، الوصّاف يشغّل الومضات الجاية");
                    }
                    return new Result("progress", null);
                }
                m.entered.clear();
                return new Result("wrong", "لون غلط في الذاكرة، الجولة بتبدأ من الأول");
            }
            case "counter": {
                if (ctx.keyCode != null && !m.unlocked) {
                    if (ctx.keyCode.equals(action.text)) {
                        m.unlocked = true;
                        return new Result("progress", "القفل اتفتح، دلوقتي الرقم المخفي");
                    }
                    return new Result("reject", "الكود غلط، اسأل الكهربجي تاني");
                }
                if (action.index == counterValue(m, ctx.electricOdd)) {
                    m.solved = true;
                    return new Result("solved", null);
                }
                return new Result("wrong", "رقم العدّاد غلط، راجعوا عدد اللمبات وسطره في الدليل");
            }
            default:
                return Modules62.apply(m, action, ctx);
        }
    }

    public static String moduleHint(Module m, Ctx ctx) {
        if (m.solved) return MODULE_NAMES.get(m.type) + " اتحل خلاص";
        switch (m.type) {
            case "wires":
                return "قص سلك الكابل رقم " + ar(m.solution + 1) + " من فوق";
            case "button": {
                ButtonSolution s = buttonSolution(m, ctx.electricOdd);
                if ("tap".equals(s.kind)) return "الزرار ضغطة واحدة بس";
                if ("double".equals(s.kind)) return "الزرار ضغطتين ورا بعض";
                if ("digit".equals(s.kind))
                    return "امسك الزرار وسيبه لما آخر رقم في الوقت يبقى " + ar(s.digit);
                return "امسك الزرار " + ar(trimNum(s.seconds)) + " ثانية وسيبه";
            }
            case "switches": {
                StringBuilder sb = new StringBuilder("المفاتيح: ");
                for (int i = 0; i < 4; i++)
                    sb.append(ar(i + 1)).append(m.flags[i] ? " فوق" : " تحت")
                            .append(i < 3 ? "، " : "");
                return sb.toString();
            }
            case "symbols":
                return "الرمز الجاي: " + m.symbolSequence.get(m.progress);
            case "memory": {
                List<String> exp = memoryExpected(m);
                return "الضغطة الجاية: " + PAD_NAMES.get(exp.get(m.entered.size()));
            }
            case "counter":
                return "الرقم المخفي هو " + ar(counterValue(m, ctx.electricOdd));
            default:
                return Modules62.hint(m, ctx);
        }
    }

    public static String trimNum(double v) {
        if (v == Math.floor(v)) return String.valueOf((int) v);
        return String.valueOf(v);
    }

    public static String moduleSolutionText(Module m, Ctx ctx) {
        if (m.solutionText != null) return m.solutionText;
        switch (m.type) {
            case "wires":
                return "الكابل: قص السلك رقم " + ar(m.solution + 1) + " من فوق ("
                        + WIRE_NAMES.get(m.wires.get(m.solution)) + ")";
            case "button":
                return "الأزرار: " + moduleHint(m, ctx).replace("الزرار ", "");
            case "switches": {
                StringBuilder sb = new StringBuilder("المفاتيح: ");
                for (int i = 0; i < 4; i++) {
                    if (i > 0) sb.append("، ");
                    sb.append("مفتاح ").append(ar(i + 1)).append(" لمبته ")
                            .append(PAD_NAMES.get(m.strs[i]))
                            .append(m.flags[i] ? " فوق" : " تحت");
                }
                return sb.toString();
            }
            case "symbols": {
                StringBuilder sb = new StringBuilder("الرموز: اضغط بالترتيب ");
                for (int i = 0; i < m.symbolSequence.size(); i++) {
                    if (i > 0) sb.append("  ");
                    sb.append(m.symbolSequence.get(i));
                }
                return sb.toString();
            }
            case "memory": {
                StringBuilder sb = new StringBuilder("ذاكرة الألوان: ");
                for (int r = 0; r < m.sequences.size(); r++) {
                    if (r > 0) sb.append(" · ");
                    sb.append("الجولة ").append(ar(r + 1)).append(": ");
                    List<String> seq = m.sequences.get(r);
                    for (int i = 0; i < seq.size(); i++) {
                        if (i > 0) sb.append(" ← ");
                        sb.append(PAD_NAMES.get(m.map.get(seq.get(i))));
                    }
                }
                return sb.toString();
            }
            case "counter":
                return "العدّاد: الرقم المخفي كان " + ar(counterValue(m, ctx.electricOdd))
                        + " = الرقم اللي في سطر " + ar(m.lamps) + " لمبات"
                        + (ctx.electricOdd ? " + ١ عشان رقم الكهربجي فردي" : "");
            default:
                return Modules62.solutionText(m, ctx);
        }
    }
}
