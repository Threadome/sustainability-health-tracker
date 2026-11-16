package com.threadome.tracker.scoring;

import java.util.List;

import org.springframework.stereotype.Service;

import com.threadome.tracker.items.MaterialEntry;
import com.threadome.tracker.material.Material;
import com.threadome.tracker.material.MaterialRepository;

/**
 * THREAD-15: weighted-average sustainability score for an item.
 * score = round( sum(material.sustainabilityScore * percentage / 100) ), rounding only at the end
 * (docs/scoring-rubric.md, example C).
 */
@Service
public class SustainabilityScoreService {

    /** Name of the fallback row seeded in V2__seed_materials.sql (rubric rule 5.1). */
    static final String UNKNOWN_MATERIAL_NAME = "Other / Unknown";
    /** Used only if the fallback row is missing from the table. */
    static final int UNKNOWN_MATERIAL_SCORE = 50;

    private static final double EXPECTED_TOTAL = 100.0;
    private static final double TOLERANCE = 0.01; // floating point rounding

    private final MaterialRepository repository;

    public SustainabilityScoreService(MaterialRepository repository) {
        this.repository = repository;
    }

    public SustainabilityScoreResponse calculate(List<MaterialEntry> materials) {
        double total = materials.stream().mapToDouble(MaterialEntry::percentage).sum();
        if (Math.abs(total - EXPECTED_TOTAL) > TOLERANCE) {
            // Caught by ApiExceptionHandler.handleIllegalArgument -> 400
            throw new IllegalArgumentException(
                    "Material percentages must total 100%. Current total: " + total + "%");
        }

        List<SustainabilityScoreResponse.Breakdown> breakdown = materials.stream()
                .map(this::scoreOne)
                .toList();

        double exact = breakdown.stream()
                .mapToDouble(SustainabilityScoreResponse.Breakdown::contribution)
                .sum();

        return new SustainabilityScoreResponse((int) Math.round(exact), breakdown);
    }

    private SustainabilityScoreResponse.Breakdown scoreOne(MaterialEntry entry) {
        String name = entry.material().trim();
        // Unknown material -> neutral fallback, never a crash
        int materialScore = repository.findByNameIgnoreCase(name)
                .map(Material::getSustainabilityScore)
                .orElse(-1);
        boolean known = materialScore >= 0;
        if (!known) {
            materialScore = unknownScore();
        }
        double contribution = materialScore * entry.percentage() / 100.0;
        return new SustainabilityScoreResponse.Breakdown(
                name, entry.percentage(), materialScore, contribution, known);
    }

    private int unknownScore() {
        return repository.findByNameIgnoreCase(UNKNOWN_MATERIAL_NAME)
                .map(Material::getSustainabilityScore)
                .orElse(UNKNOWN_MATERIAL_SCORE);
    }
}