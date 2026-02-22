package com.safeherai.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.safeherai.R;

public class FakeCallActivity extends AppCompatActivity {

    private TextView txtStatus;
    private Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fake_call);

        TextView txtCaller = findViewById(R.id.txtCaller);
        txtStatus = findViewById(R.id.txtStatus);
        FloatingActionButton btnEnd = findViewById(R.id.btnEndCall);

        String callerName = getIntent().getStringExtra("CALLER_NAME");
        if (callerName == null) {
            callerName = "Unknown Caller"; // Default value
        }

        txtCaller.setText(callerName);
        txtStatus.setText("Ringing...");

        handler.postDelayed(() -> txtStatus.setText("In Call..."), 3000);

        btnEnd.setOnClickListener(v -> finish());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }
}
