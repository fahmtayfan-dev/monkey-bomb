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

        inner.addView(textCard("إيه هي Monkey Bomb؟", Manual.IDEA, Icons.BOMB));
        inner.addView(textCard("القواعد في ٤ سطور", Manual.QUICK_RULES, Icons.ROLE_DEAF));

        inner.addView(Ui.sectionTitle(this, "كل واحد دوره إيه؟"));
        inner.addView(roleCard(Roles.DEAF, Icons.ROLE_DEAF, Ui.BLUE, Manual.ROLE_DEAF_TEXT));
        inner.addView(roleCard(Roles.MUTE, Icons.ROLE_MUTE, Ui.YELLOW, Manual.ROLE_MUTE_TEXT));
        inner.addView(roleCard(Roles.BLIND, Icons.ROLE_BLIND, Ui.MUTED, Manual.ROLE_BLIND_TEXT));

        inner.addView(Ui.sectionTitle(this, "لما تكونوا من ٤ لـ٧ لاعبين"));
        inner.addView(roleCard(Roles.HOUR, Icons.ROLE_HOUR, Ui.GREEN, Roles.job(Roles.HOUR)));
        inner.addView(roleCard(Roles.ELEC, Icons.ROLE_MUTE, Ui.YELLOW_LIGHT, Roles.job(Roles.ELEC)));
        inner.addView(roleCard(Roles.KEY, Icons.ROLE_HOUR, Ui.BLUE, Roles.job(Roles.KEY)));
        inner.addView(roleCard(Roles.SABOT, Icons.ROLE_SABOT, Ui.RED, Roles.job(Roles.SABOT)));
        inner.addView(roleCard(Roles.WITNESS, Icons.ROLE_BLIND, Ui.MUTED, Roles.job(Roles.WITNESS)));
        inner.addView(Ui.muted(this, "عدد اللاعبين هو اللي بيحدد الأدوار: ٤ = الساعاتي، ٥ = الكهربجي، ٦ = صاحب المفتاح، ٧ = المخرب أو الشاهد. مفيش دور بيتكرر."));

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
