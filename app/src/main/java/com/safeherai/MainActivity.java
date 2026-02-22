package com.safeherai;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.safeherai.logic.MasterSosController;
import com.safeherai.logic.SosStateMachine;
import com.safeherai.ui.EscapeActivity;
import com.safeherai.ui.ProtectionActivity;
import com.safeherai.ui.AwarenessActivity;
import com.safeherai.ui.SetupActivity;
import com.safeherai.ui.auth.ProfileActivity;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_PERMISSIONS = 1001;
    private MasterSosController masterSosController;
    private android.view.View btnCancelSos;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Check Authentication Status
        try {
            if (FirebaseAuth.getInstance().getCurrentUser() == null) {
                startActivity(new Intent(this, com.safeherai.ui.auth.SignInActivity.class));
                finish();
                return;
            }
        } catch (Exception e) {
            Log.e("AuthCheck", "Firebase Auth not initialized", e);
        }

        setContentView(R.layout.activity_main);

        // Initialize the MasterSosController
        masterSosController = MasterSosController.getInstance(this);
        // Initialize StateMachine explicitly to prevent onResume crash
        SosStateMachine.getInstance();

        setupSoS();
        setupGrid();
        
        btnCancelSos = findViewById(R.id.btnCancelSos);
        btnCancelSos.setOnClickListener(v -> {
            startActivity(new Intent(this, com.safeherai.ui.DeactivationActivity.class));
        });

        findViewById(R.id.btnProfile).setOnClickListener(v -> 
            startActivity(new Intent(this, ProfileActivity.class))
        );

        requestCorePermissions();
    }
    
    // --- Setup Logic ---

    private void setupSoS() {
         findViewById(R.id.btnSos).setOnClickListener(v -> {
            Log.d("MainActivity", "SOS button pressed");
            masterSosController.triggerSOS("SOS Button", false);
        });

        findViewById(R.id.btnSilentSos).setOnClickListener(v -> {
            Log.d("MainActivity", "Silent SOS button pressed");
            masterSosController.triggerSOS("Silent SOS Button", true);
        });
    }

    private void setupGrid() {
        findViewById(R.id.gridEscape).setOnClickListener(v -> 
            startActivity(new Intent(this, EscapeActivity.class))
        );

        findViewById(R.id.gridProtection).setOnClickListener(v -> 
            startActivity(new Intent(this, ProtectionActivity.class))
        );

        findViewById(R.id.gridAwareness).setOnClickListener(v -> 
            startActivity(new Intent(this, AwarenessActivity.class))
        );

        findViewById(R.id.gridSetup).setOnClickListener(v -> 
            startActivity(new Intent(this, SetupActivity.class))
        );
    }



    // --- Permissions Logic ---

    protected void onResume() {
        super.onResume();
        // Reset state to IDLE if returning to MainActivity and not in an active SOS
        // NOTE: We only auto-reset if we are sure it's not a real emergency. 
        // For now, let's trust the state machine. If it says ACTIVE, we show the cancel button.
        // If the user *manually* came back here during an SOS, they should see the cancel button.
        
        updateSosUiState();

        startSosPulse();
        loadProfileImage();
    }

    private void updateSosUiState() {
        if (SosStateMachine.getInstance().getCurrentState() == com.safeherai.logic.SosState.EMERGENCY_ACTIVE) {
            btnCancelSos.setVisibility(android.view.View.VISIBLE);
        } else {
            btnCancelSos.setVisibility(android.view.View.GONE);
        }
    }
    
    private void loadProfileImage() {
        android.content.SharedPreferences prefs = androidx.preference.PreferenceManager.getDefaultSharedPreferences(this);
        String path = prefs.getString("local_profile_pic_path", null);
        de.hdodenhof.circleimageview.CircleImageView btnProfile = findViewById(R.id.btnProfile);
        
        if (path != null) {
            java.io.File imgFile = new java.io.File(path);
            if (imgFile.exists()) {
                btnProfile.setImageURI(android.net.Uri.fromFile(imgFile));
            } else {
                btnProfile.setImageResource(R.drawable.ic_person);
            }
        } else {
            btnProfile.setImageResource(R.drawable.ic_person);
        }
    }

    private void startSosPulse() {
        android.view.View pulseRing = findViewById(R.id.sosPulseRing);
        if (pulseRing != null) {
            pulseRing.setVisibility(android.view.View.VISIBLE);
            
            android.animation.ObjectAnimator scaleX = android.animation.ObjectAnimator.ofFloat(pulseRing, "scaleX", 1f, 1.5f);
            android.animation.ObjectAnimator scaleY = android.animation.ObjectAnimator.ofFloat(pulseRing, "scaleY", 1f, 1.5f);
            android.animation.ObjectAnimator alpha = android.animation.ObjectAnimator.ofFloat(pulseRing, "alpha", 0.5f, 0f);
            
            android.animation.AnimatorSet set = new android.animation.AnimatorSet();
            set.playTogether(scaleX, scaleY, alpha);
            set.setDuration(1500);
            set.setStartDelay(500); 
            set.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(android.animation.Animator animation) {
                    set.start();
                }
            });
            set.start();
        }

        // 1. Text Glitch Effect
        com.safeherai.ui.view.GlitchTextView tvSos = findViewById(R.id.tvSosLabel);
        if (tvSos != null) {
            tvSos.startGlitch();
        }

        // 2. Background Heartbeat (Grid Pulse)
        android.view.View root = findViewById(R.id.rootLayout);
        if (root != null) {
            android.graphics.drawable.Drawable background = root.getBackground();
            if (background != null) {
                // Animate alpha from 255 (100%) to 180 (70%) and back
                android.animation.ValueAnimator alphaAnim = android.animation.ValueAnimator.ofInt(255, 150);
                alphaAnim.setDuration(2000);
                alphaAnim.setRepeatMode(android.animation.ValueAnimator.REVERSE);
                alphaAnim.setRepeatCount(android.animation.ValueAnimator.INFINITE);
                alphaAnim.addUpdateListener(animation -> {
                    background.setAlpha((int) animation.getAnimatedValue());
                });
                alphaAnim.start();
            }
        }
    }

    private boolean hasCorePermissions() {
        return hasLocationPermission() && hasRecordAudioPermission() && hasSmsPermission() && hasCallPermission()
                && hasNotificationPermission();
    }

    private boolean hasLocationPermission() {
        return ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasRecordAudioPermission() {
        return ActivityCompat.checkSelfPermission(this,
                Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasSmsPermission() {
        return ActivityCompat.checkSelfPermission(this,
                Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasCallPermission() {
        return ActivityCompat.checkSelfPermission(this,
                Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ActivityCompat.checkSelfPermission(this,
                    Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    private void requestCorePermissions() {
        List<String> perms = new ArrayList<>();
        if (!hasSmsPermission())
            perms.add(Manifest.permission.SEND_SMS);
        if (!hasCallPermission())
            perms.add(Manifest.permission.CALL_PHONE);
        if (!hasLocationPermission())
            perms.add(Manifest.permission.ACCESS_FINE_LOCATION);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            perms.add(Manifest.permission.ACCESS_BACKGROUND_LOCATION);
        }
        if (!hasRecordAudioPermission())
            perms.add(Manifest.permission.RECORD_AUDIO);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission()) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS);
        }

        if (!perms.isEmpty()) {
            ActivityCompat.requestPermissions(this, perms.toArray(new String[0]), REQ_PERMISSIONS);
        }
    }
}
