package com.safeherai.ui;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;

import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.safeherai.R;
import com.safeherai.model.Contact;

import java.io.IOException;
import java.lang.reflect.Type;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Collections;

public class EmergencyContactsActivity extends AppCompatActivity implements ContactsAdapter.OnContactActionListener {

    public static final String KEY_EMERGENCY_CONTACTS = "emergency_contacts";
    private static final String PREF_FILE_NAME = "emergency_contacts_prefs";

    private TextInputEditText editContactName;
    private TextInputEditText editContactNumber;
    private Button btnSave;
    private TextView tvEmptyState;
    private RecyclerView recyclerView;

    private SharedPreferences prefs;
    private ArrayList<Contact> contactList = new ArrayList<>();
    private ContactsAdapter adapter;
    private Gson gson;

    private int editingPosition = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_emergency_contacts);

        gson = new Gson();
        gson = new Gson();
        // SIMPLIFICATION: Use standard SharedPreferences to ensure background service accessibility
        // and prevent key-store lockups during emergency escalation.
        prefs = getSharedPreferences(PREF_FILE_NAME, MODE_PRIVATE);


        editContactName = findViewById(R.id.editContactName);
        editContactNumber = findViewById(R.id.editContactNumber);
        btnSave = findViewById(R.id.btnSaveContact);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        recyclerView = findViewById(R.id.listContacts);

        adapter = new ContactsAdapter(contactList, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        setupInputValidation();
        loadContacts();

        btnSave.setOnClickListener(v -> saveContact());
    }

    private void setupInputValidation() {
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                validateInputs();
            }
            @Override public void afterTextChanged(Editable s) {}
        };

        editContactName.addTextChangedListener(watcher);
        editContactNumber.addTextChangedListener(watcher);
    }

    private void validateInputs() {
        String name = editContactName.getText().toString().trim();
        String number = editContactNumber.getText().toString().trim();
        boolean isValid = !name.isEmpty() && number.length() >= 10;

        btnSave.setEnabled(isValid);
        if (isValid) {
            btnSave.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.neon_cyan));
        } else {
            btnSave.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.card_bg_dark));
        }
    }

    private void loadContacts() {
        String contactsJson = prefs.getString(KEY_EMERGENCY_CONTACTS, null);
        if (contactsJson != null) {
            Type type = new TypeToken<ArrayList<Contact>>() {}.getType();
            contactList.clear();
            contactList.addAll(gson.fromJson(contactsJson, type));
        }
        adapter.notifyDataSetChanged();
        updateEmptyState();
    }

    private void updateEmptyState() {
        if (contactList.isEmpty()) {
            tvEmptyState.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    private void saveContact() {
        String name = editContactName.getText().toString().trim();
        String number = editContactNumber.getText().toString().trim();

        if (name.isEmpty() || number.isEmpty()) return;

        if (number.length() < 10) {
            editContactNumber.setError("Enter at least 10 digits");
            Toast.makeText(this, "Phone number must be at least 10 digits", Toast.LENGTH_SHORT).show();
            return;
        }

        Contact contact = new Contact(name, number);

        if (editingPosition >= 0) {
            contactList.set(editingPosition, contact);
            editingPosition = -1;
            btnSave.setText("SAVE CONTACT");
        } else {
            contactList.add(0, contact);
        }

        saveContactsToPrefs();
        adapter.notifyDataSetChanged();

        editContactName.setText("");
        editContactNumber.setText("");
        editContactName.clearFocus();
        editContactNumber.clearFocus();

        Toast.makeText(this, "Emergency contact saved successfully", Toast.LENGTH_SHORT).show();
        updateEmptyState();
    }

    private void saveContactsToPrefs() {
        // 1. Save as JSON for UI (Adapter needs objects)
        String json = gson.toJson(contactList);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(KEY_EMERGENCY_CONTACTS, json);
        
        // 2. Save as StringSet for Background Service (EscalationManager needs Strings)
        // Format: "Name: Number"
        java.util.Set<String> serviceSet = new java.util.HashSet<>();
        for (Contact c : contactList) {
            serviceSet.add(c.getName() + ": " + c.getNumber());
        }
        editor.putStringSet("service_contacts_set", serviceSet);
        
        editor.apply();
    }

    @Override
    public void onContactDeleted(int position) {
        new AlertDialog.Builder(this)
            .setTitle("Remove Emergency Contact?")
            .setMessage("Removing this contact may reduce your safety during emergencies.\nAre you sure you want to delete this contact?")
            .setPositiveButton("DELETE", (dialog, which) -> {
                contactList.remove(position);
                saveContactsToPrefs();
                adapter.notifyDataSetChanged();
                updateEmptyState();
                Toast.makeText(this, "Contact removed.", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    @Override
    public void onContactEdit(int position) {
        Contact contact = contactList.get(position);
        editingPosition = position;

        editContactName.setText(contact.getName());
        editContactNumber.setText(contact.getNumber());

        btnSave.setText("UPDATE CONTACT");
        editContactName.requestFocus();
    }
}
