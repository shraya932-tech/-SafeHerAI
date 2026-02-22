package com.safeherai.model;

public class IncidentReport {
    private String id;
    private double latitude;
    private double longitude;
    private String locationName;
    private String type;
    private float severity; // 1-5
    private String description;
    private long timestamp;

    @SuppressWarnings("unused")
    public IncidentReport() {
        // Default constructor required for calls to
        // DataSnapshot.getValue(IncidentReport.class)
    }

    public IncidentReport(String id, double latitude, double longitude, String locationName, String type,
                          float severity, String description, long timestamp) {
        this.id = id;
        this.latitude = latitude;
        this.longitude = longitude;
        this.locationName = locationName;
        this.type = type;
        this.severity = severity;
        this.description = description;
        this.timestamp = timestamp;
    }

    // Getters
    public String getId() {
        return id;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    @SuppressWarnings("unused")
    public String getLocationName() {
        return locationName;
    }

    public String getType() {
        return type;
    }

    public float getSeverity() {
        return severity;
    }

    @SuppressWarnings("unused")
    public String getDescription() {
        return description;
    }

    @SuppressWarnings("unused")
    public long getTimestamp() {
        return timestamp;
    }
}
