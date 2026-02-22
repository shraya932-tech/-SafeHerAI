package com.safeherai.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.safeherai.R;

public class EmergencyHelplinesActivity extends AppCompatActivity implements View.OnClickListener {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_emergency_helplines);

        findViewById(R.id.btnCallNationalEmergency).setOnClickListener(this);
        findViewById(R.id.btnCallPolice).setOnClickListener(this);
        findViewById(R.id.btnCallWomenSafety).setOnClickListener(this);
        findViewById(R.id.btnCallWomenPoliceHelpline).setOnClickListener(this);
        findViewById(R.id.btnCallChildHelpline).setOnClickListener(this);
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btnCallNationalEmergency) {
            dialPhoneNumber("112");
        } else if (id == R.id.btnCallPolice) {
            dialPhoneNumber("100");
        } else if (id == R.id.btnCallWomenSafety) {
            dialPhoneNumber("181");
        } else if (id == R.id.btnCallWomenPoliceHelpline) {
            dialPhoneNumber("1091");
        } else if (id == R.id.btnCallChildHelpline) {
            dialPhoneNumber("1098");
        }
    }

    private void dialPhoneNumber(String phoneNumber) {
        Intent intent = new Intent(Intent.ACTION_DIAL);
        intent.setData(Uri.parse("tel:" + phoneNumber));
        startActivity(intent);
    }
}
