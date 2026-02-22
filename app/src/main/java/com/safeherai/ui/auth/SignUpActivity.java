package com.safeherai.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.safeherai.MainActivity;
import com.safeherai.R;
import com.safeherai.model.User;

public class SignUpActivity extends AppCompatActivity {

    private EditText etFullName, etEmail, etPhoneNumber, etPassword, etConfirmPassword;
    private Button btnCreateAccount;
    private TextView tvLoginLink;
    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore firestore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);

        // Safely initialize Firebase components
        try {
            firebaseAuth = FirebaseAuth.getInstance();
            firestore = FirebaseFirestore.getInstance();
        } catch (Exception e) {
            Toast.makeText(this, "Error initializing auth system: " + e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }

        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etPhoneNumber = findViewById(R.id.etPhoneNumber);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        btnCreateAccount = findViewById(R.id.btnCreateAccount);
        tvLoginLink = findViewById(R.id.tvLoginLink);

        tvLoginLink.setOnClickListener(v -> {
            Intent intent = new Intent(this, SignInActivity.class);
            startActivity(intent);
            finish();
        });

        btnCreateAccount.setOnClickListener(v -> attemptSignUp());
    }

    private void attemptSignUp() {
        btnCreateAccount.setEnabled(false); // Prevent double clicks
        btnCreateAccount.setText("Creating Account...");

        String name = etFullName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String phone = etPhoneNumber.getText().toString().trim();
        String password = etPassword.getText().toString();
        String confirmPassword = etConfirmPassword.getText().toString();

        if (name.isEmpty() || email.isEmpty() || phone.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
            Toast.makeText(this, "All fields are required", Toast.LENGTH_SHORT).show();
            resetButton();
            return;
        }

        if (phone.length() != 10) {
            Toast.makeText(this, "Phone number must be 10 digits", Toast.LENGTH_SHORT).show();
            resetButton();
            return;
        }

        if (password.length() < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
            resetButton();
            return;
        }

        if (!password.equals(confirmPassword)) {
            Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
            resetButton();
            return;
        }

        createUser(name, email, phone, password);
    }

    private void resetButton() {
        btnCreateAccount.setEnabled(true);
        btnCreateAccount.setText("Create Account");
    }

    private void createUser(String name, String email, String phone, String password) {
        firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful() && firebaseAuth.getCurrentUser() != null) {
                        String uid = firebaseAuth.getCurrentUser().getUid();
                        User user = new User(uid, name, email, phone);

                        saveUserToFirestore(uid, user);
                    } else {
                        String error = task.getException() != null ? task.getException().getMessage()
                                : "Registration failed.";

                        // Fallback: If account exists (race condition or previous reg), try auto-login
                        if (error != null && error.toLowerCase().contains("already in use")) {
                            firebaseAuth.signInWithEmailAndPassword(email, password)
                                    .addOnSuccessListener(authResult -> {
                                        String uid = authResult.getUser().getUid();
                                        User user = new User(uid, name, email, phone);
                                        saveUserToFirestore(uid, user);
                                    })
                                    .addOnFailureListener(loginErr -> {
                                        Toast.makeText(SignUpActivity.this, "Account already exists. Please Log In.",
                                                Toast.LENGTH_LONG).show();
                                        resetButton();
                                        startActivity(new Intent(SignUpActivity.this, SignInActivity.class));
                                        finish();
                                    });
                        } else {
                            Toast.makeText(SignUpActivity.this, "Sign up failed: " + error, Toast.LENGTH_SHORT).show();
                            resetButton();
                        }
                    }
                });
    }

    private void saveUserToFirestore(String uid, User user) {
        firestore.collection("users").document(uid).set(user)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(SignUpActivity.this, "Account Created! Please Sign In.", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(SignUpActivity.this, SignInActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    Log.e("Firestore", "Error saving user profile", e);
                    Toast.makeText(SignUpActivity.this, "Error saving profile: " + e.getMessage(), Toast.LENGTH_LONG)
                            .show();
                    resetButton();
                });
    }
}
