package com.threadome.tracker.scan;

import java.time.Instant;
import java.util.List;

import com.threadome.tracker.scoring.MaterialBreakdown;

/**
 * THREAD-19: a saved scan. Same fields as POST /api/scores plus id and createdAt, e.g.
 * { "id": 1, "createdAt": "2026-11-22T20:15:00Z",
 *   "sustainabilityScore": 65, "healthScore": 66, "breakdown": [ ...one row per material... ] }
 * THREAD-20 (history) can return a list of these.
 */
public record ScanResponse(Long id, Instant createdAt, int sustainabilityScore, int healthScore,
                           List<MaterialBreakdown> breakdown) {

    public static ScanResponse from(Scan scan) {
        return new ScanResponse(scan.getId(), scan.getCreatedAt(), scan.getSustainabilityScore(),
                scan.getHealthScore(),
                scan.getMaterials().stream().map(ScanMaterial::toBreakdown).toList());
    }
}
