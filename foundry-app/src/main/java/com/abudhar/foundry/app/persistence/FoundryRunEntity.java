package com.abudhar.foundry.app.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "foundry_runs")
public class FoundryRunEntity {
    @Id
    private UUID id;

    @Column(name = "request_hash", nullable = false, unique = true, length = 64)
    private String requestHash;

    @Column(name = "title", nullable = false, length = 160)
    private String title;

    @Column(name = "domain_name", nullable = false, length = 80)
    private String domainName;

    @Column(name = "decision", nullable = false, length = 40)
    private String decision;

    @Column(name = "risk_score", nullable = false)
    private int riskScore;

    @Column(name = "blocked", nullable = false)
    private boolean blocked;

    @Column(name = "targets_csv", nullable = false, length = 200)
    private String targetsCsv;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected FoundryRunEntity() {}

    public FoundryRunEntity(String hash, String title, String domain, String decision, int riskScore, boolean blocked, String targetsCsv) {
        this.id = UUID.randomUUID();
        this.requestHash = hash;
        this.title = title;
        this.domainName = domain;
        this.decision = decision;
        this.riskScore = riskScore;
        this.blocked = blocked;
        this.targetsCsv = targetsCsv;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getRequestHash() { return requestHash; }
    public String getTitle() { return title; }
    public String getDomainName() { return domainName; }
    public String getDecision() { return decision; }
    public int getRiskScore() { return riskScore; }
    public boolean isBlocked() { return blocked; }
    public String getTargetsCsv() { return targetsCsv; }
    public Instant getCreatedAt() { return createdAt; }
}
