package com.safeherai.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.safeherai.R;

public class SetupActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup);

        findViewById(R.id.btnMedical).setOnClickListener(v -> 
            startActivity(new Intent(this, com.safeherai.ui.MedicalProfileActivity.class))
        );

        findViewById(R.id.btnPin).setOnClickListener(v -> 
            startActivity(new Intent(this, com.safeherai.ui.SafetyPinActivity.class))
        );

        findViewById(R.id.btnVault).setOnClickListener(v -> 
            startActivity(new Intent(this, com.safeherai.ui.EvidenceVaultActivity.class))
        );


    }
}