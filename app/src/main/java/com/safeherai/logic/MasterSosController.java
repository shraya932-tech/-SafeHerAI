package com.safeherai.logic;

import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.safeherai.ui.SosCountdownActivity;
import com.safeherai.logic.SirenManager;

/**
 * Single-responsibility SOS trigger.
 *
 * This controller's ONLY job is to:
 * - ensure we are not already in an SOS flow, and
 * - launch the lightweight `SosCountdownActivity` UI.
 *
 * It does NOT directly start / stop any emergency services or workers.
 * That work is delegated to `SosCountdownActivity` ->
 * `EmergencyForegroundService`.
 */
public class MasterSosController {

    private static final String TAG = "MasterSosController";
    private static volatile MasterSosController INSTANCE;
    private Context applicationContext;

    private MasterSosController(Context context) {
        this.applicationContext = context.getApplicationContext();
    }

    public static MasterSosController getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (MasterSosController.class) {
                if (INSTANCE == null) {
                    INSTANCE = new MasterSosController(context);
                }
            }
        }
        return INSTANCE;
    }

    /**
     * Entry point for any SOS trigger (button, shake, scream, timer, etc).
     *
     * This method is intentionally minimal: it only validates SOS state
     * and launches the countdown UI. All emergency work is handed off
     * to `SosCountdownActivity` and `EmergencyForegroundService`.
     */
    public void triggerSOS(String source, boolean isSilent) {
        if (SosStateMachine.getInstance().getCurrentState() == SosState.IDLE) {
            Log.i(TAG, "SOS triggered by: " + source + " | Silent Mode: " + isSilent);

            Intent intent = new Intent(applicationContext, SosCountdownActivity.class);
            intent.putExtra(SosCountdownActivity.EXTRA_IS_SILENT, isSilent);
            intent.putExtra(SosCountdownActivity.EXTRA_SOS_SOURCE, source);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            applicationContext.startActivity(intent);

            SosStateMachine.getInstance().transitionTo(SosState.COUNTDOWN);
        } else {
            Log.w(TAG,
                    "SOS trigger attempted while already in state: " + SosStateMachine.getInstance().getCurrentState());
        }
    }

    public void startPanicSiren() {
        SirenManager.getInstance().toggleSiren(applicationContext);
    }
}
