package com.safeherai.ui;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceManager;

import com.safeherai.R;

public class SafetyPinActivity extends AppCompatActivity {

    public static final String KEY_SAFETY_PIN = "safety_pin";
    public static final String EXTRA_VALIDATE_MODE = "validate_mode";

    private EditText etPin, etConfirmPin;
    private Button btnSavePin, btnChangePin, btnDeletePin;
    private TextView tvPinFeedback;
    private LinearLayout layoutManagePin;
    
    private SharedPreferences prefs;
    private boolean isValidationMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_safety_pin);

        prefs = PreferenceManager.getDefaultSharedPreferences(this);
        
        // Bind Views
        etPin = findViewById(R.id.etPin);
        etConfirmPin = findViewById(R.id.etConfirmPin);
        btnSavePin = findViewById(R.id.btnSavePin);
        tvPinFeedback = findViewById(R.id.tvPinFeedback);
        layoutManagePin = findViewById(R.id.layoutManagePin);
        btnChangePin = findViewById(R.id.btnChangePin);
        btnDeletePin = findViewById(R.id.btnDeletePin);


        isValidationMode = getIntent().getBooleanExtra(EXTRA_VALIDATE_MODE, false);

        if (isValidationMode) {
            setupValidationMode();
        } else {
            setupManageMode();
        }

        setupTextWatchers();
        setupClickListeners();
    }

    private void setupManageMode() {
        updateManageUI();
    }

    private void setupValidationMode() {
        TextView tvTitle = findViewById(R.id.tvPinTitle);
        tvTitle.setText("ENTER PIN TO CANCEL");
        
        // In validation mode, we only need to enter the PIN once, checking against saved
        findViewById(R.id.etConfirmPin).setVisibility(View.GONE);
        ((TextView)findViewById(R.id.tvPinFeedback)).setVisibility(View.GONE); // Hide feedback text in validation
         // Change "Confirm PIN" text header visibility if needed, but for simplicity let's hide the second input only.
         // Actually, let's just use the first field.
         
         btnSavePin.setText("VERIFY PIN");
         layoutManagePin.setVisibility(View.GONE);

    }

    private void updateManageUI() {
        String savedPin = prefs.getString(KEY_SAFETY_PIN, "");
        if (!savedPin.isEmpty()) {
            layoutManagePin.setVisibility(View.VISIBLE);
            etPin.setText("");
            etConfirmPin.setText("");
            btnSavePin.setText("UPDATE PIN");
            // If explicit "Change" flow is desired, we could hide inputs until "Change" is clicked.
            // For now, keeping inputs visible allows direct update.
        } else {
            layoutManagePin.setVisibility(View.GONE);
            btnSavePin.setText("SAVE PIN");
        }
        
        validateInputs(); // Reset button state
    }

    private void setupTextWatchers() {
        TextWatcher watcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                validateInputs();
            }
            @Override
            public void afterTextChanged(Editable s) {}
        };

        etPin.addTextChangedListener(watcher);
        etConfirmPin.addTextChangedListener(watcher);
    }

    private void validateInputs() {
        String pin = etPin.getText().toString();
        String confirm = etConfirmPin.getText().toString();

        if (isValidationMode) {
            // In validation mode, just check length
            btnSavePin.setEnabled(pin.length() == 4);
            btnSavePin.setAlpha(pin.length() == 4 ? 1.0f : 0.5f);
            return;
        }

        // Manage Mode Logic
        boolean isLengthValid = pin.length() == 4;
        boolean isMatch = pin.equals(confirm);

        if (isLengthValid && !confirm.isEmpty()) {
            tvPinFeedback.setVisibility(View.VISIBLE);
            if (isMatch) {
                tvPinFeedback.setText("✓ PINs match");
                tvPinFeedback.setTextColor(ContextCompat.getColor(this, R.color.neon_teal));
            } else {
                tvPinFeedback.setText("✕ PINs do not match");
                tvPinFeedback.setTextColor(ContextCompat.getColor(this, R.color.neon_red));
            }
        } else {
            tvPinFeedback.setVisibility(View.INVISIBLE);
        }

        boolean isValid = isLengthValid && isMatch;
        btnSavePin.setEnabled(isValid);
        btnSavePin.setAlpha(isValid ? 1.0f : 0.5f);
    }

    private void setupClickListeners() {
        btnSavePin.setOnClickListener(v -> {
            String enteredPin = etPin.getText().toString();
            
            if (isValidationMode) {
                verifyPin(enteredPin);
            } else {
                savePin(enteredPin);
            }
        });

        btnChangePin.setOnClickListener(v -> {
            // Focus on input to change
            etPin.requestFocus();
            Toast.makeText(this, "Enter new PIN above", Toast.LENGTH_SHORT).show();
        });

        btnDeletePin.setOnClickListener(v -> showDeleteConfirmation());
        

    }

    private void savePin(String newPin) {
        String hashedPin = hashPin(newPin);
        if (hashedPin != null) {
            prefs.edit().putString(KEY_SAFETY_PIN, hashedPin).apply();
            triggerHapticFeedback();
            Toast.makeText(this, "Safety PIN Saved Successfully (Encrypted)", Toast.LENGTH_SHORT).show();
            updateManageUI();
        } else {
            Toast.makeText(this, "Error saving PIN", Toast.LENGTH_SHORT).show();
        }
    }

    private void verifyPin(String enteredPin) {
        String savedPin = prefs.getString(KEY_SAFETY_PIN, "");
        String hashedEntered = hashPin(enteredPin);
        
        // Handle migration or legacy plain text (if any) - though we assume fresh install or overwrite
        // Robust check: if savedPin length is small (e.g. 4), it's legacy. If > 32, it's hash.
        boolean isMatch = false;
        if (savedPin.length() == 4) {
             isMatch = enteredPin.equals(savedPin);
             // Auto-migrate if matched
             if (isMatch) {
                 prefs.edit().putString(KEY_SAFETY_PIN, hashedEntered).apply();
             }
        } else {
             isMatch = hashedEntered != null && hashedEntered.equals(savedPin);
        }

        if (isMatch) {
             triggerHapticFeedback();
             setResult(RESULT_OK);
             finish();
        } else {
            Toast.makeText(this, "Incorrect PIN", Toast.LENGTH_SHORT).show();
            etPin.setText("");
            vibrateError();
        }
    }

    private void showDeleteConfirmation() {
        new AlertDialog.Builder(this)
            .setTitle("Delete Safety PIN?")
            .setMessage("Anyone will be able to cancel your SOS alerts without verification.")
            .setPositiveButton("DELETE", (dialog, which) -> {
                prefs.edit().remove(KEY_SAFETY_PIN).apply();
                Toast.makeText(this, "PIN Deleted", Toast.LENGTH_SHORT).show();
                updateManageUI();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
    
    private void triggerHapticFeedback() {
        Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        if (v != null) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                v.vibrate(50);
            }
        }
    }
    
    private void vibrateError() {
         Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        if (v != null) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                v.vibrate(200);
            }
        }
    }

    /**
     * Hashes the PIN using SHA-256 for secure storage.
     */
    public static String hashPin(String pin) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(pin.getBytes("UTF-8"));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
