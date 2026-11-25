package com.threadome.tracker.scan;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** One row of scan_materials: a material and its percentage, as the user entered it. */
@Embeddable
public class ScanMaterial {

    @Column(nullable = false, length = 100)
    private String material;

    @Column(nullable = false)
    private double percentage;

    protected ScanMaterial() {} // required by JPA

    public ScanMaterial(String material, double percentage) {
        this.material = material;
        this.percentage = percentage;
    }

    public String getMaterial() { return material; }
    public double getPercentage() { return percentage; }
}
