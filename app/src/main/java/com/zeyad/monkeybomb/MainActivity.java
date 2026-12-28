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

        Progress progress = new Progress(this);

        // two tone title, like the mockup
        LinearLayout titleRow = Ui.row(this);
        titleRow.setGravity(Gravity.CENTER);
        titleRow.setPadding(0, Ui.dp(this, 18), 0, Ui.dp(this, 6));
        TextView first = new TextView(this);
        first.setText("قنبلة ");
        first.setTextSize(31);
        first.setTextColor(Ui.YELLOW);
        first.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        titleRow.addView(first);
        TextView second = new TextView(this);
        second.setText("القرود");
        second.setTextSize(31);
        second.setTextColor(Ui.TEXT);
        second.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        titleRow.addView(second);
        inner.addView(titleRow);

        TextView tagline = Ui.muted(this, "فكّوا القنبلة قبل ما الوقت يخلص.\nكل واحد معاه حتة من الحل، ومحدش يقدر لوحده.");
        tagline.setGravity(Gravity.CENTER);
        tagline.setTextSize(13);
        tagline.setLineSpacing(Ui.dp(this, 3), 1f);
        inner.addView(tagline);

        LinearLayout playerCard = Ui.card(this);
        LinearLayout playerRow = Ui.row(this);
        playerRow.setGravity(Gravity.CENTER_VERTICAL);
        String saved = prefs().getString("name", "");
        TextView avatar = Ui.avatar(this, saved.isEmpty() ? "؟" : saved.substring(0, 1),
                Ui.YELLOW, 0xFF101010, 46);
        playerRow.addView(avatar);

        LinearLayout nameBox = new LinearLayout(this);
        nameBox.setOrientation(LinearLayout.VERTICAL);
        nameBox.setPadding(Ui.dp(this, 12), 0, 0, 0);
        TextView nameLabel = Ui.muted(this, "اسم اللاعب");
        nameLabel.setTextSize(11);
        nameBox.addView(nameLabel);
        nameField = new EditText(this);
        nameField.setHint("اكتب اسمك");
        nameField.setTextColor(Ui.TEXT);
        nameField.setHintTextColor(Ui.MUTED);
        nameField.setTextSize(18);
        nameField.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        nameField.setBackground(null);
        nameField.setSingleLine(true);
        nameField.setInputType(InputType.TYPE_CLASS_TEXT);
        nameField.setText(saved);
        nameField.setPadding(0, 0, 0, 0);
        nameBox.addView(nameField);
        playerRow.addView(nameBox, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        playerRow.addView(Ui.pill(this, "مرحلة " + progress.highestUnlocked(), Ui.YELLOW, 0xFF101010));
        playerCard.addView(playerRow);
        inner.addView(playerCard);

        // The two ways to play, side by side at the top of the home screen.
        LinearLayout modes = Ui.row(this);
        Button singlePhone = Ui.button(this, "تلفون واحد", Ui.YELLOW, 0xFF101010);
        singlePhone.setOnClickListener(v -> startActivity(new Intent(this, PassPlaySetupActivity.class)));
        Button room = Ui.button(this, "روم", Ui.CARD2, Ui.TEXT);
        room.setOnClickListener(v -> chooseRoom());
        LinearLayout.LayoutParams modeLp = new LinearLayout.LayoutParams(0, Ui.dp(this, 56), 1f);
        modeLp.setMargins(Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8));
        singlePhone.setLayoutParams(modeLp);
        room.setLayoutParams(modeLp);
        modes.addView(singlePhone);
        modes.addView(room);
        inner.addView(modes);

        Button play = Ui.primary(this, "كمّل الحملة");
        play.setOnClickListener(v -> startCampaign());
        inner.addView(play);

        List<View> tiles = new ArrayList<>();
        tiles.add(modeTile("اعمل روم", "٣ موبايلات على نفس الشبكة", Icons.SECTION_ROOM,
                () -> startLobby("HOST", "CUSTOM")));
        tiles.add(modeTile("ادخل روم", "انضم لصاحبك", Icons.SECTION_JOIN,
                () -> startLobby("JOIN", null)));
        tiles.add(modeTile("مخصص", "الوقت والموديولات والصعوبة", Icons.SECTION_CUSTOM,
                () -> startCustom()));
        tiles.add(modeTile("بلا نهاية", "مراحل عشوائية بلا آخر", Icons.SECTION_ENDLESS,
                () -> startLobby("HOST", "ENDLESS")));
        tiles.add(modeTile("تدريب", "اتعلم الموديولات والأدوار", Icons.SECTION_TRAIN,
                () -> startActivity(new Intent(this, TrainingActivity.class))));
        tiles.add(modeTile("الدليل", "الكتاب كامل بفهرس", Icons.SECTION_BOOK,
                () -> startActivity(new Intent(this, ManualActivity.class))));
        inner.addView(Ui.grid(this, 2, tiles));

        LinearLayout strip = Ui.card(this);
        strip.addView(Ui.muted(this, "اتفكّت " + progress.defused()
                + " · انفجرت " + progress.exploded()
                + " · أطول سلسلة " + progress.bestStreak()
                + " · أبعد مرحلة " + progress.deepestStage()));
        inner.addView(strip);
        inner.addView(Ui.muted(this, "اللعب الجماعي محتاج Google Play services على التلات أجهزة."));

        LinearLayout nav = Ui.row(this);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(0, Ui.dp(this, 10), 0, 0);
        nav.addView(navItem("الرئيسية", Ui.YELLOW, null));
        nav.addView(navItem("الحملة", Ui.MUTED, this::startCampaign));
        nav.addView(navItem("الإحصائيات", Ui.MUTED,
                () -> startActivity(new Intent(this, StatsActivity.class))));
        nav.addView(navItem("الإعدادات", Ui.MUTED,
                () -> startActivity(new Intent(this, SettingsActivity.class))));
        root.addView(nav);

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


    /** One item of the bottom bar: the current screen is yellow, the rest are quiet. */
    private View navItem(String label, int color, Runnable action) {
        TextView item = new TextView(this);
        item.setText(label);
        item.setTextSize(12);
        item.setTextColor(color);
        item.setGravity(Gravity.CENTER);
        item.setPadding(Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8));
        Ui.pressable(item);
        if (action != null) {
            item.setOnClickListener(v -> action.run());
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        item.setLayoutParams(lp);
        return item;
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
        return modeTile(title, subtitle, null, action);
    }

    private View modeTile(String title, String subtitle, String glyph, Runnable action) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setBackground(Ui.cardBackground(this, Ui.CARD, Ui.BORDER));
        int p = Ui.dp(this, 12);
        tile.setPadding(p, p, p, p);
        tile.setMinimumHeight(Ui.dp(this, 92));
        tile.setElevation(Ui.dp(this, 4));
        Ui.pressable(tile);
        if (glyph != null) {
            tile.addView(Icons.glyph(this, glyph, 30));
        }

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(Ui.TEXT);
        t.setTextSize(16);
        t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(this, 6), 0, 0);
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

    /** "روم": either open one or join your friend's. */
    private void chooseRoom() {
        String name = nameField.getText().toString().trim();
        if (name.isEmpty()) {
            nameField.setError("اكتب اسمك الأول");
            return;
        }
        prefs().edit().putString("name", name).apply();
        new android.app.AlertDialog.Builder(this)
                .setTitle("روم — ٣ موبايلات على نفس الشبكة")
                .setItems(new String[]{"اعمل روم", "ادخل روم"}, (dialog, which) ->
                        startLobby(which == 0 ? "HOST" : "JOIN", which == 0 ? "CUSTOM" : null))
                .show();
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
                    // FINE and COARSE together: Android 12+ shows the precise/approximate
                    // dialog, and Nearby only works when the precise one is granted.
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            };
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return new String[]{
                    Manifest.permission.BLUETOOTH_ADVERTISE,
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            };
        }
        return new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
        };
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
