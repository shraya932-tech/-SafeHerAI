package com.safeherai.ui;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.text.InputType;
import android.util.Log;
import android.graphics.Color;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceManager;

import com.safeherai.R;
import com.safeherai.logic.SosState;
import com.safeherai.logic.SosStateMachine;
import com.safeherai.service.EmergencyForegroundService;

public class SosCountdownActivity extends AppCompatActivity {

    public static final String EXTRA_IS_SILENT = "is_silent";
    public static final String EXTRA_SOS_SOURCE = "sos_source";
    private TextView countdownText;
    private CountDownTimer countDownTimer;
    private Vibrator vibrator;
    private boolean isSilent;
    private String situationContext = "UNKNOWN";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sos_countdown);

        isSilent = getIntent().getBooleanExtra(EXTRA_IS_SILENT, false);
        String source = getIntent().getStringExtra(EXTRA_SOS_SOURCE);
        situationContext = mapSourceToSituation(source);
        countdownText = findViewById(R.id.countdownText);
        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);

        findViewById(R.id.btnCancelSos).setOnClickListener(v -> showPinDialogToCancel());

        startCountdown();
    }

    private void startCountdown() {
        Log.d("SosCountdownActivity", "Starting 5-second countdown.");
        countDownTimer = new CountDownTimer(5000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long seconds = millisUntilFinished / 1000;
                countdownText.setText(String.valueOf(seconds));

                // Visual urgency: GREEN -> AMBER -> RED as we approach 0.
                if (seconds > 3) {
                    countdownText.setTextColor(Color.parseColor("#4CAF50")); // Green
                } else if (seconds > 1) {
                    countdownText.setTextColor(Color.parseColor("#FFC107")); // Amber
                } else {
                    countdownText.setTextColor(Color.parseColor("#F44336")); // Red
                }

                // Haptic urgency: vibrate only in the last 3 seconds.
                if (!isSilent && seconds <= 3) {
                    vibrate();
                }
            }

            @Override
            public void onFinish() {
                countdownText.setText("0");
                Log.d("SosCountdownActivity", "Countdown finished. Starting EmergencyForegroundService.");

                if (!hasRequiredPermissions()) {
                    Log.e("SosCountdownActivity", "Missing critical permissions for emergency services.");
                    Toast.makeText(SosCountdownActivity.this, "Critical permissions missing.", Toast.LENGTH_LONG).show();
                    return;
                }

                try {
                    Intent serviceIntent = new Intent(SosCountdownActivity.this, EmergencyForegroundService.class);
                    serviceIntent.putExtra(EXTRA_IS_SILENT, isSilent);
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        startForegroundService(serviceIntent);
                    } else {
                         startService(serviceIntent);
                    }
                } catch (Exception e) {
                    Log.e("SosCountdownActivity", "Failed to start Emergency Service", e);
                    Toast.makeText(SosCountdownActivity.this, "Error starting SOS Service: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }

                // Transition to Deactivation Screen
                Intent uiIntent = new Intent(SosCountdownActivity.this, DeactivationActivity.class);
                uiIntent.putExtra(DeactivationActivity.EXTRA_SOS_SITUATION, situationContext);
                startActivity(uiIntent);
                finish();
            }
        }.start();
    }

    private boolean hasRequiredPermissions() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED &&
               ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED &&
               ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
               ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED &&
               ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void showPinDialogToCancel() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Enter Safety PIN to Cancel SOS");

        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setHint("4-digit PIN");
        builder.setView(input);

        builder.setPositiveButton("Confirm", (dialog, which) -> {
            String enteredPin = input.getText().toString();
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
            String savedPin = prefs.getString(SafetyPinActivity.KEY_SAFETY_PIN, "");
            String hashedEntered = SafetyPinActivity.hashPin(enteredPin);

            boolean isValid = false;
            if (savedPin.isEmpty()) {
                isValid = "1234".equals(enteredPin);
            } else if (savedPin.length() == 4) {
                isValid = enteredPin.equals(savedPin);
            } else {
                isValid = hashedEntered != null && hashedEntered.equals(savedPin);
            }

            if (isValid) {
                Log.d("SosCountdownActivity", "Correct PIN entered. Transitioning to CANCELLED.");
                SosStateMachine.getInstance().transitionTo(SosState.CANCELLED);
                cancelCountdown();
            } else {
                Toast.makeText(this, "Incorrect PIN. SOS will proceed.", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Back", (dialog, which) -> dialog.cancel());

        builder.show();
    }

    private void cancelCountdown() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        Toast.makeText(this, "SOS Cancelled", Toast.LENGTH_SHORT).show();
        finish();
    }

    /**
     * Map the raw SOS source string to a higher-level situation key
     * understood by LawSuggestionEngine (e.g., "SHAKE", "SCREAM", "MANUAL").
     */
    private String mapSourceToSituation(String source) {
        if (source == null) {
            return "UNKNOWN";
        }
        String normalized = source.toUpperCase();
        if (normalized.contains("SHAKE")) {
            return "SHAKE";
        } else if (normalized.contains("SCREAM")) {
            return "SCREAM";
        } else if (normalized.contains("VOICE")) {
            return "WORKPLACE"; // Example: voice trigger could be used in workplace/controlled settings
        } else if (normalized.contains("TIMER")) {
            return "MANUAL";
        } else {
            // Default for button presses or unknown sources
            return "MANUAL";
        }
    }

    private void vibrate() {
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(100, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(100);
            }
        }
    }

    @Override
    public void onBackPressed() {
        // Step 1: Lock Screen - Prevent accidental exit
        // User must explicitly tap "Cancel" and enter PIN
        Toast.makeText(this, "SOS Active! Tap Cancel to stop.", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }
}
