package com.monkeybomb.game;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * موديولات ٦.٢ الجديدة (١٥) + تطوير المكرر لجداول بحث بتتولد كل جلسة.
 * الفكرة الأصلية من BOMBANANA، والرسم والكلام بتوعنا بالعربي.
 * تقسيم المعلومة في كل موديول: المنفّذ يحس وينفّذ، الوصّاف يشوف
 * ويوصف، وصاحب الدليل يقرأ جدول الجلسة في كتابه ويشاور.
 * الجدول بيتولد عشوائي كل جلسة، فنسخ جدول من جلسة تانية يطلع غلط.
 */
public final class Modules62 {
    private Modules62() {}

    private static final Random R = GameLogic.RNG;

    public static final String[] CHAOS = {"pressure", "sliderkeep", "alarm", "balance"};

    public static boolean isChaos(String type) {
        for (String c : CHAOS) if (c.equals(type)) return true;
        return false;
    }

    /** ٠ سهل، ١ متوسط، ٢ صعب، ٣ MAYDAY، ٤ فوضى. */
    public static int tierOf(String type) {
        switch (type) {
            case "wires": case "calc": case "direction": case "colorslider": return 0;
            case "sounds": case "symbols": case "piano": case "memory": return 1;
            case "simon": case "morse": case "maze": case "switches": case "counter": return 2;
            case "button": case "hotbuttons": case "dial": case "lock": return 3;
            default: return 4;
        }
    }

    public static String tierName(int tier) {
        return new String[]{"سهل", "متوسط", "صعب", "خطر", "فوضى"}[tier];
    }

    private static int ri(int lo, int hi) { return lo + R.nextInt(hi - lo + 1); }
    private static <T> T pick(T[] a) { return a[R.nextInt(a.length)]; }

    private static List<String> shuffled(String[] a) {
        List<String> l = new ArrayList<>(Arrays.asList(a));
        Collections.shuffle(l, R);
        return l;
    }

    private static GameLogic.Module base(String type, int d) {
        GameLogic.Module m = new GameLogic.Module();
        m.id = "m" + (++GameLogic.moduleSeq);
        m.type = type;
        m.difficulty = d;
        m.chaos = isChaos(type);
        return m;
    }

    // ------------------------------------------------------------ generators

    public static GameLogic.Module generate(String type, int d) {
        switch (type) {
            case "calc": return genCalc(d);
            case "direction": return genDirection(d);
            case "colorslider": return genColorSlider(d);
            case "sounds": return genSounds(d);
            case "piano": return genPiano(d);
            case "simon": return genSimon(d);
            case "morse": return genMorse(d);
            case "maze": return genMaze(d);
            case "hotbuttons": return genHotButtons(d);
            case "dial": return genDial(d);
            case "lock": return genLock(d);
            case "pressure": return genPressure(d);
            case "sliderkeep": return genSliderKeep(d);
            case "alarm": return genAlarm(d);
            case "balance": return genBalance(d);
            default: return null;
        }
    }

    private static final String[] GLYPHS = {"★", "◆", "▲", "●"};
    private static final String[] OPS = {"جمع +", "طرح −", "ضرب ×", "جمع + الرقم الأول"};

    private static GameLogic.Module genCalc(int d) {
        GameLogic.Module m = base("calc", d);
        List<String> ops = shuffled(OPS);
        int gi = R.nextInt(GLYPHS.length);
        List<String[]> pool = new ArrayList<>();
        for (int i = 0; i < GLYPHS.length; i++)
            pool.add(new String[]{GLYPHS[i], ops.get(i)});
        GameLogic.ruleTable(m, d, "العلامة", "العملية", pool, gi);
        m.tableNote = "العلامة مش عملية، والسطر يقول تعمل إيه.";
        m.strs[0] = GLYPHS[gi];
        m.strs[1] = ops.get(gi);
        int max = d <= 2 ? 30 : d <= 5 ? 60 : 99;
        int a = ri(6, max), b = ri(3, Math.max(4, max / 2));
        if (m.strs[1].startsWith("ضرب")) { a = ri(3, d <= 4 ? 9 : 12); b = ri(3, 9); }
        if (m.strs[1].startsWith("طرح") && b > a) { int t = a; a = b; b = t; }
        m.nums[0] = a; m.nums[1] = b;
        m.solution = calcResult(m);
        return m;
    }

    public static int calcResult(GameLogic.Module m) {
        int a = m.nums[0], b = m.nums[1];
        if (m.strs[1].startsWith("طرح")) return a - b;
        if (m.strs[1].startsWith("ضرب")) return a * b;
        if (m.strs[1].contains("الرقم الأول")) return a + b + a;
        return a + b;
    }

    public static final String[] DIRS = {"up", "right", "down", "left"};
    public static final java.util.Map<String, String> DIR_NAMES = new java.util.LinkedHashMap<>();
    static {
        DIR_NAMES.put("up", "فوق"); DIR_NAMES.put("right", "يمين");
        DIR_NAMES.put("down", "تحت"); DIR_NAMES.put("left", "شمال");
    }
    private static final String[] OFFSETS = {"نفس الاتجاه", "عكس الاتجاه", "يمين السهم", "شمال السهم"};

