package com.safeherai.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.safeherai.R;
import com.safeherai.logic.MasterSosController;

import java.util.Locale;

public class TimedSosActivity extends AppCompatActivity {

    private static final int REQUEST_CODE_CANCEL_PIN = 202;
    private static final String PREFS_NAME = "SafetyTimerPrefs";
    private static final String PREF_END_TIME = "timer_end_time";
    private static final String PREF_IS_RUNNING = "timer_is_running";

    private Button btn15Min, btn30Min, btnCustom, btnApplyCustom, btnMainAction;
    private TextView tvTimerCountdown;
    private LinearLayout layoutCustomInput;
    private EditText editHours, editMinutes;

    private long selectedDuration = 0;
    private CountDownTimer countDownTimer;
    private boolean isTimerRunning = false;
    
    private MasterSosController masterSosController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_timed_sos);

        masterSosController = MasterSosController.getInstance(this);

        // Bind Views
        btn15Min = findViewById(R.id.btn15Min);
        btn30Min = findViewById(R.id.btn30Min);
        btnCustom = findViewById(R.id.btnCustom);
        btnApplyCustom = findViewById(R.id.btnApplyCustom);
        btnMainAction = findViewById(R.id.btnMainAction);
        tvTimerCountdown = findViewById(R.id.tvTimerCountdown);
        layoutCustomInput = findViewById(R.id.layoutCustomInput);
        editHours = findViewById(R.id.editHours);
        editMinutes = findViewById(R.id.editMinutes);

        // Setup Listeners
        btn15Min.setOnClickListener(v -> selectPreset(15 * 60 * 1000, btn15Min));
        btn30Min.setOnClickListener(v -> selectPreset(30 * 60 * 1000, btn30Min));
        btnCustom.setOnClickListener(v -> toggleCustomInput());
        
        btnApplyCustom.setOnClickListener(v -> applyCustomDuration());
        
        btnMainAction.setOnClickListener(v -> {
            if (isTimerRunning) {
                // Request Stop (Requires PIN)
                Intent intent = new Intent(TimedSosActivity.this, SafetyPinActivity.class);
                intent.putExtra(SafetyPinActivity.EXTRA_VALIDATE_MODE, true);
                startActivityForResult(intent, REQUEST_CODE_CANCEL_PIN);
            } else {
                startTimer();
            }
        });
        
        setupInputWatchers();
        checkSavedTimerState();
        checkGlobalSosState();
    }
    
    private void checkGlobalSosState() {
        if (com.safeherai.logic.SosStateMachine.getInstance().getCurrentState() != com.safeherai.logic.SosState.IDLE) {
            // If we are in any non-IDLE state (COUNTDOWN, EMERGENCY_ACTIVE), show triggered state
            btnMainAction.setText("SOS TRIGGERED");
            btnMainAction.setEnabled(false);
            disableInputs(true);
            
            // If timer was running, ensure we don't double-trigger or show confusing state
            if (isTimerRunning) {
                stopTimer(); // Cancel local timer, global SOS takes precedence
            }
            updateTimerDisplay(0);
        }
    }
    
    private void checkSavedTimerState() {
        android.content.SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean wasRunning = prefs.getBoolean(PREF_IS_RUNNING, false);
        long endTime = prefs.getLong(PREF_END_TIME, 0);

        if (wasRunning && endTime > 0) {
            long currentTime = System.currentTimeMillis();
            long remaining = endTime - currentTime;

            if (remaining > 0) {
                // Resume
                selectedDuration = remaining; // Just for reference, logic uses actual remaining
                resumeTimer(remaining);
            } else {
                // Expired while closed
                handleExpiredTimer();
            }
        }
    }

    private void setupInputWatchers() {
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) { }
        };
        editHours.addTextChangedListener(watcher);
        editMinutes.addTextChangedListener(watcher);
    }

    private void selectPreset(long duration, Button selectedBtn) {
        if (isTimerRunning) return;

        selectedDuration = duration;
        updateTimerDisplay(duration);
        
        resetButtonStyles();
        
        selectedBtn.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.neon_cyan));
        selectedBtn.setTextColor(ContextCompat.getColor(this, R.color.black));
        
        layoutCustomInput.setVisibility(View.GONE);
        btnMainAction.setEnabled(true);
        btnMainAction.setText("Start Safety Timer");
    }
    
    private void toggleCustomInput() {
        if (isTimerRunning) return;
        resetButtonStyles();
        
        btnCustom.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.neon_cyan));
        btnCustom.setTextColor(ContextCompat.getColor(this, R.color.black));
        
        layoutCustomInput.setVisibility(View.VISIBLE);
        btnMainAction.setEnabled(false); 
    }
    
    private void resetButtonStyles() {
        int colorBg = 0x20FFFFFF; 
        int colorText = ContextCompat.getColor(this, R.color.white);
        
        styleButton(btn15Min, colorBg, colorText);
        styleButton(btn30Min, colorBg, colorText);
        styleButton(btnCustom, colorBg, colorText);
    }
    
    private void styleButton(Button btn, int bgTint, int textColor) {
        btn.setBackgroundColor(bgTint);
        btn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(bgTint));
        btn.setTextColor(textColor);
    }

    private void applyCustomDuration() {
        String hStr = editHours.getText().toString();
        String mStr = editMinutes.getText().toString();
        
        int h = hStr.isEmpty() ? 0 : Integer.parseInt(hStr);
        int m = mStr.isEmpty() ? 0 : Integer.parseInt(mStr);
        
        long duration = (h * 3600 * 1000L) + (m * 60 * 1000L);
        
        if (duration > 0) {
            selectedDuration = duration;
            updateTimerDisplay(duration);
            btnMainAction.setEnabled(true);
            btnMainAction.setText("Start Safety Timer");
            layoutCustomInput.setVisibility(View.GONE);
        } else {
            Toast.makeText(this, "Please enter a valid duration", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateTimerDisplay(long millis) {
        long hours = millis / 3600000;
        long minutes = (millis % 3600000) / 60000;
        long seconds = (millis % 60000) / 1000;
        tvTimerCountdown.setText(String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds));
    }

    private void startTimer() {
        if (selectedDuration <= 0) return;

        // Save State
        long endTime = System.currentTimeMillis() + selectedDuration;
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                .putLong(PREF_END_TIME, endTime)
                .putBoolean(PREF_IS_RUNNING, true)
                .apply();

        resumeTimer(selectedDuration);
    }
    
    private void resumeTimer(long durationMillis) {
        isTimerRunning = true;
        
        // Update UI
        btnMainAction.setText("I'm Safe (Stop Timer)");
        btnMainAction.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.neon_red));
        btnMainAction.setTextColor(ContextCompat.getColor(this, R.color.white));
        
        disableInputs(false);

        if (countDownTimer != null) countDownTimer.cancel();
        
        countDownTimer = new CountDownTimer(durationMillis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                updateTimerDisplay(millisUntilFinished);
            }

            @Override
            public void onFinish() {
                handleExpiredTimer();
            }
        }.start();
    }
    
    private void handleExpiredTimer() {
        isTimerRunning = false;
        updateTimerDisplay(0);
        
        // Clear Prefs (Conceptually the run is over)
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit().clear().apply();
        
        triggerSOS();
    }
    
    private void disableInputs(boolean enabled) {
        btn15Min.setEnabled(enabled);
        btn30Min.setEnabled(enabled);
        btnCustom.setEnabled(enabled);
    }
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_CANCEL_PIN && resultCode == RESULT_OK) {
             stopTimer();
        }
    }
    
    private void stopTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        isTimerRunning = false;
        
        // Clear State
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit().clear().apply();
        
        // Reset UI
        btnMainAction.setText("Start Safety Timer");
        btnMainAction.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.neon_cyan));
        btnMainAction.setTextColor(ContextCompat.getColor(this, R.color.black));
        
        disableInputs(true);
        updateTimerDisplay(0);
        
        Toast.makeText(this, "Timer Cancelled - You are Safe", Toast.LENGTH_SHORT).show();
    }
    
    private void triggerSOS() {
         masterSosController.triggerSOS("Safety Timer Expired", true); 
         
         // UI State for triggered
         btnMainAction.setText("SOS TRIGGERED");
         btnMainAction.setEnabled(false);
         disableInputs(true);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Only cancel the VISUAL timer to prevent leaks. 
        // DO NOT clear prefs here, so it persists if app killed.
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }
}
