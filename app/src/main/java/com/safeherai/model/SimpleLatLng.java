package com.safeherai.model;

public class SimpleLatLng {
    public double latitude;
    public double longitude;

    public SimpleLatLng() {
        // Default constructor for Gson
    }

    public SimpleLatLng(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
