package com.zeyad.monkeybomb;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** Settings: switches with a short explanation under each one. */
public class SettingsActivity extends Activity {

    private Settings settings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);
        settings = new Settings(this);

        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "الإعدادات"));
        LinearLayout inner = Ui.scrollBody(this, root);

        inner.addView(Ui.sectionTitle(this, "المؤثرات"));
        LinearLayout effects = Ui.card(this);
        effects.addView(toggle("المفاجآت", "نور يقطع، اهتزاز، عكس ألوان، إخفاء معلومات وتعطيل أزرار.", "surprises", settings.surprises()));
        effects.addView(toggle("تقليل الحركة", "مفيش اهتزاز للشاشة خالص.", "reduce_motion", settings.reduceMotion()));
        effects.addView(toggle("تقليل الوميض", "النور بيخف بشكل هادي بدل ما يطفي فجأة.", "reduce_flash", settings.reduceFlash()));
        effects.addView(toggle("الصوت", "تنبيه في آخر ٣٠ ثانية.", "sound", settings.sound()));
        inner.addView(effects);

        inner.addView(Ui.sectionTitle(this, "إمكانية الوصول"));
        LinearLayout access = Ui.card(this);
        access.setBackground(Ui.cardBackground(this, Ui.CARD, Ui.BLUE));
        access.addView(toggle("أشكال جانب الألوان", "بيظهر شكل مع كل لون عشان اللي عنده عمى ألوان.", "color_blind", settings.colorBlind()));
        access.addView(Ui.muted(this, "▲ أحمر · ● أزرق · ■ أصفر · ◆ أبيض · ✚ أخضر"));
        inner.addView(access);

        Button back = Ui.secondary(this, "رجوع");
        back.setOnClickListener(v -> finish());
        root.addView(back);

        setContentView(root);
    }

    private LinearLayout toggle(String title, String description, String key, boolean checked) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));

        LinearLayout row = Ui.row(this);
        TextView label = Ui.body(this, title);
        label.setTextSize(17);
        row.addView(label, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Switch toggle = new Switch(this);
        toggle.setChecked(checked);
        toggle.setShowText(false);
        toggle.setGravity(Gravity.CENTER_VERTICAL);
        toggle.setOnCheckedChangeListener((CompoundButton buttonView, boolean isChecked) ->
                settings.set(key, isChecked));
        row.addView(toggle);
        box.addView(row);
        box.addView(Ui.muted(this, description));
        return box;
    }
}
