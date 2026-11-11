package com.threadome.tracker.material;

/** One row of GET /api/materials. Scores are 0-100 (see docs/scoring-rubric.md). */
public record MaterialResponse(Long id, String name, int sustainabilityScore, int healthScore) {

    public static MaterialResponse from(Material material) {
        return new MaterialResponse(
                material.getId(),
                material.getName(),
                material.getSustainabilityScore(),
                material.getHealthScore());
    }
}