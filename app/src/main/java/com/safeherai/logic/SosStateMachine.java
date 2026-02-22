package com.safeherai.logic;

import java.util.concurrent.CopyOnWriteArrayList;

public class SosStateMachine {

    private static volatile SosStateMachine INSTANCE;
    private volatile SosState currentState = SosState.IDLE;
    private final CopyOnWriteArrayList<OnStateChangedListener> listeners = new CopyOnWriteArrayList<>();

    public interface OnStateChangedListener {
        void onStateChanged(SosState newState);
    }

    private SosStateMachine() {}

    public static SosStateMachine getInstance() {
        if (INSTANCE == null) {
            synchronized (SosStateMachine.class) {
                if (INSTANCE == null) {
                    INSTANCE = new SosStateMachine();
                }
            }
        }
        return INSTANCE;
    }

    public SosState getCurrentState() {
        return currentState;
    }

    public void addListener(OnStateChangedListener listener) {
        listeners.add(listener);
    }

    public void removeListener(OnStateChangedListener listener) {
        listeners.remove(listener);
    }

    private static final String PREFS_NAME = "SosStatePrefs";
    private static final String KEY_STATE = "current_sos_state";
    private android.content.SharedPreferences prefs;

    public void init(android.content.Context context) {
         if (prefs == null) {
             prefs = context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE);
             // Restore state
             String savedStateName = prefs.getString(KEY_STATE, SosState.IDLE.name());
             try {
                 currentState = SosState.valueOf(savedStateName);
                 android.util.Log.d("SosStateMachine", "Restored state: " + currentState);
             } catch (IllegalArgumentException e) {
                 currentState = SosState.IDLE;
             }
         }
    }

    public synchronized void transitionTo(SosState newState) {
        if (currentState != newState) {
            currentState = newState;
            if (prefs != null) {
                prefs.edit().putString(KEY_STATE, newState.name()).apply();
            }
            notifyListeners(newState);
        }
    }

    private void notifyListeners(SosState newState) {
        for (OnStateChangedListener listener : listeners) {
            listener.onStateChanged(newState);
        }
    }
}
