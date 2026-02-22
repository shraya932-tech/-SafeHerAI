package com.safeherai.service;

import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.Nullable;

import com.safeherai.logic.MasterSosController;

public class PowerButtonService extends Service {

    private static final String TAG = "PowerButtonService";
    private static final int PRESS_THRESHOLD = 5; // Number of presses to trigger SOS
    private static final long TIME_WINDOW_MS = 3000; // 3 seconds to complete the presses

    private int pressCount = 0;
    private long firstPressTime = 0;
    private Handler resetHandler = new Handler(Looper.getMainLooper());
    private MasterSosController masterSosController;

    private final BroadcastReceiver screenStateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (Intent.ACTION_SCREEN_OFF.equals(intent.getAction()) || Intent.ACTION_SCREEN_ON.equals(intent.getAction())) {
                handlePress();
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        masterSosController = MasterSosController.getInstance(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Use the helper to create a consistent foreground notification
        ServiceHelper.startForegroundService(this, "Power Button SOS", "Monitoring power button for SOS activation.");

        // Listen for both screen on and off events for more reliable detection
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        registerReceiver(screenStateReceiver, filter);

        Log.d(TAG, "Service started and receiver registered.");
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        unregisterReceiver(screenStateReceiver);
        resetHandler.removeCallbacksAndMessages(null); // Clean up handler
        Log.d(TAG, "Service destroyed and receiver unregistered.");
    }

    private void handlePress() {
        long now = System.currentTimeMillis();

        // If this is the first press or the time window has expired, reset the count.
        if (pressCount == 0 || (now - firstPressTime > TIME_WINDOW_MS)) {
            pressCount = 1;
            firstPressTime = now;
            // Post a delayed task to reset the count if the sequence isn't completed.
            resetHandler.postDelayed(this::resetCount, TIME_WINDOW_MS);
        } else {
            pressCount++;
        }

        Log.d(TAG, "Power button press detected. Count: " + pressCount);

        if (pressCount >= PRESS_THRESHOLD) {
            Log.d(TAG, "SOS threshold reached! Triggering SOS.");
            masterSosController.triggerSOS("Power Button", false);
            resetCount(); // Reset immediately after triggering
        }
    }

    private void resetCount() {
        pressCount = 0;
        firstPressTime = 0;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
