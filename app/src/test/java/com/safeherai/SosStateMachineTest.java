package com.safeherai;

import android.content.Context;
import androidx.test.core.app.ApplicationProvider;
import com.safeherai.logic.SosState;
import com.safeherai.logic.SosStateMachine;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import static org.junit.Assert.assertEquals;

/**
 * Basic automatic tests for the SOS state machine to validate
 * that the emergency flow transitions behave as expected.
 */
@RunWith(RobolectricTestRunner.class)
public class SosStateMachineTest {

    private SosStateMachine sm;

    @Before
    public void setup() {
        Context context = ApplicationProvider.getApplicationContext();
        sm = SosStateMachine.getInstance(context);
    }

    @After
    public void resetState() {
        // Ensure each test starts from a known state
        sm.transitionTo(SosState.IDLE);
    }

    @Test
    public void initialState_isIdle() {
        assertEquals(SosState.IDLE, sm.getCurrentState());
    }

    @Test
    public void transition_idleToCountdownToEmergencyActive() {
        sm.transitionTo(SosState.COUNTDOWN);
        assertEquals(SosState.COUNTDOWN, sm.getCurrentState());

        sm.transitionTo(SosState.EMERGENCY_ACTIVE);
        assertEquals(SosState.EMERGENCY_ACTIVE, sm.getCurrentState());
    }

    @Test
    public void transition_emergencyActiveToCancelledToIdle() {
        sm.transitionTo(SosState.EMERGENCY_ACTIVE);
        assertEquals(SosState.EMERGENCY_ACTIVE, sm.getCurrentState());

        sm.transitionTo(SosState.CANCELLED);
        assertEquals(SosState.CANCELLED, sm.getCurrentState());

        sm.transitionTo(SosState.IDLE);
        assertEquals(SosState.IDLE, sm.getCurrentState());
    }
}
