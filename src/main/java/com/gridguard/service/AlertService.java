package com.gridguard.service;

import com.gridguard.ml.Prediction;
import com.gridguard.ml.TrafficGenerator;
import com.gridguard.model.Alert;
import com.gridguard.repository.AlertRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AlertService {
    private final AlertRepository repo;

    public AlertService(AlertRepository repo) { this.repo = repo; }

    public Alert createAlert(int nodeId, Prediction p, double[] f) {
        Alert a = new Alert();
        a.setNodeId(nodeId);
        a.setAttackType(p.label());
        a.setConfidence(Math.round(p.confidence() * 1000) / 1000.0);
        a.setSeverity(severityFor(p));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < f.length; i++) {
            sb.append(TrafficGenerator.FEATURES[i]).append('=').append(String.format("%.1f", f[i]));
            if (i < f.length - 1) sb.append(", ");
        }
        a.setDetails(sb.toString());
        return repo.save(a);
    }

    private String severityFor(Prediction p) {
        switch (p.label()) {
            case "FDI": return "CRITICAL";
            case "DOS": return p.confidence() > 0.9 ? "CRITICAL" : "HIGH";
            case "UNAUTHORIZED": return p.confidence() > 0.9 ? "HIGH" : "MEDIUM";
            default: return "LOW";
        }
    }

    public List<Alert> recent(String severity, int limit) {
        PageRequest page = PageRequest.of(0, limit);
        if (severity != null && !severity.isBlank())
            return repo.findBySeverityOrderByCreatedAtDesc(severity.toUpperCase(), page);
        return repo.findAllByOrderByCreatedAtDesc(page);
    }

    public List<Alert> forNode(int nodeId) {
        return repo.findByNodeIdOrderByCreatedAtDesc(nodeId, PageRequest.of(0, 10));
    }

    public Alert updateStatus(Long id, String status) {
        Alert a = repo.findById(id).orElseThrow();
        a.setStatus(status.toUpperCase());
        return repo.save(a);
    }
}
