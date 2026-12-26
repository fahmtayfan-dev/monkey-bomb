package com.zeyad.monkeybomb;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** The "how to play" screen, word for word as the roles and rules were agreed. */
public class HowToPlayActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);

        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "إزاي تلعب"));

        ScrollView scroll = new ScrollView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        scroll.setLayoutParams(lp);

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        TextView text = Ui.body(this, Manual.HOW_TO_PLAY);
        text.setTextIsSelectable(true);
        inner.addView(text);
        scroll.addView(inner);
        root.addView(scroll);

        Button back = Ui.button(this, "رجوع", Ui.CARD, Ui.TEXT);
        back.setOnClickListener(v -> finish());
        root.addView(back);

        setContentView(root);
    }
}
