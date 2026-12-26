package com.zeyad.monkeybomb;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Training: one module, all three roles side by side, no clock and no strikes. */
public class TrainingActivity extends Activity {

    private final Random random = new Random();
    private Module module;
    private View controlsView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);
        String moduleId = getIntent().getStringExtra("module");
        if (moduleId == null) {
            showPicker();
        } else {
            showModule(moduleId);
        }
    }

    private void showPicker() {
        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "التدريب"));
        LinearLayout inner = Ui.scrollBody(this, root);
        inner.addView(Ui.muted(this, "اختار موديول، وهتشوف معلومات التلات أدوار مع بعض من غير وقت ومن غير غلطات."));

        List<View> cells = new ArrayList<>();
        for (final String id : ModuleFactory.ALL) {
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            cell.setBackground(Ui.cardBackground(this, Ui.CARD, Ui.BORDER));
            cell.setPadding(Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12));
            cell.addView(Icons.glyph(this, Icons.moduleGlyph(id), 44));
            TextView name = Ui.label(this, ModuleFactory.arabicName(id), Ui.TEXT);
            name.setTextSize(15);
            cell.addView(name);
            cell.setOnClickListener(v -> showModule(id));
            cells.add(cell);
        }
        inner.addView(Ui.grid(this, 2, cells));

        Button back = Ui.secondary(this, "رجوع");
        back.setOnClickListener(v -> finish());
        root.addView(back);
        setContentView(root);
    }

    private void showModule(String moduleId) {
        module = ModuleFactory.create(moduleId);
        module.generate(random, 2);

        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "تدريب: " + module.title()));
        LinearLayout inner = Ui.scrollBody(this, root);

        Module.ViewSpec deaf = module.deafView();
        Module.ViewSpec mute = module.muteView();
        Module.ViewSpec blind = module.blindView();

        LinearLayout deafCard = Ui.card(this);
        deafCard.setBackground(Ui.cardBackground(this, Ui.CARD, Ui.BLUE));
        deafCard.addView(roleHead(Icons.ROLE_DEAF, Roles.title(Roles.DEAF), Ui.BLUE));
        deafCard.addView(ModuleViews.panel(this, ModuleViews.create(this, moduleId, deaf, false, false, null)));
        for (String line : deaf.lines) {
            deafCard.addView(Ui.rules(this, line));
        }
        inner.addView(deafCard);

        LinearLayout muteCard = Ui.card(this);
        muteCard.setBackground(Ui.cardBackground(this, Ui.CARD, Ui.YELLOW));
        muteCard.addView(roleHead(Icons.ROLE_MUTE, Roles.title(Roles.MUTE), Ui.YELLOW));
        for (String line : mute.lines) {
            muteCard.addView(Ui.rules(this, line));
        }
        inner.addView(muteCard);

        final LinearLayout blindCard = Ui.card(this);
        blindCard.setBackground(Ui.cardBackground(this, Ui.CARD, Ui.MUTED));
        blindCard.addView(roleHead(Icons.ROLE_BLIND, Roles.title(Roles.BLIND), Ui.MUTED));
        controlsView = ModuleViews.create(this, moduleId, blind, true, true, new ModuleViews.Handler() {
            @Override
            public void onTap(int index) {
                tap(index);
            }

            @Override
            public void onHold(long durationMs) {
                org.json.JSONObject a = new org.json.JSONObject();
                try {
                    a.put(Protocol.K_KIND, Module.KIND_HOLD);
                    a.put(Protocol.K_DURATION, durationMs);
                } catch (org.json.JSONException ignored) {
                }
                result(module.apply(a), controlsView);
            }

            @Override
            public void onToggle(int index, boolean value) {
                org.json.JSONObject a = new org.json.JSONObject();
                try {
                    a.put(Protocol.K_KIND, Module.KIND_TOGGLE);
                    a.put(Protocol.K_INDEX, index);
                    a.put(Protocol.K_VALUE, value);
                } catch (org.json.JSONException ignored) {
                }
                result(module.apply(a), controlsView);
            }
        });
        blindCard.addView(ModuleViews.panel(this, controlsView));
        inner.addView(blindCard);

        Button again = Ui.secondary(this, "موديول تاني");
        again.setOnClickListener(v -> {
            module.generate(random, 2);
            showModule(moduleId);
        });
        root.addView(again);

        Button back = Ui.secondary(this, "رجوع");
        back.setOnClickListener(v -> finish());
        root.addView(back);
        setContentView(root);
    }

    private void tap(int index) {
        org.json.JSONObject a = new org.json.JSONObject();
        try {
            a.put(Protocol.K_KIND, Module.KIND_TAP);
            a.put(Protocol.K_INDEX, index);
        } catch (org.json.JSONException ignored) {
        }
        result(module.apply(a), controlsView);
    }

    private void result(int outcome, View controls) {
        if (controls != null) {
            ModuleViews.flash(controls, outcome == Module.CORRECT);
        }
    }

    private LinearLayout roleHead(String glyph, String title, int accent) {
        LinearLayout row = Ui.row(this);
        row.addView(Icons.glyph(this, glyph, 34));
        TextView name = Ui.body(this, title);
        name.setTextSize(18);
        name.setTextColor(accent);
        name.setPadding(Ui.dp(this, 10), 0, 0, 0);
        row.addView(name);
        return row;
    }
}
