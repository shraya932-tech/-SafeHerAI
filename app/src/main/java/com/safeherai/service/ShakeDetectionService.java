package com.safeherai.service;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;

import com.safeherai.logic.MasterSosController;
import com.safeherai.utility.ShakeDetector;

public class ShakeDetectionService extends Service {

    private SensorManager sensorManager;
    private Sensor accelerometer;
    private ShakeDetector shakeDetector;
    private MasterSosController masterSosController;

    @Override
    public void onCreate() {
        super.onCreate();
        masterSosController = MasterSosController.getInstance(this);
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        }

        shakeDetector = new ShakeDetector(count -> {
            if (count >= 3) { // Trigger on 3 shakes
                Log.d("ShakeDetection", "SOS triggered by shake!");
                masterSosController.triggerSOS("Shake", false);
                // Reset count after triggering
                shakeDetector.resetShakeCount();
            }
        });
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        ServiceHelper.startForegroundService(this, "Shake Detection Active", "Listening for emergency shakes.");
        if (accelerometer != null) {
            sensorManager.registerListener(shakeDetector, accelerometer, SensorManager.SENSOR_DELAY_NORMAL);
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (sensorManager != null) {
            sensorManager.unregisterListener(shakeDetector);
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
