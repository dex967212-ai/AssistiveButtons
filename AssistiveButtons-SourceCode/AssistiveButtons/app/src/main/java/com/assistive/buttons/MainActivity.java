package com.assistive.buttons;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private DevicePolicyManager devicePolicyManager;
    private ComponentName adminComponent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        devicePolicyManager = (DevicePolicyManager) getSystemService(DEVICE_POLICY_SERVICE);
        adminComponent = new ComponentName(this, DeviceAdminReceiver.class);

        Button btnOverlayPerm = findViewById(R.id.btnOverlayPerm);
        Button btnAdminPerm = findViewById(R.id.btnAdminPerm);
        Button btnStart = findViewById(R.id.btnStart);
        Button btnStop = findViewById(R.id.btnStop);
        SeekBar seekTransparency = findViewById(R.id.seekTransparency);
        SeekBar seekSize = findViewById(R.id.seekSize);
        TextView tvStatus = findViewById(R.id.tvStatus);

        btnOverlayPerm.setOnClickListener(v -> {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        });

        btnAdminPerm.setOnClickListener(v -> {
            Intent intent = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
            intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent);
            intent.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "Required to lock the screen using the Power button.");
            startActivity(intent);
        });

        btnStart.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Please grant overlay permission first!", Toast.LENGTH_LONG).show();
                return;
            }
            int alpha = seekTransparency.getProgress(); // 0-255
            int size = seekSize.getProgress() + 40;    // 40-140 dp
            Intent serviceIntent = new Intent(this, FloatingButtonService.class);
            serviceIntent.putExtra("alpha", alpha);
            serviceIntent.putExtra("size", size);
            startForegroundService(serviceIntent);
            tvStatus.setText("Status: Buttons are ON ✓");
            Toast.makeText(this, "Floating buttons started!", Toast.LENGTH_SHORT).show();
        });

        btnStop.setOnClickListener(v -> {
            Intent serviceIntent = new Intent(this, FloatingButtonService.class);
            stopService(serviceIntent);
            tvStatus.setText("Status: Buttons are OFF");
        });

        updateStatus(tvStatus);
    }

    @Override
    protected void onResume() {
        super.onResume();
        TextView tvStatus = findViewById(R.id.tvStatus);
        updateStatus(tvStatus);
    }

    private void updateStatus(TextView tvStatus) {
        boolean overlayOk = Settings.canDrawOverlays(this);
        boolean adminOk = devicePolicyManager.isAdminActive(adminComponent);
        String status = "Overlay: " + (overlayOk ? "✓" : "✗ (needed)") +
                "  |  Admin: " + (adminOk ? "✓" : "✗ (needed for lock)");
        tvStatus.setText(status);
    }
}
