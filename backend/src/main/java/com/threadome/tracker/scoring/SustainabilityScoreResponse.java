package com.threadome.tracker.scoring;

import java.util.List;

/** Body of POST /api/scores/sustainability. Score is 0-100 (see docs/scoring-rubric.md). */
public record SustainabilityScoreResponse(int sustainabilityScore, List<ScoreBreakdown> breakdown) {
}