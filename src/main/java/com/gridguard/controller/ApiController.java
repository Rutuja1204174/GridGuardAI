package com.gridguard.controller;

import com.gridguard.ml.Prediction;
import com.gridguard.ml.ThreatDetectionService;
import com.gridguard.model.Alert;
import com.gridguard.repository.AlertRepository;
import com.gridguard.repository.UserRepository;
import com.gridguard.service.AlertService;
import com.gridguard.service.ChatbotService;
import com.gridguard.service.TrafficSimulator;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api")
public class ApiController {
    private final AlertService alerts;
    private final AlertRepository alertRepo;
    private final UserRepository users;
    private final ChatbotService chatbot;
    private final TrafficSimulator simulator;
    private final ThreatDetectionService detector;

    public ApiController(AlertService alerts, AlertRepository alertRepo, UserRepository users,
                         ChatbotService chatbot, TrafficSimulator simulator, ThreatDetectionService detector) {
        this.alerts = alerts; this.alertRepo = alertRepo; this.users = users;
        this.chatbot = chatbot; this.simulator = simulator; this.detector = detector;
    }

    @GetMapping("/me")
    public Map<String, Object> me(Authentication auth) {
        String role = auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
        return Map.of("username", auth.getName(), "role", role);
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        Map<String, Long> byType = new LinkedHashMap<>();
        for (String t : new String[]{"DOS", "FDI", "UNAUTHORIZED"}) byType.put(t, 0L);
        long total = 0;
        for (Object[] row : alertRepo.countByType()) {
            byType.put((String) row[0], (Long) row[1]);
            total += (Long) row[1];
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("scanned", simulator.getScanned());
        out.put("totalAlerts", total);
        out.put("byType", byType);
        out.put("modelAccuracy", Math.round(detector.getAccuracy() * 100) / 100.0);
        out.put("recentTraffic", simulator.getRecent());
        return out;
    }

    @GetMapping("/alerts")
    public List<Alert> alerts(@RequestParam(required = false) String severity,
                              @RequestParam(defaultValue = "25") int limit) {
        return alerts.recent(severity, Math.min(limit, 200));
    }

    @PutMapping("/alerts/{id}/status")
    public Alert status(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return alerts.updateStatus(id, body.getOrDefault("status", "OPEN"));
    }

    @PostMapping("/chat")
    public Map<String, String> chat(@RequestBody Map<String, String> body) {
        String q = body.getOrDefault("message", "").trim();
        if (q.isEmpty()) return Map.of("reply", "Please type a question.");
        return Map.of("reply", chatbot.ask(q));
    }

    @PostMapping("/simulate/{type}")
    public Map<String, Object> simulate(@PathVariable String type) {
        Prediction p = simulator.inject(type);
        return Map.of("detectedAs", p.label(), "confidence", p.confidence());
    }

    @GetMapping("/users")
    public List<Map<String, String>> users() {
        List<Map<String, String>> out = new ArrayList<>();
        users.findAll().forEach(u -> out.add(Map.of("username", u.getUsername(), "role", u.getRole())));
        return out;
    }

    @GetMapping("/model/tree")
    public Map<String, String> tree() {
        return Map.of("tree", detector.getTreeText());
    }
}
