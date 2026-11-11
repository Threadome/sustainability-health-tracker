package com.threadome.tracker.material;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class MaterialSeedTest {

    // 17 fabrics + the OTHER fallback (THREAD-11)
    private static final int EXPECTED_FABRIC_COUNT = 18;

    @Autowired
    private MaterialRepository repository;

    @Test
    void seedDataLoadsOnStartup() {
        assertEquals(EXPECTED_FABRIC_COUNT, repository.count());
    }

    @Test
    void polyesterMatchesRubricExample() {
        Material polyester = repository.findByNameIgnoreCase("Polyester").orElseThrow();
        assertEquals(35, polyester.getSustainabilityScore());
        assertEquals(40, polyester.getHealthScore());
    }

    @Test
    void allScoresAreInRange() {
        repository.findAll().forEach(m -> {
            assertTrue(m.getSustainabilityScore() >= 0 && m.getSustainabilityScore() <= 100, m.getName());
            assertTrue(m.getHealthScore() >= 0 && m.getHealthScore() <= 100, m.getName());
        });
    }
}
