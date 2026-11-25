package com.threadome.tracker.scan;

import java.time.Instant;
import java.util.List;

import com.threadome.tracker.items.MaterialEntry;

/**
 * Body returned for a saved scan, e.g.
 * { "id": 1, "materials": [ { "material": "Cotton", "percentage": 90.0 }, ... ],
 *   "sustainabilityScore": 65, "healthScore": 66, "createdAt": "2026-11-24T10:15:30Z" }
 */
public record ScanResponse(Long id, List<MaterialEntry> materials, int sustainabilityScore,
                           int healthScore, Instant createdAt) {

    public static ScanResponse from(Scan scan) {
        var materials = scan.getMaterials().stream()
                .map(m -> new MaterialEntry(m.getMaterial(), m.getPercentage()))
                .toList();
        return new ScanResponse(scan.getId(), materials, scan.getSustainabilityScore(),
                scan.getHealthScore(), scan.getCreatedAt());
    }
}
