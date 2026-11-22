package com.threadome.tracker.scan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;

// THREAD-19: end to end against the Flyway schema and seed data.
// @Transactional rolls each test back, so saved scans don't leak into other tests.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ScanApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ScanRepository repository;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void savesScanWithItsMaterialsAndReturnsIt() throws Exception {
        long before = repository.count();
        // 90% Cotton, 10% Elastane: 65 / 66 (see ScoreApiIntegrationTest)
        String body = """
                { "materials": [
                    { "material": "Cotton", "percentage": 90 },
                    { "material": "Elastane", "percentage": 10 }
                ] }
                """;

        String json = mockMvc.perform(post("/api/scans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.createdAt").isString())
                .andExpect(jsonPath("$.sustainabilityScore").value(65))
                .andExpect(jsonPath("$.healthScore").value(66))
                .andExpect(jsonPath("$.breakdown.length()").value(2))
                .andExpect(jsonPath("$.breakdown[0].material").value("Cotton"))
                .andExpect(jsonPath("$.breakdown[0].sustainabilityContribution").value(63.0))
                .andExpect(jsonPath("$.breakdown[1].material").value("Elastane"))
                .andExpect(jsonPath("$.breakdown[1].healthContribution").value(2.5))
                .andExpect(jsonPath("$.breakdown[1].sustainabilityReason")
                        .value(startsWith("Made from oil, hard to recycle")))
                .andReturn().getResponse().getContentAsString();

        assertThat(repository.count()).isEqualTo(before + 1);

        long id = objectMapper.readTree(json).get("id").asLong();
        Scan saved = repository.findById(id).orElseThrow();
        assertThat(saved.getSustainabilityScore()).isEqualTo(65);
        assertThat(saved.getHealthScore()).isEqualTo(66);
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getMaterials())
                .extracting(ScanMaterial::getMaterial, ScanMaterial::getPercentage)
                .containsExactly(
                        tuple("Cotton", 90.0),
                        tuple("Elastane", 10.0));
    }

    @Test
    void ignoresScoresSentByTheClient() throws Exception {
        String body = """
                { "sustainabilityScore": 100, "healthScore": 100,
                  "materials": [ { "material": "Polyester", "percentage": 100 } ] }
                """;

        mockMvc.perform(post("/api/scans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sustainabilityScore").value(35))
                .andExpect(jsonPath("$.healthScore").value(40));
    }

    @Test
    void unknownMaterial_isSavedWithFallbackScore() throws Exception {
        mockMvc.perform(post("/api/scans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"materials\": [ { \"material\": \"Mystery Fibre\", \"percentage\": 100 } ] }"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sustainabilityScore").value(50))
                .andExpect(jsonPath("$.breakdown[0].known").value(false));
    }

    @Test
    void percentagesNotTotalling100_returns400AndSavesNothing() throws Exception {
        long before = repository.count();

        mockMvc.perform(post("/api/scans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"materials\": [ { \"material\": \"Cotton\", \"percentage\": 85 } ] }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(startsWith("Material percentages must total 100%")));

        assertThat(repository.count()).isEqualTo(before);
    }

    @Test
    void materialNameOver100Characters_returns400() throws Exception {
        String longName = "x".repeat(101);

        mockMvc.perform(post("/api/scans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"materials\": [ { \"material\": \"" + longName + "\", \"percentage\": 100 } ] }"))
                .andExpect(status().isBadRequest());
    }
}
