package com.zeyad.monkeybomb;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;

/** Accessibility and effects settings. */
public class SettingsActivity extends Activity {

    private Settings settings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);
        settings = new Settings(this);

        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "الإعدادات"));

        LinearLayout effects = Ui.card(this);
        effects.addView(Ui.body(this, "المؤثرات"));
        effects.addView(toggle("المفاجآت (نور يقطع / اهتزاز)", "surprises", settings.surprises()));
        effects.addView(toggle("تقليل الحركة (من غير اهتزاز)", "reduce_motion", settings.reduceMotion()));
        effects.addView(toggle("تقليل الوميض", "reduce_flash", settings.reduceFlash()));
        effects.addView(toggle("الصوت", "sound", settings.sound()));
        root.addView(effects);

        LinearLayout access = Ui.card(this);
        access.addView(Ui.body(this, "إمكانية الوصول"));
        access.addView(toggle("أشكال ورموز جانب الألوان (لعمى الألوان)", "color_blind", settings.colorBlind()));
        access.addView(Ui.muted(this, "لما تشغّلها بيظهر شكل جانب كل لون: ▲ أحمر، ● أزرق، ■ أصفر، ◆ أبيض، ✚ أخضر."));
        root.addView(access);

        Button back = Ui.button(this, "رجوع", Ui.CARD, Ui.TEXT);
        back.setOnClickListener(v -> finish());
        root.addView(back);

        setContentView(root);
    }

    private CheckBox toggle(String label, String key, boolean checked) {
        CheckBox box = new CheckBox(this);
        box.setText(label);
        box.setTextColor(Ui.TEXT);
        box.setTextSize(17);
        box.setChecked(checked);
        box.setOnCheckedChangeListener((buttonView, isChecked) -> settings.set(key, isChecked));
        return box;
    }
}
