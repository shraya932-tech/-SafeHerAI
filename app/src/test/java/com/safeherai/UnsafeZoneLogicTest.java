package com.safeherai;

import org.junit.Test;
import static org.junit.Assert.*;

import com.safeherai.ml.KalmanFilter;
import com.safeherai.ml.KMeansClusterer;
import com.safeherai.model.SimpleLatLng;
import com.safeherai.model.UnsafeZoneCluster;

import java.util.ArrayList;
import java.util.List;

public class UnsafeZoneLogicTest {

    @Test
    public void testKalmanFilterSmoothing() {
        // Setup a filter with initial value 0
        KalmanFilter filter = new KalmanFilter(0.0);
        
        // Input: Noisy data around a constant value of 10.0
        // Sequence: Jump to 10, then some noise
        double[] noisyMeasurements = {10.0, 12.0, 8.0, 11.0, 9.0};
        
        // We expect the filter to gradually approach 10.0 but perform smoothing
        double previousVal = 0.0;
        
        for (double measurement : noisyMeasurements) {
            double smoothed = filter.update(measurement);
            System.out.println("Input: " + measurement + ", Smoothed: " + smoothed);
            
            // Basic check: The output shouldn't match input exactly (smoothing happens)
            // And after a few steps it should be close to 10
            previousVal = smoothed;
        }
        
        // converting 10.0 +- small margin
        assertEquals(10.0, previousVal, 2.0); 
    }

    @Test
    public void testKMeansClustering() {
        KMeansClusterer clusterer = new KMeansClusterer();
        List<SimpleLatLng> points = new ArrayList<>();

        // Group 1: Around (0,0)
        points.add(new SimpleLatLng(0.001, 0.001));
        points.add(new SimpleLatLng(0.002, 0.002));
        points.add(new SimpleLatLng(0.000, 0.000));

        // Group 2: Around (10,10)
        points.add(new SimpleLatLng(10.001, 10.001));
        points.add(new SimpleLatLng(10.002, 10.002));
        points.add(new SimpleLatLng(10.000, 10.000));

        // We ask for 2 clusters
        int k = 2;
        List<UnsafeZoneCluster> clusters = clusterer.cluster(points, k);

        // Verification
        assertEquals("Should create exactly 2 clusters", 2, clusters.size());

        // Check centroids
        SimpleLatLng c1 = clusters.get(0).getCentroid();
        SimpleLatLng c2 = clusters.get(1).getCentroid();
        
        // One centroid should be near 0,0 and one near 10,10
        boolean foundGroup1 = (Math.abs(c1.latitude) < 1.0) || (Math.abs(c2.latitude) < 1.0);
        boolean foundGroup2 = (Math.abs(c1.latitude - 10.0) < 1.0) || (Math.abs(c2.latitude - 10.0) < 1.0);
        
        assertTrue("Centroid for Group 1 (0,0) found", foundGroup1);
        assertTrue("Centroid for Group 2 (10,10) found", foundGroup2);
        
        // Check Risk Score (Logic in code says risk score = cluster size)
        // Since we have 6 points and optimal split is 3 and 3
        assertEquals("Risk score should be 3 for evenly split clusters", 3.0, clusters.get(0).getRiskScore(), 0.1);
    }
    
    @Test
    public void testHaversineDistance() {
        KMeansClusterer clusterer = new KMeansClusterer();
        SimpleLatLng p1 = new SimpleLatLng(0, 0);
        SimpleLatLng p2 = new SimpleLatLng(0, 1);
        
        // Distance of 1 degree longitude at equator is approx 111km
        double distance = clusterer.haversineDistance(p1, p2);
        
        assertEquals(111319.0, distance, 1000.0); // Allow 1km variance for calc differences
    }
}
