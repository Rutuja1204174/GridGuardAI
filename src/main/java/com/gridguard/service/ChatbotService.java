package com.gridguard.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gridguard.model.Alert;
import com.gridguard.repository.AlertRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AI security assistant. Grounds an LLM (Claude API via java.net.http.HttpClient) in live MySQL alert data.
 * If no API key is configured, falls back to a rule-based assistant so the project still works offline.
 */
@Service
public class ChatbotService {
    private static final Logger log = LoggerFactory.getLogger(ChatbotService.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final Map<String, String> MITIGATION = Map.of(
        "DOS", "Rate-limit and filter traffic at the gateway, enable SYN-flood protection, isolate the affected node, "
             + "switch to a redundant communication path, and notify the upstream provider if the attack is volumetric.",
        "FDI", "Cross-validate readings with neighbouring sensors (state estimation), enable message authentication "
             + "(MAC/digital signatures) on SCADA traffic, quarantine the compromised meter/RTU, and fall back to trusted measurements.",
        "UNAUTHORIZED", "Lock the targeted account, enforce MFA and account-lockout thresholds, block the source IP, "
             + "rotate credentials, and review access logs for lateral movement."
    );

    private final AlertRepository repo;
    private final AlertService alertService;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    @Value("${chatbot.api-key:}") private String apiKey;
    @Value("${chatbot.model}") private String model;
    @Value("${chatbot.api-url}") private String apiUrl;

    public ChatbotService(AlertRepository repo, AlertService alertService) {
        this.repo = repo; this.alertService = alertService;
    }

    public String ask(String question) {
        if (apiKey == null || apiKey.isBlank()) return fallback(question);
        try {
            return askLlm(question);
        } catch (Exception e) {
            log.warn("LLM call failed, using fallback: {}", e.getMessage());
            return fallback(question) + "\n\n(LLM unavailable, answered by built-in assistant.)";
        }
    }

    private String askLlm(String question) throws Exception {
        String system = "You are GridGuard Assistant, a cybersecurity analyst helper for a smart grid monitoring system. "
            + "Attack classes: DOS (traffic flooding), FDI (false data injection into sensor readings), "
            + "UNAUTHORIZED (brute force / illegal access). Answer concisely using the live data below. "
            + "If the data does not contain the answer, say so.\n\nLIVE DATA:\n" + buildContext();

        var body = MAPPER.createObjectNode();
        body.put("model", model);
        body.put("max_tokens", 600);
        body.put("system", system);
        var msgs = body.putArray("messages");
        var m = msgs.addObject();
        m.put("role", "user");
        m.put("content", question);

        HttpRequest req = HttpRequest.newBuilder(URI.create(apiUrl))
            .timeout(Duration.ofSeconds(40))
            .header("content-type", "application/json")
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .POST(HttpRequest.BodyPublishers.ofString(MAPPER.writeValueAsString(body)))
            .build();

        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) throw new RuntimeException("HTTP " + res.statusCode() + ": " + res.body());
        JsonNode root = MAPPER.readTree(res.body());
        return root.path("content").path(0).path("text").asText("No response.");
    }

    private String buildContext() {
        StringBuilder sb = new StringBuilder("Alert counts by type: ");
        for (Object[] row : repo.countByType()) sb.append(row[0]).append('=').append(row[1]).append("  ");
        sb.append("\nMost recent alerts (newest first):\n");
        for (Alert a : alertService.recent(null, 20)) {
            sb.append(String.format("- #%d node=%d type=%s severity=%s status=%s conf=%.2f time=%s | %s%n",
                a.getId(), a.getNodeId(), a.getAttackType(), a.getSeverity(), a.getStatus(),
                a.getConfidence(), a.getCreatedAt(), a.getDetails()));
        }
        return sb.toString();
    }

    // ---------- Offline rule-based assistant ----------
    private String fallback(String q) {
        String s = q.toLowerCase();

        Matcher m = Pattern.compile("node\\s*#?(\\d+)").matcher(s);
        if (m.find()) {
            int node = Integer.parseInt(m.group(1));
            List<Alert> list = alertService.forNode(node);
            if (list.isEmpty()) return "Node " + node + " has no alerts on record.";
            StringBuilder sb = new StringBuilder("Node " + node + " was flagged " + list.size() + " time(s). Latest:\n");
            for (Alert a : list.subList(0, Math.min(3, list.size())))
                sb.append(String.format("• %s (%s, confidence %.0f%%) - %s%n", a.getAttackType(), a.getSeverity(), a.getConfidence() * 100, a.getDetails()));
            sb.append("The decision tree flagged it because these feature values match the ")
              .append(list.get(0).getAttackType()).append(" pattern learned in training.");
            return sb.toString();
        }

        for (String type : MITIGATION.keySet()) {
            String alias = type.equals("FDI") ? "false data" : type.equals("DOS") ? "denial" : "unauthorized";
            if (s.contains(type.toLowerCase()) || s.contains(alias))
                return "Mitigation for " + type + ": " + MITIGATION.get(type);
        }
        if (s.contains("mitigat") || s.contains("prevent") || s.contains("respond")) {
            StringBuilder sb = new StringBuilder("General mitigation guidance:\n");
            MITIGATION.forEach((k, v) -> sb.append("• ").append(k).append(": ").append(v).append("\n"));
            return sb.toString();
        }

        if (s.contains("critical") || s.contains("high") || s.contains("severe")) {
            String sev = s.contains("critical") ? "CRITICAL" : "HIGH";
            List<Alert> list = alertService.recent(sev, 5);
            if (list.isEmpty()) return "No " + sev + " severity alerts found.";
            StringBuilder sb = new StringBuilder("Latest " + sev + " alerts:\n");
            for (Alert a : list)
                sb.append(String.format("• #%d node %d - %s at %s [%s]%n", a.getId(), a.getNodeId(), a.getAttackType(), a.getCreatedAt().toLocalTime().withNano(0), a.getStatus()));
            return sb.toString();
        }

        if (s.contains("how many") || s.contains("count") || s.contains("summary") || s.contains("stats")) {
            StringBuilder sb = new StringBuilder("Alert summary: ");
            for (Object[] row : repo.countByType()) sb.append(row[0]).append("=").append(row[1]).append("  ");
            return sb.toString();
        }

        return "I can help with: alerts by severity (\"show critical alerts\"), why a node was flagged (\"why was node 14 flagged?\"), "
             + "alert counts (\"give me a summary\"), and mitigation advice (\"how to mitigate false data injection?\"). "
             + "Set ANTHROPIC_API_KEY to enable full natural-language answers.";
    }
}
