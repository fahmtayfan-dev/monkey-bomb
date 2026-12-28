package com.zeyad.monkeybomb;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Hidden diagnostics: the live log, a copy button and a share button. */
public class DiagnosticsActivity extends Activity {

    private TextView logView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.rtl(this);
        Diag.install(this);

        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "تشخيص اللعبة"));
        root.addView(Ui.muted(this, "ده سجل بكل اللي حصل في اللعبة. لو حاجة علّقت، دوس «انسخ» وابعت النص."));

        logView = Ui.muted(this, "");
        logView.setTextSize(12);
        logView.setTextIsSelectable(true);
        root.addView(Ui.scrollBody(this, root));

        Button copy = Ui.primary(this, "انسخ اللوج");
        copy.setOnClickListener(v -> {
            String text = Diag.dump();
            if (text.isEmpty()) {
                text = "مفيش أحداث مسجلة لسه.";
            }
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText("Monkey Bomb log", text));
                Toast.makeText(this, "اتنسخ. ابعته لزياد.", Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(copy);

        Button share = Ui.secondary(this, "شارك اللوج");
        share.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TEXT, Diag.dump().isEmpty() ? "مفيش أحداث مسجلة لسه." : Diag.dump());
            startActivity(Intent.createChooser(intent, "شارك اللوج"));
        });
        root.addView(share);

        Button clear = Ui.small(this, "امسح اللوج", Ui.CARD2, Ui.RED);
        clear.setOnClickListener(v -> {
            Diag.clear();
            refresh();
        });
        root.addView(clear);

        Button back = Ui.secondary(this, "رجوع");
        back.setOnClickListener(v -> finish());
        root.addView(back);

        setContentView(root);
        refresh();
    }

    private void refresh() {
        String live = Diag.dump();
        logView.setText(live.isEmpty() ? "مفيش أحداث مسجلة لسه." : live);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }
}
