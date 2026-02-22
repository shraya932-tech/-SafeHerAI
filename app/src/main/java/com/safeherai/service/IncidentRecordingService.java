package com.safeherai.service;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.media.Image;
import android.media.ImageReader;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;

import com.safeherai.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class IncidentRecordingService extends Service {

    private static final String TAG = "IncidentRecording";
    private static final String CHANNEL_ID = "IncidentRecordingChannel";
    private static final long PHOTO_INTERVAL_MS = 10000; // Capture every 10 seconds for both cameras

    private MediaRecorder audioRecorder;
    private CameraManager cameraManager;
    private Handler backgroundHandler;
    private android.os.HandlerThread backgroundThread;
    private Handler mainHandler = new Handler(Looper.getMainLooper());
    
    private boolean isRecording = false;

    // --- CAMERA DATA ---
    private CameraDevice backCameraDevice;
    private CameraDevice frontCameraDevice;
    private CameraCaptureSession backCaptureSession;
    private CameraCaptureSession frontCaptureSession;
    private ImageReader backImageReader;
    private ImageReader frontImageReader;

    private final Runnable photoTask = new Runnable() {
        @Override
        public void run() {
            takeDualPhoto();
            if (isRecording) {
                mainHandler.postDelayed(this, PHOTO_INTERVAL_MS);
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        startBackgroundThread();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            createNotificationChannel();
            Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                    .setContentTitle("Evidence Recording Active")
                    .setContentText("Recording High-Quality Audio & Dual Photos...")
                    .setSmallIcon(R.drawable.ic_launcher_app)
                    .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                    .build();

            int notificationId = 1001;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                int types = ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                     types |= ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA;
                }
                startForeground(notificationId, notification, types);
            } else {
                startForeground(notificationId, notification);
            }

            if (!isRecording) {
                startEvidenceCollection();
            }
        } catch (Exception e) {
            Log.e(TAG, "Fatal error starting service", e);
            stopSelf();
        }
        return START_STICKY;
    }

    private void startEvidenceCollection() {
        isRecording = true;
        startAudioRecording();
        startDualCameraCapture();
    }

    // --- AUDIO LOGIC (MP3 Compatible Format) ---
    private void startAudioRecording() {
        try {
            audioRecorder = new MediaRecorder();
            audioRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            // Use MPEG_4 and AAC for modern compatibility (MP3-like)
            audioRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            audioRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            audioRecorder.setAudioEncodingBitRate(128000);
            audioRecorder.setAudioSamplingRate(44100);
            audioRecorder.setOutputFile(getOutputFilePath(".mp3")); // Save as .mp3 for user convenience
            
            audioRecorder.prepare();
            audioRecorder.start();
            Log.d(TAG, "High-quality audio recording started (.mp3 format).");
            
        } catch (Exception e) {
            Log.e(TAG, "Failed to start audio recording", e);
        }
    }

    private void stopAudioRecording() {
        if (audioRecorder != null) {
            try {
                audioRecorder.stop();
            } catch (RuntimeException e) {
                Log.e(TAG, "Stop failed: " + e.getMessage());
            }
            audioRecorder.release();
            audioRecorder = null;
        }
    }

    // --- DUAL CAMERA LOGIC ---
    private void startDualCameraCapture() {
        cameraManager = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
        if (cameraManager == null) return;

        try {
            String backId = null, frontId = null;
            for (String id : cameraManager.getCameraIdList()) {
                CameraCharacteristics chars = cameraManager.getCameraCharacteristics(id);
                Integer facing = chars.get(CameraCharacteristics.LENS_FACING);
                if (facing != null && facing == CameraCharacteristics.LENS_FACING_BACK && backId == null) backId = id;
                else if (facing != null && facing == CameraCharacteristics.LENS_FACING_FRONT && frontId == null) frontId = id;
            }

            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) return;

            if (backId != null) openIndividualCamera(backId, true);
            if (frontId != null) openIndividualCamera(frontId, false);

        } catch (CameraAccessException e) {
            Log.e(TAG, "Camera access error", e);
        }
    }

    private void openIndividualCamera(String id, boolean isBack) {
        try {
            ImageReader reader = ImageReader.newInstance(1280, 720, android.graphics.ImageFormat.JPEG, 2);
            reader.setOnImageAvailableListener(r -> {
                try (Image image = r.acquireLatestImage()) {
                    if (image != null) saveImage(image, isBack ? "BACK" : "FRONT");
                } catch (Exception e) {
                    Log.e(TAG, "Save error", e);
                }
            }, backgroundHandler);

            if (isBack) backImageReader = reader; else frontImageReader = reader;

            cameraManager.openCamera(id, new CameraDevice.StateCallback() {
                @Override
                public void onOpened(@NonNull CameraDevice camera) {
                    if (isBack) backCameraDevice = camera; else frontCameraDevice = camera;
                    createSession(camera, reader, isBack);
                }

                @Override public void onDisconnected(@NonNull CameraDevice camera) { camera.close(); }
                @Override public void onError(@NonNull CameraDevice camera, int error) { camera.close(); }
            }, backgroundHandler);

        } catch (CameraAccessException | SecurityException e) {
            Log.e(TAG, "Error opening camera " + id, e);
        }
    }

    private void createSession(CameraDevice device, ImageReader reader, boolean isBack) {
        try {
            List<android.view.Surface> outputs = Collections.singletonList(reader.getSurface());
            device.createCaptureSession(outputs, new CameraCaptureSession.StateCallback() {
                @Override
                public void onConfigured(@NonNull CameraCaptureSession session) {
                    if (isBack) backCaptureSession = session; else frontCaptureSession = session;
                    if (backCaptureSession != null && frontCaptureSession != null) {
                         mainHandler.post(photoTask);
                    }
                }
                @Override public void onConfigureFailed(@NonNull CameraCaptureSession session) {}
            }, backgroundHandler);
        } catch (CameraAccessException e) {
            Log.e(TAG, "Session error", e);
        }
    }

    private void takeDualPhoto() {
        captureSingle(backCameraDevice, backCaptureSession, backImageReader);
        captureSingle(frontCameraDevice, frontCaptureSession, frontImageReader);
    }

    private void captureSingle(CameraDevice device, CameraCaptureSession session, ImageReader reader) {
        if (device == null || session == null) return;
        try {
            CaptureRequest.Builder builder = device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
            builder.addTarget(reader.getSurface());
            builder.set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO);
            session.capture(builder.build(), null, backgroundHandler);
        } catch (CameraAccessException e) {
            Log.e(TAG, "Capture failed", e);
        }
    }

    private void saveImage(Image image, String prefix) {
        ByteBuffer buffer = image.getPlanes()[0].getBuffer();
        byte[] bytes = new byte[buffer.remaining()];
        buffer.get(bytes);
        File file = new File(getOutputFilePath("_" + prefix + ".jpg"));
        try (FileOutputStream output = new FileOutputStream(file)) {
            output.write(bytes);
            Log.d(TAG, "Saved " + prefix + " photo.");
        } catch (IOException e) {
            Log.e(TAG, "Image save failed", e);
        }
    }

    private String getOutputFilePath(String extensionOrPrefix) {
        File mediaStorageDir = new File(getExternalFilesDir(null), "EvidenceVault");
        if (!mediaStorageDir.exists()) mediaStorageDir.mkdirs();
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        if (extensionOrPrefix.startsWith(".")) {
             return mediaStorageDir.getPath() + File.separator + "REC_" + timeStamp + extensionOrPrefix;
        } else {
             return mediaStorageDir.getPath() + File.separator + "IMG_" + timeStamp + extensionOrPrefix + ".jpg";
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(CHANNEL_ID, "Incident Recording", NotificationManager.IMPORTANCE_DEFAULT);
            getSystemService(NotificationManager.class).createNotificationChannel(serviceChannel);
        }
    }

    private void startBackgroundThread() {
        backgroundThread = new android.os.HandlerThread("CameraBackground");
        backgroundThread.start();
        backgroundHandler = new Handler(backgroundThread.getLooper());
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        isRecording = false;
        mainHandler.removeCallbacks(photoTask);
        stopAudioRecording();
        if (backCaptureSession != null) backCaptureSession.close();
        if (frontCaptureSession != null) frontCaptureSession.close();
        if (backCameraDevice != null) backCameraDevice.close();
        if (frontCameraDevice != null) frontCameraDevice.close();
        if (backImageReader != null) backImageReader.close();
        if (frontImageReader != null) frontImageReader.close();
        if (backgroundThread != null) backgroundThread.quitSafely();
    }

    @Nullable @Override public IBinder onBind(Intent intent) { return null; }
}
