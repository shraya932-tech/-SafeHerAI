package com.safeherai.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import android.content.Context; // Added import for RECEIVER_NOT_EXPORTED

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.safeherai.R;
import com.safeherai.logic.SosEscalationManager;
import com.safeherai.logic.SosState;
import com.safeherai.ui.DeactivationActivity;
import com.safeherai.ui.SosCountdownActivity;

/**
 * The Unkillable Manager.
 * Orchestrates all SOS services as a high-priority Foreground Service.
 */
public class EmergencyForegroundService extends Service implements com.safeherai.logic.SosStateMachine.OnStateChangedListener {

    private static final String TAG = "EmergencyService";
    private static final String CHANNEL_ID = "EmergencyServiceChannel";
    private static final int NOTIFICATION_ID = 999;

    private boolean isSilent = false;
    private SosEscalationManager sosEscalationManager;

    // Receiver to bridge LocationTrackingService -> SosEscalationManager
    private final android.content.BroadcastReceiver locationReceiver = new android.content.BroadcastReceiver() {
        @Override
        public void onReceive(android.content.Context context, Intent intent) {
            if ("com.safeherai.LOCATION_UPDATE".equals(intent.getAction())) {
                android.location.Location location = intent.getParcelableExtra("location");
                if (location != null && sosEscalationManager != null) {
                    Log.d(TAG, "Received Location Broadcast. Updating Manager.");
                    sosEscalationManager.setLastKnownLocation(location);
                }
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        // Initialize Escalation Manager here to persist while service is alive
        sosEscalationManager = new SosEscalationManager(this);
        com.safeherai.logic.SosStateMachine.getInstance().addListener(this);
        
        // Register location receiver
        try {
            android.content.IntentFilter filter = new android.content.IntentFilter("com.safeherai.LOCATION_UPDATE");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(locationReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(locationReceiver, filter);
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to register location receiver", e);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            // 1. IMMEDIATE PRIORITY: Start Foreground to prevent killing
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                int types = android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION |
                            android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                     types |= android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA;
                }
                if (Build.VERSION.SDK_INT >= 34) { // UPSIDE_DOWN_CAKE
                     types |= android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE;
                }
                startForeground(NOTIFICATION_ID, createNotification(), types);
            } else {
                startForeground(NOTIFICATION_ID, createNotification());
            }

            if (intent != null) {
                isSilent = intent.getBooleanExtra(SosCountdownActivity.EXTRA_IS_SILENT, false);
            }

            Log.d(TAG, "EmergencyForegroundService STARTED. Orchestrating emergency actions. Silent mode: " + isSilent);

            // 2. Sync State Machine
            com.safeherai.logic.SosStateMachine.getInstance().transitionTo(SosState.EMERGENCY_ACTIVE);

            // 3. Start Worker Services
            startWorkerServices();
            
            // DEBUG: Confirm success to user
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> 
                android.widget.Toast.makeText(this, "SOS SERVICE STARTED", android.widget.Toast.LENGTH_SHORT).show()
            );

        } catch (Exception e) {
            Log.e(TAG, "Fatal error inside EmergencyForegroundService.onStartCommand", e);
            // DEBUG: Show error to user
            final String errorMsg = e.getMessage();
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> 
                android.widget.Toast.makeText(this, "SOS ERROR: " + errorMsg, android.widget.Toast.LENGTH_LONG).show()
            );
            // Fail-safe: stop this service instead of crashing the whole app
            stopSelf();
        }

