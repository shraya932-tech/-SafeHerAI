package com.safeherai.logic;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.PowerManager;
import android.util.Log;

import com.safeherai.R;

/**
 * Singleton Manager for the Panic Siren.
 * Handles audio playback, volume override, audio focus, and wake locks.
 */
public class SirenManager {

    private static final String TAG = "SirenManager";
    private static SirenManager instance;
    private MediaPlayer mediaPlayer;
    private int originalVolume = -1;
    private boolean isSirenPlaying = false;
    private PowerManager.WakeLock wakeLock;
    private AudioFocusRequest focusRequest; // Store request to abandon correctly

    private SirenManager() {
        // Private constructor for Singleton
    }

    public static synchronized SirenManager getInstance() {
        if (instance == null) {
            instance = new SirenManager();
        }
        return instance;
    }

    public void startSiren(Context context) {
        if (isSirenPlaying) {
            Log.d(TAG, "Siren is already playing. Ignoring start request.");
            return;
        }

        try {
            Log.d(TAG, "Starting Panic Siren...");
            AudioManager audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);

            // 1. Max Volume Override
            if (audioManager != null) {
                originalVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC);
                int maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                try {
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, maxVolume, 0);
                } catch (SecurityException e) {
                     Log.w(TAG, "Could not set volume: " + e.getMessage());
                }

                // 2. Request Audio Focus (Pause Spotify/Music)
                AudioAttributes playbackAttributes = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build();

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                            .setAudioAttributes(playbackAttributes)
                            .setOnAudioFocusChangeListener(focusChange -> {
                                // Configure logic if focus triggers, but for transient alarm, we just want to
                                // grab it.
                            })
                            .build();
                    audioManager.requestAudioFocus(focusRequest);
                } else {
                     audioManager.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT);
                }
            }

            // 3. Wake Lock (Keep CPU running even if screen is off)
            PowerManager powerManager = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            if (powerManager != null) {
                wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SafeHer::PanicSirenWakeLock");
                wakeLock.acquire(10 * 60 * 1000L /* 10 minutes */);
            }

            // 4. Start MediaPlayer in background thread to prevent UI blocking/ANR
            new Thread(() -> {
                try {
                    mediaPlayer = MediaPlayer.create(context, R.raw.police_siren);
                    if (mediaPlayer == null) {
                        Log.e(TAG, "Failed to load police_siren.mp3");
                        return;
                    }
                    mediaPlayer.setLooping(true);
                    mediaPlayer.start();
                    isSirenPlaying = true;
                    Log.d(TAG, "Siren started successfully.");
                } catch (Exception e) {
                     Log.e(TAG, "Error starting media player in background", e);
                }
            }).start();

        } catch (Exception e) {
            Log.e(TAG, "Error configuring siren", e);
            stopSiren(context); // Cleanup if failed
        }
    }

    public void stopSiren(Context context) {
        Log.d(TAG, "Stopping Panic Siren...");

        // 1. Stop Media Player
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
                mediaPlayer.release();
            } catch (Exception e) {
                Log.e(TAG, "Error releasing media player", e);
            } finally {
                mediaPlayer = null;
            }
        }

        // 2. Restore Volume & Abandon Focus
        AudioManager audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (audioManager != null) {
            if (originalVolume != -1) {
                try {
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, originalVolume, 0);
                } catch (SecurityException e) {
                    Log.w(TAG, "Could not restore volume: " + e.getMessage());
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusRequest != null) {
                audioManager.abandonAudioFocusRequest(focusRequest);
            } else {
                audioManager.abandonAudioFocus(null);
            }
        }

        // 3. Release Wake Lock
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
        }
        wakeLock = null;

        isSirenPlaying = false;
        Log.d(TAG, "Siren stopped.");
    }

    public void toggleSiren(Context context) {
        if (isSirenPlaying) {
            stopSiren(context);
        } else {
            startSiren(context);
        }
    }

    public boolean isSirenPlaying() {
        return isSirenPlaying;
    }
}
