package com.safeherai.ui;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.text.InputType;
import android.util.Log;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.preference.PreferenceManager;

import com.google.android.material.chip.ChipGroup;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.safeherai.MainActivity;
import com.safeherai.R;
import com.safeherai.model.Contact;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class DeactivationActivity extends AppCompatActivity {

    public static final String EXTRA_SOS_SITUATION = "sos_situation";
    private static final String TAG = "DeactivationActivity";

    private ChipGroup chipGroupSituations;
    private CardView cardLawSuggestion;
    private TextView tvLawTitle;
    private TextView tvLawDescription;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sos_deactivation);

        Button btnIamSafe = findViewById(R.id.btnIamSafe);
        chipGroupSituations = findViewById(R.id.chipGroupSituations);
        cardLawSuggestion = findViewById(R.id.cardLawSuggestion);
        tvLawTitle = findViewById(R.id.tvLawTitle);
        tvLawDescription = findViewById(R.id.tvLawDescription);
        ImageView imgHeader = findViewById(R.id.sirenIcon);

        if (imgHeader != null) {
            Animation blink = new AlphaAnimation(0.0f, 1.0f);
            blink.setDuration(500);
            blink.setStartOffset(20);
            blink.setRepeatMode(Animation.REVERSE);
            blink.setRepeatCount(Animation.INFINITE);
            imgHeader.startAnimation(blink);
        }

        chipGroupSituations.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId != View.NO_ID) {
                String situationKey = null;
                if (checkedId == R.id.chipStalking) situationKey = "Stalking";
                else if (checkedId == R.id.chipHarassment) situationKey = "Sexual Harassment";
                else if (checkedId == R.id.chipDomesticViolence) situationKey = "Domestic Violence";
                else if (checkedId == R.id.chipCyberBullying) situationKey = "Online Harassment";

                if (situationKey != null) {
                    displayLegalInfo(situationKey);
                }
            } else {
                cardLawSuggestion.setVisibility(View.GONE);
            }
        });

        btnIamSafe.setOnClickListener(v -> showPinDialog());

        // Load laws data asynchronously
        new Thread(this::loadLawsData).start();
    }

    // --- Legal Data Logic ---

    private LawData lawData;

    private void loadLawsData() {
        try {
            java.io.InputStream is = getAssets().open("laws_india.json");
            int size = is.available();
            byte[] buffer = new byte[size];
            is.read(buffer);
            is.close();
            String json = new String(buffer, "UTF-8");

            Gson gson = new Gson();
            lawData = gson.fromJson(json, LawData.class);
        } catch (Exception e) {
            Log.e(TAG, "Failed to load laws data", e);
        }
    }

    private void displayLegalInfo(String category) {
        if (lawData == null || lawData.sos_contexts == null) return;

        List<LawItem> items = lawData.sos_contexts.get(category);
        if (items != null && !items.isEmpty()) {
            LawItem item = items.get(0); // Display primary law
            
            String titleFull = item.title + "\n(" + item.section + ")";
            String descriptionFull = item.description + "\n\n👉 ACTION TO TAKE:\n" + item.what_to_say;

            tvLawTitle.setText(titleFull);
            tvLawDescription.setText(descriptionFull);
            
            cardLawSuggestion.setVisibility(View.VISIBLE);
            
            // Scroll to bottom to show the card
            View scrollView = findViewById(android.R.id.content); // Ideally finding ScrollView directly is better
            // Simple workaround: Just request focus or generic announce
            cardLawSuggestion.getParent().requestChildFocus(cardLawSuggestion, cardLawSuggestion);
        }
    }

    // --- JSON Models ---
    
    private static class LawData {
        java.util.Map<String, List<LawItem>> sos_contexts;
    }

    private static class LawItem {
        String title;
        String section;
        String description;
        String what_to_say;
    }
    
    // --- End Legal Data Logic ---

    private void showPinDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Enter Safety PIN to Deactivate SOS");

        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setHint("4-digit PIN");
        builder.setView(input);

        builder.setPositiveButton("Confirm", (dialog, which) -> {
            String enteredPin = input.getText().toString();
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
            String savedPin = prefs.getString(com.safeherai.ui.SafetyPinActivity.KEY_SAFETY_PIN, "");
            
            String hashedEntered = com.safeherai.ui.SafetyPinActivity.hashPin(enteredPin);

            boolean isValid = false;
            
            if (savedPin.isEmpty()) {
                isValid = "1234".equals(enteredPin);
            } else if (savedPin.length() == 4) {
                 isValid = enteredPin.equals(savedPin);
            } else {
                 isValid = hashedEntered != null && hashedEntered.equals(savedPin);
            }

            if (isValid) {
                deactivateSos();
            } else {
                Toast.makeText(this, "Incorrect PIN. SOS remains active.", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());

        builder.show();
    }

    private void deactivateSos() {
        com.safeherai.logic.SosStateMachine.getInstance().transitionTo(com.safeherai.logic.SosState.IDLE);

        sendSafeMessage();

        Toast.makeText(this, "SOS Deactivated. You are now safe.", Toast.LENGTH_LONG).show();

        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    private void sendSafeMessage() {
        // FIX: Read from the correct file "emergency_contacts_prefs"
        SharedPreferences prefs = getSharedPreferences("emergency_contacts_prefs", MODE_PRIVATE);
        String contactsJson = prefs.getString(EmergencyContactsActivity.KEY_EMERGENCY_CONTACTS, null);
        String safeMessage = "✅ UPDATE: I am safe now. Thank you.";

        if (contactsJson == null) {
            Log.w(TAG, "No emergency contacts to send the safe message.");
            return;
        }

        Gson gson = new Gson();
        Type type = new TypeToken<ArrayList<Contact>>() {}.getType();
        List<Contact> emergencyContacts = gson.fromJson(contactsJson, type);

        if (emergencyContacts == null || emergencyContacts.isEmpty()) {
            Log.w(TAG, "No emergency contacts to send the safe message.");
            return;
        }

        for (Contact contact : emergencyContacts) {
            try {
                String number = contact.getNumber();
                // FIX: Compatible SMS Manager logic
                SmsManager smsManager;
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    smsManager = getSystemService(SmsManager.class);
                } else {
                    smsManager = SmsManager.getDefault();
                }
                
                if (smsManager != null) {
                    smsManager.sendTextMessage(number, null, safeMessage, null, null);
                    Log.d(TAG, "Safe message sent to: " + number);
                } else {
                     Log.e(TAG, "Safe message not sent. SmsManager is null for number: " + number);
                }
            } catch (Exception e) {
                Log.e(TAG, "Failed to send safe message to " + contact.getName(), e);
            }
        }
    }
}
