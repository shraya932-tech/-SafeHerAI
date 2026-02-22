package com.safeherai.service;

import android.app.ActivityManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.Nullable;

import com.safeherai.R;
import com.safeherai.ui.DeactivationActivity;

public class SirenService extends Service {
    private static final String TAG = "SirenService";

    @Override
    public void onCreate() {
        super.onCreate();
        // Audio is handled by SirenManager singleton
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            // Requirement for Foreground Service: Must show notification immediately
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceHelper.startForegroundService(this, "Siren Active", "Emitting high-decibel distress signal.", android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                ServiceHelper.startForegroundService(this, "Siren Active", "Emitting high-decibel distress signal.");
            }

            // Start siren via Manager (LOUD AUDIO ONLY)
            com.safeherai.logic.SirenManager.getInstance().startSiren(this);

        } catch (Exception e) {
            Log.e(TAG, "Fatal error in SirenService.onStartCommand", e);
            stopSelf();
        }

        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        // Stop siren via Manager
        com.safeherai.logic.SirenManager.getInstance().stopSiren(this);
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
