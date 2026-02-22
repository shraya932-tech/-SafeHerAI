package com.safeherai.logic;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.util.Log;

import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FaceDetectionManager {

    private static final String TAG = "FaceDetectionManager";
    private FaceDetector faceDetector;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public FaceDetectionManager(Context context) {
        // REMOVED: Network check prevents offline usage. ML Kit can work offline if models are present.
        executor.execute(() -> {
            try {
                // High-accuracy landmark detection and face classification
                FaceDetectorOptions highAccuracyOpts =
                        new FaceDetectorOptions.Builder()
                                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                                .build();
                faceDetector = FaceDetection.getClient(highAccuracyOpts);
                Log.d(TAG, "Face detector initialized successfully.");
            } catch (Exception e) {
                Log.e(TAG, "Error initializing face detector", e);
            }
        });
    }

    public FaceDetector getFaceDetector() {
        return faceDetector;
    }

    // Helper kept if needed elsewhere, but not used for initialization anymore
    private boolean isNetworkAvailable(Context context) {
        ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager != null) {
            NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
            return activeNetworkInfo != null && activeNetworkInfo.isConnected();
        }
        return false;
    }
}
