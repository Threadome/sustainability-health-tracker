package com.threadome.tracker.scan;

import com.threadome.tracker.scoring.MaterialBreakdown;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * THREAD-19: one material in a saved scan, with the scores and reasons it had when saved.
 * Contributions are not stored: they are always score * percentage / 100.
 */
@Entity
@Table(name = "scan_materials")
public class ScanMaterial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scan_id", nullable = false)
    private Scan scan;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(nullable = false, length = 100)
    private String material;

    @Column(nullable = false)
    private double percentage;

    @Column(nullable = false)
    private boolean known;

    @Column(name = "sustainability_score", nullable = false)
    private int sustainabilityScore;

    @Column(name = "health_score", nullable = false)
    private int healthScore;

    @Column(name = "sustainability_reason", length = 500)
    private String sustainabilityReason;

    @Column(name = "health_reason", length = 500)
    private String healthReason;

    protected ScanMaterial() {} // required by JPA

    /** Copies one row of the POST /api/scores breakdown. */
    public static ScanMaterial from(MaterialBreakdown row) {
        ScanMaterial m = new ScanMaterial();
        m.material = row.material();
        m.percentage = row.percentage();
        m.known = row.known();
        m.sustainabilityScore = row.sustainabilityScore();
        m.healthScore = row.healthScore();
        m.sustainabilityReason = row.sustainabilityReason();
        m.healthReason = row.healthReason();
        return m;
    }

    /** The same row shape as POST /api/scores, so the frontend can reuse its components. */
    public MaterialBreakdown toBreakdown() {
        return new MaterialBreakdown(material, percentage, known,
                sustainabilityScore, sustainabilityScore * percentage / 100.0,
                sustainabilityReason,
                healthScore, healthScore * percentage / 100.0, healthReason);
    }

    void attachTo(Scan scan, int sortOrder) {
        this.scan = scan;
        this.sortOrder = sortOrder;
    }

    public Long getId() { return id; }
    public int getSortOrder() { return sortOrder; }
    public String getMaterial() { return material; }
    public double getPercentage() { return percentage; }
}
