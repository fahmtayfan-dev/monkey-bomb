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
        effects.addView(toggle("النور بيقطع", "القنبلة والمعلومات بتختفي ثانيتين كل شوية، وتبان بس وهي منورة.", "blackout", settings.blackout()));
        effects.addView(toggle("تبديل في النص", "في نص المرحلة دورين بيتبدلوا من غير إعلان، والفريق لازم يكتشفها.", "role_swap", settings.roleSwap()));
        effects.addView(toggle("الوقت بيسرع", "بعد نص الموديولات الساعة بتجري بضعف السرعة.", "speeding_clock", settings.speedingClock()));
        effects.addView(toggle("المخرب", "اللاعب السابع يبقى المخرب. لو قافل، بيبقى الشاهد اللي شايف آخر غلطة.", "saboteur", settings.saboteur()));
        effects.addView(toggle("تقليل الحركة", "مفيش اهتزاز للشاشة خالص.", "reduce_motion", settings.reduceMotion()));
        effects.addView(toggle("تقليل الوميض", "النور بيخف بشكل هادي بدل ما يطفي فجأة.", "reduce_flash", settings.reduceFlash()));
        effects.addView(toggle("الصوت", "أصوات الضغط والنجاح والخطأ والانفجار، وتنبيه آخر ٣٠ ثانية.", "sound", settings.sound()));
        effects.addView(toggle("الاهتزاز", "اهتزاز خفيف عند النجاح والخطأ.", "vibration", settings.vibration()));
        effects.addView(volumeRow());
        inner.addView(effects);

        inner.addView(Ui.sectionTitle(this, "إمكانية الوصول"));
        LinearLayout access = Ui.card(this);
        access.setBackground(Ui.cardBackground(this, Ui.CARD, Ui.BLUE));
        access.addView(toggle("أشكال جانب الألوان", "بيظهر شكل مع كل لون عشان اللي عنده عمى ألوان.", "color_blind", settings.colorBlind()));
        access.addView(Ui.muted(this, "▲ أحمر · ● أزرق · ■ أصفر · ◆ أبيض · ✚ أخضر"));
        inner.addView(access);

        inner.addView(Ui.sectionTitle(this, "معلومات"));
        LinearLayout about = Ui.card(this);
        TextView version = Ui.body(this, "الإصدار " + appVersion());
        version.setOnLongClickListener(v -> {
            startActivity(new android.content.Intent(this, DiagnosticsActivity.class));
            return true;
        });
        about.addView(version);
        about.addView(Ui.muted(this, "لو حصل أي تعليق أو مشكلة، افتح «سجل الأخطاء» وابعت النص."));
        Button logButton = Ui.secondary(this, "سجل الأخطاء (Log)");
        logButton.setOnClickListener(v -> startActivity(new android.content.Intent(this, DiagnosticsActivity.class)));
        about.addView(logButton);
        about.addView(toggle("شريط الحالة في اللعب", "سطر صغير تحت شاشة اللعب يقول الدور واللاعب ورقم الموديول.", "diagnostics", settings.diagnostics()));
        inner.addView(about);

        Button back = Ui.secondary(this, "رجوع");
        back.setOnClickListener(v -> finish());
        root.addView(back);

        setContentView(root);
    }

    /** The real version from the installed package, so the label can never go stale. */
    private String appVersion() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "?";
        }
    }

    /** Sound level, separate from the sound switch and from vibration. */
    private LinearLayout volumeRow() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));

        LinearLayout row = Ui.row(this);
        TextView label = Ui.body(this, "مستوى الصوت");
        label.setTextSize(17);
        row.addView(label, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        final TextView value = Ui.muted(this, percent(settings.volume()));
        row.addView(value);
        box.addView(row);

        android.widget.SeekBar bar = new android.widget.SeekBar(this);
        bar.setMax(100);
        bar.setProgress(Math.round(settings.volume() * 100));
        bar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(android.widget.SeekBar seekBar, int progress, boolean fromUser) {
                settings.setVolume(progress / 100f);
                value.setText(percent(progress / 100f));
            }

            @Override
            public void onStartTrackingTouch(android.widget.SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(android.widget.SeekBar seekBar) {
            }
        });
        box.addView(bar);
        box.addView(Ui.muted(this, "الصوت والاهتزاز منفصلين: تقدر تقفل واحد وتسيب التاني."));
        return box;
    }

    private static String percent(float value) {
        return Math.round(value * 100) + "%";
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
