package com.safeherai;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;
import android.util.Log;

import com.google.android.gms.maps.MapsInitializer;
import com.google.android.gms.maps.OnMapsSdkInitializedCallback;
import com.google.firebase.FirebaseApp;

public class SafeHerAiApplication extends Application implements OnMapsSdkInitializedCallback {

    public static final String CHANNEL_ID = "SafeHerAiServiceChannel";
    private static final String TAG = "SafeHerAiApplication";

    @Override
    public void onCreate() {
        super.onCreate();

        // Initialize Firebase safely
        try {
            FirebaseApp.initializeApp(this);
            Log.d(TAG, "Firebase initialized successfully.");
        } catch (Exception e) {
            Log.e(TAG, "********************************************************************************");
            Log.e(TAG, "******************** FIREBASE INITIALIZATION FAILED ********************");
            Log.e(TAG, "********************************************************************************", e);
        }

        // Initialize Maps SDK safely
        try {
            MapsInitializer.initialize(this, MapsInitializer.Renderer.LATEST, this);
            Log.d(TAG, "Maps SDK initialized successfully.");
        } catch (Exception e) {
            Log.e(TAG, "********************************************************************************");
            Log.e(TAG, "********************** MAPS SDK INITIALIZATION FAILED **********************");
            Log.e(TAG, "********************************************************************************", e);
        }

        // Initialize State Persistence
        com.safeherai.logic.SosStateMachine.getInstance().init(this);

        createNotificationChannel();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "SafeHerAI Service Channel",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(serviceChannel);
            }
        }
    }

    @Override
    public void onMapsSdkInitialized(MapsInitializer.Renderer renderer) {
        switch (renderer) {
            case LATEST:
                Log.d(TAG, "Google Maps renderer: LATEST");
                break;
            case LEGACY:
                Log.d(TAG, "Google Maps renderer: LEGACY");
                break;
        }
    }
}
