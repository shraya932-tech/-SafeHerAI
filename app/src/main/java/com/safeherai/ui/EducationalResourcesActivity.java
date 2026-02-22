package com.safeherai.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import com.safeherai.R;

public class EducationalResourcesActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_educational_resources);

        Button btnSafetyTips = findViewById(R.id.btnSafetyTips);
        Button btnSelfDefense = findViewById(R.id.btnSelfDefense);
        Button btnLaws = findViewById(R.id.btnLaws);
        Button btnHelplines = findViewById(R.id.btnHelplines);

        btnSafetyTips.setOnClickListener(v -> 
            startActivity(new Intent(this, SafetyTipsActivity.class)));

        btnSelfDefense.setOnClickListener(v -> 
            startActivity(new Intent(this, SelfDefenseActivity.class)));

        btnLaws.setOnClickListener(v -> 
            startActivity(new Intent(this, ProtectionLawsActivity.class)));

        btnHelplines.setOnClickListener(v -> 
            startActivity(new Intent(this, EmergencyHelplinesActivity.class)));
    }
}
