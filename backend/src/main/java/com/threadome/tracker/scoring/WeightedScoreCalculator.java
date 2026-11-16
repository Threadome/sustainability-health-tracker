package com.threadome.tracker.scoring;

import java.util.List;
import java.util.function.ToIntFunction;

import org.springframework.stereotype.Component;

import com.threadome.tracker.items.MaterialEntry;
import com.threadome.tracker.material.Material;
import com.threadome.tracker.material.MaterialRepository;

/**
 * Shared weighted-average logic for THREAD-15 (sustainability) and THREAD-16 (health).
 * score = round( sum(materialScore * percentage / 100) ), rounding only at the end
 * (docs/scoring-rubric.md, example C). The caller picks which column of the
 * materials table to use, e.g. Material::getSustainabilityScore or Material::getHealthScore.
 */
@Component
public class WeightedScoreCalculator {

    /** Name of the fallback row seeded in V2__seed_materials.sql (rubric rule 5.1). */
    static final String UNKNOWN_MATERIAL_NAME = "Other / Unknown";
    /** Used only if the fallback row is missing from the table. */
    static final int UNKNOWN_MATERIAL_SCORE = 50;

    private static final double EXPECTED_TOTAL = 100.0;
    private static final double TOLERANCE = 0.01; // floating point rounding

    private final MaterialRepository repository;

    public WeightedScoreCalculator(MaterialRepository repository) {
        this.repository = repository;
    }

    /** The final rounded score plus each material's part of it. */
    public record Result(int score, List<ScoreBreakdown> breakdown) {
    }

    public Result calculate(List<MaterialEntry> materials, ToIntFunction<Material> scoreOf) {
        double total = materials.stream().mapToDouble(MaterialEntry::percentage).sum();
        if (Math.abs(total - EXPECTED_TOTAL) > TOLERANCE) {
            // Caught by ApiExceptionHandler.handleIllegalArgument -> 400
            throw new IllegalArgumentException(
                    "Material percentages must total 100%. Current total: " + total + "%");
        }

        int unknownScore = repository.findByNameIgnoreCase(UNKNOWN_MATERIAL_NAME)
                .map(scoreOf::applyAsInt)
                .orElse(UNKNOWN_MATERIAL_SCORE);

        List<ScoreBreakdown> breakdown = materials.stream()
                .map(entry -> scoreOne(entry, scoreOf, unknownScore))
                .toList();

        double exact = breakdown.stream().mapToDouble(ScoreBreakdown::contribution).sum();

        return new Result((int) Math.round(exact), breakdown);
    }

    private ScoreBreakdown scoreOne(MaterialEntry entry, ToIntFunction<Material> scoreOf,
                                    int unknownScore) {
        String name = entry.material().trim();
        // Unknown material -> neutral fallback, never a crash
        int materialScore = repository.findByNameIgnoreCase(name)
                .map(scoreOf::applyAsInt)
                .orElse(-1);
        boolean known = materialScore >= 0;
        if (!known) {
            materialScore = unknownScore;
        }
        double contribution = materialScore * entry.percentage() / 100.0;
        return new ScoreBreakdown(name, entry.percentage(), materialScore, contribution, known);
    }
}
