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

// Unit test: plain Java, repository mocked, no Spring context
class SustainabilityScoreServiceTest {

    private MaterialRepository repository;
    private SustainabilityScoreService service;

    @BeforeEach
    void setUp() {
        repository = mock(MaterialRepository.class);
        when(repository.findByNameIgnoreCase(anyString())).thenReturn(Optional.empty());
        stub("Cotton", 70);
        stub("Polyester", 35);
        stub("Linen", 95);
        stub("Elastane", 20);
        stub("Other / Unknown", 50);
        service = new SustainabilityScoreService(new WeightedScoreCalculator(repository));
    }

    @Test
    void singleMaterialAt100Percent_returnsThatMaterialsScore() {
        var result = service.calculate(List.of(entry("Cotton", 100)));

        assertThat(result.sustainabilityScore()).isEqualTo(70);
        assertThat(result.breakdown()).hasSize(1);
        assertThat(result.breakdown().get(0).known()).isTrue();
    }

    @Test
    void multipleMaterials_returnsWeightedAverage() {
        // Rubric example C: 0.60 * 35 + 0.40 * 95 = 21 + 38 = 59
        var result = service.calculate(List.of(entry("Polyester", 60), entry("Linen", 40)));

        assertThat(result.sustainabilityScore()).isEqualTo(59);
        assertThat(result.breakdown())
                .extracting(ScoreBreakdown::contribution)
                .containsExactly(21.0, 38.0);
    }

    @Test
    void roundsOnlyTheFinalScore() {
        // 0.95 * 70 + 0.05 * 20 = 66.5 + 1.0 = 67.5 -> 68
        var result = service.calculate(List.of(entry("Cotton", 95), entry("Elastane", 5)));

        assertThat(result.sustainabilityScore()).isEqualTo(68);
    }

    @Test
    void unknownMaterial_usesOtherScoreInsteadOfCrashing() {
        // 0.5 * 70 + 0.5 * 50 (fallback) = 60
        var result = service.calculate(List.of(entry("Cotton", 50), entry("Unobtainium", 50)));

        assertThat(result.sustainabilityScore()).isEqualTo(60);
        var unknown = result.breakdown().get(1);
        assertThat(unknown.known()).isFalse();
        assertThat(unknown.materialScore()).isEqualTo(50);
    }

    @Test
    void unknownMaterial_withNoOtherRow_fallsBackTo50() {
        when(repository.findByNameIgnoreCase("Other / Unknown")).thenReturn(Optional.empty());

        var result = service.calculate(List.of(entry("Unobtainium", 100)));

        assertThat(result.sustainabilityScore()).isEqualTo(50);
    }

    @Test
    void materialNameIsTrimmed() {
        var result = service.calculate(List.of(entry("  Cotton  ", 100)));

        assertThat(result.sustainabilityScore()).isEqualTo(70);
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
        when(m.getSustainabilityScore()).thenReturn(score);
        when(repository.findByNameIgnoreCase(name)).thenReturn(Optional.of(m));
    }

    private static MaterialEntry entry(String name, double percentage) {
        return new MaterialEntry(name, percentage);
    }
}