package com.assistive.buttons;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import java.io.IOException;

public class PowerMenuActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Make this activity look like a dialog (transparent background)
        getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        new AlertDialog.Builder(this)
                .setTitle("Power Options")
                .setItems(new String[]{"🔒  Lock Screen", "🔄  Restart", "⏻  Power Off"},
                        (dialog, which) -> {
                            switch (which) {
                                case 0: // Lock
                                    finish();
                                    // Lock will be handled by service
                                    break;
                                case 1: // Restart
                                    showConfirm("Restart", "reboot");
                                    break;
                                case 2: // Power Off
                                    showConfirm("Power Off", "shutdown");
                                    break;
                            }
                        })
                .setOnCancelListener(d -> finish())
                .show();
    }

    private void showConfirm(String action, String command) {
        new AlertDialog.Builder(this)
                .setTitle("Confirm " + action)
                .setMessage("Are you sure you want to " + action.toLowerCase() + " your phone?")
                .setPositiveButton("Yes", (d, w) -> {
                    try {
                        if (command.equals("reboot")) {
                            Runtime.getRuntime().exec(new String[]{"su", "-c", "reboot"});
                        } else {
                            Runtime.getRuntime().exec(new String[]{"su", "-c", "reboot -p"});
                        }
                    } catch (IOException e) {
                        // Root not available — show instructions
                        new AlertDialog.Builder(this)
                                .setTitle("Root Required")
                                .setMessage("Restart/Power Off via app requires ROOT access.\n\n" +
                                        "Your phone does not have root.\n\n" +
                                        "Alternative: Press and hold the power button on your phone " +
                                        "physically for 10 seconds to force restart.")
                                .setPositiveButton("OK", (dd, ww) -> finish())
                                .show();
                        return;
                    }
                    finish();
                })
                .setNegativeButton("Cancel", (d, w) -> finish())
                .show();
    }
}
