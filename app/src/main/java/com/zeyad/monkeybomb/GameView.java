package com.zeyad.monkeybomb;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The game screen: the clock is the hero, then the module, then the role's own
 * card, then the execution buttons. Shared by the three phone game and Pass & Play.
 */
public final class GameView {

    public interface ActionListener {
        void onTap(int index);

        void onHold(long durationMs);

        void onToggle(int index, boolean value);

        void onTalk();

        void onNextStage();

        void onHandOff();

        void onReplaySame();

        void onReplayNew();
    }

    private GameView() {
    }

    public static LinearLayout build(Activity activity, HostEngine engine, String role,
                                     Module.ViewSpec spec, boolean isHost, String notice,
                                     String playerName, List<String> names,
                                     boolean showHandOff, boolean canControl, ActionListener listener) {
        LinearLayout root = Ui.screen(activity);
        root.addView(topBar(activity, engine));
        root.addView(clockBlock(activity, engine));

        LinearLayout body = Ui.scrollBody(activity, root);

        if (isHost) {
            body.addView(judgeCard(activity, engine, playerName, names));
        }

        if (!engine.playing()) {
            body.addView(resultCard(activity, engine, listener, canControl, names));
            fadeIn(activity, body);
        } else {
            View module = moduleCard(activity, engine, spec);
            body.addView(module);
            body.addView(roleCard(activity, engine, role, spec, listener));
            fadeIn(activity, module);
        }

        if (notice != null && !notice.isEmpty()) {
            TextView n = Ui.muted(activity, notice);
            n.setGravity(Gravity.CENTER);
            root.addView(n);
        }

        if (showHandOff && engine.playing()) {
            Button hand = Ui.primary(activity, "خلصت دوري");
            hand.setOnClickListener(v -> listener.onHandOff());
            root.addView(hand);
        }

        if (Roles.hasTalkButton(role) && engine.playing() && !engine.deafSilenced()) {
            Button talk = Ui.small(activity, "حد اتكلم", Ui.CARD2, Ui.RED);
            talk.setOnClickListener(v -> listener.onTalk());
            root.addView(talk);
        }
        if (engine.deafSilenced() && engine.playing()) {
            TextView lock = Ui.muted(activity, "من المرحلة ١٠: ممنوع أي كلام أو إشارة. زرار «حد اتكلم» اتقفل.");
            lock.setGravity(Gravity.CENTER);
            root.addView(lock);
        }
        return root;
    }

    // ------------------------------------------------------------ top bar and clock

