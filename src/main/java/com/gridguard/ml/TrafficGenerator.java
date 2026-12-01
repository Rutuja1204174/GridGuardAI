package com.gridguard.ml;

import java.util.Random;

/**
 * Generates synthetic smart-grid telemetry. Replace with NSL-KDD / CICIDS / real SCADA data
 * by loading a CSV with Weka's CSVLoader in ThreatDetectionService.
 */
public final class TrafficGenerator {
    public static final String[] FEATURES = {
        "packetRate", "avgPacketSize", "failedLogins", "voltageDeviation", "currentDeviation", "connDuration"
    };
    public static final String[] LABELS = {"NORMAL", "DOS", "FDI", "UNAUTHORIZED"};

    private TrafficGenerator() {}

    private static double g(Random r, double mean, double sd) { return Math.max(0, mean + r.nextGaussian() * sd); }
    private static double s(Random r, double mean, double sd) { return mean + r.nextGaussian() * sd; }

    public static double[] sample(String label, Random r) {
        switch (label) {
            case "DOS":          // traffic flooding
                return new double[]{g(r,1500,300), g(r,80,30), 0, s(r,0,1.5), s(r,0,2), g(r,2,1)};
            case "FDI":          // false data injection: abnormal sensor readings
                return new double[]{g(r,110,25), g(r,520,100), 0, Math.abs(s(r,12,3)), Math.abs(s(r,15,4)), g(r,30,10)};
            case "UNAUTHORIZED": // brute force / illegal access
                return new double[]{g(r,120,30), g(r,500,100), Math.round(g(r,8,3)), s(r,0,1.5), s(r,0,2), g(r,10,5)};
            default:             // NORMAL
                return new double[]{g(r,100,20), g(r,500,100), r.nextInt(2), s(r,0,1.5), s(r,0,2), g(r,30,10)};
        }
    }
}
