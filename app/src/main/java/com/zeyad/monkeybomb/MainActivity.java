package com.zeyad.monkeybomb;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailability;

import java.util.ArrayList;
import java.util.List;

/** Entry screen: player name, create room, join room, how to play. */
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

        root.addView(Ui.title(this, "قنبلة القرود"));
        TextView sub = Ui.muted(this, "٣ موبايلات · من غير إنترنت · واحد بيوصف، واحد بيشاور، واحد بيقص");
        sub.setGravity(Gravity.CENTER);
        root.addView(sub);

        LinearLayout nameCard = Ui.card(this);
        nameCard.addView(Ui.body(this, "اسمك"));
        nameField = new EditText(this);
        nameField.setHint("اكتب اسمك");
        nameField.setTextColor(Ui.TEXT);
        nameField.setHintTextColor(Ui.MUTED);
        nameField.setTextSize(20);
        nameField.setSingleLine(true);
        nameField.setInputType(InputType.TYPE_CLASS_TEXT);
        nameField.setText(prefs().getString("name", ""));
        nameCard.addView(nameField);
        root.addView(nameCard);

        Button campaign = Ui.button(this, "الحملة", Ui.YELLOW, 0xFF101010);
        campaign.setOnClickListener(v -> startCampaign());
        root.addView(campaign);

        Button custom = Ui.button(this, "لعبة مخصصة", Ui.CARD, Ui.TEXT);
        custom.setOnClickListener(v -> startCustom());
        root.addView(custom);

        Button host = Ui.button(this, "روم حر", Ui.CARD, Ui.TEXT);
        host.setOnClickListener(v -> startLobby("HOST", "CUSTOM"));
        root.addView(host);

        Button endless = Ui.button(this, "بلا نهاية", Ui.CARD, Ui.TEXT);
        endless.setOnClickListener(v -> startLobby("HOST", "ENDLESS"));
        root.addView(endless);

        Button join = Ui.button(this, "ادخل روم", Ui.CARD, Ui.TEXT);
        join.setOnClickListener(v -> startLobby("JOIN", null));
        root.addView(join);

        Button pass = Ui.button(this, "بلاي على جهاز واحد", 0xFF000000, Ui.GREEN);
        pass.setOnClickListener(v -> choosePassPlayMode());
        root.addView(pass);

        Button training = Ui.button(this, "تدريب", 0xFF000000, Ui.GREEN);
        training.setOnClickListener(v -> startActivity(new Intent(this, TrainingActivity.class)));
        root.addView(training);

        Button stats = Ui.button(this, "إحصائيات الفريق", 0xFF000000, Ui.GREEN);
        stats.setOnClickListener(v -> startActivity(new Intent(this, StatsActivity.class)));
        root.addView(stats);

        Button settingsButton = Ui.button(this, "الإعدادات", 0xFF000000, Ui.GREEN);
        settingsButton.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        root.addView(settingsButton);

        Button how = Ui.button(this, "إزاي تلعب", 0xFF000000, Ui.GREEN);
        how.setOnClickListener(v -> startActivity(new Intent(this, HowToPlayActivity.class)));
        root.addView(how);

        root.addView(Ui.spacer(this, 8));
        Progress progress = new Progress(this);
        root.addView(Ui.muted(this, "اتفكّت: " + progress.defused() + " · انفجرت: " + progress.exploded()
                + " · أطول سلسلة: " + progress.bestStreak()));
        root.addView(Ui.muted(this, "اللعب محتاج Google Play services على التلات أجهزة."));

        setContentView(root);
        checkPlayServices();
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

    private void choosePassPlayMode() {
        String name = nameField.getText().toString().trim();
        if (name.isEmpty()) {
            nameField.setError("اكتب اسمك الأول");
            return;
        }
        prefs().edit().putString("name", name).apply();
        Progress progress = new Progress(this);
        String[] options = {
                "الحملة — من المرحلة " + progress.highestUnlocked(),
                "بلا نهاية",
                "مخصص (٣ موديولات، ٥ دقايق)"
        };
        new android.app.AlertDialog.Builder(this)
                .setTitle("بلاي على جهاز واحد")
                .setItems(options, (dialog, which) -> {
                    android.content.Intent intent = new android.content.Intent(this, PassPlayActivity.class);
                    intent.putExtra("timer", 300);
                    if (which == 0) {
                        intent.putExtra("gameMode", "CAMPAIGN");
                        intent.putExtra("stage", progress.highestUnlocked());
                    } else if (which == 1) {
                        intent.putExtra("gameMode", "ENDLESS");
                        intent.putExtra("stage", 1);
                    } else {
                        intent.putExtra("gameMode", "CUSTOM");
                        intent.putExtra("stage", 1);
                        intent.putExtra("customDifficulty", 2);
                        intent.putExtra("customStrikes", 3);
                    }
                    startActivity(intent);
                })
                .show();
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
                Ui.rtl(this);
                new android.app.AlertDialog.Builder(this)
                        .setTitle("محتاجين الصلاحيات")
                        .setMessage("من غير صلاحيات البلوتوث القريبة مش هتشتغل. افتح إعدادات التطبيق ووافق على الصلاحيات.")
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
