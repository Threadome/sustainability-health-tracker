package com.threadome.tracker.scan;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

/** THREAD-19: a scored item the user saved (schema in V3__create_scans_table.sql). */
@Entity
@Table(name = "scans")
public class Scan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "scan_materials", joinColumns = @JoinColumn(name = "scan_id"))
    @OrderColumn(name = "position")
    private List<ScanMaterial> materials = new ArrayList<>();

    @Column(name = "sustainability_score", nullable = false)
    private int sustainabilityScore;

    @Column(name = "health_score", nullable = false)
    private int healthScore;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Scan() {} // required by JPA

    public Scan(List<ScanMaterial> materials, int sustainabilityScore, int healthScore) {
        this(materials, sustainabilityScore, healthScore, Instant.now());
    }

    // Package-private so tests can save scans with known timestamps (THREAD-20 ordering)
    Scan(List<ScanMaterial> materials, int sustainabilityScore, int healthScore, Instant createdAt) {
        this.materials = new ArrayList<>(materials);
        this.sustainabilityScore = sustainabilityScore;
        this.healthScore = healthScore;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public List<ScanMaterial> getMaterials() { return materials; }
    public int getSustainabilityScore() { return sustainabilityScore; }
    public int getHealthScore() { return healthScore; }
    public Instant getCreatedAt() { return createdAt; }
}
