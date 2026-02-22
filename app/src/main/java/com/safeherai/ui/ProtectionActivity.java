package com.safeherai.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.safeherai.R;
import com.safeherai.service.PowerButtonService;
import com.safeherai.service.ShakeDetectionService;
import com.safeherai.service.VoiceActivationService;

public class ProtectionActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_protection);

        setupSwitches();
        
        findViewById(R.id.btnSafetyTimer).setOnClickListener(v -> 
            startActivity(new Intent(this, com.safeherai.ui.TimedSosActivity.class))
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateSwitchStates();
    }

    private void setupSwitches() {
        MaterialSwitch switchShake = findViewById(R.id.switchShake);
        MaterialSwitch switchPower = findViewById(R.id.switchPower);
        MaterialSwitch switchVoice = findViewById(R.id.switchVoice);

        // Listeners
        switchShake.setOnCheckedChangeListener((v, isChecked) -> 
            toggleService(ShakeDetectionService.class, isChecked, "Shake Detection"));
            
        switchPower.setOnCheckedChangeListener((v, isChecked) -> 
            toggleService(PowerButtonService.class, isChecked, "Power Button SOS"));
            
        switchVoice.setOnCheckedChangeListener((v, isChecked) -> 
            toggleService(VoiceActivationService.class, isChecked, "Voice Activation"));
    }

    private void updateSwitchStates() {
        MaterialSwitch switchShake = findViewById(R.id.switchShake);
        MaterialSwitch switchPower = findViewById(R.id.switchPower);
        MaterialSwitch switchVoice = findViewById(R.id.switchVoice);

        // Temporarily remove listener to avoid triggering toggle during state update
        switchShake.setOnCheckedChangeListener(null);
        switchPower.setOnCheckedChangeListener(null);
        switchVoice.setOnCheckedChangeListener(null);

        switchShake.setChecked(com.safeherai.util.ServiceUtils.isServiceRunning(this, ShakeDetectionService.class));
        switchPower.setChecked(com.safeherai.util.ServiceUtils.isServiceRunning(this, PowerButtonService.class));
        switchVoice.setChecked(com.safeherai.util.ServiceUtils.isServiceRunning(this, VoiceActivationService.class));

        // Re-attach listeners
        setupSwitches();
    }

    private void toggleService(Class<?> serviceClass, boolean isEnabled, String name) {
        if (isEnabled) {
             // simplified permission check for now
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                if (!com.safeherai.util.ServiceUtils.isServiceRunning(this, serviceClass)) {
                    startService(new Intent(this, serviceClass));
                    Toast.makeText(this, name + " ON", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, "Permissions Missing!", Toast.LENGTH_SHORT).show();
                // Revert switch if permission failed
                updateSwitchStates();
            }
        } else {
            if (com.safeherai.util.ServiceUtils.isServiceRunning(this, serviceClass)) {
                stopService(new Intent(this, serviceClass));
                Toast.makeText(this, name + " OFF", Toast.LENGTH_SHORT).show();
            }
        }
    }
}