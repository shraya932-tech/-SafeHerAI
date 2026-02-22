package com.safeherai.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.safeherai.R;

public class AwarenessActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_awareness);

        findViewById(R.id.btnUnsafeZones).setOnClickListener(v -> 
            startActivity(new Intent(this, com.safeherai.ui.UnsafeZoneActivity.class))
        );

        findViewById(R.id.btnReportIncident).setOnClickListener(v -> 
            startActivity(new Intent(this, com.safeherai.ui.ReportIncidentActivity.class))
        );

        findViewById(R.id.btnResources).setOnClickListener(v -> 
            startActivity(new Intent(this, com.safeherai.ui.EducationalResourcesActivity.class))
        );
    }
}