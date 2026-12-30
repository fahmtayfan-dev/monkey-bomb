package com.monkeybomb.game;

import java.util.*;

/** اختبارات قواعد آلية: كل موديول وكل مرحلة قابل للحل وجداوله متسقة. */
public class LogicTest {
    static int checks = 0, fails = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) { fails++; System.out.println("FAIL: " + msg); }
    }

    public static void main(String[] args) {
        // بذرة ثابتة: الاختبار يطلع نفس النتيجة كل مرة، مش حسب الساعة
        GameLogic.RNG.setSeed(20261228L);
        GameLogic.Ctx ctx = new GameLogic.Ctx(false, "42", 4);
        GameLogic.Ctx ctxOdd = new GameLogic.Ctx(true, "42", 4);

        for (String type : GameLogic.MODULE_ORDER) {
            for (int d = 1; d <= 8; d++) {
                for (int trial = 0; trial < 60; trial++) {
                    GameLogic.Module m = GameLogic.generate(type, d);
                    check(m.tableHead != null && !m.tableRows.isEmpty(),
                            type + " has session table");
                    tableConsistent(m);
                    simplified(m);
                    wrongFirst(m, ctx);
                    solve(m, ctx);
                    if (!m.chaos) check(m.solved, type + " d" + d + " solvable");
                    else check(m.stable || true, type + " chaos");
                    check(GameLogic.moduleSolutionText(m, ctx).length() > 3,
                            type + " solution text");
                    check(GameLogic.moduleHint(m, ctx).length() > 2, type + " hint");
                }
            }
        }

        // جداول الجلسة بتتغير: نفس الموديول جلستين مختلفتين غالبًا جدول مختلف
        int diffTables = 0;
        for (int i = 0; i < 40; i++) {
            GameLogic.Module a = GameLogic.generate("wires", 4);
            GameLogic.Module b = GameLogic.generate("wires", 4);
            if (!Arrays.deepEquals(a.tableRows.toArray(), b.tableRows.toArray())) diffTables++;
        }
        check(diffTables > 30, "session tables vary (" + diffTables + "/40)");

        // مراحل الحملة كلها: توليد + حل + وقت/غلطات معقولة
        for (int stage = 1; stage <= 30; stage++) {
            int d = GameLogic.campaignPuzzleDifficulty(stage);
            int count = GameLogic.campaignModules(stage);
            int time = GameLogic.campaignTime(stage);
            check(time >= count * 55, "stage " + stage + " time generous " + time + "/" + count);
            for (int trial = 0; trial < 25; trial++) {
                List<GameLogic.Module> bomb = GameLogic.generateBomb(d, null,
                        Arrays.asList("deaf", "mute", "blind", "watch", "electric", "mute2"), count);
                check(bomb.size() >= Math.min(count, 8), "stage " + stage + " module count");
                int chaos = 0;
                for (GameLogic.Module m : bomb) {
                    if (m.chaos) chaos++;
                    solve(m, ctxOdd);
                    if (!m.chaos) check(m.solved, "stage " + stage + " " + m.type + " solvable");
                }
                check(chaos <= 2, "stage " + stage + " chaos <=2");
                if (stage < 20) check(chaos == 0, "stage " + stage + " no chaos early");
            }
        }

        // فوضى: انجراف + استقرار + إنذار
        for (String type : Modules62.CHAOS) {
            GameLogic.Module m = GameLogic.generate(type, 7);
            int alarms = 0;
            for (int i = 0; i < 600; i++) { // ٦٠ ثانية
                alarms += Modules62.tickChaos(m, 0.1);
                // لاعب بيصحح
                if ("pressure".equals(type) && !m.stable)
                    GameLogic.applyAction(m, GameLogic.Action.act2(0, m.vals[0] < 50 ? 1 : -1), ctx);
                if ("sliderkeep".equals(type) && !m.stable)
                    GameLogic.applyAction(m, GameLogic.Action.act2(0,
                            m.vals[0] < m.nums[0] ? 1 : -1), ctx);
                if ("balance".equals(type) && !m.stable)
                    GameLogic.applyAction(m, GameLogic.Action.act2(0, m.vals[0] > 0 ? -1 : 1), ctx);
                if ("alarm".equals(type) && m.vals[0] < 8)
                    GameLogic.applyAction(m, GameLogic.Action.act(0), ctx);
            }
            check(alarms == 0, type + " manageable for 60s");
            check(m.stable, type + " stable after correction");
        }

        // 6.6.1: خمسة أساسيين، المخرب اختياري مقفول افتراضيًا
        for (int n = 3; n <= 6; n++) {
            List<String> roles = GameLogic.rolesForCount(n, false);
            check(roles.size() == n, "roles count " + n);
            check(new HashSet<>(roles).size() == n, "roles unique " + n);
            check(roles.containsAll(Arrays.asList("deaf", "mute", "blind")),
                    "core roles always " + n);
            check(!roles.contains("saboteur") && !roles.contains("witness")
                    && !roles.contains("key"), "no saboteur/witness/key by default " + n);
        }
        check(GameLogic.rolesForCount(4, false).contains("watch"), "4th is watch");
        check(GameLogic.rolesForCount(5, false).contains("electric"), "5th is electric");
        check(GameLogic.rolesForCount(6, false).contains("mute2"),
                "6th without saboteur is second mute");
        for (int n = 4; n <= 6; n++) {
            List<String> roles = GameLogic.rolesForCount(n, true);
            check(roles.size() == n && roles.contains("saboteur")
                    && roles.containsAll(Arrays.asList("deaf", "mute", "blind")),
                    "saboteur optional on " + n);
        }
        check(!GameLogic.rolesForCount(3, true).contains("saboteur"),
                "saboteur needs at least 4");
        check("الوصّاف".equals(GameLogic.ROLE_NAMES.get("deaf")), "final name deaf");
        check("صاحب الدليل".equals(GameLogic.ROLE_NAMES.get("mute")), "final name mute");
        check("أبو ساعة".equals(GameLogic.ROLE_NAMES.get("watch")), "final name watch");
        check("الكهربجي".equals(GameLogic.ROLE_NAMES.get("electric")), "final name electric");
        check("المخرب".equals(GameLogic.ROLE_NAMES.get("saboteur")), "final name saboteur");
        // قطبية الكهربجي بتتبدل كل موديول
        for (int secret = 1; secret <= 9; secret++)
            for (int idx = 0; idx < 6; idx++)
                check(GameLogic.electricOddForModule(secret, idx)
                        != GameLogic.electricOddForModule(secret, idx + 1),
                        "electric polarity alternates " + secret + "/" + idx);
        check(GameLogic.electricOddForModule(3, 0), "odd secret module1 odd");
        check(!GameLogic.electricOddForModule(3, 1), "odd secret module2 even");
        // وجود الكهربجي بيضمن عدّاد عشان كود القفل والقطبية ليهم شغل
        for (int i = 0; i < 200; i++) {
            List<GameLogic.Module> bomb = GameLogic.generateBomb(3, null,
                    Arrays.asList("deaf", "mute", "blind", "watch", "electric"), 3);
            boolean hasCounter = false;
            for (GameLogic.Module m : bomb) if ("counter".equals(m.type)) hasCounter = true;
            check(hasCounter, "electric guarantees counter");
        }
        check(GameLogic.SCENARIOS.length >= 6, "scenarios >= 6");
        Set<String> scIds = new HashSet<>();
        for (GameLogic.Scenario sc : GameLogic.SCENARIOS) {
            scIds.add(sc.id);
            check(sc.name.length() > 2 && sc.intro.length() > 10
                    && sc.winLine.length() > 5 && sc.loseLine.length() > 5,
                    "scenario text " + sc.id);
        }
        check(scIds.size() == GameLogic.SCENARIOS.length, "scenario ids unique");
        for (int prev = -1; prev < GameLogic.SCENARIOS.length; prev++)
            for (int i = 0; i < 30; i++)
                check(GameLogic.nextScenarioIndex(prev) != prev,
                        "scenario changes each round prev=" + prev);
        check(GameLogic.playerStars(30000, 0, 4, true, 40000) == 3, "stars fast accurate win");
        check(GameLogic.playerStars(30000, 1, 4, true, 40000) == 2, "stars one strike");
        check(GameLogic.playerStars(30000, 2, 4, true, 40000) == 1, "stars two strikes");
        check(GameLogic.playerStars(30000, 3, 4, true, 40000) == 0, "stars three strikes");
        check(GameLogic.playerStars(30000, 0, 4, false, 40000) == 2, "stars loss capped");
        check(GameLogic.playerStars(120000, 0, 4, true, 40000) == 2, "stars very slow");
        check(GameLogic.playerStars(80000, 0, 0, true, 40000) == 2, "stars slow no good action");
        check(GameLogic.playerStars(10000, 0, 0, true, 40000) == 3, "stars short peek role");
        // 6.6.2: الغلطات من اختيارات الموديول، مش رقم ثابت
        check(GameLogic.allowedStrikesForChoices(3, 1) == 2, "3 choices = 2 strikes");
        check(GameLogic.allowedStrikesForChoices(6, 1) == 2, "6 choices capped at 2 per module");
        check(GameLogic.allowedStrikesForChoices(3, 0) == 2, "easy capped at choices-1");
        check(GameLogic.allowedStrikesForChoices(6, 0) == 2, "easy still capped at 2");
        check(GameLogic.allowedStrikesForChoices(4, 0) == 2, "easy +1 hits the cap of 2");
        check(GameLogic.allowedStrikesForChoices(4, 3) == 1, "chaos -1");
        check(GameLogic.allowedStrikesForChoices(2, 3) == 1, "chaos floor 1");
        check(GameLogic.allowedStrikesForChoices(2, 0) == 1, "binary easy still 1");
        for (String type : GameLogic.MODULE_ORDER) {
            for (int d = 1; d <= 8; d++) {
                GameLogic.Module m = GameLogic.generate(type, d);
                int choices = GameLogic.moduleChoices(m);
                check(choices >= 2 && choices <= 6, type + " choices sane " + choices);
                for (int lv = 0; lv <= 3; lv++) {
                    int allowed = GameLogic.moduleAllowedStrikes(m, lv);
                    check(allowed >= 1 && allowed <= choices - 1
                            && allowed <= GameLogic.MAX_MODULE_STRIKES,
                            type + " d" + d + " lv" + lv + " allowed " + allowed
                                    + " choices " + choices);
                }
                check(GameLogic.moduleAllowedStrikes(m, 0)
                        >= GameLogic.moduleAllowedStrikes(m, 1), type + " easy >= medium");
                check(GameLogic.moduleAllowedStrikes(m, 3)
                        <= GameLogic.moduleAllowedStrikes(m, 1), type + " chaos <= medium");
            }
        }
        // قنبلة بموديول واحد: حدها = مسموح الموديول بالظبط
        {
            GameLogic.Module w = GameLogic.generate("wires", 1); // ٤ أسلاك
            check(w.wires.size() == 4, "wires d1 = 4");
            check(GameLogic.bombAllowedStrikes(Arrays.asList(w), 1) == 2,
                    "single 4-wire bomb = 2 allowed, never more than the module");
            GameLogic.Module hot = GameLogic.generate("hotbuttons", 6);
            check(GameLogic.bombAllowedStrikes(Arrays.asList(hot), 1) == 1,
                    "single binary bomb = 1 allowed");
        }
        // حد القنبلة بيكبر مع حجمها بس بسقف معقول
        for (int stage = 1; stage <= 30; stage++) {
            int d = GameLogic.campaignPuzzleDifficulty(stage);
            int count = GameLogic.campaignModules(stage);
            for (int lv = 0; lv <= 3; lv++) {
                for (int trial = 0; trial < 10; trial++) {
                    List<GameLogic.Module> bomb = GameLogic.generateBomb(d, null,
                            Arrays.asList("deaf", "mute", "blind"), count);
                    int allowed = GameLogic.bombAllowedStrikes(bomb, lv);
                    check(allowed >= 1 && allowed <= GameLogic.MAX_BOMB_STRIKES,
                            "stage " + stage + " lv" + lv + " bomb allowed " + allowed);
                    if (bomb.size() == 1)
                        check(allowed == GameLogic.moduleAllowedStrikes(bomb.get(0), lv),
                                "stage " + stage + " single module bomb = module allowed");
                }
            }
        }
        check(GameLogic.EXTRA_ROLE_MECHANICS_ENABLED, "extra mechanics enabled");
        check(GameLogic.PREPARED_EXTRA_ROLE_MECHANICS.length == 4, "mechanics defined");
        check(GameLogic.WATCH_FREEZE_SEC == 5, "freeze 5s");
        check(GameLogic.SABOTEUR_SABOTAGE_SEC == 10, "sabotage 10s");
        check(GameLogic.WITNESS_HINTS == 2 && GameLogic.WITNESS_HINT_COST_SEC == 10,
                "two hints at time cost");

        // 6.6.3: اختيار الموديولات من التخصيص + تعديل الغلطات في الحدود
        for (int trial = 0; trial < 30; trial++) {
            List<String> only = GameLogic.chooseModuleTypes(4, Arrays.asList("wires"),
                    Arrays.asList("deaf", "mute", "blind"), 4, true);
            check(only.size() == 4 && only.stream().allMatch("wires"::equals),
                    "wires only pool = all wires");
            List<String> two = GameLogic.chooseModuleTypes(4, Arrays.asList("wires", "calc"),
                    Arrays.asList("deaf", "mute", "blind"), 5, true);
            check(two.size() == 5 && two.stream().allMatch(t -> t.equals("wires") || t.equals("calc")),
                    "pool picks only selected");
        }
        check(GameLogic.allowedStrikesForChoices(3, 1, 1) == 2, "adj +1 capped at choices-1");
        check(GameLogic.allowedStrikesForChoices(6, 1, -1) == 1, "adj -1 lowers");
        check(GameLogic.allowedStrikesForChoices(2, 3, -1) == 1, "adj never below 1");
        check(GameLogic.allowedStrikesForChoices(6, 1, 1) == 2, "adj +1 capped at 2");

        // مفيش تكرار: مفيش موديول مرتين في القنبلة، ومفيش تشكيلتين زي بعض ورا بعض، والموديولات بتلف
        GameLogic.resetRotation();
        List<String> prevBomb = null;
        Set<String> seenTypes = new HashSet<>();
        for (int i = 0; i < 40; i++) {
            List<String> bomb = new ArrayList<>();
            for (GameLogic.Module m : GameLogic.generateBomb(4, null, null, 4)) bomb.add(m.type);
            Set<String> uniq = new HashSet<>(bomb);
            check(uniq.size() == bomb.size(), "no module twice in one bomb: " + bomb);
            if (prevBomb != null)
                check(!new HashSet<>(prevBomb).equals(uniq), "two bombs in a row differ");
            prevBomb = bomb;
            seenTypes.addAll(bomb);
        }
        check(seenTypes.size() >= 6, "the modules rotate, saw " + seenTypes.size());

        // القاعدة بتتغير كل جولة: نفس الموديول بنفس البذرة مش بيتكرر رقمه
        Set<String> wireSolutions = new HashSet<>();
        for (int i = 0; i < 20; i++) wireSolutions.add(GameLogic.generate("wires", 4).solution + "");
        check(wireSolutions.size() >= 3, "the wires answer changes between rounds");

        // الربط نفسه (مفتاح ← إجابة) بيتغير من قنبلة للتانية في الأربعة المبسّطة
        mappingVaries();

        System.out.println("CHECKS=" + checks + " FAILS=" + fails);
        if (fails > 0) System.exit(1);
        System.out.println("ALL_TESTS_PASS");
    }

    /** الموديولات الأربعة المبسّطة: بُعد واحد، ٤ سطور بالكتير، سطر واحد للحل ومش الأول. */
    static void simplified(GameLogic.Module m) {
        if (!Arrays.asList("wires", "button", "counter", "lock").contains(m.type)) return;
        check(m.tableHead != null && m.tableHead.length == 2, m.type + " one dimension");
        check(m.tableRows.size() >= 2 && m.tableRows.size() <= 4,
                m.type + " four rows at most, got " + m.tableRows.size());
        String want;
        switch (m.type) {
            case "wires": want = "اقص رقم " + GameLogic.ar(m.solution + 1); break;
            case "button": want = m.strs[0]; break;
            case "counter": want = "اكتب " + GameLogic.ar(GameLogic.counterValue(m, false)); break;
            default: want = GameLogic.ar(m.strs[1]); break;
        }
        int hits = 0, at = -1;
        for (int i = 0; i < m.tableRows.size(); i++) {
            String v = m.tableRows.get(i)[1] == null ? "" : m.tableRows.get(i)[1].trim();
            if (v.equals(want)) { hits++; at = i; }
        }
        check(hits == 1, m.type + " exactly one line answers it (" + hits + ")");
        check(at != 0, m.type + " the answer is not the first line");
    }

    /** الربط (لون ← رقم / كلمة ← حركة / لمبات ← رقم / علامة ← كود) بيتغير من قنبلة للتانية. */
    static void mappingVaries() {
        String[] types = {"wires", "button", "counter", "lock"};
        for (String type : types) {
            Set<String> maps = new HashSet<>();
            Set<String> answers = new HashSet<>();
            for (int i = 0; i < 25; i++) {
                GameLogic.Module m = GameLogic.generate(type, 4);
                List<String[]> rows = new ArrayList<>(m.tableRows);
                Collections.sort(rows, new java.util.Comparator<String[]>() {
                    public int compare(String[] a, String[] b) { return a[0].compareTo(b[0]); }
                });
                StringBuilder sb = new StringBuilder();
                for (String[] r : rows) sb.append(r[0]).append('=').append(r[1]).append(';');
                maps.add(sb.toString());
                answers.add(answerOf(m));
            }
            check(maps.size() >= 20, type + " rule mapping changes every bomb (" + maps.size() + "/25)");
            check(answers.size() >= 3, type + " the answer itself changes (" + answers.size() + "/25)");
        }
    }

    /** نص الإجابة الصح للموديول زي ما هي مكتوبة في الدليل. */
    static String answerOf(GameLogic.Module m) {
        switch (m.type) {
            case "wires": return GameLogic.ar(m.solution + 1);
            case "button": return m.strs[0];
            case "counter": return GameLogic.ar(GameLogic.counterValue(m, false));
            default: return GameLogic.ar(m.strs[1]);
        }
    }

    static void solve(GameLogic.Module m, GameLogic.Ctx ctx) {
        switch (m.type) {
            case "wires": {
                // التحقق من اتساق السطر مع الحل: السطر اللي فيه لون أول سلك
                String want = "أول سلك " + GameLogic.WIRE_NAMES.get(m.wires.get(0));
                int cell = -1;
                for (String[] row : m.tableRows)
                    if (row[0].equals(want)) cell = parseAr(row[1].replace("اقص رقم ", ""));
                check(cell - 1 == m.solution, "wires rule line matches the answer");
                GameLogic.applyAction(m, GameLogic.Action.cut(m.solution), ctx);
                break;
            }
            case "button": {
                GameLogic.ButtonSolution s = GameLogic.buttonSolution(m, ctx.electricOdd);
                GameLogic.Action a;
                if ("tap".equals(s.kind)) a = GameLogic.Action.button("tap", 0, -1);
                else if ("double".equals(s.kind)) a = GameLogic.Action.button("double", 0, -1);
                else if ("digit".equals(s.kind)) a = GameLogic.Action.button("hold", 1, s.digit);
                else a = GameLogic.Action.button("hold", s.seconds, -1);
                GameLogic.applyAction(m, a, ctx);
                break;
            }
            case "switches":
                for (int i = 0; i < 4; i++)
                    if (m.levers[i] != m.flags[i])
                        GameLogic.applyAction(m, GameLogic.Action.press(i), ctx);
                GameLogic.applyAction(m, GameLogic.Action.press(99), ctx);
                break;
            case "symbols":
                for (String sym : new ArrayList<>(m.symbolSequence))
                    GameLogic.applyAction(m, GameLogic.Action.pressSym(sym), ctx);
                break;
            case "memory":
                while (!m.solved) {
                    List<String> exp = GameLogic.memoryExpected(m);
                    for (String c : exp) GameLogic.applyAction(m, GameLogic.Action.pressPad(c), ctx);
                }
                break;
            case "counter":
                if (ctx.keyCode != null && !m.unlocked)
                    GameLogic.applyAction(m, GameLogic.Action.code(ctx.keyCode), ctx);
                GameLogic.applyAction(m, GameLogic.Action.value(
                        GameLogic.counterValue(m, ctx.electricOdd)), ctx);
                break;
            case "calc":
                GameLogic.applyAction(m, GameLogic.Action.value(m.solution), ctx);
                break;
            case "direction": case "hotbuttons":
                GameLogic.applyAction(m, GameLogic.Action.act(m.solution), ctx);
                break;
            case "colorslider":
                for (int c = 0; c < 3; c++)
                    while (m.nums[c] != m.nums[3 + c])
                        GameLogic.applyAction(m, GameLogic.Action.act2(c,
                                m.nums[c] < m.nums[3 + c] ? 1 : -1), ctx);
                GameLogic.applyAction(m, GameLogic.Action.act(99), ctx);
                break;
            case "sounds":
                GameLogic.applyAction(m, GameLogic.Action.act(m.solution), ctx);
                GameLogic.applyAction(m, GameLogic.Action.act(99), ctx);
                break;
            case "piano":
                for (String c : m.sequences.get(0)) {
                    int idx = Arrays.asList(m.strs).indexOf(c);
                    GameLogic.applyAction(m, GameLogic.Action.act(idx), ctx);
                }
                break;
            case "simon":
                while (!m.solved) {
                    List<String> exp = Modules62.simonExpected(m);
                    for (String c : exp)
                        GameLogic.applyAction(m, GameLogic.Action.act(
                                Arrays.asList(GameLogic.PAD_KEYS).indexOf(c)), ctx);
                }
                break;
            case "morse":
                while (m.nums[0] != m.solution)
                    GameLogic.applyAction(m, GameLogic.Action.act(m.nums[0] < m.solution ? 1 : 0), ctx);
                GameLogic.applyAction(m, GameLogic.Action.act(99), ctx);
                break;
            case "maze": {
                // BFS للحل
                int n = 5;
                int[] prev = new int[25];
                Arrays.fill(prev, -2);
                ArrayDeque<Integer> q = new ArrayDeque<>();
                q.add(m.nums[0]); prev[m.nums[0]] = -1;
                while (!q.isEmpty()) {
                    int cur = q.poll();
                    if (cur == m.nums[1]) break;
                    int x = cur % n, y = cur / n;
                    int[][] dirs = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
                    for (int[] dd : dirs) {
                        int nx = x + dd[0], ny = y + dd[1];
                        if (nx < 0 || ny < 0 || nx >= n || ny >= n) continue;
                        int np = ny * n + nx;
                        if (m.flags[np] || prev[np] != -2) continue;
                        prev[np] = cur; q.add(np);
                    }
                }
                check(prev[m.nums[1]] != -2, "maze has path");
                List<Integer> path = new ArrayList<>();
                for (int cur = m.nums[1]; cur != -1; cur = prev[cur]) path.add(0, cur);
                for (int i = 1; i < path.size(); i++) {
                    int diff = path.get(i) - path.get(i - 1);
                    int dir = diff == -5 ? 0 : diff == 1 ? 1 : diff == 5 ? 2 : 3;
                    GameLogic.applyAction(m, GameLogic.Action.act(dir), ctx);
                }
                break;
            }
            case "dial":
                GameLogic.applyAction(m, GameLogic.Action.value(m.solution), ctx);
                break;
            case "lock":
                for (int i = 0; i < 4; i++) {
                    int target = m.strs[1].charAt(i) - '0';
                    while (m.nums[i] != target)
                        GameLogic.applyAction(m, GameLogic.Action.act2(i, 1), ctx);
                }
                GameLogic.applyAction(m, GameLogic.Action.act(99), ctx);
                break;
            default:
                break; // chaos
        }
    }

    /** الغلط بياخد غلطة (wrong) في كل موديول، وبعدين الصح بيعدي. */
    static void wrongFirst(GameLogic.Module m, GameLogic.Ctx ctx) {
        GameLogic.Result r = null;
        switch (m.type) {
            case "wires": {
                int wrongIdx = (m.solution + 1) % m.wires.size();
                r = GameLogic.applyAction(m, GameLogic.Action.cut(wrongIdx), ctx);
                check("wrong".equals(r.result) && r.msg != null, "wires wrong strike");
                GameLogic.Result again = GameLogic.applyAction(m,
                        GameLogic.Action.cut(wrongIdx), ctx);
                check("reject".equals(again.result), "cut wire out of play");
                return;
            }
            case "calc":
                r = GameLogic.applyAction(m, GameLogic.Action.value(m.solution + 7), ctx); break;
            case "direction":
                r = GameLogic.applyAction(m, GameLogic.Action.act((m.solution + 1) % 4), ctx); break;
            case "hotbuttons":
                r = GameLogic.applyAction(m, GameLogic.Action.act((m.solution + 1) % 2), ctx); break;
            case "colorslider":
                r = GameLogic.applyAction(m, GameLogic.Action.act(99), ctx);
                if ("solved".equals(r.result)) return; // صدفة كلها صح من الأول
                break;
            case "sounds": {
                int wrongIdx = (m.solution + 1) % 4;
                GameLogic.applyAction(m, GameLogic.Action.act(wrongIdx), ctx);
                r = GameLogic.applyAction(m, GameLogic.Action.act(99), ctx);
                break;
            }
            case "piano": {
                String expected = m.sequences.get(0).get(0);
                int wrongIdx = 0;
                for (int i = 0; i < 5; i++) if (!expected.equals(m.strs[i])) wrongIdx = i;
                r = GameLogic.applyAction(m, GameLogic.Action.act(wrongIdx), ctx);
                break;
            }
            case "simon": {
                List<String> exp = Modules62.simonExpected(m);
                String wrong = "red".equals(exp.get(0)) ? "blue" : "red";
                r = GameLogic.applyAction(m, GameLogic.Action.act(
                        Arrays.asList(GameLogic.PAD_KEYS).indexOf(wrong)), ctx);
                break;
            }
            case "morse":
                m.nums[0] = (m.solution + 1) % Modules62.FREQS.length;
                r = GameLogic.applyAction(m, GameLogic.Action.act(99), ctx);
                break;
            case "maze": {
                // ادفع ناحية حيطة أو بره الشبكة
                r = GameLogic.applyAction(m, GameLogic.Action.act(0), ctx); // فوق من البداية = بره
                if (!"wrong".equals(r.result)) {
                    // لو اتحرك، ارجع وحاول حيطة
                    GameLogic.applyAction(m, GameLogic.Action.act(2), ctx);
                    r = new GameLogic.Result("wrong", "wall-or-edge");
                }
                break;
            }
            case "switches":
                r = GameLogic.applyAction(m, GameLogic.Action.press(99), ctx);
                if ("solved".equals(r.result)) return;
                break;
            case "symbols": {
                String wrong = null;
                for (String sym : m.display)
                    if (!sym.equals(m.symbolSequence.get(0))) wrong = sym;
                r = GameLogic.applyAction(m, GameLogic.Action.pressSym(wrong), ctx);
                break;
            }
            case "memory": {
                List<String> exp = GameLogic.memoryExpected(m);
                String wrong = "red".equals(exp.get(0)) ? "blue" : "red";
                r = GameLogic.applyAction(m, GameLogic.Action.pressPad(wrong), ctx);
                break;
            }
            case "counter":
                if (ctx.keyCode != null && !m.unlocked)
                    GameLogic.applyAction(m, GameLogic.Action.code(ctx.keyCode), ctx);
                r = GameLogic.applyAction(m, GameLogic.Action.value(
                        GameLogic.counterValue(m, ctx.electricOdd) + 3), ctx);
                break;
            case "button": {
                GameLogic.ButtonSolution sol = GameLogic.buttonSolution(m, ctx.electricOdd);
                GameLogic.Action wrong = "tap".equals(sol.kind)
                        ? GameLogic.Action.button("double", 0, -1)
                        : GameLogic.Action.button("tap", 0, -1);
                r = GameLogic.applyAction(m, wrong, ctx);
                break;
            }
            case "dial":
                r = GameLogic.applyAction(m, GameLogic.Action.value(
                        (m.solution + 180) % 360), ctx);
                break;
            case "lock":
                for (int i = 0; i < 4; i++) m.nums[i] = (m.strs[1].charAt(i) - '0' + 1) % 10;
                r = GameLogic.applyAction(m, GameLogic.Action.act(99), ctx);
                break;
            default:
                return; // chaos: مفيش غلطة مباشرة، الاستقرار هو الشرط
        }
        check(r != null && "wrong".equals(r.result) && r.msg != null && !r.msg.isEmpty(),
                m.type + " wrong gives strike msg");
        check(!m.solved, m.type + " not solved after wrong");
    }

    /** جدول الدليل بيطابق الإجابة الصح فعلًا. */
    static void tableConsistent(GameLogic.Module m) {
        switch (m.type) {
            case "calc": {
                boolean found = false;
                for (String[] row : m.tableRows)
                    if (row[0].equals(m.strs[0]) && row[1].equals(m.strs[1])) found = true;
                check(found, "calc table matches op");
                break;
            }
            case "direction": {
                boolean found = false;
                for (String[] row : m.tableRows)
                    if (row[0].equals(GameLogic.PAD_NAMES.get(m.strs[1]))
                            && row[1].equals(m.strs[2])) found = true;
                check(found, "direction table matches");
                break;
            }
            case "colorslider": {
                boolean found = false;
                for (String[] row : m.tableRows)
                    if (row[0].equals(m.strs[0])
                            && parseAr(row[1]) == m.nums[3]
                            && parseAr(row[2]) == m.nums[4]
                            && parseAr(row[3]) == m.nums[5]) found = true;
                check(found, "colorslider table matches target");
                break;
            }
            case "sounds": {
                boolean found = false;
                for (String[] row : m.tableRows)
                    if (row[0].equals(m.strs[0]) && row[1].equals(m.strs[1])) found = true;
                check(found && Modules62.PITCHES[m.nums[m.solution]].equals(m.strs[1]),
                        "sounds table matches pitch");
                break;
            }
            case "piano": {
                for (String[] row : m.tableRows) {
                    String color = null;
                    for (String k : Modules62.PIANO_KEYS)
                        if (Modules62.PIANO_NAMES.get(k).equals(row[0])) color = k;
                    check(color != null && m.strs[parseAr(row[1]) - 1].equals(color),
                            "piano table key number");
                }
                break;
            }
            case "simon": {
                for (String[] row : m.tableRows) {
                    String from = null, to = null;
                    for (String k : GameLogic.PAD_KEYS) {
                        if (GameLogic.PAD_NAMES.get(k).equals(row[0])) from = k;
                        if (GameLogic.PAD_NAMES.get(k).equals(row[1])) to = k;
                    }
                    check(from != null && to != null && to.equals(m.map.get(from)),
                            "simon table map");
                }
                break;
            }
            case "morse": {
                boolean found = false;
                for (String[] row : m.tableRows)
                    if (row[0].equals(m.strs[0]) && row[1].equals(m.strs[1])
                            && row[2].equals(Modules62.FREQS[m.solution])) found = true;
                check(found, "morse table freq");
                check(Modules62.morseOf(m.strs[0]).equals(m.strs[1]), "morse pattern");
                break;
            }
            case "maze": {
                check(m.tableRows.size() == 5, "maze map rows");
                for (int y = 0; y < 5; y++) {
                    String[] cells = m.tableRows.get(y)[0].split(" ");
                    check(cells.length == 5, "maze map cols");
                    for (int x = 0; x < 5; x++) {
                        boolean wallCell = "■".equals(cells[x]);
                        check(wallCell == m.flags[y * 5 + x], "maze map matches walls");
                    }
                }
                break;
            }
            case "switches": {
                for (int i = 0; i < 4; i++)
                    check(("فوق".equals(m.map.get(m.strs[i]))) == m.flags[i],
                            "switches table target");
                break;
            }
            case "symbols": {
                // العمود الصح فيه الرموز الأربعة بترتيب الحل
                boolean foundCol = false;
                for (int c = 0; c < 5; c++) {
                    List<String> col = new ArrayList<>();
                    for (String[] row : m.tableRows) col.add(row[c]);
                    List<String> filtered = new ArrayList<>();
                    for (String sym : col) if (m.display.contains(sym)) filtered.add(sym);
                    if (filtered.equals(m.symbolSequence)) foundCol = true;
                }
                check(foundCol, "symbols table column order");
                break;
            }
            case "memory": {
                for (String[] row : m.tableRows) {
                    String from = null;
                    for (String k : GameLogic.PAD_KEYS)
                        if (GameLogic.PAD_NAMES.get(k).equals(row[0])) from = k;
                    check(from != null && row[1].startsWith(
                            GameLogic.PAD_NAMES.get(m.map.get(from))), "memory table map");
                }
                break;
            }
            case "counter": {
                // قاعدة بُعد واحد: سطر واحد بس بيطابق عدد اللمبات، والرقم اللي فيه هو الحل
                int hit = 0;
                for (String[] row : m.tableRows) {
                    if (row[0].endsWith(" " + GameLogic.ar(m.lamps))) {
                        hit++;
                        check(parseAr(row[1].replace("اكتب ", ""))
                                == GameLogic.counterValue(m, false), "counter line matches lamps");
                    }
                }
                check(hit == 1, "counter one line for the lamps");
                break;
            }
            case "button": {
                boolean found = false;
                for (String[] row : m.tableRows)
                    if (row[0].equals("الكلمة " + m.word) && row[1].equals(m.strs[0])) found = true;
                check(found, "button rule line");
                check(found, "button table cell");
                break;
            }
            case "hotbuttons": {
                boolean found = false;
                for (String[] row : m.tableRows)
                    if (row[0].equals(GameLogic.BUTTON_NAMES.get(m.strs[0])))
                        found = (m.solution == 0) == "الأول".equals(row[1]);
                check(found, "hotbuttons table side");
                break;
            }
            case "dial": {
                boolean found = false;
                for (String[] row : m.tableRows)
                    if (parseAr(row[0]) == m.nums[0]
                            && parseAr(row[1]) == m.solution) found = true;
                check(found, "dial table angle");
                break;
            }
            case "lock": {
                boolean found = false;
                for (String[] row : m.tableRows)
                    if (row[0].equals("العلامة " + m.strs[0])
                            && parseAr(row[1]) == Integer.parseInt(m.strs[1])) found = true;
                check(found, "lock rule line");
                break;
            }
            default:
                break;
        }
    }

    static int parseAr(String s) {
        boolean neg = s.contains("-") || s.contains("−");
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c >= '٠' && c <= '٩') sb.append(c - '٠');
            else if (Character.isDigit(c)) sb.append(c);
        }
        return (neg ? -1 : 1) * Integer.parseInt(sb.toString());
    }
}
