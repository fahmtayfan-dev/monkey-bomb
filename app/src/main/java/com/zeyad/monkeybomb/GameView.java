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

import java.util.List;

/**
 * Draws the game screen from the engine plus one role view.
 * Shared by the three phone game and the single phone Pass & Play game.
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
        root.addView(topBar(activity, engine, role, isHost));
        if (isHost) {
            root.addView(judgeCard(activity, engine, playerName, names));
        }
        root.addView(roleCard(activity, engine, role, spec, listener));

        if (notice != null && !notice.isEmpty()) {
            root.addView(Ui.muted(activity, notice));
        }
        if (!engine.playing()) {
            root.addView(resultCard(activity, engine, listener, canControl));
        }
        if (showHandOff) {
            Button hand = Ui.button(activity, "تسليم الجهاز", Ui.CARD, Ui.TEXT);
            hand.setOnClickListener(v -> listener.onHandOff());
            root.addView(hand);
        }
        if (engine.challenge() != null && !engine.challenge().isEmpty()
                && Challenge.roleOf(engine.challenge()).equals(role)) {
            root.addView(Ui.muted(activity, Challenge.title(engine.challenge())
                    + " — " + Challenge.detail(engine.challenge())));
        }
        if (engine.deafSilenced()) {
            root.addView(Ui.muted(activity, "من المرحلة ١٠: ممنوع أي كلام أو إشارة من أي حد. زرار «حد اتكلم» اتقفل."));
        }
        if (Roles.hasTalkButton(role) && engine.playing() && !engine.deafSilenced()) {
            Button talk = Ui.button(activity, "حد اتكلم", Ui.CARD, Ui.RED);
            talk.setOnClickListener(v -> listener.onTalk());
            root.addView(talk);
        }
        return root;
    }

    /** Victory or defeat, with the team's numbers and the replay options. */
    private static LinearLayout resultCard(Activity activity, HostEngine engine, ActionListener listener,
                                          boolean canControl) {
        boolean won = Protocol.STATUS_DEFUSED.equals(engine.status());
        LinearLayout card = Ui.card(activity);
        TextView head = Ui.title(activity, won ? "اتفكت القنبلة" : "انفجرت القنبلة");
        head.setTextColor(won ? Ui.GREEN : Ui.RED);
        card.addView(head);
        card.addView(Ui.body(activity, "المرحلة: " + engine.stage()
                + " · الصعوبة: " + engine.difficulty()
                + " · الغلطات: " + engine.strikes() + "/" + engine.maxStrikes()));
        card.addView(Ui.body(activity, won
                ? "الوقت الفاضل: " + Ui.mmss(engine.secondsLeft()) + " · الموديولات: " + engine.moduleCount()
                : "الوقت اللي كان فاضل: " + Ui.mmss(engine.secondsLeft())));

        if (!canControl) {
            card.addView(Ui.muted(activity, "استنى صاحب الروم يختار المرحلة الجاية."));
            return card;
        }
        Button next = Ui.button(activity, "المرحلة التالية", Ui.YELLOW, 0xFF101010);
        next.setOnClickListener(v -> listener.onNextStage());
        card.addView(next);

        Button again = Ui.button(activity, "نفس اللغز تاني", Ui.CARD, Ui.TEXT);
        again.setOnClickListener(v -> listener.onReplaySame());
        card.addView(again);

        Button fresh = Ui.button(activity, "لغز جديد", Ui.CARD, Ui.TEXT);
        fresh.setOnClickListener(v -> listener.onReplayNew());
        card.addView(fresh);
        return card;
    }

    public static LinearLayout topBar(Activity activity, HostEngine engine, String role, boolean isHost) {
        LinearLayout bar = new LinearLayout(activity);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        boolean words = !Roles.BLIND.equals(role) || isHost;

        TextView clock = new TextView(activity);
        clock.setId(R.id.game_clock);
        clock.setText(Ui.mmss(engine.secondsLeft()));
        clock.setTextSize(34);
        clock.setTextColor(engine.secondsLeft() <= 30 && engine.playing() ? Ui.RED : Ui.TEXT);
        clock.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        bar.addView(clock, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView info = new TextView(activity);
        info.setId(R.id.game_info);
        if (words) {
            info.setText("المرحلة " + engine.stage() + " · غلطات " + engine.strikes() + "/" + engine.maxStrikes()
                    + (engine.moduleTitle().isEmpty() ? "" : " · " + engine.moduleTitle())
                    + (engine.playing() && engine.secondsLeft() <= 30 ? " · آخر فرصة" : ""));
            info.setTextSize(15);
        } else {
            StringBuilder dots = new StringBuilder();
            for (int i = 0; i < engine.maxStrikes(); i++) {
                dots.append(i < engine.strikes() ? "● " : "○ ");
            }
            info.setText(dots.toString().trim());
            info.setTextSize(20);
        }
        info.setTextColor(engine.strikes() > 0 ? Ui.RED : Ui.MUTED);
        bar.addView(info);
        return bar;
    }

    private static LinearLayout judgeCard(Activity activity, HostEngine engine, String playerName, List<String> names) {
        LinearLayout card = Ui.card(activity);
        TextView head = Ui.body(activity, "لوحة الحكم — إنت اللي بتحكم");
        head.setTextSize(17);
        card.addView(head);
        StringBuilder roles = new StringBuilder();
        roles.append("١. ").append(playerName).append(" — ").append(Roles.title(engine.roleOfSeat(0)));
        for (int i = 0; i < names.size(); i++) {
            roles.append("\n").append(i + 2).append(". ").append(names.get(i))
                    .append(" — ").append(Roles.title(engine.roleOfSeat(i + 1)));
        }
        card.addView(Ui.muted(activity, roles.toString()));
        if (!engine.moduleTitle().isEmpty()) {
            card.addView(Ui.muted(activity, "الموديول: " + engine.moduleTitle()
                    + (engine.moduleProgress().isEmpty() ? "" : " · " + engine.moduleProgress())
                    + " · موديول " + (engine.activeIndex() + 1) + " من " + engine.moduleCount()));
        }
        if (Roles.deafMustStaySilent(engine.stage())) {
            card.addView(Ui.muted(activity, "من المرحلة ١٠: اللي مبيسمعش كمان ممنوع يتكلم ويشاور."));
        }
        return card;
    }

    private static LinearLayout roleCard(Activity activity, HostEngine engine, String role,
                                         Module.ViewSpec spec, ActionListener listener) {
        LinearLayout card = Ui.card(activity);
        if (role == null || role.isEmpty()) {
            card.addView(Ui.body(activity, "بنجهز دورك…"));
            return card;
        }
        TextView head = Ui.title(activity, Roles.title(role));
        head.setTextSize(20);
        card.addView(head);
        card.addView(Ui.muted(activity, Roles.job(role)));

        if (spec == null) {
            card.addView(Ui.muted(activity, "بنجهز الموديول…"));
            return card;
        }
        if (spec.headline != null && !spec.headline.isEmpty()) {
            TextView h = Ui.body(activity, spec.headline);
            h.setTextSize(17);
            card.addView(h);
        }
        if (!spec.chips.isEmpty()) {
            card.addView(chipsRow(activity, spec, engine.reverseView() && Roles.seesColors(role)));
        }
        if (engine.infoHidden()) {
            card.addView(Ui.muted(activity, "المعلومات اتخفت مؤقتاً…"));
        } else {
            int limit = spec.lines.size();
            if (Challenge.MUTE_ONE_RULE.equals(engine.challenge()) && Roles.hasTalkButton(role)) {
                limit = Math.min(1, limit);
            }
            for (int i = 0; i < limit; i++) {
                TextView v = Ui.body(activity, spec.lines.get(i));
                v.setTextSize(16);
                card.addView(v);
            }
        }
        if (spec.controls > 0) {
            card.addView(controlsRow(activity, spec, listener, engine.controlsLocked()));
        }
        return card;
    }

    private static LinearLayout chipsRow(Activity activity, Module.ViewSpec spec, boolean reversed) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, Ui.dp(activity, 14), 0, Ui.dp(activity, 6));
        java.util.List<Module.Chip> chips = new java.util.ArrayList<>(spec.chips);
        if (reversed) {
            java.util.Collections.reverse(chips);
        }
        for (Module.Chip chip : chips) {
            LinearLayout column = new LinearLayout(activity);
            column.setOrientation(LinearLayout.VERTICAL);
            column.setGravity(Gravity.CENTER);

            View bar = new View(activity);
            GradientDrawable shape = new GradientDrawable();
            shape.setColor(chip.color);
            shape.setCornerRadius(Ui.dp(activity, 10));
            bar.setBackground(shape);
            LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                    Ui.dp(activity, 42), Ui.dp(activity, 140));
            barLp.setMargins(Ui.dp(activity, 4), 0, Ui.dp(activity, 4), 0);
            column.addView(bar, barLp);

            String label = chip.glyph != null && !chip.glyph.isEmpty() ? chip.glyph : chip.label;
            boolean colorBlind = new Settings(activity).colorBlind();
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
                column.addView(t);
            }
            row.addView(column);
        }
        return row;
    }

    /** A shape per colour, so colour-blind players can read the chips. */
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

    private static LinearLayout controlsRow(Activity activity, Module.ViewSpec spec, ActionListener listener, boolean locked) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, Ui.dp(activity, 16), 0, Ui.dp(activity, 8));

        if (Module.KIND_HOLD.equals(spec.controlKind)) {
            View pad = new View(activity);
            pad.setBackground(Ui.rounded(activity, 0xFF4A4A4A, 26));
            pad.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(activity, 200), Ui.dp(activity, 200)));
            final long[] startedAt = {0};
            if (locked) {
                pad.setAlpha(0.35f);
                row.addView(pad);
                return row;
            }
            pad.setOnTouchListener((v, event) -> {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    startedAt[0] = System.currentTimeMillis();
                    v.setAlpha(0.75f);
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
            shape.setColor(on ? 0xFF6E6E6E : 0xFF2C2C2C);
            shape.setCornerRadius(Ui.dp(activity, 14));
            cell.setBackground(shape);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    Ui.dp(activity, 56), Ui.dp(activity, 116));
            lp.setMargins(Ui.dp(activity, 6), 0, Ui.dp(activity, 6), 0);
            cell.setLayoutParams(lp);

            if (Module.KIND_TOGGLE.equals(spec.controlKind)) {
                View lamp = new View(activity);
                GradientDrawable dot = new GradientDrawable();
                dot.setShape(GradientDrawable.OVAL);
                dot.setColor(on ? 0xFFF5F5F5 : 0xFF151515);
                lamp.setBackground(dot);
                cell.addView(lamp, new LinearLayout.LayoutParams(Ui.dp(activity, 24), Ui.dp(activity, 24)));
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
}
