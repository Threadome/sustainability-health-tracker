package com.threadome.tracker.scoring;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.threadome.tracker.items.ItemRequest;

import jakarta.validation.Valid;

@RestController
public class ScoreController {

    private final SustainabilityScoreService sustainabilityScoreService;

    public ScoreController(SustainabilityScoreService sustainabilityScoreService) {
        this.sustainabilityScoreService = sustainabilityScoreService;
    }

    // THREAD-15: same body as POST /api/items, returns the weighted sustainability score
    @PostMapping("/api/scores/sustainability")
    public SustainabilityScoreResponse sustainabilityScore(@Valid @RequestBody ItemRequest request) {
        return sustainabilityScoreService.calculate(request.materials());
    }
}