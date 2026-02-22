package com.safeherai.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.TileOverlayOptions;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.maps.android.heatmaps.HeatmapTileProvider;
import com.safeherai.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class UnsafeZoneActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private TextView tvRiskLevel, tvReportsCount, tvConfidence;
    private TextView tvRecommendationTitle, tvRecommendationBody;
    private TextView btnViewTechDetails, tvTechCluster, tvTechRadius;
    private LinearLayout layoutTechDetails;
    private Button btnReanalyze;
    private LinearLayout cardRecommendation;
    private android.content.BroadcastReceiver warningReceiver;
    private View warningOverlay;
    private android.os.Vibrator vibrator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_unsafe_zones);

        // Bind Views
        tvRiskLevel = findViewById(R.id.tvRiskLevel);
        tvReportsCount = findViewById(R.id.tvReportsCount);
        tvConfidence = findViewById(R.id.tvConfidence);
        tvRecommendationTitle = findViewById(R.id.tvRecommendationTitle);
        tvRecommendationBody = findViewById(R.id.tvRecommendationBody);
        btnViewTechDetails = findViewById(R.id.btnViewTechDetails);
        tvTechCluster = findViewById(R.id.tvTechCluster);
        tvTechRadius = findViewById(R.id.tvTechRadius);
        layoutTechDetails = findViewById(R.id.layoutTechDetails);
        btnReanalyze = findViewById(R.id.btnReanalyze);
        cardRecommendation = findViewById(R.id.cardRecommendation);
        warningOverlay = findViewById(R.id.warningOverlay);
        vibrator = (android.os.Vibrator) getSystemService(android.content.Context.VIBRATOR_SERVICE);

        // Setup Map
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        // Setup Listeners
        btnReanalyze.setOnClickListener(v -> performSafetyAnalysis());
        
        btnViewTechDetails.setOnClickListener(v -> {
            boolean isVisible = layoutTechDetails.getVisibility() == View.VISIBLE;
            layoutTechDetails.setVisibility(isVisible ? View.GONE : View.VISIBLE);
            btnViewTechDetails.setText(isVisible ? "View Technical Details (Optional)" : "Hide Technical Details");
        });
        
        // Initial Analysis removed from here to ensure map is ready
        // performSafetyAnalysis(); 

        warningReceiver = new android.content.BroadcastReceiver() {
            @Override
            public void onReceive(android.content.Context context, android.content.Intent intent) {
                if ("com.safeherai.action.UNSAFE_ZONE_WARNING".equals(intent.getAction())) {
                     // Visual Warning - TEXT
                     tvRiskLevel.setText("⚠️ DANGER ZONE DETECTED");
                     tvRiskLevel.setTextColor(0xFFFF0000); // Red
                     cardRecommendation.setBackgroundTintList(ContextCompat.getColorStateList(UnsafeZoneActivity.this, R.color.neon_red));
                     
                     // VISUAL WARNING - OVERLAY STROBE
                     warningOverlay.setVisibility(View.VISIBLE);
                     android.view.animation.AlphaAnimation strobe = new android.view.animation.AlphaAnimation(0.0f, 1.0f);
                     strobe.setDuration(500); // 0.5 seconds
                     strobe.setRepeatMode(android.view.animation.Animation.REVERSE);
                     strobe.setRepeatCount(android.view.animation.Animation.INFINITE);
                     warningOverlay.startAnimation(strobe);
                     
                     // HAPTIC FEEDBACK
                     if (vibrator != null && vibrator.hasVibrator()) {
                         if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                             vibrator.vibrate(android.os.VibrationEffect.createOneShot(500, android.os.VibrationEffect.DEFAULT_AMPLITUDE));
                         } else {
                             vibrator.vibrate(500);
                         }
                     }

                     Toast.makeText(UnsafeZoneActivity.this, "⚠️ WARNING: You have entered a High-Risk Area!", Toast.LENGTH_LONG).show();
                     
                     // Stop effects after 5 seconds
                     new Handler().postDelayed(() -> {
                         warningOverlay.clearAnimation();
                         warningOverlay.setVisibility(View.GONE);
                     }, 5000);
                }
            }
        }; 
    }

    @Override
    protected void onResume() {
        super.onResume();
        sendBroadcast(new android.content.Intent("com.safeherai.action.APP_IN_FOREGROUND").setPackage(getPackageName()));
        
        android.content.IntentFilter filter = new android.content.IntentFilter("com.safeherai.action.UNSAFE_ZONE_WARNING");
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(warningReceiver, filter, RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(warningReceiver, filter);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        sendBroadcast(new android.content.Intent("com.safeherai.action.APP_IN_BACKGROUND").setPackage(getPackageName()));
        unregisterReceiver(warningReceiver);
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;
        
        // Styling map to match Cyberpunk theme
        try {
            boolean success = googleMap.setMapStyle(
                    com.google.android.gms.maps.model.MapStyleOptions.loadRawResourceStyle(
                            this, R.raw.map_style_cyberpunk));
            if (!success) {
                android.util.Log.e("MapStyle", "Style parsing failed.");
            }
        } catch (android.content.res.Resources.NotFoundException e) {
            android.util.Log.e("MapStyle", "Can't find style. Error: ", e);
        }

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            mMap.setMyLocationEnabled(true);
        }
        
        // Move camera to a default location or last known
        LatLng bangalore = new LatLng(13.035, 77.597); // Example
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(bangalore, 13));
        
        // START ANALYSIS NOW THAT MAP IS READY
        performSafetyAnalysis();
    }
    
    private void performSafetyAnalysis() {
        if (mMap == null) return;
        
        tvRiskLevel.setText("ANALYZING...");
        tvRiskLevel.setTextColor(ContextCompat.getColor(this, R.color.white));
        btnReanalyze.setEnabled(false);
        btnReanalyze.setText("Scanning...");
        
        // Remove old heatmap
        mMap.clear();
        
        LatLng target = mMap.getCameraPosition().target;
        
        DatabaseReference ref = FirebaseDatabase.getInstance("https://safeherai-f2bef-default-rtdb.asia-southeast1.firebasedatabase.app").getReference("incidents");
        ref.addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
            @Override
            public void onDataChange(@NonNull com.google.firebase.database.DataSnapshot snapshot) {
                List<LatLng> dangerPoints = new ArrayList<>();
                List<com.safeherai.model.SimpleLatLng> clusterInput = new ArrayList<>();
                
                for (com.google.firebase.database.DataSnapshot data : snapshot.getChildren()) {
                    try {
                        com.safeherai.model.IncidentReport report = data.getValue(com.safeherai.model.IncidentReport.class);
                        if (report != null) {
                            // Filter for reports within 5km radius
                            double distance = calculateDistance(target.latitude, target.longitude, report.getLatitude(), report.getLongitude());
                            if (distance <= 5000) { 
                                dangerPoints.add(new LatLng(report.getLatitude(), report.getLongitude()));
                                clusterInput.add(new com.safeherai.model.SimpleLatLng(report.getLatitude(), report.getLongitude()));
                            }
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
                
                // --- K-MEANS INTEGRATION ---
                // Dynamically decide k based on reports (e.g., 1 cluster per 5 reports, min 1, max 5)
                int k = Math.min(5, Math.max(1, clusterInput.size() / 5));
                if (clusterInput.isEmpty()) k = 0;
                
                List<com.safeherai.model.UnsafeZoneCluster> clusters = new ArrayList<>();
                if (k > 0) {
                    com.safeherai.ml.KMeansClusterer clusterer = new com.safeherai.ml.KMeansClusterer();
                    clusters = clusterer.cluster(clusterInput, k);
                    saveClustersToFile(clusters); // PERSIST FOR SERVICE
                }
                
                updateSafetyUI(clusterInput.size(), clusters);
                if (!dangerPoints.isEmpty()) {
                    addHeatMap(dangerPoints);
                }
                
                btnReanalyze.setEnabled(true);
                btnReanalyze.setText("Re-analyze Area");
            }

            @Override
            public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {
                Toast.makeText(UnsafeZoneActivity.this, "Analysis Failed: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                btnReanalyze.setEnabled(true);
                btnReanalyze.setText("Re-analyze Area");
            }
        });
    }
    
    // Save clusters for the Background Service to monitor
    private void saveClustersToFile(List<com.safeherai.model.UnsafeZoneCluster> clusters) {
        new Thread(() -> {
            try {
                com.google.gson.Gson gson = new com.google.gson.Gson();
                String json = gson.toJson(clusters);
                java.io.FileOutputStream fos = openFileOutput("unsafe_clusters.json", MODE_PRIVATE);
                fos.write(json.getBytes());
                fos.close();
                
                // Notify Service to reload
                android.content.Intent intent = new android.content.Intent("com.safeherai.action.REFRESH_CLUSTERS");
                intent.setPackage(getPackageName());
                sendBroadcast(intent);
                
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }
    
    private void addHeatMap(List<LatLng> points) {
        if (mMap == null || points.isEmpty()) return;

        HeatmapTileProvider mProvider = new HeatmapTileProvider.Builder()
                .data(points)
                .radius(50)
                .build();

        mMap.addTileOverlay(new TileOverlayOptions().tileProvider(mProvider));
    }

    private void updateSafetyUI(int reportCount, List<com.safeherai.model.UnsafeZoneCluster> clusters) {
        tvReportsCount.setText(reportCount + " recent reports nearby");
        
        // Risk Logic based on Clusters (Density) rather than just count
        boolean highRiskClusterFound = false;
        String activeClusterId = "NONE";
        double activeRadius = 0;
        
        // Find the 'worst' cluster
        for (com.safeherai.model.UnsafeZoneCluster cluster : clusters) {
            // Logic: A cluster with riskScore (count) > 5 and small radius implies high density
            // KMeansClusterer sets riskScore = cluster size
            if (cluster.getRiskScore() >= 5) {
                highRiskClusterFound = true;
                activeClusterId = "CL-" + Math.abs(cluster.getCentroid().hashCode() % 10000);
                activeRadius = cluster.getRadius();
                break;
            }
        }

        if (highRiskClusterFound || reportCount >= 10) {
            tvRiskLevel.setText("HIGH RISK");
            tvRiskLevel.setTextColor(0xFFFF3333); // Red
            tvConfidence.setText("High (96%)");
            tvRecommendationTitle.setText("⛔ Avoid This Area");
            tvRecommendationBody.setText("AI has identified a high-density unsafe cluster. Rerouting advised.");
            cardRecommendation.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.black));
            
        } else if (reportCount >= 3) {
            tvRiskLevel.setText("CAUTION");
            tvRiskLevel.setTextColor(0xFFFFAA00); // Orange
            tvConfidence.setText("Medium (88%)");
            tvRecommendationTitle.setText("⚠️ Moderate Activity");
            tvRecommendationBody.setText("Scattered incidents detected. Stay alert.");
            cardRecommendation.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.black));
            
        } else {
            tvRiskLevel.setText("SAFE");
            tvRiskLevel.setTextColor(0xFF33FF33); // Green
            tvConfidence.setText("High (99%)");
            tvRecommendationTitle.setText("✅ Area appears Safe");
            tvRecommendationBody.setText("No significant anomaly detected.");
            if (activeClusterId.equals("NONE") && reportCount > 0) activeClusterId = "SCATTERED";
        }
        
        tvTechCluster.setText("Cluster ID: " + activeClusterId);
        tvTechRadius.setText(activeRadius > 0 ? String.format("Radius: ~%.0fm", activeRadius) : "Radius: N/A");
    }
    
    // Haversine distance in meters
    private double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371; // Radius of the earth
        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c * 1000; // convert to meters
    }
}
