package com.threadome.tracker.scoring;

import java.util.List;

/**
 * Body of POST /api/scores: both scores in one response (THREAD-16), e.g.
 * { "sustainabilityScore": 59, "healthScore": 60, ... }.
 * The breakdowns are kept so THREAD-17 (written breakdown) can use them.
 */
public record ItemScoresResponse(int sustainabilityScore, int healthScore,
                                 List<ScoreBreakdown> sustainabilityBreakdown,
                                 List<ScoreBreakdown> healthBreakdown) {
}