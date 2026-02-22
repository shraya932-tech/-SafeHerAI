package com.safeherai.ui;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.format.Formatter;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.safeherai.R;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class EvidenceVaultActivity extends AppCompatActivity {

    private static final String TAG = "EvidenceVault";
    private static final int REQUEST_CODE_UNLOCK = 101;
    private static final String FOLDER_NAME = "EvidenceVault";

    private RecyclerView recyclerIncidents;
    private View layoutUnlock, layoutEmpty;
    private Button btnUnlock, btnExportAll;
    
    private EvidenceAdapter incidentAdapter;
    private List<EvidenceItem> incidentList = new ArrayList<>();
    
    private boolean isUnlocked = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Prevent screenshots - Vital for vault security
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        
        setContentView(R.layout.activity_evidence_vault);

        initViews();
        setupRecyclerView();
        setupListeners();
        
        loadIncidents();
        updateLockState();
    }
    
    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "Activity stopped, locking vault.");
        if (isUnlocked) {
            isUnlocked = false;
            updateLockState();
        }
    }

    private void initViews() {
        recyclerIncidents = findViewById(R.id.recyclerIncidents);
        layoutUnlock = findViewById(R.id.layoutUnlock);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        btnUnlock = findViewById(R.id.btnUnlock);
        btnExportAll = findViewById(R.id.btnExportAll);
    }
    
    private void setupRecyclerView() {
        recyclerIncidents.setLayoutManager(new LinearLayoutManager(this));
        incidentAdapter = new EvidenceAdapter();
        recyclerIncidents.setAdapter(incidentAdapter);
    }
    
    private void setupListeners() {
        btnUnlock.setOnClickListener(v -> {
            Intent intent = new Intent(EvidenceVaultActivity.this, SafetyPinActivity.class);
            intent.putExtra(SafetyPinActivity.EXTRA_VALIDATE_MODE, true);
            startActivityForResult(intent, REQUEST_CODE_UNLOCK);
        });
        
        btnExportAll.setOnClickListener(v -> exportAllEvidence());
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_UNLOCK && resultCode == RESULT_OK) {
            isUnlocked = true;
            updateLockState();
            Toast.makeText(this, "Vault Unlocked", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void updateLockState() {
        if (isUnlocked) {
            layoutUnlock.setVisibility(View.GONE);
            btnExportAll.setVisibility(incidentList.isEmpty() ? View.GONE : View.VISIBLE);
        } else {
            layoutUnlock.setVisibility(View.VISIBLE);
            btnExportAll.setVisibility(View.GONE);
        }
        incidentAdapter.notifyDataSetChanged();
    }

    private void loadIncidents() {
        File rootDir = new File(getExternalFilesDir(null), FOLDER_NAME);
        incidentList.clear();
        
        if (rootDir.exists()) {
            File[] files = rootDir.listFiles(file -> {
                String name = file.getName().toLowerCase();
                return file.isFile() && (name.endsWith(".3gp") || name.endsWith(".jpg") || 
                                       name.endsWith(".mp4") || name.endsWith(".mp3") || 
                                       name.endsWith(".m4a"));
            });
            
            if (files != null) {
                for (File file : files) {
                    incidentList.add(new EvidenceItem(file));
                }
                
                // Sort by date (newest first)
                Collections.sort(incidentList, (o1, o2) -> Long.compare(o2.timestamp, o1.timestamp));
            }
        }
        
        if (incidentList.isEmpty()) {
            layoutEmpty.setVisibility(View.VISIBLE);
            recyclerIncidents.setVisibility(View.GONE);
            btnExportAll.setVisibility(View.GONE);
        } else {
            layoutEmpty.setVisibility(View.GONE);
            recyclerIncidents.setVisibility(View.VISIBLE);
        }
        
        incidentAdapter.notifyDataSetChanged();
    }
    
    private void shareIncident(EvidenceItem item) {
        if (item == null || item.file == null || !item.file.exists()) {
            Toast.makeText(this, "File not found", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            String authority = getPackageName() + ".provider";
            Uri contentUri = FileProvider.getUriForFile(this, authority, item.file);
            
            String name = item.name.toLowerCase();
            String mimeType = "application/octet-stream";
            if (name.endsWith(".jpg")) mimeType = "image/jpeg";
            else if (name.endsWith(".3gp")) mimeType = "audio/3gpp";
            else if (name.endsWith(".mp3")) mimeType = "audio/mpeg";
            else if (name.endsWith(".m4a")) mimeType = "audio/mp4";
            else if (name.endsWith(".mp4")) mimeType = "video/mp4";
            
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType(mimeType);
            shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            
            startActivity(Intent.createChooser(shareIntent, "Share Evidence via..."));
            
        } catch (Exception e) {
            Log.e(TAG, "Error sharing file", e);
            Toast.makeText(this, "Sharing Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    
    private void exportAllEvidence() {
        if (incidentList.isEmpty()) return;
        
        Toast.makeText(this, "Compressing evidence vault...", Toast.LENGTH_SHORT).show();
        
        new Thread(() -> {
            try {
                File rootDir = new File(getExternalFilesDir(null), FOLDER_NAME);
                String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
                File zipFile = new File(getExternalCacheDir(), "SafeHer_Evidence_" + timeStamp + ".zip");
                
                zipDirectory(rootDir, zipFile);
                
                runOnUiThread(() -> {
                    if (zipFile.exists()) {
                        shareZipFile(zipFile);
                    } else {
                        Toast.makeText(this, "Zip creation failed.", Toast.LENGTH_SHORT).show();
                    }
                });
                
            } catch (IOException e) {
                Log.e(TAG, "Export failed", e);
                runOnUiThread(() -> {
                    Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }
    
    private void shareZipFile(File zipFile) {
         try {
            String authority = getPackageName() + ".provider";
            Uri contentUri = FileProvider.getUriForFile(this, authority, zipFile);
            
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("application/zip");
            shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            
            startActivity(Intent.createChooser(shareIntent, "Export All Evidence"));
            
        } catch (Exception e) {
             Log.e(TAG, "Error sharing export", e);
             Toast.makeText(this, "Export Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void zipDirectory(File sourceDir, File zipFile) throws IOException {
        try (FileOutputStream fos = new FileOutputStream(zipFile);
             ZipOutputStream zos = new ZipOutputStream(fos)) {

            File[] files = sourceDir.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile() && !file.getName().endsWith(".zip")) {
                        addToZip(file, zos);
                    }
                }
            }
        }
    }

    private void addToZip(File file, ZipOutputStream zos) throws IOException {
        try (FileInputStream fis = new FileInputStream(file)) {
            ZipEntry zipEntry = new ZipEntry(file.getName());
            zos.putNextEntry(zipEntry);

            byte[] bytes = new byte[1024];
            int length;
            while ((length = fis.read(bytes)) >= 0) {
                zos.write(bytes, 0, length);
            }
            zos.closeEntry();
        }
    }

    private static class EvidenceItem {
        File file;
        String name;
        long size;
        long timestamp;
        String formattedDate;
        String typeLabel;

        EvidenceItem(File file) {
            this.file = file;
            this.name = file.getName();
            this.size = file.length();
            this.timestamp = file.lastModified();
            
            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy - HH:mm", Locale.getDefault());
            this.formattedDate = sdf.format(new Date(timestamp));
            
            String lowName = name.toLowerCase();
            if (lowName.endsWith(".jpg")) typeLabel = "IMAGE EVIDENCE";
            else if (lowName.endsWith(".3gp") || lowName.endsWith(".mp3") || lowName.endsWith(".m4a")) typeLabel = "AUDIO RECORDING";
            else if (lowName.endsWith(".mp4")) typeLabel = "VIDEO RECORDING";
            else typeLabel = "EVIDENCE FILE";
        }
    }

    private class EvidenceAdapter extends RecyclerView.Adapter<EvidenceAdapter.ViewHolder> {

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_evidence, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            EvidenceItem item = incidentList.get(position);
            
            holder.tvDate.setText(item.formattedDate);
            holder.tvLabel.setText(item.typeLabel);
            
            String sizeStr = Formatter.formatShortFileSize(EvidenceVaultActivity.this, item.size);
            holder.tvSize.setText(sizeStr + " • " + getExtension(item.name));
            
            String lowName = item.name.toLowerCase();
            if (lowName.endsWith(".jpg")) {
                holder.imgType.setImageResource(R.drawable.ic_camera);
            } else if (lowName.endsWith(".3gp") || lowName.endsWith(".mp3") || lowName.endsWith(".m4a")) {
                holder.imgType.setImageResource(R.drawable.ic_mic);
            } else {
                holder.imgType.setImageResource(R.drawable.ic_alert);
            }
            
            if (isUnlocked) {
                holder.btnAction.setEnabled(true);
                holder.btnAction.setText("SHARE");
                holder.btnAction.setBackgroundTintList(ContextCompat.getColorStateList(EvidenceVaultActivity.this, R.color.neon_cyan));
                holder.btnAction.setAlpha(1.0f);
                holder.imgLock.setVisibility(View.GONE);
                holder.tvActionHint.setText("Ready");
                holder.tvActionHint.setTextColor(ContextCompat.getColor(EvidenceVaultActivity.this, R.color.neon_teal));
                holder.btnAction.setOnClickListener(v -> shareIncident(item));
            } else {
                holder.btnAction.setEnabled(false);
                holder.btnAction.setText("LOCKED");
                holder.btnAction.setBackgroundTintList(ContextCompat.getColorStateList(EvidenceVaultActivity.this, R.color.card_bg_dark));
                holder.btnAction.setAlpha(0.6f);
                holder.imgLock.setVisibility(View.VISIBLE);
                holder.tvActionHint.setText("Encrypted");
                holder.tvActionHint.setTextColor(ContextCompat.getColor(EvidenceVaultActivity.this, R.color.muted_blue));
            }
        }
        
        private String getExtension(String name) {
            return name.substring(name.lastIndexOf(".") + 1).toUpperCase();
        }

        @Override
        public int getItemCount() {
            return incidentList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvDate, tvSize, tvLabel, tvActionHint;
            Button btnAction;
            ImageView imgLock, imgType;

            ViewHolder(View itemView) {
                super(itemView);
                tvDate = itemView.findViewById(R.id.tvDate);
                tvSize = itemView.findViewById(R.id.tvSize);
                tvLabel = itemView.findViewById(R.id.tvLabel);
                btnAction = itemView.findViewById(R.id.btnAction);
                imgLock = itemView.findViewById(R.id.imgLock);
                tvActionHint = itemView.findViewById(R.id.tvActionHint);
                imgType = itemView.findViewById(R.id.imgEvidenceType);
            }
        }
    }
}
