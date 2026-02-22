package com.safeherai.ui.auth;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceManager;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.safeherai.R;
import com.safeherai.model.User;

import java.io.File;
import java.io.FileOutputStream;

import de.hdodenhof.circleimageview.CircleImageView;

public class ProfileActivity extends AppCompatActivity {

    private static final int REQUEST_IMAGE_PICK = 101;
    private static final int PERMISSION_REQUEST_CODE = 202;

    private TextView tvName, tvEmail, tvPhone;
    private Button btnLogout, btnResetPassword;
    private CircleImageView ivAvatar;
    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore firestore;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        firebaseAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        prefs = PreferenceManager.getDefaultSharedPreferences(this);

        tvName = findViewById(R.id.tvName);
        tvEmail = findViewById(R.id.tvEmail);
        tvPhone = findViewById(R.id.tvPhone);
        btnLogout = findViewById(R.id.btnLogout);
        btnResetPassword = findViewById(R.id.btnResetPassword);
        ivAvatar = findViewById(R.id.ivAvatar);

        loadUserProfile();
        loadProfileImage();

        btnLogout.setOnClickListener(v -> {
            firebaseAuth.signOut();
            Intent intent = new Intent(this, SignInActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        btnResetPassword.setOnClickListener(v -> showResetPasswordDialog());
        ivAvatar.setOnClickListener(v -> showImagePickerOptions());
    }

    private void showResetPasswordDialog() {
        if (firebaseAuth.getCurrentUser() == null || firebaseAuth.getCurrentUser().getEmail() == null) {
            Toast.makeText(this, "Email not found for this account.", Toast.LENGTH_SHORT).show();
            return;
        }

        String email = firebaseAuth.getCurrentUser().getEmail();

        new AlertDialog.Builder(this)
            .setTitle("Reset Password")
            .setMessage("Send a password reset link to:\n" + email + "?")
            .setPositiveButton("SEND LINK", (dialog, which) -> sendResetEmail(email))
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void sendResetEmail(String email) {
        firebaseAuth.sendPasswordResetEmail(email)
                .addOnSuccessListener(aVoid -> {
                    new AlertDialog.Builder(this)
                        .setTitle("Email Sent 📧")
                        .setMessage("Check your inbox at " + email + " to reset your password.")
                        .setPositiveButton("OK", null)
                        .show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void showImagePickerOptions() {
         String[] options = {"Take Photo", "Choose from Gallery"};
         new AlertDialog.Builder(this)
             .setTitle("Change Profile Picture")
             .setItems(options, (dialog, which) -> {
                 if (which == 0) checkCameraPermission();
                 else checkGalleryPermission();
             })
             .show();
    }

    private void checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, PERMISSION_REQUEST_CODE);
        } else {
            openCamera();
        }
    }
    
    // Gallery permission check simplified for older + newer APIs
    private void checkGalleryPermission() {
         // Logic similar to MedicalProfileActivity - check permission then open
         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
             if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) {
                  ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_MEDIA_IMAGES}, 303);
             } else {
                  openGallery();
             }
         } else {
             if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                  ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, 303);
             } else {
                  openGallery();
             }
         }
    }

    private void openCamera() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (intent.resolveActivity(getPackageManager()) != null) {
            startActivityForResult(intent, 100);
        } else {
            Toast.makeText(this, "No Camera App Found", Toast.LENGTH_SHORT).show();
        }
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, 200);
    }
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK) {
             if (requestCode == 100 && data != null) {
                 // Camera
                 Bitmap bitmap = (Bitmap) data.getExtras().get("data");
                 if (bitmap != null) saveProfileImage(bitmap);
             } else if (requestCode == 200 && data != null) {
                 // Gallery
                 try {
                     Uri selectedImage = data.getData();
                     Bitmap bitmap = BitmapFactory.decodeStream(getContentResolver().openInputStream(selectedImage));
                     saveProfileImage(bitmap);
                 } catch (Exception e) {
                     e.printStackTrace();
                 }
             }
        }
    }

    private void saveProfileImage(Bitmap bitmap) {
        if (bitmap == null) return;
        
        try {
            // Save to Internal Storage
            File file = new File(getFilesDir(), "profile_user.jpg");
            try (FileOutputStream fos = new FileOutputStream(file)) {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos);
            }
            
            // Save path
            prefs.edit().putString("local_profile_pic_path", file.getAbsolutePath()).apply();
            
            // Update UI
            ivAvatar.setImageBitmap(bitmap);
            Toast.makeText(this, "Profile Photo Updated", Toast.LENGTH_SHORT).show();
            
        } catch (Exception e) {
            Toast.makeText(this, "Error saving image", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadProfileImage() {
        String path = prefs.getString("local_profile_pic_path", null);
        if (path != null) {
            File imgFile = new File(path);
            if (imgFile.exists()) {
                ivAvatar.setImageURI(Uri.fromFile(imgFile));
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            if (requestCode == PERMISSION_REQUEST_CODE) openCamera();
            else if (requestCode == 303) openGallery();
        } else {
            Toast.makeText(this, "Permission Required", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadUserProfile() {
        if (firebaseAuth.getCurrentUser() == null) return;

        String uid = firebaseAuth.getCurrentUser().getUid();

        firestore.collection("users").document(uid).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        User user = documentSnapshot.toObject(User.class);
                        if (user != null) {
                            tvName.setText(user.getName());
                            tvEmail.setText(user.getEmail());
                            tvPhone.setText(user.getPhone() != null && !user.getPhone().isEmpty() 
                                ? user.getPhone() : "No Phone Linked");
                            
                            // Setup Edit Button now that we have data (or empty data)
                            findViewById(R.id.btnEditProfile).setOnClickListener(v -> showEditProfileDialog(user));
                        }
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Failed to load profile", Toast.LENGTH_SHORT).show());
    }

    private void showEditProfileDialog(User currentUser) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Edit Profile");

        android.view.View view = getLayoutInflater().inflate(R.layout.dialog_edit_profile, null);
        final android.widget.EditText inputName = view.findViewById(R.id.etEditName);
        final android.widget.EditText inputPhone = view.findViewById(R.id.etEditPhone);
        
        if (currentUser != null) {
            inputName.setText(currentUser.getName());
            inputPhone.setText(currentUser.getPhone());
        }

        builder.setView(view);

        builder.setPositiveButton("Save", (dialog, which) -> {
            String newName = inputName.getText().toString().trim();
            String newPhone = inputPhone.getText().toString().trim();

            if (newName.isEmpty()) {
                Toast.makeText(this, "Name cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }

            updateUserProfile(newName, newPhone);
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());

        builder.show();
    }

    private void updateUserProfile(String name, String phone) {
         if (firebaseAuth.getCurrentUser() == null) return;
         
         String uid = firebaseAuth.getCurrentUser().getUid();
         java.util.Map<String, Object> updates = new java.util.HashMap<>();
         updates.put("name", name);
         updates.put("phone", phone);
         
         firestore.collection("users").document(uid).update(updates)
             .addOnSuccessListener(aVoid -> {
                 Toast.makeText(this, "Profile Updated ✅", Toast.LENGTH_SHORT).show();
                 tvName.setText(name);
                 tvPhone.setText(phone.isEmpty() ? "No Phone Linked" : phone);
             })
             .addOnFailureListener(e -> Toast.makeText(this, "Update failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}
