package com.threadome.tracker.scoring;

import java.util.List;

import org.springframework.stereotype.Service;

import com.threadome.tracker.items.MaterialEntry;
import com.threadome.tracker.material.Material;

/** THREAD-15: weighted-average sustainability score for an item (logic in WeightedScoreCalculator). */
@Service
public class SustainabilityScoreService {

    private final WeightedScoreCalculator calculator;

    public SustainabilityScoreService(WeightedScoreCalculator calculator) {
        this.calculator = calculator;
    }

    public SustainabilityScoreResponse calculate(List<MaterialEntry> materials) {
        var result = calculator.calculate(materials, Material::getSustainabilityScore,
                Material::getSustainabilityReason);
        return new SustainabilityScoreResponse(result.score(), result.breakdown());
    }
}