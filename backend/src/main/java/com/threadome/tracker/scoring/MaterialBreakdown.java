package com.threadome.tracker.scoring;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * THREAD-17: one material's part of both scores, e.g.
 * { "material": "Elastane", "percentage": 10, "known": true,
 *   "sustainabilityScore": 20, "sustainabilityContribution": 2.0,
 *   "sustainabilityReason": "Made from oil, hard to recycle, ...",
 *   "healthScore": 25, "healthContribution": 2.5,
 *   "healthReason": "Traps heat and sweat, ..." }
 * A reason is only present when that score is below WeightedScoreCalculator.REASON_THRESHOLD.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MaterialBreakdown(String material, double percentage, boolean known,
                                int sustainabilityScore, double sustainabilityContribution,
                                String sustainabilityReason,
                                int healthScore, double healthContribution,
                                String healthReason) {

    /** Joins the same material's sustainability row and health row into one. */
    public static MaterialBreakdown of(ScoreBreakdown sustainability, ScoreBreakdown health) {
        return new MaterialBreakdown(sustainability.material(), sustainability.percentage(),
                sustainability.known(),
                sustainability.materialScore(), sustainability.contribution(),
                sustainability.reason(),
                health.materialScore(), health.contribution(), health.reason());
    }
}