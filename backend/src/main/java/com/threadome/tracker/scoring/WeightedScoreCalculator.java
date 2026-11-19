package com.threadome.tracker.scoring;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.ToIntFunction;

import org.springframework.stereotype.Component;

import com.threadome.tracker.items.MaterialEntry;
import com.threadome.tracker.material.Material;
import com.threadome.tracker.material.MaterialRepository;

/**
 * Shared weighted-average logic for THREAD-15 (sustainability) and THREAD-16 (health).
 * score = round( sum(materialScore * percentage / 100) ), rounding only at the end
 * (docs/scoring-rubric.md, example C). The caller picks which columns of the
 * materials table to use, e.g. Material::getHealthScore with Material::getHealthReason.
 *
 * THREAD-17: a material scoring below REASON_THRESHOLD gets its stored reason text in the
 * breakdown, so the user can see why it pulled the score down. Materials at or above the
 * threshold get no reason, so the explanation stays focused on what lowered the score.
 */
@Component
public class WeightedScoreCalculator {

    /** Name of the fallback row seeded in V2__seed_materials.sql (rubric rule 5.1). */
    static final String UNKNOWN_MATERIAL_NAME = "Other / Unknown";
    /** Used only if the fallback row is missing from the table. */
    static final int UNKNOWN_MATERIAL_SCORE = 50;
    /**
     * THREAD-17: scores below this get a reason. The ticket says "below 5" on a 0-10 scale,
     * which is 50 on our 0-100 scale (the bottom of the "Fair" band is 40, the middle is 50).
     */
    public static final int REASON_THRESHOLD = 50;

    private static final double EXPECTED_TOTAL = 100.0;
    private static final double TOLERANCE = 0.01; // floating point rounding

    private final MaterialRepository repository;

    public WeightedScoreCalculator(MaterialRepository repository) {
        this.repository = repository;
    }

    /** The final rounded score plus each material's part of it. */
    public record Result(int score, List<ScoreBreakdown> breakdown) {
    }

    public Result calculate(List<MaterialEntry> materials, ToIntFunction<Material> scoreOf,
                            Function<Material, String> reasonOf) {
        double total = materials.stream().mapToDouble(MaterialEntry::percentage).sum();
        if (Math.abs(total - EXPECTED_TOTAL) > TOLERANCE) {
            // Caught by ApiExceptionHandler.handleIllegalArgument -> 400
            throw new IllegalArgumentException(
                    "Material percentages must total 100%. Current total: " + total + "%");
        }

        Optional<Material> fallback = repository.findByNameIgnoreCase(UNKNOWN_MATERIAL_NAME);

        List<ScoreBreakdown> breakdown = materials.stream()
                .map(entry -> scoreOne(entry, scoreOf, reasonOf, fallback))
                .toList();

        double exact = breakdown.stream().mapToDouble(ScoreBreakdown::contribution).sum();

        return new Result((int) Math.round(exact), breakdown);
    }

    private ScoreBreakdown scoreOne(MaterialEntry entry, ToIntFunction<Material> scoreOf,
                                    Function<Material, String> reasonOf,
                                    Optional<Material> fallback) {
        String name = entry.material().trim();
        Optional<Material> match = repository.findByNameIgnoreCase(name);
        boolean known = match.isPresent();
        // Unknown material -> neutral fallback, never a crash
        Optional<Material> used = known ? match : fallback;

        int materialScore = used.map(scoreOf::applyAsInt).orElse(UNKNOWN_MATERIAL_SCORE);
        String reason = materialScore < REASON_THRESHOLD ? used.map(reasonOf).orElse(null) : null;
        double contribution = materialScore * entry.percentage() / 100.0;

        return new ScoreBreakdown(name, entry.percentage(), materialScore, contribution, known,
                reason);
    }
}