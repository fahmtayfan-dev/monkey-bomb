package com.zeyad.monkeybomb;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** How to play, split into cards instead of one long block of text. */
public class HowToPlayActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);

        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "إزاي تلعب"));
        LinearLayout inner = Ui.scrollBody(this, root);

        LinearLayout headline = Ui.card(this);
        headline.setBackground(Ui.cardBackground(this, Ui.CARD, Ui.RED));
        TextView line = Ui.body(this, Roles.ONE_LINE);
        line.setTextSize(21);
        line.setGravity(Gravity.CENTER);
        headline.addView(line);
        inner.addView(headline);

        inner.addView(Ui.sectionTitle(this, "الأدوار"));
        String[] order = {Roles.DEAF, Roles.MUTE, Roles.BLIND, Roles.HOUR, Roles.ELEC, Roles.KEY,
                Roles.SABOT, Roles.WITNESS};
        for (String role : order) {
            inner.addView(shortRoleCard(role));
        }
        inner.addView(Ui.muted(this, "٣ لاعبين = التلات أدوار الأولى. كل لاعب زيادة بياخد دور جديد."));

        inner.addView(textCard("إزاي تتواصلوا", Manual.COMMUNICATION, Icons.ROLE_MUTE));
        inner.addView(textCard("إزاي تكسبوا؟", Manual.HOW_TO_WIN, Icons.BOMB));

        inner.addView(Ui.sectionTitle(this, "الموديولات"));
        String[] ids = {Module.ID_WIRES, Module.ID_BUTTON, Module.ID_SWITCHES, Module.ID_SYMBOLS, Module.ID_MEMORY};
        for (int i = 0; i < ids.length; i++) {
            LinearLayout card = Ui.card(this);
            LinearLayout row = Ui.row(this);
            row.addView(Icons.glyph(this, Icons.moduleGlyph(ids[i]), 40));
            TextView name = Ui.body(this, ModuleFactory.arabicName(ids[i]));
            name.setTextSize(18);
            name.setPadding(Ui.dp(this, 10), 0, 0, 0);
            row.addView(name);
            card.addView(row);
            card.addView(Ui.rules(this, Manual.MODULE_TEXTS[i]));
            inner.addView(card);
        }

        inner.addView(Ui.sectionTitle(this, "نصائح للفريق"));
        for (String tip : Manual.TIPS) {
            TextView t = Ui.rules(this, "• " + tip);
            t.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
            inner.addView(t);
        }

        Button back = Ui.secondary(this, "رجوع");
        back.setOnClickListener(v -> finish());
        root.addView(back);

        setContentView(root);
    }

    /** One role, two lines, no jargon. */
    private LinearLayout shortRoleCard(String role) {
        LinearLayout card = Ui.card(this);
        card.setBackground(Ui.cardBackground(this, Ui.CARD, accentFor(role)));
        LinearLayout row = Ui.row(this);
        row.addView(Icons.glyph(this, glyphFor(role), 36));
        TextView head = Ui.body(this, Roles.title(role));
        head.setTextSize(18);
        head.setTextColor(accentFor(role));
        head.setPadding(Ui.dp(this, 10), 0, 0, 0);
        row.addView(head);
        card.addView(row);
        card.addView(Ui.rules(this, Roles.shortJob(role)));
        return card;
    }

    private static int accentFor(String role) {
        if (Roles.DEAF.equals(role)) {
            return Ui.BLUE;
        }
        if (Roles.MUTE.equals(role) || Roles.ELEC.equals(role)) {
            return Ui.YELLOW;
        }
        if (Roles.HOUR.equals(role) || Roles.KEY.equals(role)) {
            return Ui.GREEN;
        }
        if (Roles.SABOT.equals(role)) {
            return Ui.RED;
        }
        return Ui.MUTED;
    }

    private static String glyphFor(String role) {
        if (Roles.DEAF.equals(role)) {
            return Icons.ROLE_DEAF;
        }
        if (Roles.MUTE.equals(role) || Roles.ELEC.equals(role)) {
            return Icons.ROLE_MUTE;
        }
        if (Roles.HOUR.equals(role) || Roles.KEY.equals(role)) {
            return Icons.ROLE_HOUR;
        }
        if (Roles.SABOT.equals(role)) {
            return Icons.ROLE_SABOT;
        }
        return Icons.ROLE_BLIND;
    }

    private LinearLayout textCard(String title, String text, String glyph) {
        LinearLayout card = Ui.card(this);
        LinearLayout row = Ui.row(this);
        row.addView(Icons.glyph(this, glyph, 40));
        TextView head = Ui.body(this, title);
        head.setTextSize(19);
        head.setPadding(Ui.dp(this, 10), 0, 0, 0);
        row.addView(head);
        card.addView(row);
        card.addView(Ui.rules(this, text));
        return card;
    }

    private LinearLayout roleCard(String role, String glyph, int accent, String text) {
        LinearLayout card = Ui.card(this);
        card.setBackground(Ui.cardBackground(this, Ui.CARD, accent));
        LinearLayout row = Ui.row(this);
        row.addView(Icons.glyph(this, glyph, 44));
        TextView head = Ui.body(this, Roles.title(role));
        head.setTextSize(19);
        head.setTextColor(accent);
        head.setPadding(Ui.dp(this, 10), 0, 0, 0);
        row.addView(head);
        card.addView(row);
        card.addView(Ui.rules(this, text));
        return card;
    }
}