    private static GameLogic.Module genDirection(int d) {
        GameLogic.Module m = base("direction", d);
        List<String> offs = shuffled(OFFSETS);
        int ci = R.nextInt(GameLogic.PAD_KEYS.length);
        List<String[]> pool = new ArrayList<>();
        for (int i = 0; i < GameLogic.PAD_KEYS.length; i++)
            pool.add(new String[]{GameLogic.PAD_NAMES.get(GameLogic.PAD_KEYS[i]), offs.get(i)});
        GameLogic.ruleTable(m, d, "لون السهم", "تدوس", pool, ci);
        m.tableNote = "بص على لون السهم، ودور على سطره.";
        m.strs[0] = pick(DIRS);
        m.strs[1] = GameLogic.PAD_KEYS[ci];
        m.strs[2] = offs.get(ci);
        m.solution = dirSolution(m);
        return m;
    }

    public static int dirSolution(GameLogic.Module m) {
        int base = Arrays.asList(DIRS).indexOf(m.strs[0]);
        int off = "نفس الاتجاه".equals(m.strs[2]) ? 0
                : "يمين السهم".equals(m.strs[2]) ? 1
                : "عكس الاتجاه".equals(m.strs[2]) ? 2 : 3;
        return (base + off) % 4;
    }

    private static final String[] CODES = {"أ", "ب", "ج", "د", "هـ", "و"};

    private static GameLogic.Module genColorSlider(int d) {
        GameLogic.Module m = base("colorslider", d);
        int ci = R.nextInt(CODES.length);
        int[][] targets = new int[CODES.length][3];
        List<String[]> pool = new ArrayList<>();
        for (int i = 0; i < CODES.length; i++) {
            for (int c = 0; c < 3; c++) targets[i][c] = ri(0, 4);
            pool.add(new String[]{CODES[i], "أحمر " + GameLogic.ar(targets[i][0])
                    + " · أخضر " + GameLogic.ar(targets[i][1])
                    + " · أزرق " + GameLogic.ar(targets[i][2])});
        }
        GameLogic.ruleTable(m, d, "الكود", "السلايدرات", pool, ci);
        m.tableNote = "الكود هو السطر، والسلايدرات من ٠ لـ٤.";
        m.strs[0] = CODES[ci];
        for (int c = 0; c < 3; c++) {
            m.nums[c] = ri(0, 4);          // الحالي
            m.nums[3 + c] = targets[ci][c]; // الهدف
        }
        return m;
    }

    public static final String[] PITCHES = {"واطي", "وسط", "عالي", "حاد"};
    public static final int[] PITCH_FREQ = {262, 392, 587, 880};

    private static GameLogic.Module genSounds(int d) {
        GameLogic.Module m = base("sounds", d);
        List<String> pitches = shuffled(PITCHES);
        int gi = R.nextInt(GLYPHS.length);
        List<String[]> pool = new ArrayList<>();
        for (int i = 0; i < GLYPHS.length; i++)
            pool.add(new String[]{GLYPHS[i], pitches.get(i)});
        GameLogic.ruleTable(m, d, "العلامة", "الصوت الصح", pool, gi);
        m.tableNote = "المنفّذ يسمع، وإنت تقوله الصوت الصح من سطره.";
        m.strs[0] = GLYPHS[gi];
        m.strs[1] = pitches.get(gi);
        List<Integer> order = new ArrayList<>(Arrays.asList(0, 1, 2, 3));
        Collections.shuffle(order, R);
        for (int i = 0; i < 4; i++) m.nums[i] = order.get(i); // درجة صوت كل زرار
        m.solution = order.indexOf(Arrays.asList(PITCHES).indexOf(m.strs[1]));
        m.selected = -1;
        return m;
    }

    public static final String[] PIANO_KEYS = {"red", "yellow", "green", "blue", "white"};
    public static final java.util.Map<String, Integer> PIANO_COLORS = new java.util.LinkedHashMap<>();
    public static final java.util.Map<String, String> PIANO_NAMES = new java.util.LinkedHashMap<>();
    static {
        PIANO_COLORS.put("red", 0xFFFF5252); PIANO_NAMES.put("red", "أحمر");
        PIANO_COLORS.put("yellow", 0xFFFFC400); PIANO_NAMES.put("yellow", "أصفر");
        PIANO_COLORS.put("green", 0xFF4ADE80); PIANO_NAMES.put("green", "أخضر");
        PIANO_COLORS.put("blue", 0xFF4FA3FF); PIANO_NAMES.put("blue", "أزرق");
        PIANO_COLORS.put("white", 0xFFEDF1F5); PIANO_NAMES.put("white", "أبيض");
    }

    private static GameLogic.Module genPiano(int d) {
        GameLogic.Module m = base("piano", d);
        int rows = GameLogic.ruleRows(d);
        List<String> keys = shuffled(PIANO_KEYS);
        List<String> used = new ArrayList<>(keys.subList(0, rows));
        List<String[]> pool = new ArrayList<>();
        for (int i = 0; i < rows; i++)
            pool.add(new String[]{PIANO_NAMES.get(used.get(i)), GameLogic.ar(i + 1)});
        GameLogic.ruleTable(m, d, "اللون", "رقم المفتاح", pool, 0);
        m.tableNote = "المفاتيح من اليمين، وكل لون له رقم في سطره.";
        for (int i = 0; i < 5; i++) m.strs[i] = i < rows ? used.get(i) : keys.get(i);
        int len = d <= 3 ? 4 : d <= 6 ? 5 : 6;
        List<String> seq = new ArrayList<>();
        for (int i = 0; i < len; i++) seq.add(used.get(R.nextInt(used.size())));
        m.sequences.add(seq);
        m.seqLen = len;
        GameLogic.demoteRow(m, PIANO_NAMES.get(seq.get(0)));
        return m;
    }

