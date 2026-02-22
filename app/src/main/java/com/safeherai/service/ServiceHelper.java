package com.safeherai.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.safeherai.R;

public class ServiceHelper {

    private static final String CHANNEL_ID = "SafeHerServiceChannel";

    public static void startForegroundService(Service service, String title, String text) {
        startForegroundService(service, title, text, 0);
    }

    public static void startForegroundService(Service service, String title, String text, int foregroundServiceType) {
        createNotificationChannel(service);
        Notification notification = new NotificationCompat.Builder(service, CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(text)
                .setSmallIcon(R.drawable.ic_launcher_app)
                .build();
        
        int notificationId = title.hashCode(); // Simple unique ID generation
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && foregroundServiceType != 0) {
            service.startForeground(notificationId, notification, foregroundServiceType);
        } else {
            service.startForeground(notificationId, notification);
        }
    }

    private static void createNotificationChannel(Service service) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "SafeHer Service Channel",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            NotificationManager manager = service.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(serviceChannel);
            }
        }
    }
}