    private static LinearLayout topBar(Activity activity, HostEngine engine) {
        LinearLayout bar = Ui.row(activity);
        TextView stage = Ui.muted(activity, "المرحلة " + engine.stage()
                + " · الصعوبة " + engine.difficulty()
                + " · موديول " + (engine.activeIndex() + 1) + "/" + Math.max(1, engine.moduleCount()));
        bar.addView(stage, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        StrikeView strikes = new StrikeView(activity);
        strikes.set(engine.strikes(), engine.maxStrikes());
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(Ui.dp(activity, 120), Ui.dp(activity, 30));
        strikes.setLayoutParams(slp);
        bar.addView(strikes);
        return bar;
    }

    private static LinearLayout clockBlock(Activity activity, HostEngine engine) {
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(0, Ui.dp(activity, 10), 0, Ui.dp(activity, 4));

        ClockView clock = new ClockView(activity);
        clock.setId(R.id.game_clock);
        clock.set(engine.secondsLeft(), engine.totalSeconds(), engine.playing());
        box.addView(clock, new LinearLayout.LayoutParams(Ui.dp(activity, 156), Ui.dp(activity, 156)));

        TextView under = Ui.muted(activity, engine.playing()
                ? (engine.secondsLeft() <= 30 ? "آخر فرصة — استعجلوا" : "الوقت الباقي")
                : (Protocol.STATUS_DEFUSED.equals(engine.status()) ? "اتفكت" : "انفجرت"));
        under.setGravity(Gravity.CENTER);
        under.setTextColor(engine.secondsLeft() <= 30 && engine.playing() ? Ui.RED : Ui.MUTED);
        box.addView(under);
        return box;
    }

    private static LinearLayout moduleCard(Activity activity, HostEngine engine, Module.ViewSpec spec) {
        LinearLayout card = Ui.card(activity);
        LinearLayout row = Ui.row(activity);

        Module module = engine.activeModule();
        String glyph = module == null ? Icons.BOMB : Icons.moduleGlyph(module.id());
        row.addView(Icons.glyph(activity, glyph, 40));

        LinearLayout text = new LinearLayout(activity);
        text.setOrientation(LinearLayout.VERTICAL);
        text.setPadding(Ui.dp(activity, 10), 0, 0, 0);
        TextView title = Ui.body(activity, engine.moduleTitle().isEmpty() ? "بنجهز الموديول" : engine.moduleTitle());
        title.setTextSize(19);
        title.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        text.addView(title);
        if (!engine.moduleProgress().isEmpty()) {
            text.addView(Ui.muted(activity, engine.moduleProgress()));
        }
        row.addView(text, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(row);
        return card;
    }

    private static LinearLayout judgeCard(Activity activity, HostEngine engine, String playerName, List<String> names) {
        LinearLayout card = Ui.card(activity);
        TextView head = Ui.body(activity, "لوحة الحكم — إنت اللي بتحكم");
        head.setTextSize(16);
        head.setTextColor(Ui.YELLOW);
        card.addView(head);
        StringBuilder roles = new StringBuilder();
        roles.append("١. ").append(playerName).append(" — ").append(Roles.title(engine.roleOfSeat(0)));
        for (int i = 0; i < names.size(); i++) {
            roles.append("\n").append(i + 2).append(". ").append(names.get(i))
                    .append(" — ").append(Roles.title(engine.roleOfSeat(i + 1)));
        }
        card.addView(Ui.muted(activity, roles.toString()));
        if (engine.challenge() != null && !engine.challenge().isEmpty()) {
            card.addView(Ui.muted(activity, Challenge.title(engine.challenge())));
        }
        return card;
    }

    // ------------------------------------------------------------ role card

    private static int roleAccent(String role) {
        if (Roles.DEAF.equals(role)) {
            return Ui.BLUE;
        }
        if (Roles.MUTE.equals(role)) {
            return Ui.YELLOW;
        }
        return Ui.MUTED;
    }

    private static LinearLayout roleCard(Activity activity, HostEngine engine, String role,
                                         Module.ViewSpec spec, ActionListener listener) {
        LinearLayout card = Ui.card(activity);
        if (role == null || role.isEmpty()) {
            card.addView(Ui.body(activity, "بنجهز دورك…"));
            return card;
        }
        int accent = roleAccent(role);
        card.setBackground(Ui.cardBackground(activity, Ui.CARD, accent));

        LinearLayout head = Ui.row(activity);
        head.addView(Icons.glyph(activity, roleGlyph(role), 36));
        TextView name = Ui.body(activity, Roles.title(role));
        name.setTextSize(19);
        name.setTextColor(accent);
        name.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        name.setPadding(Ui.dp(activity, 10), 0, 0, 0);
        head.addView(name);
        card.addView(head);

        TextView job = Ui.rules(activity, Roles.job(role));
        job.setTextColor(Ui.TEXT);
        card.addView(job);

        if (engine.challenge() != null && !engine.challenge().isEmpty()
                && Challenge.roleOf(engine.challenge()).equals(role)) {
            card.addView(Ui.muted(activity, Challenge.title(engine.challenge())
                    + " — " + Challenge.detail(engine.challenge())));
        }

        if (spec == null) {
            card.addView(Ui.muted(activity, "بنجهز الموديول…"));
            return card;
        }

        Module module = engine.activeModule();
        String moduleId = module == null ? Module.ID_WIRES : module.id();

        if (Roles.seesColors(role)) {
            // the deaf player sees the bomb itself, but never touches it
            card.addView(ModuleViews.panel(activity,
                    ModuleViews.create(activity, moduleId, spec, false, false, noop())));
            if (!spec.lines.isEmpty()) {
                for (String line : spec.lines) {
                    card.addView(Ui.rules(activity, line));
                }
            }
        } else if (Roles.canTouch(role)) {
            // the blind player only gets grey controls, no colours and no words
            View controls = ModuleViews.create(activity, moduleId, spec, true, true, handler(listener));
            card.addView(ModuleViews.panel(activity, controls));
            int result = engine.lastResult();
            if (result != Module.IGNORED) {
                ModuleViews.flash(controls, result == Module.CORRECT);
                if (result == Module.WRONG && !new Settings(activity).reduceMotion()) {
                    controls.performHapticFeedback(android.view.HapticFeedbackConstants.REJECT);
                }
            }
        } else {
            int limit = spec.lines.size();
            if (Challenge.MUTE_ONE_RULE.equals(engine.challenge())) {
                limit = Math.min(1, limit);
            }
            for (int i = 0; i < limit; i++) {
                card.addView(Ui.rules(activity, spec.lines.get(i)));
            }
            if (!spec.chips.isEmpty()) {
                card.addView(chipsRow(activity, spec, engine.reverseView()));
            }
        }
        return card;
    }

    /** A short fade so a new module or a result does not just appear. */
    private static void fadeIn(Activity activity, View view) {
        if (new Settings(activity).reduceMotion()) {
            return;
        }
        view.setAlpha(0f);
        view.animate().alpha(1f).setDuration(220).start();
    }

    private static ModuleViews.Handler noop() {
        return new ModuleViews.Handler() {
            @Override
            public void onTap(int index) {
            }

            @Override
            public void onHold(long durationMs) {
            }

            @Override
            public void onToggle(int index, boolean value) {
            }
        };
    }

    private static ModuleViews.Handler handler(final ActionListener listener) {
        return new ModuleViews.Handler() {
            @Override
            public void onTap(int index) {
                listener.onTap(index);
            }

            @Override
            public void onHold(long durationMs) {
                listener.onHold(durationMs);
            }

            @Override
            public void onToggle(int index, boolean value) {
                listener.onToggle(index, value);
            }
        };
    }

    private static String roleGlyph(String role) {
        if (Roles.DEAF.equals(role)) {
            return Icons.ROLE_DEAF;
        }
        if (Roles.MUTE.equals(role)) {
            return Icons.ROLE_MUTE;
        }
        return Icons.ROLE_BLIND;
    }

    private static LinearLayout chipsRow(Activity activity, Module.ViewSpec spec, boolean reversed) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.setPadding(0, Ui.dp(activity, 14), 0, Ui.dp(activity, 8));

        List<Module.Chip> chips = new ArrayList<>(spec.chips);
        if (reversed) {
            Collections.reverse(chips);
        }
        boolean colorBlind = new Settings(activity).colorBlind();
        for (Module.Chip chip : chips) {
            LinearLayout column = new LinearLayout(activity);
            column.setOrientation(LinearLayout.VERTICAL);
            column.setGravity(Gravity.CENTER);

            View bar = new View(activity);
            GradientDrawable shape = new GradientDrawable();
            shape.setColor(chip.color);
            shape.setCornerRadius(Ui.dp(activity, 9));
            shape.setStroke(Ui.dp(activity, 1), Ui.mix(chip.color, 0xFFFFFFFF, 0.25f));
            bar.setBackground(shape);
            LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                    Ui.dp(activity, 42), Ui.dp(activity, 118));
            barLp.setMargins(Ui.dp(activity, 4), 0, Ui.dp(activity, 4), 0);
            column.addView(bar, barLp);

            String label = chip.glyph != null && !chip.glyph.isEmpty() ? chip.glyph : chip.label;
            if (colorBlind && (chip.glyph == null || chip.glyph.isEmpty())) {
                String glyphShape = shapeFor(chip.color);
                label = label == null || label.isEmpty() ? glyphShape : label + " " + glyphShape;
            }
            if (label != null && !label.isEmpty()) {
                TextView t = new TextView(activity);
                t.setText(label);
                t.setTextSize(chip.glyph != null && !chip.glyph.isEmpty() ? 30 : 13);
                t.setTextColor(Ui.TEXT);
                t.setGravity(Gravity.CENTER);
                t.setPadding(0, Ui.dp(activity, 4), 0, 0);
                column.addView(t);
            }
            row.addView(column);
        }
        return row;
    }

