package com.threadome.tracker.scoring;

import java.util.List;

/** Body of POST /api/scores/health. Score is 0-100 (see docs/scoring-rubric.md). */
public record HealthScoreResponse(int healthScore, List<ScoreBreakdown> breakdown) {
}