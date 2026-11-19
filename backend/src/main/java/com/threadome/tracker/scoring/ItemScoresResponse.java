package com.threadome.tracker.scoring;

import java.util.List;
import java.util.stream.IntStream;

/**
 * Body of POST /api/scores: both scores and the written breakdown in one response
 * (THREAD-16, THREAD-17), e.g.
 * { "sustainabilityScore": 65, "healthScore": 66, "breakdown": [ ...one row per material... ] }
 */
public record ItemScoresResponse(int sustainabilityScore, int healthScore,
                                 List<MaterialBreakdown> breakdown) {

    /** Both breakdowns list the materials in the same order as the request. */
    public static ItemScoresResponse from(SustainabilityScoreResponse sustainability,
                                          HealthScoreResponse health) {
        var s = sustainability.breakdown();
        var h = health.breakdown();
        List<MaterialBreakdown> rows = IntStream.range(0, s.size())
                .mapToObj(i -> MaterialBreakdown.of(s.get(i), h.get(i)))
                .toList();
        return new ItemScoresResponse(sustainability.sustainabilityScore(), health.healthScore(),
                rows);
    }
}