package com.safeherai.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RatingBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.safeherai.R;
import com.safeherai.model.IncidentReport;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class ReportIncidentActivity extends AppCompatActivity {

    private TextView tvLocationAddress;
    private Spinner spinnerIncidentType;
    private RatingBar ratingSeverity;
    private EditText etDescription;
    private Button btnSubmitReport;

    private FusedLocationProviderClient fusedLocationClient;
    private double currentLat = 0.0;
    private double currentLng = 0.0;
    private String currentLocationString = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_incident);

        tvLocationAddress = findViewById(R.id.tvLocationAddress);
        spinnerIncidentType = findViewById(R.id.spinnerIncidentType);
        ratingSeverity = findViewById(R.id.ratingSeverity);
        etDescription = findViewById(R.id.etDescription);
        btnSubmitReport = findViewById(R.id.btnSubmitReport);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        setUpSpinner();
        fetchCurrentLocation();

        btnSubmitReport.setOnClickListener(v -> submitReport());
    }

    private void setUpSpinner() {
        String[] types = new String[]{
            "Harassment", 
            "Poor Lighting", 
            "Suspicious Activity", 
            "Stalking", 
            "Unsafe Area", 
            "Theft", 
            "Other"
        };
        
        // Use custom layout for white text
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.spinner_item_cyber, types);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item); // Or custom check later
        spinnerIncidentType.setAdapter(adapter);
    }

    private void fetchCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            tvLocationAddress.setText("Location permission required.");
            return;
        }
        
        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null) {
                currentLat = location.getLatitude();
                currentLng = location.getLongitude();
                geocodeLocation(location);
            } else {
                tvLocationAddress.setText("Unable to fetch location. Check GPS.");
            }
        });
    }

    private void geocodeLocation(Location location) {
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 1, addresses -> {
                if (addresses != null && !addresses.isEmpty()) {
                    Address address = addresses.get(0);
                    currentLocationString = address.getAddressLine(0);
                    tvLocationAddress.setText(currentLocationString);
                } else {
                    currentLocationString = String.format(Locale.getDefault(), "Lat: %.4f, Lng: %.4f", currentLat, currentLng);
                    tvLocationAddress.setText(currentLocationString);
                }
            });
        } else {
            try {
                List<Address> addresses = geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 1);
                if (addresses != null && !addresses.isEmpty()) {
                    Address address = addresses.get(0);
                    currentLocationString = address.getAddressLine(0);
                    tvLocationAddress.setText(currentLocationString);
                } else {
                    currentLocationString = String.format(Locale.getDefault(), "Lat: %.4f, Lng: %.4f", currentLat, currentLng);
                    tvLocationAddress.setText(currentLocationString);
                }
            } catch (IOException e) {
                currentLocationString = String.format(Locale.getDefault(), "Lat: %.4f, Lng: %.4f", currentLat, currentLng);
                tvLocationAddress.setText(currentLocationString);
            }
        }
    }

    private void submitReport() {
        String type = spinnerIncidentType.getSelectedItem().toString();
        float severity = ratingSeverity.getRating();
        String description = etDescription.getText().toString().trim();

        if (currentLat == 0.0 || currentLng == 0.0) {
            Toast.makeText(this, "Waiting for location...", Toast.LENGTH_SHORT).show();
            fetchCurrentLocation();
            return;
        }
        
        if (severity == 0) {
            Toast.makeText(this, "Please rate severity", Toast.LENGTH_SHORT).show();
            return;
        }

        DatabaseReference db = FirebaseDatabase.getInstance("https://safeherai-f2bef-default-rtdb.asia-southeast1.firebasedatabase.app").getReference("incidents");
        String reportId = db.push().getKey();

        IncidentReport report = new IncidentReport(
                reportId,
                currentLat,
                currentLng,
                currentLocationString,
                type,
                severity,
                description,
                System.currentTimeMillis());

        if (reportId != null) {
            db.child(reportId).setValue(report)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Report Submitted Successfully!", Toast.LENGTH_LONG).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Submission failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        }
    }
}
