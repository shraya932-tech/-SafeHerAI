package com.safeherai;

import android.app.Application;
import android.content.Intent;
import android.os.Build;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.safeherai.service.EmergencyForegroundService;
import com.safeherai.ui.SosCountdownActivity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowActivity;
import org.robolectric.shadows.ShadowApplication;
import org.robolectric.shadows.ShadowLooper;

import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
@Config(sdk = {Build.VERSION_CODES.O}) // Use Oreo for stable NotificationChannel tests
public class SosFlowTest {

    @Test
    public void testCountdownStartsEmergencyService() {
        // 1. Launch Activity
        try (ActivityScenario<SosCountdownActivity> scenario = ActivityScenario.launch(SosCountdownActivity.class)) {
            scenario.onActivity(activity -> {
                // Verify initial state
                TextView countdownText = activity.findViewById(R.id.countdownText);
                assertNotNull("Countdown text should be visible", countdownText);
            });

            // 2. Fast forward time by 5 seconds (countdown duration)
            // Robolectric's Looper control allows us to jump ahead
            ShadowLooper.idleMainLooper(6, TimeUnit.SECONDS);

            // 3. Verify EmergencyForegroundService is started
            Intent nextStartedService = Shadows.shadowOf((Application) ApplicationProvider.getApplicationContext()).getNextStartedService();
            assertNotNull("Emergency Service should be started after countdown", nextStartedService);
            assertEquals(EmergencyForegroundService.class.getName(), nextStartedService.getComponent().getClassName());
        }
    }

    @Test
    public void testEmergencyServiceOrchestration() {
        // 1. Create Service
        EmergencyForegroundService service = Robolectric.buildService(EmergencyForegroundService.class).create().get();

        // 2. Start Command
        Intent intent = new Intent(ApplicationProvider.getApplicationContext(), EmergencyForegroundService.class);
        service.onStartCommand(intent, 0, 0);

        // 3. Fast forward slightly to allow handlers to post (startWorkerServices has 500ms delay)
        ShadowLooper.idleMainLooper(1, TimeUnit.SECONDS);

        // 4. Verify Worker Services are started
        ShadowApplication shadowApp = Shadows.shadowOf((Application) ApplicationProvider.getApplicationContext());
        
        // We expect LocationTrackingService and IncidentRecordingService
        // Depending on implementation, they might be startService or startForegroundService
        // Checking if *any* intent was sent for them
        boolean locationServiceStarted = false;
        boolean recordingServiceStarted = false;

        Intent serviceIntent;
        while ((serviceIntent = shadowApp.getNextStartedService()) != null) {
            String className = serviceIntent.getComponent().getClassName();
            if (className.contains("LocationTrackingService")) locationServiceStarted = true;
            if (className.contains("IncidentRecordingService")) recordingServiceStarted = true;
        }

        assertTrue("LocationTrackingService should be started", locationServiceStarted);
        assertTrue("IncidentRecordingService should be started", recordingServiceStarted);
    }
}
