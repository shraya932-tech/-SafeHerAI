package com.safeherai.logic;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.telephony.SmsManager;
import android.util.Log;

import androidx.core.app.ActivityCompat;
import androidx.preference.PreferenceManager;

import com.safeherai.ui.EmergencyContactsActivity;
import com.safeherai.ui.MedicalProfileActivity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.safeherai.model.Contact;
import java.lang.reflect.Type;

public class SosEscalationManager {

    private static final String TAG = "SosEscalationManager";
    private static final long CALL_CONTACT_1_DELAY = 1000; // 1 second (Immediate)
    private static final long CALL_CONTACT_2_DELAY = 30 * 1000; // 30 seconds
    private static final long CALL_EMERGENCY_SERVICES_DELAY = 3 * 60 * 1000; // 3 minutes

    private Handler escalationHandler = new Handler(Looper.getMainLooper());
    private Context context;
    private List<String> emergencyContacts;
    private Location lastKnownLocation;

    public SosEscalationManager(Context context) {
        this.context = context;
    }

    public void setLastKnownLocation(Location location) {
        this.lastKnownLocation = location;
        Log.d(TAG, "Last known location updated: " + (location != null ? location.getAccuracy() + "m" : "null"));
    }

    public void start() {
        Log.d(TAG, "Starting SOS escalation process.");
        new Thread(() -> {
            try {
                // 1. Load contacts
                SharedPreferences prefs = context.getSharedPreferences("emergency_contacts_prefs", Context.MODE_PRIVATE);
                
                // Prioritize the StringSet for robustness
                Set<String> contactSet = prefs.getStringSet("service_contacts_set", null);
                if (contactSet != null && !contactSet.isEmpty()) {
                    emergencyContacts = new ArrayList<>(contactSet);
                    Log.d(TAG, "Loaded " + emergencyContacts.size() + " contacts from StringSet.");
                } else {
                    // Fallback to JSON
                    String contactsJson = prefs.getString("emergency_contacts", null);
                    emergencyContacts = new ArrayList<>();
                    if (contactsJson != null) {
                        Gson gson = new Gson();
                        Type type = new TypeToken<ArrayList<Contact>>() {}.getType();
                        List<Contact> contactsList = gson.fromJson(contactsJson, type);
                        if (contactsList != null) {
                            for (Contact c : contactsList) {
                                emergencyContacts.add(c.getName() + ": " + c.getNumber());
                            }
                        }
                    }
                    Log.d(TAG, "Loaded " + emergencyContacts.size() + " contacts from JSON.");
                }

                final int contactCount = emergencyContacts.size();
                escalationHandler.post(() -> {
                    if (contactCount > 0) {
                        Log.i(TAG, "SOS: Escalation starting with " + contactCount + " contacts.");
                        android.widget.Toast.makeText(context, "SOS: Found " + contactCount + " contacts", android.widget.Toast.LENGTH_SHORT).show();
                        
                        // 1. Send SMS to ALL contacts IMMEDIATELY
                        sendBroadcastSms();
                        
                        // 2. Schedule Calls Sequentially
                        escalationHandler.postDelayed(() -> makeCall(0), CALL_CONTACT_1_DELAY);
                        
                        if (contactCount > 1) {
                            escalationHandler.postDelayed(() -> makeCall(1), CALL_CONTACT_2_DELAY);
                        }
                        
                        if (contactCount > 2) {
                            escalationHandler.postDelayed(() -> makeCall(2), CALL_CONTACT_2_DELAY + 30000);
                        }
                    } else {
                        Log.e(TAG, "SOS: NO EMERGENCY CONTACTS FOUND!");
                        android.widget.Toast.makeText(context, "SOS: NO CONTACTS FOUND!", android.widget.Toast.LENGTH_LONG).show();
                    }
                    
                    // Always schedule emergency services as last resort
                    escalationHandler.postDelayed(this::callEmergencyServices, CALL_EMERGENCY_SERVICES_DELAY);
                });
            } catch (Exception e) {
                 Log.e(TAG, "Fatal error in escalation thread", e);
            }
        }).start();
    }

    public void stop() {
        Log.d(TAG, "Stopping SOS escalation process.");
        escalationHandler.removeCallbacksAndMessages(null);
    }

    private void sendBroadcastSms() {
        Log.d(TAG, "Sending broadcast SMS to all contacts.");
        String message = buildSosMessage();
        for (String contact : emergencyContacts) {
            String[] parts = contact.split(": ");
            if (parts.length == 2) {
                sendSms(parts[1], message);
            }
        }
    }

