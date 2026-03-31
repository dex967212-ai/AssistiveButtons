package com.assistive.buttons;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.media.AudioManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;

public class FloatingButtonService extends Service {

    private WindowManager windowManager;
    private View floatingView;
    private WindowManager.LayoutParams params;
    private int buttonSize = 60; // dp
    private int buttonAlpha = 220;
    private boolean isVisible = true;

    private DevicePolicyManager devicePolicyManager;
    private ComponentName adminComponent;
    private AudioManager audioManager;

    private static final String CHANNEL_ID = "AssistiveButtonsChannel";

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            buttonAlpha = intent.getIntExtra("alpha", 220);
            buttonSize = intent.getIntExtra("size", 60);
        }
        startForegroundNotification();
        createFloatingButtons();
        return START_STICKY;
    }

    private void startForegroundNotification() {
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "Assistive Buttons", NotificationManager.IMPORTANCE_LOW);
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(channel);

        Intent stopIntent = new Intent(this, FloatingButtonService.class);
        stopIntent.setAction("STOP");
        PendingIntent stopPending = PendingIntent.getService(this, 0, stopIntent,
                PendingIntent.FLAG_IMMUTABLE);

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Assistive Buttons Active")
                .setContentText("Floating buttons are running")
                .setSmallIcon(android.R.drawable.ic_menu_compass)
                .addAction(android.R.drawable.ic_delete, "Stop", stopPending)
                .build();

        startForeground(1, notification);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (floatingView != null && windowManager != null) {
            windowManager.removeView(floatingView);
        }
    }

    private void createFloatingButtons() {
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        devicePolicyManager = (DevicePolicyManager) getSystemService(DEVICE_POLICY_SERVICE);
        adminComponent = new ComponentName(this, DeviceAdminReceiver.class);
        audioManager = (AudioManager) getSystemService(AUDIO_SERVICE);

        DisplayMetrics metrics = new DisplayMetrics();
        windowManager.getDefaultDisplay().getMetrics(metrics);
        float density = metrics.density;
        int sizePx = (int) (buttonSize * density);

        // Create container
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setAlpha(buttonAlpha / 255f);

        // Power button
        ImageButton btnPower = createButton(sizePx, "\uD83D\uDD0C"); // plug emoji as power icon
        btnPower.setContentDescription("Power");

        // Volume Up
        ImageButton btnVolUp = createButton(sizePx, "▲");
        btnVolUp.setContentDescription("Volume Up");

        // Volume Down
        ImageButton btnVolDown = createButton(sizePx, "▼");
        btnVolDown.setContentDescription("Volume Down");

        container.addView(btnPower);
        container.addView(btnVolUp);
        container.addView(btnVolDown);

        // Set up click listeners
        btnPower.setOnClickListener(v -> lockScreen());

        btnPower.setOnLongClickListener(v -> {
            showPowerMenu(btnPower);
            return true;
        });

        btnVolUp.setOnClickListener(v ->
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI));

        btnVolDown.setOnClickListener(v ->
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI));

        // Window layout params
        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = metrics.widthPixels - sizePx - 20;
        params.y = (int) (metrics.heightPixels * 0.4);

        floatingView = container;
        setupDrag(container);
        windowManager.addView(container, params);
    }

    private ImageButton createButton(int sizePx, String label) {
        ImageButton btn = new ImageButton(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sizePx, sizePx);
        lp.setMargins(4, 4, 4, 4);
        btn.setLayoutParams(lp);
        btn.setBackgroundResource(android.R.drawable.btn_default);

        // Use TextView-style label via tag
        btn.setTag(label);

        // Draw text on button using a simple approach
        android.widget.TextView tv = new android.widget.TextView(this);
        tv.setText(label);

        // Actually use a FrameLayout approach to show text
        btn.setImageDrawable(null);

        // Use a custom drawable with text
        android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(sizePx, sizePx,
                android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas = new android.graphics.Canvas(bmp);
        android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        // Background circle
        paint.setColor(0xCC1A1A2E);
        canvas.drawRoundRect(0, 0, sizePx, sizePx, sizePx / 4f, sizePx / 4f, paint);

        // Border
        paint.setStyle(android.graphics.Paint.Style.STROKE);
        paint.setColor(0xFF4A90D9);
        paint.setStrokeWidth(3);
        canvas.drawRoundRect(2, 2, sizePx - 2, sizePx - 2, sizePx / 4f, sizePx / 4f, paint);

        // Text
        paint.setStyle(android.graphics.Paint.Style.FILL);
        paint.setColor(0xFFFFFFFF);
        paint.setTextSize(sizePx * 0.4f);
        paint.setTextAlign(android.graphics.Paint.Align.CENTER);
        android.graphics.Rect bounds = new android.graphics.Rect();
        paint.getTextBounds(label, 0, label.length(), bounds);
        canvas.drawText(label, sizePx / 2f,
                sizePx / 2f - bounds.exactCenterY(), paint);

        btn.setImageBitmap(bmp);
        btn.setPadding(0, 0, 0, 0);
        btn.setScaleType(android.widget.ImageView.ScaleType.FIT_XY);
        return btn;
    }

    private void lockScreen() {
        if (devicePolicyManager.isAdminActive(adminComponent)) {
            devicePolicyManager.lockNow();
        } else {
            Toast.makeText(this, "Enable Device Admin in the app settings to lock screen",
                    Toast.LENGTH_LONG).show();
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        }
    }

    private void showPowerMenu(View anchor) {
        Handler handler = new Handler(Looper.getMainLooper());
        handler.post(() -> {
            // Create a simple dialog via Toast for now, then do real dialog
            // We'll use an AlertDialog launched from a transparent activity
            Intent intent = new Intent(this, PowerMenuActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        });
    }

    private void setupDrag(View view) {
        view.setOnTouchListener(new View.OnTouchListener() {
            private int initialX, initialY;
            private float initialTouchX, initialTouchY;
            private long touchStartTime;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = params.x;
                        initialY = params.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        touchStartTime = System.currentTimeMillis();
                        return false; // allow children to handle clicks

                    case MotionEvent.ACTION_MOVE:
                        int dx = (int) (event.getRawX() - initialTouchX);
                        int dy = (int) (event.getRawY() - initialTouchY);
                        if (Math.abs(dx) > 10 || Math.abs(dy) > 10) {
                            params.x = initialX + dx;
                            params.y = initialY + dy;
                            windowManager.updateViewLayout(view, params);
                            return true;
                        }
                        return false;
                }
                return false;
            }
        });
    }
}
