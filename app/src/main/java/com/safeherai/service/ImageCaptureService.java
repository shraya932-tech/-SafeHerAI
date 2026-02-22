package com.safeherai.service;

import android.app.Service;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;
import androidx.annotation.Nullable;
import java.util.Timer;
import java.util.TimerTask;

public class ImageCaptureService extends Service {

    private static final String TAG = "ImageCaptureService";
    private static final long CAPTURE_INTERVAL = 15 * 1000; // 15 seconds

    private Timer timer;

    @Override
    public void onCreate() {
        super.onCreate();
        timer = new Timer();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        ServiceHelper.startForegroundService(this, "SOS Active", "Capturing evidence photos.");
        Log.d(TAG, "Image capture service started.");

        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                // This is where you would add your image capture logic.
                // Since we cannot implement the full camera logic here, we will log a message.
                Log.d(TAG, "Capturing front and rear camera images...");
            }
        }, 0, CAPTURE_INTERVAL);

        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (timer != null) {
            timer.cancel();
        }
        Log.d(TAG, "Image capture service stopped.");
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
