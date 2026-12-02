package com.manchunchy.chessmoveanalyzer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

public class OverlayService extends Service {
    private static final String CHANNEL = "chess_analyzer_overlay";
    private WindowManager windowManager;
    private View bubble;
    private View panel;
    private WindowManager.LayoutParams bubbleParams;
    private boolean enabled = true;
    private boolean expanded = false;

    @Override public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        Notification notification;
        if (Build.VERSION.SDK_INT >= 26) {
            notification = new Notification.Builder(this, CHANNEL)
                    .setContentTitle("Chess Move Analyzer is running")
                    .setContentText("Tap the floating chess icon to open the panel.")
                    .setSmallIcon(android.R.drawable.ic_menu_info_details)
                    .build();
        } else {
            notification = new Notification.Builder(this)
                    .setContentTitle("Chess Move Analyzer is running")
                    .setSmallIcon(android.R.drawable.ic_menu_info_details)
                    .build();
        }
        startForeground(7, notification);
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        showBubble();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL,
                    "Floating analyzer", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE))
                    .createNotificationChannel(channel);
        }
    }

    private int overlayType() {
        return Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private void showBubble() {
        bubble = text("♟", 25, Color.WHITE);
        bubble.setBackgroundColor(Color.rgb(26, 169, 116));
        bubble.setElevation(12);
        bubbleParams = new WindowManager.LayoutParams(
                dp(54), dp(54), overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        bubbleParams.gravity = Gravity.TOP | Gravity.END;
        bubbleParams.x = dp(14);
        bubbleParams.y = dp(180);
        bubble.setOnClickListener(v -> togglePanel());
        makeDraggable(bubble, bubbleParams);
        windowManager.addView(bubble, bubbleParams);
    }

    private void makeDraggable(View view, WindowManager.LayoutParams params) {
        view.setOnTouchListener(new View.OnTouchListener() {
            int startX, startY;
            float downX, downY;
            boolean moved;
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    startX = params.x; startY = params.y;
                    downX = e.getRawX(); downY = e.getRawY();
                    moved = false; return true;
                }
                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    int dx = (int)(e.getRawX() - downX);
                    int dy = (int)(e.getRawY() - downY);
                    if (Math.abs(dx) + Math.abs(dy) > dp(5)) moved = true;
                    params.x = Math.max(0, startX - dx);
                    params.y = Math.max(0, startY + dy);
                    try { windowManager.updateViewLayout(v, params); } catch (Exception ignored) {}
                    return true;
                }
                if (e.getAction() == MotionEvent.ACTION_UP) {
                    if (!moved) v.performClick();
                    return true;
                }
                return true;
            }
        });
    }

    private void togglePanel() {
        if (expanded) {
            if (panel != null) windowManager.removeView(panel);
            panel = null; expanded = false; return;
        }
        showPanel();
    }

    private void showPanel() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setBackgroundColor(Color.rgb(29, 39, 51));
        card.setElevation(dp(14));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading = text("MOVE ANALYZER", 15, Color.WHITE);
        heading.setTypeface(null, Typeface.BOLD);
        header.addView(heading, new LinearLayout.LayoutParams(0, dp(38), 1));
        TextView close = text("×", 25, Color.WHITE);
        header.addView(close, new LinearLayout.LayoutParams(dp(36), dp(38)));
        close.setOnClickListener(v -> togglePanel());
        card.addView(header);

        TextView state = text(enabled ? "● ANALYZER ON" : "○ ANALYZER OFF",
                14, enabled ? Color.rgb(85, 214, 161) : Color.LTGRAY);
        card.addView(state, new LinearLayout.LayoutParams(-1, dp(34)));

        TextView lastMove = text("Last move: waiting for a game", 13, Color.WHITE);
        card.addView(lastMove, new LinearLayout.LayoutParams(-1, dp(34)));

        TextView classification = text("Move classification will appear here", 13,
                Color.rgb(190, 202, 215));
        card.addView(classification, new LinearLayout.LayoutParams(-1, dp(38)));

        TextView toggle = text(enabled ? "TURN ANALYZER OFF" : "TURN ANALYZER ON",
                13, Color.WHITE);
        toggle.setBackgroundColor(Color.rgb(43, 105, 91));
        card.addView(toggle, new LinearLayout.LayoutParams(-1, dp(42)));
        toggle.setOnClickListener(v -> {
            enabled = !enabled;
            state.setText(enabled ? "● ANALYZER ON" : "○ ANALYZER OFF");
            state.setTextColor(enabled ? Color.rgb(85, 214, 161) : Color.LTGRAY);
            toggle.setText(enabled ? "TURN ANALYZER OFF" : "TURN ANALYZER ON");
        });

        TextView footer = text("Prototype · move detection not connected", 10,
                Color.rgb(145, 158, 174));
        card.addView(footer, new LinearLayout.LayoutParams(-1, dp(30)));

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                dp(285), WindowManager.LayoutParams.WRAP_CONTENT, overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.END;
        p.x = dp(14);
        p.y = dp(245);
        panel = card;
        windowManager.addView(panel, p);
        expanded = true;
    }

    private int dp(int value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override public void onDestroy() {
        if (windowManager != null) {
            try { if (bubble != null) windowManager.removeView(bubble); } catch (Exception ignored) {}
            try { if (panel != null) windowManager.removeView(panel); } catch (Exception ignored) {}
        }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
