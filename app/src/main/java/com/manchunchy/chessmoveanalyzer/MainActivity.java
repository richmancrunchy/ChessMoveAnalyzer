package com.manchunchy.chessmoveanalyzer;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;

public class MainActivity extends Activity {
    private static final int REQ_OVERLAY = 41;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(28, 36, 28, 28);
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        page.setBackgroundColor(Color.rgb(16, 24, 32));

        TextView title = new TextView(this);
        title.setText("CHESS MOVE ANALYZER");
        title.setTextColor(Color.WHITE);
        title.setTextSize(23);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 10, 0, 12);
        page.addView(title);

        TextView intro = new TextView(this);
        intro.setText("Floating overlay prototype\n\nThis first build creates the movable analyzer panel. Automatic board reading and move classification are not connected yet.");
        intro.setTextColor(Color.LTGRAY);
        intro.setTextSize(16);
        intro.setGravity(Gravity.CENTER);
        intro.setPadding(8, 8, 8, 28);
        page.addView(intro);

        Button start = new Button(this);
        start.setText("START FLOATING PANEL");
        page.addView(start, new LinearLayout.LayoutParams(-1, -2));
        start.setOnClickListener(v -> startOverlay());

        TextView note = new TextView(this);
        note.setText("\nAllow “Display over other apps” when Android asks. Then return here and tap Start again.");
        note.setTextColor(Color.GRAY);
        note.setTextSize(13);
        page.addView(note);

        setContentView(page);
    }

    private void startOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            Intent permission = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivityForResult(permission, REQ_OVERLAY);
            return;
        }
        Intent service = new Intent(this, OverlayService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(service);
        else startService(service);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_OVERLAY && Settings.canDrawOverlays(this)) startOverlay();
    }
}
