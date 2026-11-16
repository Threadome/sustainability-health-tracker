package com.threadome.tracker.scoring;

import java.util.List;

/** Body of POST /api/scores/sustainability. Score is 0-100 (see docs/scoring-rubric.md). */
public record SustainabilityScoreResponse(int sustainabilityScore, List<Breakdown> breakdown) {

    /**
     * One material's part of the score. known = false means the material was not in the
     * materials table and the "Other / Unknown" score was used instead.
     */
    public record Breakdown(String material, double percentage, int materialScore,
                            double contribution, boolean known) {
    }
}