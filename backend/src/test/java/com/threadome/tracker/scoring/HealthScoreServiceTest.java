package com.threadome.tracker.scoring;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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

// THREAD-16: mirrors SustainabilityScoreServiceTest, but for health scores
class HealthScoreServiceTest {

    private MaterialRepository repository;
    private HealthScoreService service;

    @BeforeEach
    void setUp() {
        repository = mock(MaterialRepository.class);
        when(repository.findByNameIgnoreCase(anyString())).thenReturn(Optional.empty());
        // Health scores from V2__seed_materials.sql
        stub("Cotton", 70);
        stub("Polyester", 40);
        stub("Linen", 90);
        stub("Elastane", 25);
        stub("Other / Unknown", 50);
        service = new HealthScoreService(new WeightedScoreCalculator(repository));
    }

    @Test
    void singleMaterialAt100Percent_returnsThatMaterialsScore() {
        var result = service.calculate(List.of(entry("Cotton", 100)));

        assertThat(result.healthScore()).isEqualTo(70);
        assertThat(result.breakdown()).hasSize(1);
        assertThat(result.breakdown().get(0).known()).isTrue();
    }

    @Test
    void multipleMaterials_returnsWeightedAverage() {
        // 0.60 * 40 + 0.40 * 90 = 24 + 36 = 60
        var result = service.calculate(List.of(entry("Polyester", 60), entry("Linen", 40)));

        assertThat(result.healthScore()).isEqualTo(60);
        assertThat(result.breakdown())
                .extracting(ScoreBreakdown::contribution)
                .containsExactly(24.0, 36.0);
    }

    @Test
    void roundsOnlyTheFinalScore() {
        // 0.98 * 70 + 0.02 * 25 = 68.6 + 0.5 = 69.1 -> 69
        // (rounding each part first would give 69 + 1 = 70)
        var result = service.calculate(List.of(entry("Cotton", 98), entry("Elastane", 2)));

        assertThat(result.healthScore()).isEqualTo(69);
    }

    @Test
    void unknownMaterial_usesOtherScoreInsteadOfCrashing() {
        // 0.5 * 70 + 0.5 * 50 (fallback) = 60
        var result = service.calculate(List.of(entry("Cotton", 50), entry("Unobtainium", 50)));

        assertThat(result.healthScore()).isEqualTo(60);
        var unknown = result.breakdown().get(1);
        assertThat(unknown.known()).isFalse();
        assertThat(unknown.materialScore()).isEqualTo(50);
    }

    @Test
    void unknownMaterial_withNoOtherRow_fallsBackTo50() {
        when(repository.findByNameIgnoreCase("Other / Unknown")).thenReturn(Optional.empty());

        var result = service.calculate(List.of(entry("Unobtainium", 100)));

        assertThat(result.healthScore()).isEqualTo(50);
    }

    @Test
    void materialNameIsTrimmed() {
        var result = service.calculate(List.of(entry("  Cotton  ", 100)));

        assertThat(result.healthScore()).isEqualTo(70);
        assertThat(result.breakdown().get(0).material()).isEqualTo("Cotton");
    }

    @Test
    void percentagesNotTotalling100_throwIllegalArgument() {
        assertThatThrownBy(() -> service.calculate(List.of(entry("Cotton", 85))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must total 100%");
    }

    private void stub(String name, int score) {
        Material m = mock(Material.class);
        when(m.getHealthScore()).thenReturn(score);
        when(repository.findByNameIgnoreCase(name)).thenReturn(Optional.of(m));
    }

    private static MaterialEntry entry(String name, double percentage) {
        return new MaterialEntry(name, percentage);
    }
}