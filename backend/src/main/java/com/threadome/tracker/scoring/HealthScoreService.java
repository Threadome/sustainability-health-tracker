package com.threadome.tracker.scoring;

import java.util.List;

import org.springframework.stereotype.Service;

import com.threadome.tracker.items.MaterialEntry;
import com.threadome.tracker.material.Material;

/** THREAD-16: weighted-average health score for an item (same logic as THREAD-15, health columns). */
@Service
public class HealthScoreService {

    private final WeightedScoreCalculator calculator;

    public HealthScoreService(WeightedScoreCalculator calculator) {
        this.calculator = calculator;
    }

    public HealthScoreResponse calculate(List<MaterialEntry> materials) {
        var result = calculator.calculate(materials, Material::getHealthScore,
                Material::getHealthReason);
        return new HealthScoreResponse(result.score(), result.breakdown());
    }
}