        return START_STICKY; // Ask system to restart if killed
    }

    private void startWorkerServices() {
        // A. Location Tracking (Offline First)
        Intent locationIntent = new Intent(this, LocationTrackingService.class);
        ContextCompat.startForegroundService(this, locationIntent);

        // B. Evidence Recording (Audio + Images)
        Intent recordingIntent = new Intent(this, IncidentRecordingService.class);
        ContextCompat.startForegroundService(this, recordingIntent);

        // C. Siren (if not silent)
        if (!isSilent) {
            try {
                // We use SirenService to manage the UI notification for siren as well
                Intent sirenIntent = new Intent(this, SirenService.class);
                ContextCompat.startForegroundService(this, sirenIntent);
            } catch (Exception e) {
                Log.e(TAG, "Failed to start SirenService", e);
            }
        } else {
            Log.d(TAG, "Silent mode is active. Siren will not be started.");
        }

        // D. Escalation (Auto Calls)
        if (sosEscalationManager != null) {
            // FIX: Try to get last known location IMMEDIATELY to avoid "Finding GPS..."
            try {
                android.location.LocationManager lm = (android.location.LocationManager) getSystemService(Context.LOCATION_SERVICE);
                if (androidx.core.app.ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    android.location.Location lastGps = lm.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER);
                    android.location.Location lastNet = lm.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER);
                    
                    // Pick the best one (newest?)
                    android.location.Location bestLoc = null;
                    if (lastGps != null && lastNet != null) {
                        if (lastGps.getTime() > lastNet.getTime()) bestLoc = lastGps;
                        else bestLoc = lastNet;
                    } else if (lastGps != null) {
                        bestLoc = lastGps;
                    } else if (lastNet != null) {
                        bestLoc = lastNet;
                    }
                    
                    if (bestLoc != null) {
                        Log.d(TAG, "Found immediate last known location: " + bestLoc.toString());
                        sosEscalationManager.setLastKnownLocation(bestLoc);
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "Error getting immediate last known location", e);
            }
            
            sosEscalationManager.start();
        }
    }

    private Notification createNotification() {
        // Main tap: open the SOS deactivation screen (requires PIN, preserves safety flow).
        Intent notificationIntent = new Intent(this, DeactivationActivity.class);
        notificationIntent.putExtra(DeactivationActivity.EXTRA_SOS_SITUATION, "MANUAL");
        PendingIntent contentIntent = PendingIntent.getActivity(this, 0, notificationIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        // Action 1: Explicit "OPEN SOS PANEL" – same as main tap but more discoverable.
        PendingIntent openPanelIntent = PendingIntent.getActivity(this, 1, notificationIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        // Action 2: Quick emergency dialer – opens dialer with 112 (user must confirm the call).
        Intent dialIntent = new Intent(Intent.ACTION_DIAL);
        dialIntent.setData(Uri.parse("tel:112"));
        PendingIntent dialPendingIntent = PendingIntent.getActivity(this, 2, dialIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("🚨 SOS ACTIVE")
                .setContentText("Emergency tracking and recording in progress.")
                .setSmallIcon(R.drawable.ic_launcher_app) // Ensure this icon exists, if not default to something else? User said it's correct code.
                .setContentIntent(contentIntent)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setOngoing(true)
                .addAction(android.R.drawable.ic_menu_info_details, "OPEN SOS PANEL", openPanelIntent)
                .addAction(android.R.drawable.ic_menu_call, "CALL 112", dialPendingIntent)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "Emergency Service Channel",
                    NotificationManager.IMPORTANCE_HIGH);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(serviceChannel);
            }
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "EmergencyForegroundService STOPPING. Stopping all workers.");

        try {
            unregisterReceiver(locationReceiver);
        } catch (Exception e) {
            // Ignore
        }

        // Stop Worker Services
        stopService(new Intent(this, LocationTrackingService.class));
        stopService(new Intent(this, IncidentRecordingService.class));
        stopService(new Intent(this, SirenService.class));

        if (sosEscalationManager != null) {
            sosEscalationManager.stop();
        }
        com.safeherai.logic.SosStateMachine.getInstance().removeListener(this);
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onStateChanged(SosState newState) {
        if (newState == SosState.IDLE || newState == SosState.CANCELLED) {
            Log.d(TAG, "State changed to " + newState + ". Stopping Emergency Service.");
            stopSelf();
        }
    }
}
