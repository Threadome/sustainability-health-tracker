package com.threadome.tracker.scoring;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.threadome.tracker.items.ItemRequest;

import jakarta.validation.Valid;

// All endpoints take the same body as POST /api/items
@RestController
public class ScoreController {

    private final SustainabilityScoreService sustainabilityScoreService;
    private final HealthScoreService healthScoreService;

    public ScoreController(SustainabilityScoreService sustainabilityScoreService,
                           HealthScoreService healthScoreService) {
        this.sustainabilityScoreService = sustainabilityScoreService;
        this.healthScoreService = healthScoreService;
    }

    // THREAD-16: both scores in one response
    @PostMapping("/api/scores")
    public ItemScoresResponse scores(@Valid @RequestBody ItemRequest request) {
        var sustainability = sustainabilityScoreService.calculate(request.materials());
        var health = healthScoreService.calculate(request.materials());
        return new ItemScoresResponse(sustainability.sustainabilityScore(), health.healthScore(),
                sustainability.breakdown(), health.breakdown());
    }

    // THREAD-15
    @PostMapping("/api/scores/sustainability")
    public SustainabilityScoreResponse sustainabilityScore(@Valid @RequestBody ItemRequest request) {
        return sustainabilityScoreService.calculate(request.materials());
    }

    // THREAD-16
    @PostMapping("/api/scores/health")
    public HealthScoreResponse healthScore(@Valid @RequestBody ItemRequest request) {
        return healthScoreService.calculate(request.materials());
    }
}