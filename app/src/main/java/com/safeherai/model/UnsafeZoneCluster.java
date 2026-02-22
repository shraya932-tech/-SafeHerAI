package com.safeherai.model;

public class UnsafeZoneCluster {
    private SimpleLatLng centroid;
    private double radius;
    private double riskScore;

    public UnsafeZoneCluster(SimpleLatLng centroid, double radius, double riskScore) {
        this.centroid = centroid;
        this.radius = radius;
        this.riskScore = riskScore;
    }

    public SimpleLatLng getCentroid() {
        return centroid;
    }

    public double getRadius() {
        return radius;
    }

    public double getRiskScore() {
        return riskScore;
    }
}
