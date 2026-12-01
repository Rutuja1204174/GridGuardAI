package com.gridguard.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "alerts")
public class Alert {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private int nodeId;
    @Column(length = 30)
    private String attackType;   // DOS, FDI, UNAUTHORIZED
    @Column(length = 15)
    private String severity;     // LOW, MEDIUM, HIGH, CRITICAL
    private double confidence;
    @Column(length = 20)
    private String status = "OPEN"; // OPEN, INVESTIGATING, RESOLVED
    @Column(length = 500)
    private String details;
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public int getNodeId() { return nodeId; }
    public void setNodeId(int n) { this.nodeId = n; }
    public String getAttackType() { return attackType; }
    public void setAttackType(String a) { this.attackType = a; }
    public String getSeverity() { return severity; }
    public void setSeverity(String s) { this.severity = s; }
    public double getConfidence() { return confidence; }
    public void setConfidence(double c) { this.confidence = c; }
    public String getStatus() { return status; }
    public void setStatus(String s) { this.status = s; }
    public String getDetails() { return details; }
    public void setDetails(String d) { this.details = d; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime t) { this.createdAt = t; }
}
