package com.zeyad.monkeybomb;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailability;

import java.util.ArrayList;
import java.util.List;

/** Home: the logo, your name, then the modes in a grid instead of ten identical buttons. */
public class MainActivity extends Activity {

    private static final int REQ_PERMS = 41;
    private static final String PREFS = "monkeybomb";

    private EditText nameField;
    private String pendingMode;
    private String pendingGameMode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);

        LinearLayout root = Ui.screen(this);
        LinearLayout inner = Ui.scrollBody(this, root);

        inner.addView(logo());

        LinearLayout nameCard = Ui.card(this);
        nameCard.addView(Ui.label(this, "اسمك", Ui.MUTED));
        nameField = new EditText(this);
        nameField.setHint("اكتب اسمك");
        nameField.setTextColor(Ui.TEXT);
        nameField.setHintTextColor(Ui.MUTED);
        nameField.setTextSize(19);
        nameField.setSingleLine(true);
        nameField.setInputType(InputType.TYPE_CLASS_TEXT);
        nameField.setText(prefs().getString("name", ""));
        nameCard.addView(nameField);
        inner.addView(nameCard);

        Button play = Ui.primary(this, "ابدأ اللعب");
        play.setOnClickListener(v -> startCampaign());
        inner.addView(play);

        inner.addView(Ui.sectionTitle(this, "الأوضاع"));
        List<View> modes = new ArrayList<>();
        modes.add(modeTile("لعبة مخصصة", "وقت وموديولات وصعوبة على مزاجك",
                () -> startCustom()));
        modes.add(modeTile("روم حر", "٣ موبايلات من غير إنترنت",
                () -> startLobby("HOST", "CUSTOM")));
        modes.add(modeTile("بلا نهاية", "مراحل عشوائية بلا آخر",
                () -> startLobby("HOST", "ENDLESS")));
        modes.add(modeTile("ادخل روم", "انضم لروم صاحبك",
                () -> startLobby("JOIN", null)));
        modes.add(modeTile("جهاز واحد", "٣–٦ لاعبين على موبايل واحد",
                () -> startActivity(new Intent(this, PassPlaySetupActivity.class))));
        modes.add(modeTile("تدريب", "اتعلم كل موديول لوحده",
                () -> startActivity(new Intent(this, TrainingActivity.class))));
        inner.addView(Ui.grid(this, 2, modes));

        inner.addView(Ui.sectionTitle(this, "باقي الحاجات"));
        List<View> extras = new ArrayList<>();
        Button stats = Ui.small(this, "الإحصائيات", Ui.CARD2, Ui.TEXT);
        stats.setOnClickListener(v -> startActivity(new Intent(this, StatsActivity.class)));
        extras.add(stats);
        Button settings = Ui.small(this, "الإعدادات", Ui.CARD2, Ui.TEXT);
        settings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        extras.add(settings);
        Button how = Ui.small(this, "إزاي تلعب", Ui.CARD2, Ui.TEXT);
        how.setOnClickListener(v -> startActivity(new Intent(this, HowToPlayActivity.class)));
        extras.add(how);
        inner.addView(Ui.grid(this, 3, extras));

        Progress progress = new Progress(this);
        LinearLayout strip = Ui.card(this);
        strip.addView(Ui.muted(this, "اتفكّت " + progress.defused()
                + " · انفجرت " + progress.exploded()
                + " · أطول سلسلة " + progress.bestStreak()
                + " · أبعد مرحلة " + progress.deepestStage()));
        inner.addView(strip);
        inner.addView(Ui.muted(this, "اللعب الجماعي محتاج Google Play services على التلات أجهزة."));

        setContentView(root);
        checkPlayServices();
        showFirstRunDemo();
    }

    /** The demo round opens by itself the very first time the game is opened, once. */
    private void showFirstRunDemo() {
        Settings settings = new Settings(this);
        if (settings.demoSeen()) {
            return;
        }
        settings.setDemoSeen(true);
        startActivity(new Intent(this, TrainingActivity.class).putExtra("demo", true));
    }

    private View logo() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));

        LinearLayout mark = new LinearLayout(this);
        mark.setGravity(Gravity.CENTER);
        mark.addView(Icons.glyph(this, Icons.BOMB, 76));
        box.addView(mark);

        TextView name = new TextView(this);
        name.setText("MONKEY BOMB");
        name.setTextColor(Ui.TEXT);
        name.setTextSize(30);
        name.setLetterSpacing(0.12f);
        name.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        name.setGravity(Gravity.CENTER);
        box.addView(name);

        TextView arabic = new TextView(this);
        arabic.setText("قنبلة القرود");
        arabic.setTextColor(Ui.YELLOW);
        arabic.setTextSize(16);
        arabic.setLetterSpacing(0.2f);
        arabic.setGravity(Gravity.CENTER);
        box.addView(arabic);

        TextView desc = Ui.muted(this, "فكّوا القنبلة قبل ما الوقت يخلص!");
        desc.setGravity(Gravity.CENTER);
        desc.setPadding(0, Ui.dp(this, 8), 0, 0);
        box.addView(desc);
        return box;
    }

    private View modeTile(String title, String subtitle, Runnable action) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setBackground(Ui.cardBackground(this, Ui.CARD, Ui.BORDER));
        int p = Ui.dp(this, 12);
        tile.setPadding(p, p, p, p);
        tile.setMinimumHeight(Ui.dp(this, 84));

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(Ui.TEXT);
        t.setTextSize(17);
        t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        t.setGravity(Gravity.CENTER);
        tile.addView(t);

        TextView s = Ui.muted(this, subtitle);
        s.setGravity(Gravity.CENTER);
        tile.addView(s);

        tile.setOnClickListener(v -> action.run());
        return tile;
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private void startCampaign() {
        String name = nameField.getText().toString().trim();
        if (name.isEmpty()) {
            nameField.setError("اكتب اسمك الأول");
            return;
        }
        prefs().edit().putString("name", name).apply();
        Intent intent = new Intent(this, StageSelectActivity.class);
        intent.putExtra("name", name);
        startActivity(intent);
    }

    private void startCustom() {
        String name = nameField.getText().toString().trim();
        if (name.isEmpty()) {
            nameField.setError("اكتب اسمك الأول");
            return;
        }
        prefs().edit().putString("name", name).apply();
        startActivity(new Intent(this, CustomSetupActivity.class));
    }

    private void startLobby(String mode, String gameMode) {
        String name = nameField.getText().toString().trim();
        if (name.isEmpty()) {
            nameField.setError("اكتب اسمك الأول");
            return;
        }
        prefs().edit().putString("name", name).apply();
        pendingMode = mode;
        pendingGameMode = gameMode;
        String[] missing = missingPermissions();
        if (missing.length > 0) {
            requestPermissions(missing, REQ_PERMS);
        } else {
            openLobby(mode, name);
        }
    }

    private String[] missingPermissions() {
        List<String> needed = new ArrayList<>();
        for (String p : requiredPermissions()) {
            if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) {
                needed.add(p);
            }
        }
        return needed.toArray(new String[0]);
    }

    private String[] requiredPermissions() {
        if (Build.VERSION.SDK_INT >= 33) {
            return new String[]{
                    Manifest.permission.BLUETOOTH_ADVERTISE,
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.NEARBY_WIFI_DEVICES,
                    Manifest.permission.ACCESS_FINE_LOCATION
            };
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return new String[]{
                    Manifest.permission.BLUETOOTH_ADVERTISE,
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.ACCESS_FINE_LOCATION
            };
        }
        return new String[]{Manifest.permission.ACCESS_FINE_LOCATION};
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_PERMS) {
            return;
        }
        for (int result : grantResults) {
            if (result != PackageManager.PERMISSION_GRANTED) {
                new android.app.AlertDialog.Builder(this)
                        .setTitle("محتاجين الصلاحيات")
                        .setMessage("من غير صلاحيات البلوتوث والموقع، الروم مش هيتفتح. تقدر توافق من إعدادات التطبيق.")
                        .setPositiveButton("تمام", null)
                        .show();
                return;
            }
        }
        openLobby(pendingMode, nameField.getText().toString().trim());
    }

    private void openLobby(String mode, String name) {
        Intent intent = new Intent(this, LobbyActivity.class);
        intent.putExtra("mode", mode);
        intent.putExtra("name", name);
        if (pendingGameMode != null) {
            intent.putExtra("gameMode", pendingGameMode);
            if ("CUSTOM".equals(pendingGameMode)) {
                intent.putExtra("customDifficulty", 2);
                intent.putExtra("customStrikes", 3);
            }
        }
        startActivity(intent);
    }

    private void checkPlayServices() {
        GoogleApiAvailability availability = GoogleApiAvailability.getInstance();
        int status = availability.isGooglePlayServicesAvailable(this);
        if (status != ConnectionResult.SUCCESS) {
            availability.showErrorDialogFragment(this, status, 12);
        }
    }
}
