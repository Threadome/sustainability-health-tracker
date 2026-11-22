package com.threadome.tracker.scan;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

/** THREAD-19: a saved scan. Table created by V3__create_scans_tables.sql. */
@Entity
@Table(name = "scans")
public class Scan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sustainability_score", nullable = false)
    private int sustainabilityScore;

    @Column(name = "health_score", nullable = false)
    private int healthScore;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    // Saved and deleted together with the scan (THREAD-21), in the order the user entered them
    @OneToMany(mappedBy = "scan", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder")
    private List<ScanMaterial> materials = new ArrayList<>();

    protected Scan() {} // required by JPA

    public Scan(int sustainabilityScore, int healthScore) {
        this.sustainabilityScore = sustainabilityScore;
        this.healthScore = healthScore;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    /** Adds the next material, keeping the order it was entered in. */
    public void addMaterial(ScanMaterial material) {
        material.attachTo(this, materials.size());
        materials.add(material);
    }

    public Long getId() { return id; }
    public int getSustainabilityScore() { return sustainabilityScore; }
    public int getHealthScore() { return healthScore; }
    public Instant getCreatedAt() { return createdAt; }
    public List<ScanMaterial> getMaterials() { return List.copyOf(materials); }
}
