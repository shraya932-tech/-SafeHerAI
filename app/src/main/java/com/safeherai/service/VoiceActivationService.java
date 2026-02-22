package com.safeherai.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.app.NotificationCompat;

import com.safeherai.MainActivity;
import com.safeherai.R;
import com.safeherai.logic.MasterSosController;

import java.util.List;

public class VoiceActivationService extends Service {

    private static final String TAG = "VoiceActivationService";
    private static final String NOTIFICATION_CHANNEL_ID = "VoiceActivationChannel";
    private static final int NOTIFICATION_ID = 67890;

    private android.speech.SpeechRecognizer speechRecognizer;
    private android.content.Intent speechRecognizerIntent;
    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private MasterSosController masterSosController;

    @Override
    public void onCreate() {
        super.onCreate();
        masterSosController = MasterSosController.getInstance(this);
        initializeSpeechRecognizer();
    }

    private void initializeSpeechRecognizer() {
        speechRecognizer = android.speech.SpeechRecognizer.createSpeechRecognizer(this);
        speechRecognizerIntent = new Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        speechRecognizerIntent.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        speechRecognizerIntent.putExtra(android.speech.RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);

        speechRecognizer.setRecognitionListener(new android.speech.RecognitionListener() {
            @Override
            public void onReadyForSpeech(android.os.Bundle params) {
            }

            @Override
            public void onBeginningOfSpeech() {
            }

            @Override
            public void onRmsChanged(float rmsdB) {
            }

            @Override
            public void onBufferReceived(byte[] buffer) {
            }

            @Override
            public void onEndOfSpeech() {
                // Restart listening loop
                restartListening();
            }

            @Override
            public void onError(int error) {
                // Restart listening loop on error (e.g. no speech match)
                restartListening();
            }

            @Override
            public void onResults(android.os.Bundle results) {
                processResults(results);
                restartListening();
            }

            @Override
            public void onPartialResults(android.os.Bundle partialResults) {
                processResults(partialResults);
            }

            @Override
            public void onEvent(int eventType, android.os.Bundle params) {
            }
        });
    }

    private void processResults(android.os.Bundle bundle) {
        if (bundle == null)
            return;
        List<String> matches = bundle.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION);
        if (matches != null) {
            for (String match : matches) {
                if (match.toLowerCase().contains("help")) {
                    Log.d(TAG, "Keyword 'help' detected in: " + match);
                    triggerSos();
                    return;
                }
            }
        }
    }

    private void restartListening() {
        // Prevent rapid loops
        handler.postDelayed(() -> {
            try {
                if (speechRecognizer != null) {
                    speechRecognizer.destroy();
                    initializeSpeechRecognizer();
                    speechRecognizer.startListening(speechRecognizerIntent);
                }
            } catch (Exception e) {
                Log.e(TAG, "Error restarting listener", e);
            }
        }, 100);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(NOTIFICATION_ID, createNotification());

        handler.post(() -> {
            if (speechRecognizer != null) {
                speechRecognizer.startListening(speechRecognizerIntent);
            }
        });

        return START_STICKY;
    }

    private void triggerSos() {
        masterSosController.triggerSOS("Voice Activation", false);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
            speechRecognizer = null;
        }
        handler.removeCallbacksAndMessages(null);
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null; // We don't provide binding.
    }

    private Notification createNotification() {
        // Create a notification channel for Android O and above.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            createNotificationChannel();
        }

        // Intent to open the main activity when the notification is tapped.
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, notificationIntent,
                PendingIntent.FLAG_IMMUTABLE);

        // Build the foreground service notification.
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
                .setContentTitle("Voice Activation is Active")
                .setContentText("Listening for your safety keyword.")
                .setSmallIcon(R.drawable.ic_mic) // Ensure you have this drawable
                .setContentIntent(pendingIntent);

        return builder.build();
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private void createNotificationChannel() {
        NotificationChannel channel = new NotificationChannel(NOTIFICATION_CHANNEL_ID, "Voice Activation",
                NotificationManager.IMPORTANCE_LOW);
        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.createNotificationChannel(channel);
    }
}