    private String buildSosMessage() {
        StringBuilder msgBuilder = new StringBuilder("SOS! This is an emergency alert from SafeHer. I will be calling you now. Please pick up.");
        
        if (lastKnownLocation != null) {
            int batteryLevel = getBatteryLevel();
            String telemetry = String.format(java.util.Locale.US, 
                    "\n\nEmergency Update: Lat: %.5f, Lon: %.5f, Speed: %.1f m/s, Acc: %.1fm, Bat: %d%%",
                    lastKnownLocation.getLatitude(),
                    lastKnownLocation.getLongitude(),
                    lastKnownLocation.getSpeed(),
                    lastKnownLocation.getAccuracy(),
                    batteryLevel);
            
            String mapsUrl = "\nMap: https://maps.google.com/?q=" + lastKnownLocation.getLatitude() + ","
                    + lastKnownLocation.getLongitude();
                    
            msgBuilder.append(telemetry).append(mapsUrl);
        } else {
            msgBuilder.append("\n\nLocation: Finding GPS signal... (Check next SMS)");
        }
        
        try {
            SharedPreferences medPrefs = context.getSharedPreferences(MedicalProfileActivity.PREFS_NAME, Context.MODE_PRIVATE);
            String name = medPrefs.getString(MedicalProfileActivity.KEY_NAME, "");
            String blood = medPrefs.getString(MedicalProfileActivity.KEY_BLOOD_TYPE, "");
            String allergies = medPrefs.getString(MedicalProfileActivity.KEY_ALLERGIES, "");
            String meds = medPrefs.getString(MedicalProfileActivity.KEY_MEDICATIONS, "");
            String condition = medPrefs.getString(MedicalProfileActivity.KEY_CONDITION, "");
            String docName = medPrefs.getString(MedicalProfileActivity.KEY_DOCTOR_NAME, "");
            String docContact = medPrefs.getString(MedicalProfileActivity.KEY_DOCTOR_CONTACT, "");
            
            msgBuilder.append("\n\n--- MEDICAL PROFILE ---");
            if (!name.isEmpty()) msgBuilder.append("\nName: ").append(name);
            if (!blood.isEmpty()) msgBuilder.append("\nBlood: ").append(blood);
            if (!condition.isEmpty()) msgBuilder.append("\nCondition: ").append(condition);
            if (!allergies.isEmpty()) msgBuilder.append("\nAllergies: ").append(allergies);
            if (!meds.isEmpty()) msgBuilder.append("\nMeds: ").append(meds);
            if (!docName.isEmpty() || !docContact.isEmpty()) {
                msgBuilder.append("\nDoctor: ").append(docName).append(" (").append(docContact).append(")");
            }
        } catch (Exception e) {
           Log.e(TAG, "Failed to fetch medical data", e);
        }
        return msgBuilder.toString();
    }

    private void makeCall(int contactIndex) {
        if (contactIndex < emergencyContacts.size()) {
            String contact = emergencyContacts.get(contactIndex);
            String[] parts = contact.split(": ");
            if (parts.length == 2) {
                String number = parts[1];
                Log.i(TAG, "Initiating emergency call to: " + number);
                initiateCall(number);
            }
        }
    }

    private int getBatteryLevel() {
        android.content.IntentFilter ifilter = new android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED);
        android.content.Intent batteryStatus = context.registerReceiver(null, ifilter);
        if (batteryStatus == null) return -1;
        int level = batteryStatus.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1);
        int scale = batteryStatus.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, -1);
        return (int) ((level / (float) scale) * 100);
    }

    private void callEmergencyServices() {
        Log.i(TAG, "Escalation: Calling emergency services (112).");
        initiateCall("112");
    }

    private void initiateCall(String phoneNumber) {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            Log.e(TAG, "CALL_PHONE permission not granted. Cannot make call to " + phoneNumber);
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_CALL);
            intent.setData(Uri.parse("tel:" + phoneNumber));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            Log.e(TAG, "Failed to initiate call to " + phoneNumber, e);
        }
    }

    private boolean sendSms(String phoneNumber, String message) {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            Log.e(TAG, "SEND_SMS permission not granted. Cannot send SMS to " + phoneNumber);
            return false;
        }
        try {
            SmsManager smsManager;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                smsManager = context.getSystemService(SmsManager.class);
            } else {
                smsManager = SmsManager.getDefault();
            }

            if (smsManager != null) {
                ArrayList<String> parts = smsManager.divideMessage(message);
                smsManager.sendMultipartTextMessage(phoneNumber, null, parts, null, null);
                Log.d(TAG, "SMS sent to " + phoneNumber);
                return true;
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to send SMS to " + phoneNumber, e);
        }
        return false;
    }

    public void sendPeriodicUpdate(Location location) {
        if (location == null) return;
        Log.d(TAG, "Sending periodic location update via SMS.");

        if (emergencyContacts == null || emergencyContacts.isEmpty()) {
            // Reload if needed
            SharedPreferences prefs = context.getSharedPreferences("emergency_contacts_prefs", Context.MODE_PRIVATE);
            Set<String> contactSet = prefs.getStringSet("service_contacts_set", null);
            if (contactSet != null) emergencyContacts = new ArrayList<>(contactSet);
        }

        if (emergencyContacts == null || emergencyContacts.isEmpty()) return;

        StringBuilder msgBuilder = new StringBuilder("SOS UPDATE: My location has changed.");
        int batteryLevel = getBatteryLevel();
        String telemetry = String.format(java.util.Locale.US, 
                "\n\nLat: %.5f\nLon: %.5f\nSpeed: %.1f m/s\nBat: %d%%",
                location.getLatitude(),
                location.getLongitude(),
                location.getSpeed(),
                batteryLevel);
        
        String mapsUrl = "\nMap: https://maps.google.com/?q=" + location.getLatitude() + "," + location.getLongitude();
        msgBuilder.append(telemetry).append(mapsUrl);
        String finalMessage = msgBuilder.toString();

        for (String contact : emergencyContacts) {
            String[] parts = contact.split(": ");
            if (parts.length == 2) {
                sendSms(parts[1], finalMessage);
            }
        }
    }
}
