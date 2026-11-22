package com.threadome.tracker.scoring;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.threadome.tracker.items.MaterialEntry;
import com.threadome.tracker.material.Material;
import com.threadome.tracker.material.MaterialRepository;

// THREAD-17: low-scoring materials (below 50) come with their stored reason, others don't
class ScoreReasonTest {

    private static final String ELASTANE_SUSTAINABILITY = "Made from oil and hard to recycle.";
    private static final String ELASTANE_HEALTH = "Traps heat and sweat.";

    private MaterialRepository repository;
    private SustainabilityScoreService sustainabilityService;
    private HealthScoreService healthService;

    @BeforeEach
    void setUp() {
        repository = mock(MaterialRepository.class);
        when(repository.findByNameIgnoreCase(anyString())).thenReturn(Optional.empty());
        // name, sustainability score, health score, sustainability reason, health reason
        stub("Elastane", 20, 25, ELASTANE_SUSTAINABILITY, ELASTANE_HEALTH);
        stub("Linen", 95, 90, "Linen sustainability reason.", "Linen health reason.");
        stub("Recycled Polyester", 55, 40, "Recycled polyester sustainability reason.",
                "Recycled polyester health reason.");
        stub("Borderline", 50, 49, "Exactly at the threshold.", "Just below the threshold.");
        stub("Other / Unknown", 50, 50, "No data yet.", "No data yet.");

        var calculator = new WeightedScoreCalculator(repository);
        sustainabilityService = new SustainabilityScoreService(calculator);
        healthService = new HealthScoreService(calculator);
    }

    @Test
    void lowScoringMaterial_includesStoredReason() {
        var result = healthService.calculate(List.of(entry("Elastane", 100)));

        assertThat(result.breakdown().get(0).reason()).isEqualTo(ELASTANE_HEALTH);
    }

    @Test
    void highScoringMaterial_hasNoReason() {
        var result = healthService.calculate(List.of(entry("Linen", 100)));

        assertThat(result.breakdown().get(0).reason()).isNull();
    }

    @Test
    void thresholdIsStrictlyBelow50() {
        var sustainability = sustainabilityService.calculate(List.of(entry("Borderline", 100)));
        var health = healthService.calculate(List.of(entry("Borderline", 100)));

        assertThat(sustainability.breakdown().get(0).reason()).isNull(); // 50 -> no reason
        assertThat(health.breakdown().get(0).reason()).isEqualTo("Just below the threshold."); // 49
    }

    @Test
    void unknownMaterial_scoresNeutral50_soHasNoReason() {
        var result = healthService.calculate(List.of(entry("Unobtainium", 100)));

        assertThat(result.breakdown().get(0).known()).isFalse();
        assertThat(result.breakdown().get(0).reason()).isNull();
    }

    @Test
    void combinedBreakdown_hasBothContributionsAndTheRightReasonForEachScore() {
        var materials = List.of(entry("Linen", 90), entry("Elastane", 10));
        var response = ItemScoresResponse.from(
                sustainabilityService.calculate(materials), healthService.calculate(materials));

        // 0.9 * 95 + 0.1 * 20 = 85.5 + 2.0 = 87.5 -> 88
        // 0.9 * 90 + 0.1 * 25 = 81.0 + 2.5 = 83.5 -> 84
        assertThat(response.sustainabilityScore()).isEqualTo(88);
        assertThat(response.healthScore()).isEqualTo(84);
        assertThat(response.breakdown()).hasSize(2);

        var linen = response.breakdown().get(0);
        assertThat(linen.material()).isEqualTo("Linen");
        assertThat(linen.sustainabilityContribution()).isEqualTo(85.5);
        assertThat(linen.healthContribution()).isEqualTo(81.0);
        assertThat(linen.sustainabilityReason()).isNull();
        assertThat(linen.healthReason()).isNull();

        var elastane = response.breakdown().get(1);
        assertThat(elastane.percentage()).isEqualTo(10.0);
        assertThat(elastane.sustainabilityScore()).isEqualTo(20);
        assertThat(elastane.sustainabilityContribution()).isEqualTo(2.0);
        assertThat(elastane.sustainabilityReason()).isEqualTo(ELASTANE_SUSTAINABILITY);
        assertThat(elastane.healthScore()).isEqualTo(25);
        assertThat(elastane.healthContribution()).isEqualTo(2.5);
        assertThat(elastane.healthReason()).isEqualTo(ELASTANE_HEALTH);
    }

    @Test
    void materialLowInOnlyOneScore_getsOnlyThatReason() {
        // Recycled Polyester: sustainability 55 (no reason), health 40 (reason)
        var materials = List.of(entry("Recycled Polyester", 100));
        var row = ItemScoresResponse.from(
                sustainabilityService.calculate(materials), healthService.calculate(materials))
                .breakdown().get(0);

        assertThat(row.sustainabilityReason()).isNull();
        assertThat(row.healthReason()).isEqualTo("Recycled polyester health reason.");
    }

    @Test
    void contributionsAddUpToTheUnroundedScore() {
        var result = healthService.calculate(List.of(entry("Linen", 90), entry("Elastane", 10)));

        double sum = result.breakdown().stream().mapToDouble(ScoreBreakdown::contribution).sum();
        assertThat(sum).isEqualTo(83.5);
        assertThat(result.healthScore()).isEqualTo((int) Math.round(sum));
    }

    private void stub(String name, int sustainability, int health,
                      String sustainabilityReason, String healthReason) {
        Material m = mock(Material.class);
        when(m.getSustainabilityScore()).thenReturn(sustainability);
        when(m.getHealthScore()).thenReturn(health);
        when(m.getSustainabilityReason()).thenReturn(sustainabilityReason);
        when(m.getHealthReason()).thenReturn(healthReason);
        when(repository.findByNameIgnoreCase(name)).thenReturn(Optional.of(m));
    }

    private static MaterialEntry entry(String name, double percentage) {
        return new MaterialEntry(name, percentage);
    }
}