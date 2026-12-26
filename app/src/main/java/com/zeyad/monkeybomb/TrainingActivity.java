package com.zeyad.monkeybomb;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Random;

/** Training: one module at a time, every role's information on screen, no clock and no strikes. */
public class TrainingActivity extends Activity {

    private final Random random = new Random();
    private String moduleId;
    private Module module;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);
        moduleId = getIntent().getStringExtra("module");
        if (moduleId == null) {
            showPicker();
        } else {
            showModule();
        }
    }

    private void showPicker() {
        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "التدريب"));
        root.addView(Ui.muted(this, "اختار موديول، وهتشوف معلومات التلات أدوار مع بعض من غير وقت ومن غير غلطات."));
        for (final String id : ModuleFactory.ALL) {
            Button b = Ui.button(this, ModuleFactory.arabicName(id), Ui.CARD, Ui.TEXT);
            b.setOnClickListener(v -> {
                moduleId = id;
                showModule();
            });
            root.addView(b);
        }
        Button back = Ui.button(this, "رجوع", 0xFF000000, Ui.RED);
        back.setOnClickListener(v -> finish());
        root.addView(back);
        setContentView(root);
    }

    private void showModule() {
        module = ModuleFactory.create(moduleId);
        module.generate(random, 2);

        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "تدريب: " + module.title()));

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(inner);
        root.addView(scroll);

        inner.addView(section("اللي مبيسمعش بيشوف", module.deafView()));
        inner.addView(section("اللي مبيتكلمش معاه الدليل", module.muteView()));

        LinearLayout blind = Ui.card(this);
        TextView h = Ui.body(this, "الأعمى بينفذ");
        h.setTextSize(17);
        blind.addView(h);
        final Module.ViewSpec blindSpec = module.blindView();
        for (int i = 0; i < blindSpec.controls; i++) {
            final int index = i;
            Button b = Ui.button(this, "زرار " + (i + 1), Ui.CARD, Ui.TEXT);
            b.setOnClickListener(v -> {
                org.json.JSONObject a = new org.json.JSONObject();
                try {
                    a.put(Protocol.K_KIND, Module.KIND_TAP);
                    a.put(Protocol.K_INDEX, index);
                } catch (org.json.JSONException ignored) {
                }
                int result = module.apply(a);
                TextView feedback = new TextView(this);
                feedback.setText(result == Module.CORRECT ? "صح" : (result == Module.WRONG ? "غلط" : "…"));
                feedback.setTextColor(result == Module.CORRECT ? Ui.GREEN : Ui.RED);
                feedback.setTypeface(Typeface.DEFAULT_BOLD, Typeface.BOLD);
                feedback.setGravity(Gravity.CENTER);
                inner.addView(feedback);
            });
            blind.addView(b);
        }
        inner.addView(blind);

        Button again = Ui.button(this, "موديول تاني", Ui.YELLOW, 0xFF101010);
        again.setOnClickListener(v -> {
            module.generate(random, 2);
            showModule();
        });
        root.addView(again);

        Button back = Ui.button(this, "رجوع", 0xFF000000, Ui.RED);
        back.setOnClickListener(v -> finish());
        root.addView(back);

        setContentView(root);
    }

    private LinearLayout section(String title, Module.ViewSpec spec) {
        LinearLayout card = Ui.card(this);
        TextView h = Ui.body(this, title);
        h.setTextSize(17);
        card.addView(h);
        if (spec.headline != null && !spec.headline.isEmpty()) {
            card.addView(Ui.muted(this, spec.headline));
        }
        for (Module.Chip chip : spec.chips) {
            String label = chip.glyph != null && !chip.glyph.isEmpty() ? chip.glyph : chip.label;
            TextView t = Ui.body(this, label == null ? "" : label);
            t.setTextColor(chip.color);
            card.addView(t);
        }
        for (String line : spec.lines) {
            TextView v = Ui.body(this, line);
            v.setTextSize(16);
            card.addView(v);
        }
        return card;
    }
}
