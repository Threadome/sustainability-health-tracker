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

/**
 * THREAD-19: a scored item the user saved (schema in V3__create_scans_table.sql).
 * THREAD-27: userId is the account that saved it (V5__add_user_id_to_scans.sql).
 */
@Entity
@Table(name = "scans")
public class Scan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // THREAD-27: the owner. Only this user can list, open or delete the scan.
    @Column(name = "user_id")
    private Long userId;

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

    public Scan(Long userId, List<ScanMaterial> materials, int sustainabilityScore, int healthScore) {
        this(userId, materials, sustainabilityScore, healthScore, Instant.now());
    }

    // Package-private so tests can save scans with known timestamps (THREAD-20 ordering)
    Scan(Long userId, List<ScanMaterial> materials, int sustainabilityScore, int healthScore, Instant createdAt) {
        this.userId = userId;
        this.materials = new ArrayList<>(materials);
        this.sustainabilityScore = sustainabilityScore;
        this.healthScore = healthScore;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public List<ScanMaterial> getMaterials() { return materials; }
    public int getSustainabilityScore() { return sustainabilityScore; }
    public int getHealthScore() { return healthScore; }
    public Instant getCreatedAt() { return createdAt; }
}