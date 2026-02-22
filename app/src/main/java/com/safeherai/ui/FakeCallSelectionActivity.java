package com.safeherai.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import com.safeherai.R;

public class FakeCallSelectionActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fake_call_selection);

        Button btnMom = findViewById(R.id.btnCallMom);
        Button btnBoss = findViewById(R.id.btnCallBoss);
        Button btnUnknown = findViewById(R.id.btnCallUnknown);

        btnMom.setOnClickListener(v -> startFakeCall("Mom"));
        btnBoss.setOnClickListener(v -> startFakeCall("Boss"));
        btnUnknown.setOnClickListener(v -> startFakeCall("Unknown Caller"));
    }

    private void startFakeCall(String callerName) {
        Intent intent = new Intent(this, FakeCallActivity.class);
        intent.putExtra("CALLER_NAME", callerName);
        startActivity(intent);
    }
}
