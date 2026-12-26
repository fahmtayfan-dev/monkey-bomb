package com.zeyad.monkeybomb;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** The manual as a book: a page at a time, an index, and a page number. */
public class ManualActivity extends Activity {

    private List<Handbook.Page> pages;
    private int index;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);
        pages = Handbook.pages();
        index = Math.max(0, Math.min(pages.size() - 1, getIntent().getIntExtra("page", 0)));
        render();
    }

    private void render() {
        LinearLayout root = Ui.screen(this);

        LinearLayout top = Ui.row(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(Ui.pill(this, "الدليل", Ui.CARD2, Ui.YELLOW));
        TextView count = Ui.muted(this, "صفحة " + (index + 1) + " من " + pages.size());
        count.setTextSize(12);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        clp.setMarginStart(Ui.dp(this, 10));
        top.addView(count, clp);
        root.addView(top);

        Handbook.Page page = pages.get(index);
        LinearLayout book = Ui.card(this);
        book.setBackground(Ui.cardBackground(this, Ui.CARD, Ui.BORDER));
        book.setPadding(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 14));

        TextView title = Ui.body(this, page.title);
        title.setTextSize(23);
        title.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD));
        book.addView(title);
        if (!page.lead.isEmpty()) {
            TextView lead = Ui.muted(this, page.lead);
            lead.setTextSize(13);
            lead.setLineSpacing(Ui.dp(this, 3), 1f);
            lead.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 10));
            book.addView(lead);
        }
        for (int i = 0; i < page.lines.size(); i++) {
            String line = page.lines.get(i);
            LinearLayout row = Ui.row(this);
            row.setPadding(0, Ui.dp(this, 7), 0, Ui.dp(this, 7));
            TextView n = new TextView(this);
            n.setText(String.valueOf(i + 1));
            n.setTextSize(13);
            n.setTextColor(0xFF101010);
            n.setGravity(Gravity.CENTER);
            n.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD));
            n.setBackground(Ui.rounded(this, Ui.YELLOW, 9));
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(Ui.dp(this, 26), Ui.dp(this, 26));
            nlp.setMarginEnd(Ui.dp(this, 10));
            row.addView(n, nlp);

            TextView text = Ui.rules(this, line);
            text.setTextSize(16);
            text.setLineSpacing(Ui.dp(this, 3), 1f);
            row.addView(text, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            book.addView(row);
        }
        root.addView(book);

        LinearLayout nav = Ui.row(this);
        Button prev = Ui.button(this, "السابق", Ui.CARD2, Ui.TEXT);
        prev.setEnabled(index > 0);
        prev.setOnClickListener(v -> {
            if (index > 0) {
                index--;
                render();
            }
        });
        nav.addView(prev, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button next = Ui.button(this, index == pages.size() - 1 ? "اقفل" : "التالي",
                Ui.YELLOW, 0xFF101010);
        next.setOnClickListener(v -> {
            if (index < pages.size() - 1) {
                index++;
                render();
            } else {
                finish();
            }
        });
        nav.addView(next, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(nav);

        LinearLayout indexRow = new LinearLayout(this);
        indexRow.setOrientation(LinearLayout.HORIZONTAL);
        indexRow.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        indexRow.setPadding(0, Ui.dp(this, 10), 0, 0);
        for (int i = 0; i < pages.size(); i++) {
            final int target = i;
            TextView chip = Ui.pill(this, String.valueOf(i + 1),
                    i == index ? Ui.YELLOW : Ui.CARD2, i == index ? 0xFF101010 : Ui.MUTED);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Ui.dp(this, 6));
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> {
                index = target;
                render();
            });
            indexRow.addView(chip);
        }
        android.widget.HorizontalScrollView scroll = new android.widget.HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.addView(indexRow);
        root.addView(scroll);

        setContentView(root);
    }
}
