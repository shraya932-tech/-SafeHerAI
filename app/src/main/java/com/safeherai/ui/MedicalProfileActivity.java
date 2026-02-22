package com.safeherai.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.safeherai.R;

public class MedicalProfileActivity extends AppCompatActivity {

    public static final String PREFS_NAME = "MedicalProfilePrefs";
    public static final String KEY_NAME = "user_name";
    public static final String KEY_BLOOD_TYPE = "blood_type";
    public static final String KEY_ALLERGIES = "allergies";
    public static final String KEY_MEDICATIONS = "medications";
    public static final String KEY_DOCTOR_NAME = "doctor_name";
    public static final String KEY_DOCTOR_CONTACT = "doctor_contact";
    public static final String KEY_CONDITION = "condition";

    private EditText etName, etBlood, etConditions, etAllergies, etMeds, etDoctorName, etDoctorContact;
    private TextView tvSummaryName, tvSummaryBlood, tvSummaryAllergies, tvSummaryMeds;
    private Button btnEdit;
    private LinearLayout layoutSaved;
    private LinearLayout layoutFormContent;
    private View cardSummary; // Using View for the container of summary card

    private SharedPreferences prefs;
    private boolean isEditing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_medical_profile);

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        // Bind Main Fields
        etName = findViewById(R.id.etName);
        etBlood = findViewById(R.id.etBlood);
        etConditions = findViewById(R.id.etConditions);
        etAllergies = findViewById(R.id.etAllergies);
        etMeds = findViewById(R.id.etMeds);
        etDoctorName = findViewById(R.id.etDoctorName);
        etDoctorContact = findViewById(R.id.etDoctorContact);

        // Bind Containers
        layoutFormContent = findViewById(R.id.layoutFormContent);
        // Summary Card is inside a FrameLayout or LinearLayout, but we can target the wrapper layout or just the CardView below "Your Saved Medical Profile"
        // Let's assume the CardView containing summary is the next one.
        // Wait, I need an ID for the summary card wrapper too to hide it easily.
        // Looking at XML, the summary card doesn't have an id, but its parent TextView "Your Saved Medical Profile" is hard to hide without ID.
        // I'll grab the CardView assuming I add an ID to it or find it by hierarchy? 
        // No, I'll add an ID to the Summary Card in XML next step? 
        // Actually, let's just use findViewById(R.id.tvSummaryName).getParent().getParent() trick or similar if I can't edit XML comfortably.
        // Better: I edited XML in previous step adding cardPrimary. I can add ID to summary card too in a separate call if needed, OR just hide content.
        // Let's hide the texts: tvSummaryName's parent card.
        
        // Let's bind 'cardSummary' dynamically via a view inside it for now to avoid another XML edit cycle if possible, 
        // OR just proceed with the logic that I WILL ADD ID to summary card too.
        // Let's go with adding ID to Summary Card in next step to be safe.
        // For now, let's just bind cardPrimary.
        
        // ... (Binding code is split, I'll rewrite onCreate block)
        
        // Bind Summary Fields
        tvSummaryName = findViewById(R.id.tvSummaryName);
        tvSummaryBlood = findViewById(R.id.tvSummaryBlood);
        tvSummaryAllergies = findViewById(R.id.tvSummaryAllergies);
        tvSummaryMeds = findViewById(R.id.tvSummaryMeds);

        // Controls
        btnEdit = findViewById(R.id.btnEdit);
        layoutSaved = findViewById(R.id.layoutSaved);

        loadProfile();
        setEditMode(false); // Default logic

        btnEdit.setOnClickListener(v -> {
            if (isEditing) {
                saveProfile();
            } else {
                setEditMode(true);
            }
        });
    }

    private void loadProfile() {
        etName.setText(prefs.getString(KEY_NAME, ""));
        etBlood.setText(prefs.getString(KEY_BLOOD_TYPE, ""));
        etConditions.setText(prefs.getString(KEY_CONDITION, ""));
        etAllergies.setText(prefs.getString(KEY_ALLERGIES, ""));
        etMeds.setText(prefs.getString(KEY_MEDICATIONS, ""));
        etDoctorName.setText(prefs.getString(KEY_DOCTOR_NAME, ""));
        etDoctorContact.setText(prefs.getString(KEY_DOCTOR_CONTACT, ""));

        updateSummary();
    }

    private void updateSummary() {
        String name = prefs.getString(KEY_NAME, "Not Specified");
        String blood = prefs.getString(KEY_BLOOD_TYPE, "--");
        String allergies = prefs.getString(KEY_ALLERGIES, "None");
        String meds = prefs.getString(KEY_MEDICATIONS, "None");

        tvSummaryName.setText(name.isEmpty() ? "Not Specified" : name);
        tvSummaryBlood.setText(blood.isEmpty() ? "--" : blood);
        tvSummaryAllergies.setText(allergies.isEmpty() ? "None" : allergies);
        tvSummaryMeds.setText(meds.isEmpty() ? "None" : meds);
    }

    private void setEditMode(boolean enable) {
        isEditing = enable;

        // Toggle Inputs
        setFieldState(etName, enable);
        setFieldState(etBlood, enable);
        setFieldState(etConditions, enable);
        setFieldState(etAllergies, enable);
        setFieldState(etMeds, enable);
        setFieldState(etDoctorName, enable);
        setFieldState(etDoctorContact, enable);

        if (enable) {
            // EDIT MODE ACTIVE
            // Show the editable form fields
            if (layoutFormContent != null) layoutFormContent.setVisibility(View.VISIBLE);
            
            btnEdit.setText("Update Profile");
            btnEdit.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.neon_cyan)); // Solid Cyan
            btnEdit.setTextColor(ContextCompat.getColor(this, R.color.black));
            layoutSaved.setVisibility(View.GONE);
        } else {
            // READ ONLY MODE
            // Hide the editable form fields
            if (layoutFormContent != null) layoutFormContent.setVisibility(View.GONE);
            
            btnEdit.setText("Edit Profile");
            btnEdit.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.transparent)); // Outline
            btnEdit.setTextColor(ContextCompat.getColor(this, R.color.neon_cyan));
        }
    }

    private void setFieldState(EditText val, boolean enable) {
        val.setEnabled(enable);
        // Visual cue: Change underline logic or hint visibility handled in XML
    }

    private void saveProfile() {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(KEY_NAME, etName.getText().toString().trim());
        editor.putString(KEY_BLOOD_TYPE, etBlood.getText().toString().trim());
        editor.putString(KEY_CONDITION, etConditions.getText().toString().trim());
        editor.putString(KEY_ALLERGIES, etAllergies.getText().toString().trim());
        editor.putString(KEY_MEDICATIONS, etMeds.getText().toString().trim());
        editor.putString(KEY_DOCTOR_NAME, etDoctorName.getText().toString().trim());
        editor.putString(KEY_DOCTOR_CONTACT, etDoctorContact.getText().toString().trim());
        editor.apply();

        Toast.makeText(this, "Medical profile updated successfully", Toast.LENGTH_SHORT).show();
        updateSummary();
        setEditMode(false); // Return to read-only
    }
}
