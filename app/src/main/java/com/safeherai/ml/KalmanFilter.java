
package com.safeherai.ml;

public class KalmanFilter {
    private double Q = 0.00001; // Process noise
    private double R = 0.001;   // Measurement noise
    private double P = 1.0;     // Estimation error covariance
    private double x = 0.0;     // Value

    public KalmanFilter(double initialValue) {
        x = initialValue;
    }

    public double update(double measurement) {
        // Prediction update
        P = P + Q;

        // Measurement update
        double K = P / (P + R); // Kalman gain
        x = x + K * (measurement - x);
        P = (1 - K) * P;

        return x;
    }
}