    private static GameLogic.Module genSimon(int d) {
        GameLogic.Module m = base("simon", d);
        int rows = GameLogic.ruleRows(d);
        List<String> all = new ArrayList<>(Arrays.asList(GameLogic.PAD_KEYS));
        Collections.shuffle(all, R);
        List<String> used = new ArrayList<>(all.subList(0, rows));
        List<String> map = new ArrayList<>(used);
        Collections.shuffle(map, R);
        if (map.equals(used) && map.size() > 1) Collections.rotate(map, 1);
        List<String[]> pool = new ArrayList<>();
        for (int i = 0; i < rows; i++) {
            m.map.put(used.get(i), map.get(i));
            pool.add(new String[]{GameLogic.PAD_NAMES.get(used.get(i)),
                    GameLogic.PAD_NAMES.get(map.get(i))});
        }
        GameLogic.ruleTable(m, d, "اللون اللي لمّع", "تدوس", pool, 0);
        m.tableNote = "قال: نفس الترتيب. ما قالش: اعكسه، وبعدين بدّل من السطور.";
        m.rounds = 3;
        for (int r = 0; r < m.rounds; r++) {
            int len = 3 + r + (d >= 6 ? 1 : 0);
            List<String> seq = new ArrayList<>();
            for (int i = 0; i < len; i++) seq.add(used.get(R.nextInt(used.size())));
            m.sequences.add(seq);
            m.flags[r] = R.nextBoolean(); // القرد قال؟
        }
        m.seqLen = m.sequences.get(0).size();
        GameLogic.demoteRow(m, GameLogic.PAD_NAMES.get(m.sequences.get(0).get(0)));
        return m;
    }

    public static List<String> simonExpected(GameLogic.Module m) {
        List<String> seq = new ArrayList<>(m.sequences.get(m.round));
        if (!m.flags[m.round]) Collections.reverse(seq);
        List<String> out = new ArrayList<>();
        for (String c : seq) out.add(m.map.get(c));
        return out;
    }

    public static final String[] MORSE_WORDS = {"قمر", "نجم", "بحر", "شمس", "ليل", "سلام"};
    public static final java.util.Map<Character, String> MORSE = new java.util.LinkedHashMap<>();
    static {
        MORSE.put('ق', "--.-"); MORSE.put('م', "--"); MORSE.put('ر', ".-.");
        MORSE.put('ن', "-."); MORSE.put('ج', ".---"); MORSE.put('ب', "-...");
        MORSE.put('ح', "...."); MORSE.put('ش', "---."); MORSE.put('س', "...");
        MORSE.put('ل', ".-.."); MORSE.put('ي', ".."); MORSE.put('ا', ".-");
    }
    public static final String[] FREQS = {"٣٫٥٠٠", "٣٫٥٢٥", "٣٫٥٥٠", "٣٫٥٧٥", "٣٫٦٠٠", "٣٫٦٢٥"};

