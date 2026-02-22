package com.safeherai.service;

import android.Manifest;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.telephony.SmsManager;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.preference.PreferenceManager;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.safeherai.logic.SosEscalationManager;
import com.safeherai.ui.EmergencyContactsActivity;
import com.safeherai.ui.MedicalProfileActivity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class LocationTrackingService extends Service {

    private static final String TAG = "SOS_DEBUG";
    private static final long UPDATE_INTERVAL_MS = 2000;
    private static final long FASTEST_INTERVAL_MS = 1000;
    private static final long SMS_INTERVAL_MS = 30000;
    private static final float HIGH_ACCURACY_THRESHOLD_METERS = 10.0f;
    private static final long ACCURACY_WAIT_TIMEOUT_MS = 15000;
    private static final long LAST_LOCATION_MAX_AGE_MS = 5 * 60 * 1000;

    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private SharedPreferences prefs;
    private long lastSmsTime = 0;
    private boolean initialAlertsSent = false;
    private Location bestLocation;
    private Handler accuracyFallbackHandler = new Handler(Looper.getMainLooper());
    private SosEscalationManager sosEscalationManager;

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "LocationTrackingService: onCreate");
        lastSmsTime = System.currentTimeMillis(); 
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        prefs = PreferenceManager.getDefaultSharedPreferences(this);
        sosEscalationManager = new SosEscalationManager(this);

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                if (locationResult == null) {
                    return;
                }
                for (Location location : locationResult.getLocations()) {
                    Log.d(TAG, "Location Update Received. Accuracy: " + location.getAccuracy() + "m");
                    if (isMoreAccurate(location)) {
                        bestLocation = location;
                        sosEscalationManager.setLastKnownLocation(bestLocation);
                        Log.d(TAG, "New best location found. Accuracy: " + bestLocation.getAccuracy() + "m");
                    }

                    if (!initialAlertsSent && bestLocation != null
                            && bestLocation.getAccuracy() <= HIGH_ACCURACY_THRESHOLD_METERS) {
                        Log.d(TAG, "High accuracy location received. Sending initial alerts.");
                        sendInitialAlerts(bestLocation);
                        initialAlertsSent = true;
                        accuracyFallbackHandler.removeCallbacksAndMessages(null);
                    }

                    updateLocation(location);

                    long currentTime = System.currentTimeMillis();
                    if (bestLocation != null && (currentTime - lastSmsTime >= SMS_INTERVAL_MS)) {
                         Log.d(TAG, "Sending periodic SMS update (30s interval).");
                         sosEscalationManager.sendPeriodicUpdate(bestLocation);
                         lastSmsTime = currentTime;
                    }
                }
            }
        };
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG, "LocationTrackingService: onStartCommand");
        
        // CRITICAL FIX: Start Foreground immediately to avoid crash on Android 8+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceHelper.startForegroundService(this, "Location Tracking Active", "Updating emergency contacts with your live location.", ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
        } else {
            ServiceHelper.startForegroundService(this, "Location Tracking Active", "Updating emergency contacts with your live location.");
        }

        startLocationUpdates();
        
        return START_STICKY;
    }

    private void startLocationUpdates() {
        Log.d(TAG, "startLocationUpdates: Requesting location updates.");
        LocationRequest locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY,
                UPDATE_INTERVAL_MS)
                .setWaitForAccurateLocation(false)
                .setMinUpdateIntervalMillis(FASTEST_INTERVAL_MS)
                .setMaxUpdateAgeMillis(0)
                .build();

        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Log.e(TAG, "startLocationUpdates: Location permission not granted. Stopping service.");
            stopSelf();
            return;
        }
        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
    }

    private boolean isMoreAccurate(Location location) {
        if (location == null) return false;
        if (bestLocation == null) return true;

        long timeDelta = location.getTime() - bestLocation.getTime();
        boolean isSignificantlyNewer = timeDelta > 30000;
        boolean isSignificantlyOlder = timeDelta < -30000;
        boolean isNewer = timeDelta > 0;

        if (isSignificantlyNewer) {
            return true;
        } else if (isSignificantlyOlder) {
            return false;
        }

        int accuracyDelta = (int) (location.getAccuracy() - bestLocation.getAccuracy());
        boolean isLessAccurate = accuracyDelta > 0;
        boolean isMoreAccurate = accuracyDelta < 0;
        boolean isSignificantlyLessAccurate = accuracyDelta > 200;

        boolean isFromSameProvider = isSameProvider(location.getProvider(), bestLocation.getProvider());

        if (isMoreAccurate) {
            return true;
        } else if (isNewer && !isLessAccurate) {
            return true;
        } else if (isNewer && !isSignificantlyLessAccurate && isFromSameProvider) {
            return true;
        }
        return false;
    }

    private boolean isSameProvider(String provider1, String provider2) {
        if (provider1 == null) {
            return provider2 == null;
        }
        return provider1.equals(provider2);
    }

    private void sendInitialAlerts(Location location) {
         broadcastLocation(location);
    }
    
    private void updateLocation(Location location) {
        broadcastLocation(location);
    }
    
    private void broadcastLocation(Location location) {
         if (location == null) return;
         
         Intent intent = new Intent("com.safeherai.LOCATION_UPDATE");
         intent.putExtra("location", location);
         intent.setPackage(getPackageName());
         sendBroadcast(intent);
         Log.d(TAG, "Broadcasting Location Update: " + location.getAccuracy() + "m accuracy");
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "LocationTrackingService: onDestroy");
        if (fusedLocationClient != null && locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
            Log.d(TAG, "Location updates stopped.");
        }
        accuracyFallbackHandler.removeCallbacksAndMessages(null);
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