    private static String shapeFor(int color) {
        switch (color) {
            case 0xFFE03131:
                return "▲";
            case 0xFF2F6FED:
                return "●";
            case 0xFFFFC400:
                return "■";
            case 0xFF4ADE80:
                return "✚";
            default:
                return "◆";
        }
    }

    private static LinearLayout controlsRow(Activity activity, Module.ViewSpec spec,
                                            ActionListener listener, boolean locked) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.setPadding(0, Ui.dp(activity, 14), 0, Ui.dp(activity, 6));

        if (Module.KIND_HOLD.equals(spec.controlKind)) {
            View pad = new View(activity);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(locked ? 0xFF232A33 : 0xFF333C46);
            bg.setCornerRadius(Ui.dp(activity, 26));
            bg.setStroke(Ui.dp(activity, 2), locked ? Ui.BORDER : Ui.YELLOW);
            pad.setBackground(bg);
            pad.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(activity, 190), Ui.dp(activity, 190)));
            if (locked) {
                row.addView(pad);
                return row;
            }
            final long[] startedAt = {0};
            pad.setOnTouchListener((v, event) -> {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    startedAt[0] = System.currentTimeMillis();
                    v.setAlpha(0.7f);
                    return true;
                }
                if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                    v.setAlpha(1f);
                    long held = System.currentTimeMillis() - startedAt[0];
                    if (held >= 500) {
                        listener.onHold(held);
                    } else {
                        listener.onTap(0);
                    }
                    return true;
                }
                return false;
            });
            row.addView(pad);
            return row;
        }

        for (int i = 0; i < spec.controls; i++) {
            final int index = i;
            boolean on = spec.states != null && i < spec.states.length && spec.states[i];
            LinearLayout cell = new LinearLayout(activity);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            GradientDrawable shape = new GradientDrawable();
            shape.setColor(on ? 0xFF2E3945 : 0xFF1B2129);
            shape.setCornerRadius(Ui.dp(activity, 14));
            shape.setStroke(Ui.dp(activity, on ? 2 : 1), on ? Ui.YELLOW : Ui.BORDER);
            cell.setBackground(shape);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    Ui.dp(activity, 62), Ui.dp(activity, 116));
            lp.setMargins(Ui.dp(activity, 6), 0, Ui.dp(activity, 6), 0);
            cell.setLayoutParams(lp);

            if (Module.KIND_TOGGLE.equals(spec.controlKind)) {
                View lamp = new View(activity);
                GradientDrawable dot = new GradientDrawable();
                dot.setShape(GradientDrawable.OVAL);
                dot.setColor(on ? Ui.YELLOW : 0xFF0F1317);
                lamp.setBackground(dot);
                cell.addView(lamp, new LinearLayout.LayoutParams(Ui.dp(activity, 22), Ui.dp(activity, 22)));
            }

            if (locked) {
                cell.setAlpha(0.35f);
            } else {
                cell.setOnClickListener(v -> {
                    if (Module.KIND_TOGGLE.equals(spec.controlKind)) {
                        listener.onToggle(index, !on);
                    } else {
                        listener.onTap(index);
                    }
                });
            }
            row.addView(cell);
        }
        return row;
    }

    // ------------------------------------------------------------ result

    private static LinearLayout resultCard(Activity activity, HostEngine engine,
                                           ActionListener listener, boolean canControl, List<String> names) {
        boolean won = Protocol.STATUS_DEFUSED.equals(engine.status());
        int accent = won ? Ui.GREEN : Ui.RED;

        LinearLayout card = Ui.card(activity);
        card.setBackground(Ui.cardBackground(activity, Ui.CARD, accent));

        LinearLayout art = new LinearLayout(activity);
        art.setGravity(Gravity.CENTER);
        art.addView(Icons.glyph(activity, won ? Icons.BOMB : Icons.EXPLODED, 130));
        card.addView(art);

        TextView head = new TextView(activity);
        head.setText(won ? "نجحتوا! القنبلة اتفكّت" : "انفجرت! المرة الجاية هتظبط");
        head.setTextSize(25);
        head.setTextColor(accent);
        head.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        head.setGravity(Gravity.CENTER);
        card.addView(head);

        String why;
        if (won) {
            why = "الوقت الفاضل " + Ui.mmss(engine.secondsLeft());
        } else if (engine.secondsLeft() <= 0) {
            why = "الوقت خلص";
        } else {
            why = "الأخطاء اكتملت";
        }
        TextView reason = Ui.body(activity, why);
        reason.setGravity(Gravity.CENTER);
        reason.setTextColor(Ui.MUTED);
        card.addView(reason);

        LinearLayout numbers = Ui.row(activity);
        numbers.addView(stat(activity, String.valueOf(engine.stage()), "المرحلة"));
        numbers.addView(stat(activity, engine.strikes() + "/" + engine.maxStrikes(), "الأخطاء"));
        numbers.addView(stat(activity, Ui.mmss(engine.secondsLeft()), "فاضل"));
        card.addView(numbers);

        if (!names.isEmpty()) {
            StringBuilder who = new StringBuilder("الفريق: ");
            for (int i = 0; i < names.size(); i++) {
                who.append(names.get(i));
                if (i < names.size() - 1) {
                    who.append(" · ");
                }
            }
            TextView team = Ui.muted(activity, who.toString());
            team.setGravity(Gravity.CENTER);
            card.addView(team);
        }

        if (!canControl) {
            card.addView(Ui.muted(activity, "استنى صاحب الروم يختار المرحلة الجاية."));
            return card;
        }

        Button next = Ui.primary(activity, won ? "المرحلة التالية" : "حاول تاني");
        next.setOnClickListener(v -> listener.onNextStage());
        card.addView(next);

        Button again = Ui.secondary(activity, "نفس اللغز تاني");
        again.setOnClickListener(v -> listener.onReplaySame());
        card.addView(again);

        Button fresh = Ui.secondary(activity, "لغز جديد");
        fresh.setOnClickListener(v -> listener.onReplayNew());
        card.addView(fresh);
        return card;
    }

    private static View stat(Activity activity, String value, String label) {
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(Ui.bigNumber(activity, value, Ui.TEXT));
        box.addView(Ui.muted(activity, label));
        return box;
    }

    private static ModuleViews.Handler noop() {
        return new ModuleViews.Handler() {
            @Override
            public void onTap(int index) {
            }

            @Override
            public void onHold(long durationMs) {
            }

            @Override
            public void onToggle(int index, boolean value) {
            }
        };
    }

    private static ModuleViews.Handler handler(final ActionListener listener) {
        return new ModuleViews.Handler() {
            @Override
            public void onTap(int index) {
                listener.onTap(index);
            }

            @Override
            public void onHold(long durationMs) {
                listener.onHold(durationMs);
            }

            @Override
            public void onToggle(int index, boolean value) {
                listener.onToggle(index, value);
            }
        };
    }

    private static String roleGlyph(String role) {
        if (Roles.DEAF.equals(role)) {
            return Icons.ROLE_DEAF;
        }
        if (Roles.MUTE.equals(role)) {
            return Icons.ROLE_MUTE;
        }
        return Icons.ROLE_BLIND;
    }

    private static LinearLayout chipsRow(Activity activity, Module.ViewSpec spec, boolean reversed) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.setPadding(0, Ui.dp(activity, 14), 0, Ui.dp(activity, 8));

        List<Module.Chip> chips = new ArrayList<>(spec.chips);
        if (reversed) {
            Collections.reverse(chips);
        }
        boolean colorBlind = new Settings(activity).colorBlind();
        for (Module.Chip chip : chips) {
            LinearLayout column = new LinearLayout(activity);
            column.setOrientation(LinearLayout.VERTICAL);
            column.setGravity(Gravity.CENTER);

            View bar = new View(activity);
            GradientDrawable shape = new GradientDrawable();
            shape.setColor(chip.color);
            shape.setCornerRadius(Ui.dp(activity, 9));
            shape.setStroke(Ui.dp(activity, 1), Ui.mix(chip.color, 0xFFFFFFFF, 0.25f));
            bar.setBackground(shape);
            LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                    Ui.dp(activity, 42), Ui.dp(activity, 118));
            barLp.setMargins(Ui.dp(activity, 4), 0, Ui.dp(activity, 4), 0);
            column.addView(bar, barLp);

            String label = chip.glyph != null && !chip.glyph.isEmpty() ? chip.glyph : chip.label;
            if (colorBlind && (chip.glyph == null || chip.glyph.isEmpty())) {
                String glyphShape = shapeFor(chip.color);
                label = label == null || label.isEmpty() ? glyphShape : label + " " + glyphShape;
            }
            if (label != null && !label.isEmpty()) {
                TextView t = new TextView(activity);
                t.setText(label);
                t.setTextSize(chip.glyph != null && !chip.glyph.isEmpty() ? 30 : 13);
                t.setTextColor(Ui.TEXT);
                t.setGravity(Gravity.CENTER);
                t.setPadding(0, Ui.dp(activity, 4), 0, 0);
                column.addView(t);
            }
            row.addView(column);
        }
        return row;
    }

    private static String shapeFor(int color) {
        switch (color) {
            case 0xFFE03131:
                return "▲";
            case 0xFF2F6FED:
                return "●";
            case 0xFFFFC400:
                return "■";
            case 0xFF4ADE80:
                return "✚";
            default:
                return "◆";
        }
    }

    private static LinearLayout controlsRow(Activity activity, Module.ViewSpec spec,
                                            ActionListener listener, boolean locked) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.setPadding(0, Ui.dp(activity, 14), 0, Ui.dp(activity, 6));

        if (Module.KIND_HOLD.equals(spec.controlKind)) {
            View pad = new View(activity);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(locked ? 0xFF232A33 : 0xFF333C46);
            bg.setCornerRadius(Ui.dp(activity, 26));
            bg.setStroke(Ui.dp(activity, 2), locked ? Ui.BORDER : Ui.YELLOW);
            pad.setBackground(bg);
            pad.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(activity, 190), Ui.dp(activity, 190)));
            if (locked) {
                row.addView(pad);
                return row;
            }
            final long[] startedAt = {0};
            pad.setOnTouchListener((v, event) -> {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    startedAt[0] = System.currentTimeMillis();
                    v.setAlpha(0.7f);
                    return true;
                }
                if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                    v.setAlpha(1f);
                    long held = System.currentTimeMillis() - startedAt[0];
                    if (held >= 500) {
                        listener.onHold(held);
                    } else {
                        listener.onTap(0);
                    }
                    return true;
                }
                return false;
            });
            row.addView(pad);
            return row;
        }

        for (int i = 0; i < spec.controls; i++) {
            final int index = i;
            boolean on = spec.states != null && i < spec.states.length && spec.states[i];
            LinearLayout cell = new LinearLayout(activity);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            GradientDrawable shape = new GradientDrawable();
            shape.setColor(on ? 0xFF2E3945 : 0xFF1B2129);
            shape.setCornerRadius(Ui.dp(activity, 14));
            shape.setStroke(Ui.dp(activity, on ? 2 : 1), on ? Ui.YELLOW : Ui.BORDER);
            cell.setBackground(shape);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    Ui.dp(activity, 62), Ui.dp(activity, 116));
            lp.setMargins(Ui.dp(activity, 6), 0, Ui.dp(activity, 6), 0);
            cell.setLayoutParams(lp);

            if (Module.KIND_TOGGLE.equals(spec.controlKind)) {
                View lamp = new View(activity);
                GradientDrawable dot = new GradientDrawable();
                dot.setShape(GradientDrawable.OVAL);
                dot.setColor(on ? Ui.YELLOW : 0xFF0F1317);
                lamp.setBackground(dot);
                cell.addView(lamp, new LinearLayout.LayoutParams(Ui.dp(activity, 22), Ui.dp(activity, 22)));
            }

            if (locked) {
                cell.setAlpha(0.35f);
            } else {
                cell.setOnClickListener(v -> {
                    if (Module.KIND_TOGGLE.equals(spec.controlKind)) {
                        listener.onToggle(index, !on);
                    } else {
                        listener.onTap(index);
                    }
                });
            }
            row.addView(cell);
        }
        return row;
    }

    // ------------------------------------------------------------ result

    private static LinearLayout resultCard(Activity activity, HostEngine engine,
                                           ActionListener listener, boolean canControl, List<String> names) {
        boolean won = Protocol.STATUS_DEFUSED.equals(engine.status());
        LinearLayout card = Ui.card(activity);
        card.setBackground(Ui.cardBackground(activity, Ui.CARD, won ? Ui.GREEN : Ui.RED));

        LinearLayout art = new LinearLayout(activity);
        art.setGravity(Gravity.CENTER);
        art.addView(Icons.glyph(activity, won ? Icons.BOMB : Icons.EXPLODED, 110));
        card.addView(art);

        TextView head = new TextView(activity);
        head.setText(won ? "نجحتوا! القنبلة اتفكّت" : "انفجرت! المرة الجاية هتظبط");
        head.setTextSize(24);
        head.setTextColor(won ? Ui.GREEN : Ui.RED);
        head.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        head.setGravity(Gravity.CENTER);
        card.addView(head);

        TextView reason = Ui.muted(activity, won
                ? "وقت فاضل: " + Ui.mmss(engine.secondsLeft()) + " · أخطاء: " + engine.strikes() + "/" + engine.maxStrikes()
                : (engine.secondsLeft() <= 0 ? "الوقت خلص" : "الأخطاء اكتملت")
                + " · أخطاء: " + engine.strikes() + "/" + engine.maxStrikes());
        reason.setGravity(Gravity.CENTER);
        card.addView(reason);

        if (!names.isEmpty()) {
            StringBuilder who = new StringBuilder("الفريق: ");
            for (int i = 0; i < names.size(); i++) {
                who.append(names.get(i));
                if (i < names.size() - 1) {
                    who.append(" · ");
                }
            }
            TextView team = Ui.muted(activity, who.toString());
            team.setGravity(Gravity.CENTER);
            card.addView(team);
        }

        if (!canControl) {
            card.addView(Ui.muted(activity, "استنى صاحب الروم يختار المرحلة الجاية."));
            return card;
        }

        Button next = Ui.primary(activity, "المرحلة التالية");
        next.setOnClickListener(v -> listener.onNextStage());
        card.addView(next);

        Button again = Ui.secondary(activity, "نفس اللغز تاني");
        again.setOnClickListener(v -> listener.onReplaySame());
        card.addView(again);

        Button fresh = Ui.secondary(activity, "لغز جديد");
        fresh.setOnClickListener(v -> listener.onReplayNew());
        card.addView(fresh);
        return card;
    }
}
