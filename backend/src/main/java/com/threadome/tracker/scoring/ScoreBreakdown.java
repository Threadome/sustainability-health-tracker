package com.threadome.tracker.scoring;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * One material's part of a weighted score (sustainability or health).
 * known = false means the material was not in the materials table and the
 * "Other / Unknown" score was used instead.
 * reason (THREAD-17) is the stored reason text from the materials table, only set when
 * materialScore is below WeightedScoreCalculator.REASON_THRESHOLD. It is left out of the
 * JSON when null.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ScoreBreakdown(String material, double percentage, int materialScore,
                             double contribution, boolean known, String reason) {
}