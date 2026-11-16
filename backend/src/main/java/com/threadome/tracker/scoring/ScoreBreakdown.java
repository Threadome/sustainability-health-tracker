package com.threadome.tracker.scoring;

/**
 * One material's part of a weighted score (sustainability or health).
 * known = false means the material was not in the materials table and the
 * "Other / Unknown" score was used instead.
 */
public record ScoreBreakdown(String material, double percentage, int materialScore,
                             double contribution, boolean known) {
}