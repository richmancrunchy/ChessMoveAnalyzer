
package com.manchunchy.chessmoveanalyzer;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import android.content.pm.ServiceInfo;

public class OverlayService extends Service {

    private static final String CHANNEL = "chess_analyzer";
    private WindowManager wm;
    private View bubble, panel;
    private WindowManager.LayoutParams bubbleParams;
    private MediaProjection projection;
    private VirtualDisplay virtualDisplay;
    private ImageReader imageReader;
    private boolean expanded = false;
    private boolean enabled = true;

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (projection == null && intent != null) {
            Intent data;
            if (Build.VERSION.SDK_INT >= 33) {
                data = intent.getParcelableExtra("capture_data", Intent.class);
            } else {
                data = intent.getParcelableExtra("capture_data");
            }

            int result = intent.getIntExtra("capture_result", 0);

            if (data != null && result == Activity.RESULT_OK) {
                startCaptureForeground();
                startCapture(result, data);
            }
        }

        if (bubble == null && Settings.canDrawOverlays(this)) {
            showBubble();
        }

        return START_STICKY;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL,
                    "Chess screen analyzer",
                    NotificationManager.IMPORTANCE_LOW
            );
            getSystemService(NotificationManager.class)
                    .createNotificationChannel(channel);
        }
    }

    private void startCaptureForeground() {
        Notification notification;

        if (Build.VERSION.SDK_INT >= 26) {
            notification = new Notification.Builder(this, CHANNEL)
                    .setContentTitle("Chess Move Analyzer")
                    .setContentText("Screen capture is running.")
                    .setSmallIcon(android.R.drawable.ic_menu_view)
                    .setOngoing(true)
                    .build();
        } else {
            notification = new Notification.Builder(this)
                    .setContentTitle("Chess Move Analyzer")
                    .setSmallIcon(android.R.drawable.ic_menu_view)
                    .build();
        }

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                    7,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            );
        } else {
            startForeground(7, notification);
        }
    }

    private void startCapture(int result, Intent data) {
        try {
            MediaProjectionManager manager =
                    (MediaProjectionManager) getSystemService(
                            MEDIA_PROJECTION_SERVICE
                    );

            projection = manager.getMediaProjection(result, data);

            if (projection == null) {
                stopSelf();
                return;
            }

            DisplayMetrics metrics = new DisplayMetrics();
            wm.getDefaultDisplay().getRealMetrics(metrics);

            int width = metrics.widthPixels;
            int height = metrics.heightPixels;
            int density = metrics.densityDpi;

            imageReader = ImageReader.newInstance(
                    width,
                    height,
                    PixelFormat.RGBA_8888,
                    2
            );

            projection.registerCallback(
                    new MediaProjection.Callback() {
                        @Override
                        public void onStop() {
                            releaseCapture();
                            stopSelf();
                        }
                    },
                    new Handler(Looper.getMainLooper())
            );

            virtualDisplay = projection.createVirtualDisplay(
                    "ChessMoveAnalyzer",
                    width,
                    height,
                    density,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                    imageReader.getSurface(),
                    null,
                    null
            );

            imageReader.setOnImageAvailableListener(reader -> {
                Image image = reader.acquireLatestImage();
                if (image != null) {
                    // Screen frames are received here.
                    // Chessboard recognition will be added next.
                    image.close();
                }
            }, new Handler(Looper.getMainLooper()));

        } catch (Exception e) {
            releaseCapture();
            stopSelf();
        }
    }

    private void releaseCapture() {
        if (virtualDisplay != null) {
            virtualDisplay.release();
            virtualDisplay = null;
        }

        if (imageReader != null) {
            imageReader.close();
            imageReader = null;
        }

        if (projection != null) {
            projection.stop();
            projection = null;
        }
    }

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private int overlayType() {
        return Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
    }

    private TextView makeText(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private void showBubble() {
        bubble = makeText("♟", 26, Color.WHITE);
        bubble.setBackgroundColor(Color.rgb(26, 169, 116));
        bubble.setElevation(dp(8));

        bubbleParams = new WindowManager.LayoutParams(
                dp(54),
                dp(54),
                overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );

        bubbleParams.gravity = Gravity.TOP | Gravity.END;
        bubbleParams.x = dp(14);
        bubbleParams.y = dp(180);

        bubble.setOnTouchListener(new View.OnTouchListener() {
            int startX, startY;
            float downX, downY;
            boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    startX = bubbleParams.x;
                    startY = bubbleParams.y;
                    downX = e.getRawX();
                    downY = e.getRawY();
                    moved = false;
                    return true;
                }

                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    int dx = (int) (e.getRawX() - downX);
                    int dy = (int) (e.getRawY() - downY);

                    if (Math.abs(dx) + Math.abs(dy) > dp(5)) {
                        moved = true;
                    }

                    bubbleParams.x = Math.max(0, startX - dx);
                    bubbleParams.y = Math.max(0, startY + dy);

                    try {
                        wm.updateViewLayout(bubble, bubbleParams);
                    } catch (Exception ignored) {}

                    return true;
                }

                if (e.getAction() == MotionEvent.ACTION_UP) {
                    if (!moved) {
                        togglePanel();
                    }
                    return true;
                }

                return true;
            }
        });

        wm.addView(bubble, bubbleParams);
    }

    private void togglePanel() {
        if (expanded) {
            if (panel != null) {
                wm.removeView(panel);
                panel = null;
            }
            expanded = false;
        } else {
            showPanel();
        }
    }

    private void showPanel() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setBackgroundColor(Color.rgb(29, 39, 51));
        card.setElevation(dp(12));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = makeText("MOVE ANALYZER V2", 15, Color.WHITE);
        header.addView(title,
                new LinearLayout.LayoutParams(0, dp(40), 1));

        TextView close = makeText("×", 26, Color.WHITE);
        header.addView(close,
                new LinearLayout.LayoutParams(dp(36), dp(40)));
        close.setOnClickListener(v -> togglePanel());

        card.addView(header);

        TextView capture = makeText(
                projection != null
                        ? "● SCREEN CAPTURE ACTIVE"
                        : "○ SCREEN CAPTURE INACTIVE",
                13,
                projection != null
                        ? Color.rgb(85, 214, 161)
                        : Color.LTGRAY
        );
        card.addView(capture,
                new LinearLayout.LayoutParams(-1, dp(36)));

        TextView status = makeText(
                "Live chess move recognition is next.",
                12,
                Color.LTGRAY
        );
        card.addView(status,
                new LinearLayout.LayoutParams(-1, dp(38)));

        TextView toggle = makeText(
                enabled ? "TURN ANALYZER OFF" : "TURN ANALYZER ON",
                13,
                Color.WHITE
        );
        toggle.setBackgroundColor(Color.rgb(43, 105, 91));
        card.addView(toggle,
                new LinearLayout.LayoutParams(-1, dp(42)));

        toggle.setOnClickListener(v -> {
            enabled = !enabled;
            toggle.setText(
                    enabled ? "TURN ANALYZER OFF" : "TURN ANALYZER ON"
            );
        });

        WindowManager.LayoutParams p =
                new WindowManager.LayoutParams(
                        dp(285),
                        WindowManager.LayoutParams.WRAP_CONTENT,
                        overlayType(),
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                        PixelFormat.TRANSLUCENT
                );

        p.gravity = Gravity.TOP | Gravity.END;
        p.x = dp(14);
        p.y = dp(245);

        panel = card;
        wm.addView(panel, p);
        expanded = true;
    }

    @Override
    public void onDestroy() {
        releaseCapture();

        if (wm != null) {
            try {
                if (bubble != null) wm.removeView(bubble);
            } catch (Exception ignored) {}

            try {
                if (panel != null) wm.removeView(panel);
            } catch (Exception ignored) {}
        }

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
