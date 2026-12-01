package com.gridguard.service;

import com.gridguard.ml.Prediction;
import com.gridguard.ml.ThreatDetectionService;
import com.gridguard.ml.TrafficGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/** Simulates live telemetry from 20 grid nodes and feeds it through the ML detector. */
@Service
public class TrafficSimulator {
    private final ThreatDetectionService detector;
    private final AlertService alerts;
    private final Random rnd = new Random();
    private final AtomicLong scanned = new AtomicLong();
    private final Deque<Map<String, Object>> recent = new ArrayDeque<>();

    @Value("${simulator.enabled:true}")
    private boolean enabled;
    @Value("${simulator.attack-probability:0.25}")
    private double attackProb;

    public TrafficSimulator(ThreatDetectionService detector, AlertService alerts) {
        this.detector = detector; this.alerts = alerts;
    }

    @Scheduled(fixedRate = 3000, initialDelay = 5000)
    public void tick() {
        if (!enabled) return;
        String truth = "NORMAL";
        if (rnd.nextDouble() < attackProb) {
            String[] attacks = {"DOS", "FDI", "UNAUTHORIZED"};
            truth = attacks[rnd.nextInt(attacks.length)];
        }
        process(1 + rnd.nextInt(20), truth);
    }

    /** Inject a specific attack type (used by the "Simulate Attack" buttons). */
    public Prediction inject(String type) {
        return process(1 + rnd.nextInt(20), type.toUpperCase());
    }

    private synchronized Prediction process(int node, String truth) {
        double[] f = TrafficGenerator.sample(truth, rnd);
        Prediction p = detector.classify(f);
        scanned.incrementAndGet();
        if (!"NORMAL".equals(p.label())) alerts.createAlert(node, p, f);
        Map<String, Object> pt = new HashMap<>();
        pt.put("node", node);
        pt.put("packetRate", Math.round(f[0]));
        pt.put("label", p.label());
        recent.addLast(pt);
        while (recent.size() > 30) recent.removeFirst();
        return p;
    }

    public long getScanned() { return scanned.get(); }
    public synchronized List<Map<String, Object>> getRecent() { return new ArrayList<>(recent); }
}
