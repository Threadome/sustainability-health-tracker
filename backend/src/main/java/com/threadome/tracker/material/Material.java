package com.threadome.tracker.material;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// Read-only reference data: rows come from the Flyway migrations in db/migration
@Entity
@Table(name = "materials")
public class Material {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "sustainability_score", nullable = false)
    private int sustainabilityScore;

    @Column(name = "health_score", nullable = false)
    private int healthScore;

    @Column(name = "sustainability_reason", nullable = false, length = 500)
    private String sustainabilityReason;

    @Column(name = "health_reason", nullable = false, length = 500)
    private String healthReason;

    protected Material() {} // required by JPA

    public Long getId() { return id; }
    public String getName() { return name; }
    public int getSustainabilityScore() { return sustainabilityScore; }
    public int getHealthScore() { return healthScore; }
    public String getSustainabilityReason() { return sustainabilityReason; }
    public String getHealthReason() { return healthReason; }
}
