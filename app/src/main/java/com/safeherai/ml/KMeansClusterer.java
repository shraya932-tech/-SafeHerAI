package com.safeherai.ml;

import com.safeherai.model.SimpleLatLng;
import com.safeherai.model.UnsafeZoneCluster;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class KMeansClusterer {

    private static final int MAX_ITERATIONS = 20;

    public List<UnsafeZoneCluster> cluster(List<SimpleLatLng> points, int k) {
        if (points == null || points.size() < k) {
            return new ArrayList<>();
        }

        List<SimpleLatLng> centroids = new ArrayList<>();
        Random random = new Random();
        for (int i = 0; i < k; i++) {
            centroids.add(points.get(random.nextInt(points.size())));
        }

        List<List<SimpleLatLng>> clusters = new ArrayList<>();
        for (int i = 0; i < k; i++) {
            clusters.add(new ArrayList<>());
        }

        for (int i = 0; i < MAX_ITERATIONS; i++) {
            for (List<SimpleLatLng> cluster : clusters) {
                cluster.clear();
            }

            for (SimpleLatLng point : points) {
                int nearestCentroidIndex = findNearestCentroid(point, centroids);
                clusters.get(nearestCentroidIndex).add(point);
            }

            List<SimpleLatLng> newCentroids = new ArrayList<>();
            boolean converged = true;
            for (int j = 0; j < k; j++) {
                SimpleLatLng newCentroid = calculateMean(clusters.get(j));
                if (newCentroid != null) {
                    newCentroids.add(newCentroid);
                    if (!isSameLatLng(newCentroid, centroids.get(j))) {
                        converged = false;
                    }
                } else {
                    newCentroids.add(centroids.get(j));
                }
            }

            centroids = newCentroids;

            if (converged) {
                break;
            }
        }

        List<UnsafeZoneCluster> unsafeZoneClusters = new ArrayList<>();
        for (int i = 0; i < k; i++) {
            List<SimpleLatLng> clusterPoints = clusters.get(i);
            if (!clusterPoints.isEmpty()) {
                SimpleLatLng centroid = centroids.get(i);
                double radius = calculateClusterRadius(clusterPoints, centroid);
                double riskScore = calculateRiskScore(clusterPoints.size());
                unsafeZoneClusters.add(new UnsafeZoneCluster(centroid, radius, riskScore));
            }
        }

        return unsafeZoneClusters;
    }

    private int findNearestCentroid(SimpleLatLng point, List<SimpleLatLng> centroids) {
        int nearestCentroidIndex = 0;
        double minDistance = Double.MAX_VALUE;

        for (int i = 0; i < centroids.size(); i++) {
            double distance = haversineDistance(point, centroids.get(i));
            if (distance < minDistance) {
                minDistance = distance;
                nearestCentroidIndex = i;
            }
        }

        return nearestCentroidIndex;
    }

    private SimpleLatLng calculateMean(List<SimpleLatLng> points) {
        if (points == null || points.isEmpty()) {
            return null;
        }

        double sumLat = 0;
        double sumLng = 0;

        for (SimpleLatLng point : points) {
            sumLat += point.latitude;
            sumLng += point.longitude;
        }

        return new SimpleLatLng(sumLat / points.size(), sumLng / points.size());
    }

    private double calculateClusterRadius(List<SimpleLatLng> points, SimpleLatLng centroid) {
        double maxDistance = 0;
        for (SimpleLatLng point : points) {
            double distance = haversineDistance(point, centroid);
            if (distance > maxDistance) {
                maxDistance = distance;
            }
        }
        return maxDistance;
    }

    private double calculateRiskScore(int clusterSize) {
        return clusterSize;
    }

    private boolean isSameLatLng(SimpleLatLng p1, SimpleLatLng p2) {
        return p1.latitude == p2.latitude && p1.longitude == p2.longitude;
    }

    public double haversineDistance(SimpleLatLng latLng1, SimpleLatLng latLng2) {
        final int R = 6371;

        double latDistance = Math.toRadians(latLng2.latitude - latLng1.latitude);
        double lonDistance = Math.toRadians(latLng2.longitude - latLng1.longitude);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(latLng1.latitude)) * Math.cos(Math.toRadians(latLng2.latitude))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c * 1000;
    }
}
