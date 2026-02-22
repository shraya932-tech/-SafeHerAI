package com.safeherai.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatTextView;

import java.util.Random;

/**
 * A TextView that simulates digital interference/glitching.
 * Effect: Randomly jitters position and changes shadow color to simulate RGB split.
 */
public class GlitchTextView extends AppCompatTextView {

    private boolean isGlitching = false;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private Runnable glitchRunnable;
    private float originalX, originalY;
    private boolean isPositionCaptured = false;

    public GlitchTextView(@NonNull Context context) {
        super(context);
        init();
    }

    public GlitchTextView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public GlitchTextView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        glitchRunnable = new Runnable() {
            @Override
            public void run() {
                if (!isGlitching) return;

                if (!isPositionCaptured) {
                    originalX = getTranslationX();
                    originalY = getTranslationY();
                    isPositionCaptured = true;
                }

                // 1. Random Jitter (Position)
                // Small chance to jitter deeply, usually just vibration
                float jitterX = (random.nextFloat() - 0.5f) * 10f; // +/- 5px
                float jitterY = (random.nextFloat() - 0.5f) * 4f;  // +/- 2px
                
                // 2. Chromatic Aberration (Shadow Simulation)
                if (random.nextBoolean()) {
                    setShadowLayer(4, 3, 0, Color.RED); // Shift Red
                } else {
                    setShadowLayer(4, -3, 0, Color.CYAN); // Shift Cyan
                }

                setTranslationX(originalX + jitterX);
                setTranslationY(originalY + jitterY);
                
                // 3. Occasionally text alpha flickers
                if (random.nextInt(10) > 8) {
                    setAlpha(0.6f);
                } else {
                    setAlpha(1.0f);
                }

                // Schedule next glitch frame (random interval for chaotic feel)
                handler.postDelayed(this, 50 + random.nextInt(100));
            }
        };
    }

    public void startGlitch() {
        if (isGlitching) return;
        isGlitching = true;
        isPositionCaptured = false; // Recapture position in case layout changed
        handler.post(glitchRunnable);
    }

    public void stopGlitch() {
        isGlitching = false;
        handler.removeCallbacks(glitchRunnable);
        
        // Reset
        setTranslationX(originalX);
        setTranslationY(originalY);
        setAlpha(1.0f);
        setShadowLayer(0, 0, 0, 0); // Remove shadow
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        stopGlitch();
    }
}
