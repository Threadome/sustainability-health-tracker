package com.threadome.tracker.scan;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.threadome.tracker.items.MaterialEntry;
import com.threadome.tracker.scoring.HealthScoreService;
import com.threadome.tracker.scoring.ItemScoresResponse;
import com.threadome.tracker.scoring.SustainabilityScoreService;

/** THREAD-19: scores an item and saves it as a scan. */
@Service
public class ScanService {

    private final SustainabilityScoreService sustainabilityScoreService;
    private final HealthScoreService healthScoreService;
    private final ScanRepository repository;

    public ScanService(SustainabilityScoreService sustainabilityScoreService,
                       HealthScoreService healthScoreService,
                       ScanRepository repository) {
        this.sustainabilityScoreService = sustainabilityScoreService;
        this.healthScoreService = healthScoreService;
        this.repository = repository;
    }

    /**
     * The scores are always worked out again here from the materials, never taken from the
     * client. Percentages that don't total 100% throw IllegalArgumentException (-> 400).
     */
    @Transactional
    public ScanResponse save(List<MaterialEntry> materials) {
        var scores = ItemScoresResponse.from(
                sustainabilityScoreService.calculate(materials),
                healthScoreService.calculate(materials));

        Scan scan = new Scan(scores.sustainabilityScore(), scores.healthScore());
        scores.breakdown().forEach(row -> scan.addMaterial(ScanMaterial.from(row)));

        return ScanResponse.from(repository.save(scan));
    }
}
