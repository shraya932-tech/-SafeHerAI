package com.safeherai.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.safeherai.R;
import com.safeherai.logic.SirenManager;

public class EscapeActivity extends AppCompatActivity {

    private TextView tvSirenLabel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_escape);

        // Fake Call
        findViewById(R.id.btnFakeCall).setOnClickListener(v -> 
            startActivity(new Intent(this, com.safeherai.ui.FakeCallSelectionActivity.class))
        );

        // Siren
        tvSirenLabel = findViewById(R.id.tvSirenLabel);
        findViewById(R.id.btnSiren).setOnClickListener(v -> {
            SirenManager.getInstance().toggleSiren(this);
            updateSirenUI();
        });

        // Nearby Help
        findViewById(R.id.btnNearbyHelp).setOnClickListener(v -> 
            startActivity(new Intent(this, com.safeherai.ui.NearbyHelpActivity.class))
        );

        // Emergency Contacts
        findViewById(R.id.btnEmergencyContacts).setOnClickListener(v -> 
            startActivity(new Intent(this, com.safeherai.ui.EmergencyContactsActivity.class))
        );
        
        updateSirenUI();
    }

    private void updateSirenUI() {
        if (SirenManager.getInstance().isSirenPlaying()) {
            tvSirenLabel.setText(R.string.siren_stop);
            tvSirenLabel.setTextColor(getColor(R.color.white));
        } else {
            tvSirenLabel.setText(R.string.siren_start);
            tvSirenLabel.setTextColor(getColor(R.color.white));
        }
    }
}