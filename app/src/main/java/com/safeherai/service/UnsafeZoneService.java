package com.safeherai.service;

import android.Manifest;
import android.app.ForegroundServiceStartNotAllowedException;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.safeherai.R;
import com.safeherai.ml.KalmanFilter;
import com.safeherai.model.SimpleLatLng;
import com.safeherai.model.UnsafeZoneCluster;
import com.safeherai.ui.UnsafeZoneActivity;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class UnsafeZoneService extends Service {

    public static final String ACTION_APP_IN_FOREGROUND = "com.safeherai.action.APP_IN_FOREGROUND";
    public static final String ACTION_APP_IN_BACKGROUND = "com.safeherai.action.APP_IN_BACKGROUND";
    private boolean isAppInForeground = false;
    private android.content.BroadcastReceiver appStateReceiver;

    private static final String TAG = "UnsafeZoneService";
    private static final String CHANNEL_ID = "UnsafeLocationChannel";
    private static final int NOTIFICATION_ID = 12345;
    private static final String CLUSTERS_FILE_NAME = "unsafe_clusters.json";
    private static final String LOCATION_HISTORY_FILE_NAME = "location_history.json";
    public static final String ACTION_REFRESH_CLUSTERS = "com.safeherai.action.REFRESH_CLUSTERS";
    public static final String ACTION_UNSAFE_ZONE_WARNING = "com.safeherai.action.UNSAFE_ZONE_WARNING";

    private static final long UPDATE_INTERVAL = 5000;
    private static final long FASTEST_INTERVAL = 2000;

    private FusedLocationProviderClient fusedLocationProviderClient;
    private LocationCallback locationCallback;
    private final List<UnsafeZoneCluster> unsafeZoneClusters = new CopyOnWriteArrayList<>();
    private final List<SimpleLatLng> locationHistory = new CopyOnWriteArrayList<>();
    private KalmanFilter kalmanFilterLat;
    private KalmanFilter kalmanFilterLng;
    private HandlerThread handlerThread;
    private Handler fileHandler;
    private android.content.BroadcastReceiver refreshReceiver;

    @Override
    public void onCreate() {
        super.onCreate();
        fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(this);
        createNotificationChannel();

        handlerThread = new HandlerThread("FileIO");
        handlerThread.start();
        fileHandler = new Handler(handlerThread.getLooper());

        fileHandler.post(this::loadLocationHistoryFromFile);
        fileHandler.post(this::loadClustersFromFile);

        refreshReceiver = new android.content.BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (ACTION_REFRESH_CLUSTERS.equals(intent.getAction())) {
                    Log.d(TAG, "Refreshing clusters from file...");
                    fileHandler.post(() -> loadClustersFromFile());
                }
            }
        };

        appStateReceiver = new android.content.BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (ACTION_APP_IN_FOREGROUND.equals(intent.getAction())) {
                    isAppInForeground = true;
                } else if (ACTION_APP_IN_BACKGROUND.equals(intent.getAction())) {
                    isAppInForeground = false;
                }
            }
        };

        android.content.IntentFilter filter = new android.content.IntentFilter();
        filter.addAction(ACTION_REFRESH_CLUSTERS);
        filter.addAction(ACTION_APP_IN_FOREGROUND);
        filter.addAction(ACTION_APP_IN_BACKGROUND);

        ContextCompat.registerReceiver(this, refreshReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED);
        ContextCompat.registerReceiver(this, appStateReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED);

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                for (android.location.Location location : locationResult.getLocations()) {
                    if (location != null) {
                        SimpleLatLng smoothedLocation = processLocation(location);
                        locationHistory.add(smoothedLocation);
                        checkIfUserInUnsafeZone(smoothedLocation);
                    }
                }
            }
        };
    }

    private SimpleLatLng processLocation(android.location.Location location) {
        double lat = location.getLatitude();
        double lng = location.getLongitude();

        if (kalmanFilterLat == null || kalmanFilterLng == null) {
            kalmanFilterLat = new KalmanFilter(lat);
            kalmanFilterLng = new KalmanFilter(lng);
        } else {
            lat = kalmanFilterLat.update(lat);
            lng = kalmanFilterLng.update(lng);
        }
        return new SimpleLatLng(lat, lng);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG, "UnsafeZoneService started");

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.FOREGROUND_SERVICE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                Log.e(TAG, "Attempted to start UnsafeZoneService without location/foreground permissions.");
                stopSelf();
                return START_NOT_STICKY;
            }
        } else {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                Log.e(TAG, "Attempted to start UnsafeZoneService without location permissions.");
                stopSelf();
                return START_NOT_STICKY;
            }
        }

        try {
            startForeground(NOTIFICATION_ID, createNotification());
        } catch (Exception e) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    && e instanceof ForegroundServiceStartNotAllowedException) {
                Log.w(TAG, "Foreground service start not allowed.", e);
            } else {
                Log.e(TAG, "Error starting foreground service", e);
            }
            stopSelf();
            return START_NOT_STICKY;
        }
        startLocationUpdates();
        return START_STICKY;
    }

    private void startLocationUpdates() {
        LocationRequest locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, UPDATE_INTERVAL)
                .setMinUpdateIntervalMillis(FASTEST_INTERVAL)
                .build();

        try {
            fusedLocationProviderClient.requestLocationUpdates(locationRequest, locationCallback,
                    Looper.getMainLooper());
        } catch (SecurityException e) {
            Log.e(TAG, "Location permission not granted.", e);
        }
    }

    private void checkIfUserInUnsafeZone(SimpleLatLng currentLocation) {
        if (unsafeZoneClusters.isEmpty()) {
            return;
        }

        for (UnsafeZoneCluster cluster : unsafeZoneClusters) {
            double distance = haversineDistance(currentLocation, cluster.getCentroid());
            if (distance <= cluster.getRadius()) {
                sendUnsafeZoneWarning();
                break;
            }
        }
    }

    private void sendUnsafeZoneWarning() {
        Intent broadcastIntent = new Intent(ACTION_UNSAFE_ZONE_WARNING);
        broadcastIntent.setPackage(getPackageName());
        sendBroadcast(broadcastIntent);

        if (isAppInForeground) {
            Log.d(TAG, "App is in foreground, suppressing unsafe zone notification.");
            return;
        }

        Intent notificationIntent = new Intent(this, UnsafeZoneActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, notificationIntent,
                PendingIntent.FLAG_IMMUTABLE);

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Unsafe Zone Alert")
                .setContentText("You are entering a known unsafe zone. Stay alert.")
                .setSmallIcon(R.drawable.ic_notification)
                .setContentIntent(pendingIntent)
                .build();

        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        notificationManager.notify(NOTIFICATION_ID + 1, notification);
    }


    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "Unsafe Zone Service Channel",
                    NotificationManager.IMPORTANCE_DEFAULT);
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(serviceChannel);
        }
    }

    private Notification createNotification() {
        Intent notificationIntent = new Intent(this, UnsafeZoneActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, notificationIntent,
                PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("SafeHerAI is running")
                .setContentText("Monitoring your location for unsafe zones.")
                .setSmallIcon(R.drawable.ic_notification)
                .setContentIntent(pendingIntent)
                .build();
    }

    private void loadClustersFromFile() {
        File file = new File(getFilesDir(), CLUSTERS_FILE_NAME);
        if (!file.exists()) {
            return;
        }
        try (FileInputStream fis = openFileInput(CLUSTERS_FILE_NAME);
                InputStreamReader isr = new InputStreamReader(fis);
                BufferedReader bufferedReader = new BufferedReader(isr)) {

            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = bufferedReader.readLine()) != null) {
                sb.append(line);
            }

            Gson gson = new Gson();
            Type clusterListType = new TypeToken<ArrayList<UnsafeZoneCluster>>() {
            }.getType();
            List<UnsafeZoneCluster> loadedClusters = gson.fromJson(sb.toString(), clusterListType);
            if (loadedClusters != null) {
                unsafeZoneClusters.clear();
                unsafeZoneClusters.addAll(loadedClusters);
            }

        } catch (Exception e) {
            Log.e(TAG, "Failed to load clusters from file", e);
        }
    }

    private void saveLocationHistoryToFile() {
        Gson gson = new Gson();
        String json = gson.toJson(locationHistory);
        try (FileOutputStream fos = openFileOutput(LOCATION_HISTORY_FILE_NAME, MODE_PRIVATE)) {
            fos.write(json.getBytes());
        } catch (Exception e) {
            Log.e(TAG, "Failed to save location history to file", e);
        }
    }

    private void loadLocationHistoryFromFile() {
        File file = new File(getFilesDir(), LOCATION_HISTORY_FILE_NAME);
        if (!file.exists()) {
            return;
        }
        try (FileInputStream fis = openFileInput(LOCATION_HISTORY_FILE_NAME);
                InputStreamReader isr = new InputStreamReader(fis);
                BufferedReader bufferedReader = new BufferedReader(isr)) {

            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = bufferedReader.readLine()) != null) {
                sb.append(line);
            }

            Gson gson = new Gson();
            Type historyListType = new TypeToken<ArrayList<SimpleLatLng>>() {
            }.getType();
            List<SimpleLatLng> loadedHistory = gson.fromJson(sb.toString(), historyListType);
            if (loadedHistory != null) {
                locationHistory.clear();
                locationHistory.addAll(loadedHistory);
            }

        } catch (Exception e) {
            Log.e(TAG, "Failed to load location history from file", e);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (refreshReceiver != null) {
            unregisterReceiver(refreshReceiver);
        }
        if (appStateReceiver != null) {
            unregisterReceiver(appStateReceiver);
        }
        fusedLocationProviderClient.removeLocationUpdates(locationCallback);
        fileHandler.post(this::saveLocationHistoryToFile);
        handlerThread.quitSafely();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private double haversineDistance(SimpleLatLng latLng1, SimpleLatLng latLng2) {
        final int R = 6371;

        double latDistance = Math.toRadians(latLng2.latitude - latLng1.latitude);
        double lonDistance = Math.toRadians(latLng2.longitude - latLng1.longitude);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(latLng1.latitude)) * Math.cos(Math.toRadians(latLng2.latitude))
                        * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c * 1000;
    }
}
