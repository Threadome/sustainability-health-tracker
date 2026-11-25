package com.threadome.tracker.scan;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.threadome.tracker.common.NotFoundException;
import com.threadome.tracker.items.MaterialEntry;
import com.threadome.tracker.scoring.HealthScoreService;
import com.threadome.tracker.scoring.SustainabilityScoreService;

/**
 * THREAD-19: scores an item and saves it. The scores are recalculated on the server so a
 * saved scan always matches the rubric, whatever the client sends. Invalid materials
 * (e.g. not totalling 100%) are rejected by the scoring services with a 400.
 */
@Service
public class ScanService {

    private final SustainabilityScoreService sustainabilityScoreService;
    private final HealthScoreService healthScoreService;
    private final ScanRepository scanRepository;

    public ScanService(SustainabilityScoreService sustainabilityScoreService,
                       HealthScoreService healthScoreService,
                       ScanRepository scanRepository) {
        this.sustainabilityScoreService = sustainabilityScoreService;
        this.healthScoreService = healthScoreService;
        this.scanRepository = scanRepository;
    }

    @Transactional
    public Scan save(List<MaterialEntry> materials) {
        int sustainability = sustainabilityScoreService.calculate(materials).sustainabilityScore();
        int health = healthScoreService.calculate(materials).healthScore();
        var rows = materials.stream()
                .map(m -> new ScanMaterial(m.material().trim(), m.percentage()))
                .toList();
        return scanRepository.save(new Scan(rows, sustainability, health));
    }

    /** THREAD-20: all saved scans, newest first. */
    @Transactional(readOnly = true)
    public List<Scan> findAll() {
        return scanRepository.findAllByOrderByCreatedAtDescIdDesc();
    }

    /** THREAD-20: one saved scan, or 404. */
    @Transactional(readOnly = true)
    public Scan findById(long id) {
        return scanRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Scan " + id + " not found"));
    }

    /** THREAD-21: removes a saved scan (its scan_materials rows go with it), or 404. */
    @Transactional
    public void delete(long id) {
        scanRepository.delete(findById(id));
    }
}
