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
 *
 * THREAD-27: every method takes the logged-in user's id. Scans are saved to that user, and
 * a user can only list, open or delete their own. Someone else's scan is treated exactly like
 * a scan that doesn't exist (404), so the API never shows another user's data, or even that it exists.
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
    public Scan save(long userId, List<MaterialEntry> materials) {
        int sustainability = sustainabilityScoreService.calculate(materials).sustainabilityScore();
        int health = healthScoreService.calculate(materials).healthScore();
        var rows = materials.stream()
                .map(m -> new ScanMaterial(m.material().trim(), m.percentage()))
                .toList();
        return scanRepository.save(new Scan(userId, rows, sustainability, health));
    }

    /** THREAD-20: this user's saved scans, newest first. */
    @Transactional(readOnly = true)
    public List<Scan> findAllForUser(long userId) {
        return scanRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId);
    }

    /** THREAD-20: one of this user's saved scans, or 404 (also when it belongs to someone else). */
    @Transactional(readOnly = true)
    public Scan findForUser(long id, long userId) {
        return scanRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Scan " + id + " not found"));
    }

    /** THREAD-21: removes one of this user's scans (its scan_materials rows go with it), or 404. */
    @Transactional
    public void delete(long id, long userId) {
        scanRepository.delete(findForUser(id, userId));
    }
}