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

        Button host = Ui.button(this, "اعمل روم", Ui.YELLOW, 0xFF101010);
        host.setOnClickListener(v -> startLobby("HOST"));
        root.addView(host);

        Button join = Ui.button(this, "ادخل", Ui.CARD, Ui.TEXT);
        join.setOnClickListener(v -> startLobby("JOIN"));
        root.addView(join);

        Button how = Ui.button(this, "إزاي تلعب", 0xFF000000, Ui.GREEN);
        how.setOnClickListener(v -> startActivity(new Intent(this, HowToPlayActivity.class)));
        root.addView(how);

        root.addView(Ui.spacer(this, 8));
        root.addView(Ui.muted(this, "اللعب محتاج Google Play services على التلات أجهزة."));

        setContentView(root);
        checkPlayServices();
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private void startLobby(String mode) {
        String name = nameField.getText().toString().trim();
        if (name.isEmpty()) {
            nameField.setError("اكتب اسمك الأول");
            return;
        }
        prefs().edit().putString("name", name).apply();
        pendingMode = mode;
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
