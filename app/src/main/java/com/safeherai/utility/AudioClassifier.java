package com.safeherai.utility;

import android.content.Context;
import android.media.AudioRecord;
import android.util.Log;

import org.tensorflow.lite.support.audio.TensorAudio;
import org.tensorflow.lite.support.label.Category;
import org.tensorflow.lite.task.audio.classifier.Classifications;

import java.io.IOException;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;

public class AudioClassifier {

    private static final String TAG = "AudioClassifierUtil";
    private final AudioClassificationListener listener;
    private org.tensorflow.lite.task.audio.classifier.AudioClassifier classifier;
    private AudioRecord audioRecord;
    private TimerTask timerTask;
    private Timer timer;

    public interface AudioClassificationListener {
        void onClassificationResult(Category result);
    }

    @SuppressWarnings("SpellCheckingInspection")
    public AudioClassifier(Context context, AudioClassificationListener listener) {
        this.listener = listener;
        try {
            this.classifier = org.tensorflow.lite.task.audio.classifier.AudioClassifier.createFromFile(context, "yamnet.tflite");
        } catch (IOException e) {
            Log.e(TAG, "Failed to create audio classifier.", e);
        }
    }

    public void start() {
        if (classifier == null) {
            Log.e(TAG, "Classifier not initialized.");
            return;
        }

        TensorAudio tensor = classifier.createInputTensorAudio();
        audioRecord = classifier.createAudioRecord();
        audioRecord.startRecording();

        timerTask = new TimerTask() {
            @Override
            public void run() {
                try {
                    tensor.load(audioRecord);
                    List<Classifications> output = classifier.classify(tensor);
                    if (!output.isEmpty() && !output.get(0).getCategories().isEmpty()) {
                        for (Category category : output.get(0).getCategories()) {
                            if (category.getLabel().contains("Scream")) {
                                listener.onClassificationResult(category);
                                break;
                            }
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error during audio classification", e);
                }
            }
        };

        timer = new Timer();
        timer.schedule(timerTask, 0, 500);
    }

    public void stop() {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
        if (timerTask != null) {
            timerTask.cancel();
            timerTask = null;
        }
        if (audioRecord != null) {
            audioRecord.release(); // Use release() for proper cleanup
            audioRecord = null;
        }
    }
}