    public static String morseOf(String word) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < word.length(); i++) {
            if (i > 0) sb.append(' ');
            String code = MORSE.get(word.charAt(i));
            sb.append(code == null ? "?" : code);
        }
        return sb.toString();
    }

    private static GameLogic.Module genMorse(int d) {
        GameLogic.Module m = base("morse", d);
        List<String> freqs = shuffled(FREQS);
        int wi = R.nextInt(MORSE_WORDS.length);
        List<String[]> pool = new ArrayList<>();
        for (int i = 0; i < MORSE_WORDS.length; i++)
            pool.add(new String[]{morseOf(MORSE_WORDS[i]),
                    MORSE_WORDS[i] + " · " + freqs.get(i)});
        GameLogic.ruleTable(m, d, "الشفرة", "الكلمة والتردد", pool, wi);
        m.tableNote = "طابق الومضات بالشفرة، والسطر يقول الكلمة والتردد.";
        m.strs[0] = MORSE_WORDS[wi];
        m.strs[1] = morseOf(m.strs[0]);
        m.solution = Arrays.asList(FREQS).indexOf(freqs.get(wi));
        m.nums[0] = ri(0, FREQS.length - 1); // التردد الحالي
        return m;
    }

    /** المتاهة ٤×٤: طريق ٥ خطوات على الأقل وفيه لفّتين، والبداية والهدف بيتغيروا. */
    private static GameLogic.Module genMaze(int d) {
        GameLogic.Module m = base("maze", d);
        int n = GameLogic.MAZE_N;
        int start = 0, target = n * n - 1;
        boolean[] wall = null;
        List<Integer> route = null;
        for (int attempt = 0; attempt < 150 && route == null; attempt++) {
            start = R.nextInt(n * n);
            List<Integer> walk = mazeWalk(n, start);
            if (walk == null) continue;
            int tgt = walk.get(walk.size() - 1);
            if (tgt == start) continue;
            boolean[] w = new boolean[n * n];
            for (int i = 0; i < n * n; i++) w[i] = R.nextInt(100) < 55;
            for (int i : walk) w[i] = false;
            w[start] = false; w[tgt] = false;
            // الحيـطان متوزعة على النص، مش متكدسة في ركن واحد
            boolean[] q = new boolean[4];
            int wallCount = 0;
            for (int i = 0; i < n * n; i++) {
                if (!w[i]) continue;
                wallCount++;
                int qx = (i % n) < n / 2 ? 0 : 1;
                int qy = (i / n) < n / 2 ? 0 : 2;
                q[qx + qy] = true;
            }
            if (wallCount < 4 || wallCount > 9) continue;
            if (!q[0] || !q[1] || !q[2] || !q[3]) continue;
            List<Integer> shortest = mazeShortest(w, n, start, tgt);
            if (shortest == null) continue;
            if (shortest.size() - 1 < 5) continue;      // ٥ خطوات على الأقل
            if (mazeTurns(shortest, n) < 2) continue;   // وفيه لفّتين
            wall = w; target = tgt; route = shortest;
        }
        if (route == null) {
            // خطة مضمونة لو التوليد طلع مش مظبوط
            wall = new boolean[n * n];
            for (int i = 0; i < n * n; i++) wall[i] = true;
            int[] cells = {0, 1, 5, 6, 10, 11, 15};
            for (int c : cells) wall[c] = false;
            start = 0; target = 15;
        }
        for (int i = 0; i < n * n; i++) m.flags[i] = wall[i];
        m.nums[0] = start; m.nums[1] = target; m.nums[2] = start;
        m.tableHead = new String[]{"الخريطة"};
        for (int y = 0; y < n; y++) {
            StringBuilder sb = new StringBuilder();
            for (int x = 0; x < n; x++) {
                int i = y * n + x;
                sb.append(i == start ? "بداية " : i == target ? "هدف " : wall[i] ? "\u25a0 " : "\u00b7 ");
            }
            m.tableRows.add(new String[]{sb.toString().trim()});
        }
        m.tableNote = "الخريطة معاك بس، وجّهه خطوة خطوة.";
        return m;
    }

    /** مشية عشوائية من البداية، بترجع مسار فيه لفّتين على الأقل أو null. */
    private static List<Integer> mazeWalk(int n, int start) {
        List<Integer> path = new ArrayList<>();
        path.add(start);
        int cur = start, lastDir = -1, turns = 0;
        for (int step = 0; step < 7; step++) {
            int x = cur % n, y = cur / n;
            List<Integer> opts = new ArrayList<>();
            for (int dir = 0; dir < 4; dir++) {
                int nx = x, ny = y;
                if (dir == 0) ny--;
                else if (dir == 1) nx++;
                else if (dir == 2) ny++;
                else nx--;
                if (nx < 0 || ny < 0 || nx >= n || ny >= n) continue;
                int np = ny * n + nx;
                if (path.contains(np)) continue;
                opts.add(dir * 100 + np);
            }
            if (opts.isEmpty()) return null;
            int opt = opts.get(R.nextInt(opts.size()));
            int dir = opt / 100, np = opt % 100;
            if (lastDir >= 0 && dir != lastDir) turns++;
            lastDir = dir;
            path.add(np);
            cur = np;
        }
        return turns >= 2 ? path : null;
    }

    static int mazeTurns(List<Integer> path, int n) {
        int turns = 0, last = -1;
        for (int i = 1; i < path.size(); i++) {
            int d = path.get(i) - path.get(i - 1);
            int dir = d == -n ? 0 : d == 1 ? 1 : d == n ? 2 : 3;
            if (last >= 0 && dir != last) turns++;
            last = dir;
        }
        return turns;
    }

    private static List<Integer> mazeShortest(boolean[] wall, int n, int start, int target) {
        int[] prev = new int[n * n];
        Arrays.fill(prev, -2);
        ArrayDeque<Integer> q = new ArrayDeque<>();
        q.add(start); prev[start] = -1;
        while (!q.isEmpty()) {
            int cur = q.poll();
            if (cur == target) break;
            int x = cur % n, y = cur / n;
            int[][] nb = {{x, y - 1}, {x + 1, y}, {x, y + 1}, {x - 1, y}};
            for (int[] c : nb) {
                if (c[0] < 0 || c[1] < 0 || c[0] >= n || c[1] >= n) continue;
                int i = c[1] * n + c[0];
                if (wall[i] || prev[i] != -2) continue;
                prev[i] = cur; q.add(i);
            }
        }
        if (prev[target] == -2) return null;
        List<Integer> path = new ArrayList<>();
        for (int cur = target; cur != -1; cur = prev[cur]) path.add(0, cur);
        return path;
    }

    private static GameLogic.Module genHotButtons(int d) {
        GameLogic.Module m = base("hotbuttons", d);
        List<String> colors = shuffled(GameLogic.BUTTON_KEYS);
        m.strs[0] = colors.get(0);
        m.strs[1] = colors.get(1);
        m.strs[2] = pick(GameLogic.BUTTON_WORDS);
        m.strs[3] = pick(GameLogic.BUTTON_WORDS);
        List<String[]> pool = new ArrayList<>();
        int correct = 0;
        for (int i = 0; i < GameLogic.BUTTON_KEYS.length; i++) {
            String c = GameLogic.BUTTON_KEYS[i];
            String side = R.nextBoolean() ? "الأول" : "التاني";
            pool.add(new String[]{GameLogic.BUTTON_NAMES.get(c), side});
            if (c.equals(m.strs[0])) {
                correct = i;
                m.solution = "الأول".equals(side) ? 0 : 1;
            }
        }
        GameLogic.ruleTable(m, d, "لون الزرار الأول", "الصح", pool, correct);
        m.tableNote = "واحد بس صح، ولون الأول هو المفتاح.";
        return m;
    }

    private static GameLogic.Module genDial(int d) {
        GameLogic.Module m = base("dial", d);
        int rows = GameLogic.ruleRows(d);
        int[] angles = {0, 45, 90, 135, 180, 225, 270, 315};
        List<Integer> shuffledAngles = new ArrayList<>();
        for (int a : angles) shuffledAngles.add(a);
        Collections.shuffle(shuffledAngles, R);
        List<String[]> pool = new ArrayList<>();
        for (int i = 0; i < rows; i++)
            pool.add(new String[]{GameLogic.ar(i + 1), GameLogic.ar(shuffledAngles.get(i)) + " درجة"});
        int ni = R.nextInt(rows);
        GameLogic.ruleTable(m, d, "الرقم على القرص", "توقف عند", pool, ni);
        m.tableNote = "الرقم اللي على القرص يحدد الزاوية، والوصّاف يصرخ «دلوقتي».";
        m.nums[0] = ni + 1;
        m.solution = shuffledAngles.get(ni);
        m.nums[1] = d >= 6 ? 55 : 40; // سرعة الإبرة درجة/ثانية
        return m;
    }

    private static GameLogic.Module genLock(int d) {
        GameLogic.Module m = base("lock", d);
        m.tableHead = new String[]{"العلامة", "الكود"};
        String[] marks = {"★", "◆", "▲", "●", "■", "✚"};
        int rows = GameLogic.ruleRows(d);
        int shown = R.nextInt(marks.length);
        List<Integer> rest = new ArrayList<>();
        for (int i = 0; i < marks.length; i++) if (i != shown) rest.add(i);
        Collections.shuffle(rest, R);
        List<Integer> ruleIdx = new ArrayList<>();
        ruleIdx.add(shown);
        for (int i = 0; i < rows - 1; i++) ruleIdx.add(rest.get(i));
        String[] codes = new String[marks.length];
        java.util.Set<String> usedCodes = new java.util.HashSet<>();
        for (int i : ruleIdx) {
            String c;
            do { c = String.format("%04d", ri(0, 9999)); } while (!usedCodes.add(c));
            codes[i] = c;
        }
        List<Integer> order = new ArrayList<>(ruleIdx);
        do { Collections.shuffle(order, R); } while (rows > 1 && order.get(0) == shown);
        for (int i : order) m.tableRows.add(new String[]{"العلامة " + marks[i], GameLogic.ar(codes[i])});
        m.tableNote = "بص على العلامة اللي على القفل، والكود اللي في سطرها.";
        m.strs[0] = marks[shown];
        m.strs[1] = codes[shown];
        for (int i = 0; i < 4; i++) m.nums[i] = 0;
        return m;
    }

    static boolean mazeReachable(boolean[] wall, int n, int start, int target) {
        boolean[] seen = new boolean[n * n];
        java.util.ArrayDeque<Integer> q = new java.util.ArrayDeque<>();
        q.add(start); seen[start] = true;
        while (!q.isEmpty()) {
            int cur = q.poll();
            if (cur == target) return true;
            int x = cur % n, y = cur / n;
            int[][] nb = {{x + 1, y}, {x - 1, y}, {x, y + 1}, {x, y - 1}};
            for (int[] c : nb) {
                if (c[0] < 0 || c[1] < 0 || c[0] >= n || c[1] >= n) continue;
                int i = c[1] * n + c[0];
                if (!seen[i] && !wall[i]) { seen[i] = true; q.add(i); }
            }
        }
        return false;
    }

    // ------------------------------------------------------------ chaos

    private static GameLogic.Module genPressure(int d) {
        GameLogic.Module m = base("pressure", d);
        int lo = ri(30, 42), hi = lo + ri(18, 26);
        m.vals[0] = (lo + hi) / 2.0; // الضغط الحالي
        m.vals[1] = R.nextBoolean() ? 1 : -1;
        m.nums[0] = lo; m.nums[1] = hi; // المدى الآمن — في جدول صاحب الدليل بس
        m.stable = true;
        m.tableHead = new String[]{"المدى الآمن"};
        m.tableRows.add(new String[]{"من " + GameLogic.ar(lo) + " لـ" + GameLogic.ar(hi)});
        m.tableNote = "المدى معاك بس، شاور يضخ ولا يفرّغ.";
        return m;
    }

    private static GameLogic.Module genSliderKeep(int d) {
        GameLogic.Module m = base("sliderkeep", d);
        int lo = ri(30, 55);
        m.nums[0] = lo; m.nums[1] = lo + 18;
        m.vals[0] = lo + 9;
        m.vals[1] = R.nextBoolean() ? 1 : -1;
        m.stable = true;
        m.tableHead = new String[]{"المدى المطلوب"};
        m.tableRows.add(new String[]{"من " + GameLogic.ar(lo) + " لـ" + GameLogic.ar(lo + 18)});
        m.tableNote = "المدى معاك بس، شاور يزوّد ولا يقلل.";
        return m;
    }

    private static GameLogic.Module genAlarm(int d) {
        GameLogic.Module m = base("alarm", d);
        m.vals[0] = ri(22, 32);      // ثواني لحد ما يرن
        m.nums[0] = ri(3, 7);        // عتبة الإسكات — في جدول صاحب الدليل بس
        m.stable = true;
        m.tableHead = new String[]{"قاعدة الإسكات"};
        m.tableRows.add(new String[]{"سكّته لما العدّاد يوصل " + GameLogic.ar(m.nums[0]) + " أو أقل"});
        m.tableNote = "العتبة معاك بس، بدري غلطة ومتأخر غلطة.";
        return m;
    }

    private static GameLogic.Module genBalance(int d) {
        GameLogic.Module m = base("balance", d);
        m.vals[0] = 0;               // الميل
        m.vals[1] = R.nextBoolean() ? 1 : -1;
        m.nums[0] = ri(10, 18);      // أقصى ميل آمن — في جدول صاحب الدليل بس
        m.stable = true;
        m.tableHead = new String[]{"المدى الآمن"};
        m.tableRows.add(new String[]{"الميل " + GameLogic.ar(m.nums[0]) + " أو أقل"});
        m.tableNote = "الحد معاك بس، شاور الوزن فين.";
        return m;
    }

    /**
     * نبضة الفوضى (من الهوست/الجهاز الواحد بس).
     * بيرجع ١ لو الإنذار رن (غلطة)، وبيحدّث stable.
     */
    public static int tickChaos(GameLogic.Module m, double dtSec) {
        if (!m.chaos || m.solved) return 0;
        switch (m.type) {
            case "pressure": {
                m.vals[0] += m.vals[1] * dtSec * 2.6;
                if (R.nextInt(240) == 0) m.vals[1] = -m.vals[1];
                m.vals[0] = Math.max(0, Math.min(100, m.vals[0]));
                if (m.vals[0] <= 0 || m.vals[0] >= 100) m.vals[1] = -m.vals[1];
                m.stable = m.vals[0] >= m.nums[0] && m.vals[0] <= m.nums[1];
                return 0;
            }
            case "sliderkeep": {
                m.vals[0] += m.vals[1] * dtSec * 2.2;
                if (R.nextInt(200) == 0) m.vals[1] = -m.vals[1];
                m.vals[0] = Math.max(0, Math.min(100, m.vals[0]));
                if (m.vals[0] <= 0 || m.vals[0] >= 100) m.vals[1] = -m.vals[1];
                m.stable = m.vals[0] >= m.nums[0] && m.vals[0] <= m.nums[1];
                return 0;
            }
            case "alarm": {
                m.vals[0] -= dtSec;
                m.stable = m.vals[0] > 6;
                if (m.vals[0] <= 0) {
                    m.vals[0] = ri(22, 32);
                    m.stable = true;
                    return 1;
                }
                return 0;
            }
            case "balance": {
                m.vals[0] += m.vals[1] * dtSec * 3.2;
                if (R.nextInt(220) == 0) m.vals[1] = -m.vals[1];
                m.vals[0] = Math.max(-60, Math.min(60, m.vals[0]));
                if (Math.abs(m.vals[0]) >= 60) m.vals[1] = -m.vals[1];
                m.stable = Math.abs(m.vals[0]) <= m.nums[0];
                return 0;
            }
            default:
                return 0;
        }
    }

    // ------------------------------------------------------------ actions

    public static GameLogic.Result apply(GameLogic.Module m, GameLogic.Action a,
                                         GameLogic.Ctx ctx) {
        switch (m.type) {
            case "calc": {
                if (a.index == m.solution) { m.solved = true; return ok(); }
                return wrong("ناتج الآلة الحاسبة غلط، راجعوا العلامة والعملية");
            }
            case "direction": {
                if (a.index == m.solution) { m.solved = true; return ok(); }
                return wrong("الاتجاه الغلط، راجعوا لون السهم والجدول");
            }
            case "colorslider": {
                if (a.index >= 0 && a.index < 3) { // تحريك سلايدر
                    m.nums[a.index] = Math.max(0, Math.min(4, m.nums[a.index] + a.value2));
                    return progress(null);
                }
                for (int c = 0; c < 3; c++)
                    if (m.nums[c] != m.nums[3 + c])
                        return wrong("في سلايدر لون في مكان غلط، قارنوا بالكود");
                m.solved = true; return ok();
            }
            case "sounds": {
                if (a.index >= 0 && a.index < 4) { m.selected = a.index; return progress(null); }
                if (m.selected == m.solution) { m.solved = true; return ok(); }
                return wrong("الصوت الغلط، اسمعوا الدرجات تاني وقارنوا بالعلامة");
            }
            case "piano": {
                if (a.index < 0 || a.index >= 5 || m.sequences.isEmpty()
                        || m.progress >= m.sequences.get(0).size())
                    return new GameLogic.Result("reject", null);
                String expected = m.sequences.get(0).get(m.progress);
                if (expected.equals(m.strs[a.index])) {
                    m.progress++;
                    if (m.progress >= m.seqLen) { m.solved = true; return ok(); }
                    return progress(null);
                }
                m.progress = 0;
                return wrong("نغمة غلط في البيانو، التتابع بيبدأ من الأول");
            }
            case "simon": {
                if (a.index < 0 || a.index >= GameLogic.PAD_KEYS.length
                        || m.round >= m.sequences.size())
                    return new GameLogic.Result("reject", null);
                List<String> expected = simonExpected(m);
                String pressed = GameLogic.PAD_KEYS[a.index];
                if (pressed.equals(expected.get(m.entered.size()))) {
                    m.entered.add(pressed);
                    if (m.entered.size() >= expected.size()) {
                        m.round++;
                        m.entered.clear();
                        if (m.round >= m.rounds) { m.solved = true; return ok(); }
                        m.seqLen = m.sequences.get(m.round).size();
                        return progress("جولة خلصت، الوصّاف يشغّل الومضات الجاية");
                    }
                    return progress(null);
                }
                m.entered.clear();
                return wrong(m.flags[m.round]
                        ? "لون غلط، القرد قال فالترتيب زي ما هو"
                        : "لون غلط، القرد ما قالش فالترتيب معكوس");
            }
            case "morse": {
                if (a.index >= 0 && a.index < 2) {
                    m.nums[0] = Math.max(0, Math.min(FREQS.length - 1,
                            m.nums[0] + (a.index == 0 ? -1 : 1)));
                    return progress(null);
                }
                if (m.nums[0] == m.solution) { m.solved = true; return ok(); }
                return wrong("التردد الغلط، فكوا الشفرة ودوروا على الكلمة تاني");
            }
            case "maze": {
                if (a.index < 0 || a.index > 3)
                    return new GameLogic.Result("reject", null);
                int n = GameLogic.MAZE_N, pos = m.nums[2];
                int x = pos % n, y = pos / n;
                int nx = x, ny = y;
                if (a.index == 0) ny--; else if (a.index == 1) nx++;
                else if (a.index == 2) ny++; else nx--;
                if (nx < 0 || ny < 0 || nx >= n || ny >= n)
                    return wrong("خبطتوا في حيطة المتاهة من بره");
                int np = ny * n + nx;
                if (m.flags[np]) return wrong("خبطتوا في حيطة، الخريطة بتقول غير كده");
                m.nums[2] = np;
                m.progress++;
                if (np == m.nums[1]) { m.solved = true; return ok(); }
                return progress(null);
            }
            case "hotbuttons": {
                if (a.index < 0 || a.index > 1)
                    return new GameLogic.Result("reject", null);
                if (a.index == m.solution) { m.solved = true; return ok(); }
                return wrong("الزرار السخن الغلط، لون الأول هو مفتاح الجدول");
            }
            case "dial": {
                int diff = Math.abs(((a.index - m.solution) % 360 + 540) % 360 - 180);
                if (diff <= 18) { m.solved = true; return ok(); }
                return wrong("وقفتوا الإبرة بدري أو متأخر، ركزوا في صرخة «دلوقتي»");
            }
            case "lock": {
                if (a.index >= 0 && a.index < 4) {
                    m.nums[a.index] = (m.nums[a.index] + a.value2 + 10) % 10;
                    return progress(null);
                }
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < 4; i++) sb.append(m.nums[i]);
                if (sb.toString().equals(m.strs[1])) { m.solved = true; return ok(); }
                return wrong("كود القفل غلط، راجعوا العلامة وصفها في الجدول");
            }
            case "pressure": {
                m.vals[0] = Math.max(0, Math.min(100, m.vals[0] + a.value2 * 7));
                m.stable = m.vals[0] >= m.nums[0] && m.vals[0] <= m.nums[1];
                return progress(null);
            }
            case "sliderkeep": {
                m.vals[0] = Math.max(0, Math.min(100, m.vals[0] + a.value2 * 6));
                m.stable = m.vals[0] >= m.nums[0] && m.vals[0] <= m.nums[1];
                return progress(null);
            }
            case "alarm": {
                if (m.vals[0] > m.nums[0])
                    return wrong("سكّتوا الإنذار بدري، العتبة لسه ما جتش — راجعوا جدول صاحب الدليل");
                m.vals[0] = ri(22, 32);
                m.stable = true;
                return progress("الإنذار اتسكّت في وقته، بس هيرن تاني");
            }
            case "balance": {
                m.vals[0] = Math.max(-60, Math.min(60, m.vals[0] + a.value2 * 9));
                m.stable = Math.abs(m.vals[0]) <= m.nums[0];
                return progress(null);
            }
            default:
                return new GameLogic.Result("reject", null);
        }
    }

    private static GameLogic.Result ok() { return new GameLogic.Result("solved", null); }
    private static GameLogic.Result wrong(String msg) { return new GameLogic.Result("wrong", msg); }
    private static GameLogic.Result progress(String msg) {
        return new GameLogic.Result("progress", msg);
    }

    // ------------------------------------------------------------ hint / solution

    public static String hint(GameLogic.Module m, GameLogic.Ctx ctx) {
        switch (m.type) {
            case "calc": return "الناتج " + GameLogic.ar(m.solution);
            case "direction": return "دوس " + DIR_NAMES.get(DIRS[m.solution]);
            case "colorslider":
                return "الهدف: أحمر " + GameLogic.ar(m.nums[3]) + "، أخضر "
                        + GameLogic.ar(m.nums[4]) + "، أزرق " + GameLogic.ar(m.nums[5]);
            case "sounds": return "الصوت الصح: " + m.strs[1];
            case "piano": {
                String c = m.sequences.get(0).get(m.progress);
                return "النغمة الجاية: " + PIANO_NAMES.get(c);
            }
            case "simon": {
                List<String> exp = simonExpected(m);
                return "الضغطة الجاية: " + GameLogic.PAD_NAMES.get(exp.get(m.entered.size()));
            }
            case "morse": return "الكلمة " + m.strs[0] + "، التردد " + FREQS[m.solution];
            case "maze": return "الهدف في آخر الخريطة تحت على الشمال";
            case "hotbuttons": return "الصح: الزرار " + (m.solution == 0 ? "الأول" : "التاني");
            case "dial": return "اوقف عند " + GameLogic.ar(m.solution) + " درجة";
            case "lock": return "الكود " + GameLogic.ar(m.strs[1]);
            case "pressure": return "خلي الضغط بين " + GameLogic.ar(m.nums[0])
                    + " و" + GameLogic.ar(m.nums[1]);
            case "sliderkeep": return "خلي القيمة بين " + GameLogic.ar(m.nums[0])
                    + " و" + GameLogic.ar(m.nums[1]);
            case "alarm": return "سكّت الإنذار لما العدّاد يوصل " + GameLogic.ar(m.nums[0]) + " أو أقل";
            case "balance": return "وازن الميزان وحط وزن عكس الميل";
            default: return "";
        }
    }

    public static String solutionText(GameLogic.Module m, GameLogic.Ctx ctx) {
        String name = GameLogic.MODULE_NAMES.get(m.type);
        switch (m.type) {
            case "calc":
                return name + ": " + GameLogic.ar(m.nums[0]) + " " + m.strs[0] + " "
                        + GameLogic.ar(m.nums[1]) + " يعني " + m.strs[1]
                        + "، الناتج " + GameLogic.ar(m.solution);
            case "direction":
                return name + ": السهم " + DIR_NAMES.get(m.strs[0]) + " ولونه "
                        + GameLogic.PAD_NAMES.get(m.strs[1]) + " يعني " + m.strs[2]
                        + "، تدوس " + DIR_NAMES.get(DIRS[m.solution]);
            case "colorslider":
                return name + ": الكود " + m.strs[0] + " هدفه أحمر " + GameLogic.ar(m.nums[3])
                        + "، أخضر " + GameLogic.ar(m.nums[4]) + "، أزرق " + GameLogic.ar(m.nums[5]);
            case "sounds":
                return name + ": العلامة " + m.strs[0] + " يعني صوت " + m.strs[1];
            case "piano": {
                StringBuilder sb = new StringBuilder(name + ": التتابع ");
                List<String> seq = m.sequences.get(0);
                for (int i = 0; i < seq.size(); i++) {
                    if (i > 0) sb.append(" ← ");
                    sb.append(PIANO_NAMES.get(seq.get(i)));
                }
                return sb.toString();
            }
            case "simon": {
                StringBuilder sb = new StringBuilder(name + ": ");
                for (int r = 0; r < m.rounds; r++) {
                    if (r > 0) sb.append(" · ");
                    sb.append("الجولة ").append(GameLogic.ar(r + 1))
                            .append(m.flags[r] ? " (قال): " : " (ما قالش، معكوس): ");
                    GameLogic.Module tmp = m;
                    int savedRound = tmp.round;
                    tmp.round = r;
                    List<String> exp = simonExpected(tmp);
                    tmp.round = savedRound;
                    for (int i = 0; i < exp.size(); i++) {
                        if (i > 0) sb.append(" ← ");
                        sb.append(GameLogic.PAD_NAMES.get(exp.get(i)));
                    }
                }
                return sb.toString();
            }
            case "morse":
                return name + ": الكلمة كانت " + m.strs[0] + " (" + m.strs[1]
                        + ")، التردد " + FREQS[m.solution];
            case "maze":
                return name + ": الطريق في خريطة صاحب الدليل، من البداية فوق للهدف تحت";
            case "hotbuttons":
                return name + ": الصح كان الزرار " + (m.solution == 0 ? "الأول" : "التاني")
                        + " (لون الأول " + GameLogic.BUTTON_NAMES.get(m.strs[0]) + ")";
            case "dial":
                return name + ": الرقم " + GameLogic.ar(m.nums[0]) + " يعني اوقف عند "
                        + GameLogic.ar(m.solution) + " درجة";
            case "lock":
                return name + ": العلامة " + m.strs[0] + " كودها " + GameLogic.ar(m.strs[1]);
            case "pressure": case "sliderkeep": case "alarm": case "balance":
                return name + ": موديول فوضى، لازم يفضل مستقر لحد ما القنبلة كلها تتفك";
            default:
                return name;
        }
    }
}
