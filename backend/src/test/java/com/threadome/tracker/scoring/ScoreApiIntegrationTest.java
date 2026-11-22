package com.threadome.tracker.scoring;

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

// End to end against the Flyway seed data (THREAD-12)
@SpringBootTest
@AutoConfigureMockMvc
class ScoreApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void polyesterLinenBlend_returns59() throws Exception {
        String body = """
                { "materials": [
                    { "material": "Polyester", "percentage": 60 },
                    { "material": "linen", "percentage": 40 }
                ] }
                """;

        mockMvc.perform(post("/api/scores/sustainability")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sustainabilityScore").value(59))
                .andExpect(jsonPath("$.breakdown.length()").value(2))
                .andExpect(jsonPath("$.breakdown[1].materialScore").value(95));
    }

    @Test
    void unknownMaterial_returns200WithFallbackScore() throws Exception {
        String body = """
                { "materials": [ { "material": "Mystery Fibre", "percentage": 100 } ] }
                """;

        mockMvc.perform(post("/api/scores/sustainability")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sustainabilityScore").value(50))
                .andExpect(jsonPath("$.breakdown[0].known").value(false));
    }

    @Test
    void percentagesNotTotalling100_returns400() throws Exception {
        String body = """
                { "materials": [ { "material": "Cotton", "percentage": 85 } ] }
                """;

        mockMvc.perform(post("/api/scores/sustainability")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void emptyMaterials_returns400() throws Exception {
        mockMvc.perform(post("/api/scores/sustainability")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"materials\": [] }"))
                .andExpect(status().isBadRequest());
    }

    // THREAD-16: health endpoint and the combined endpoint

    @Test
    void healthScore_polyesterLinenBlend_returns60() throws Exception {
        String body = """
                { "materials": [
                    { "material": "Polyester", "percentage": 60 },
                    { "material": "linen", "percentage": 40 }
                ] }
                """;

        mockMvc.perform(post("/api/scores/health")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.healthScore").value(60))
                .andExpect(jsonPath("$.breakdown.length()").value(2))
                .andExpect(jsonPath("$.breakdown[1].materialScore").value(90));
    }

    @Test
    void combinedScores_returnsBothScoresInOneResponse() throws Exception {
        String body = """
                { "materials": [
                    { "material": "Polyester", "percentage": 60 },
                    { "material": "Linen", "percentage": 40 }
                ] }
                """;

        mockMvc.perform(post("/api/scores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sustainabilityScore").value(59))
                .andExpect(jsonPath("$.healthScore").value(60))
                .andExpect(jsonPath("$.breakdown.length()").value(2));
    }

    @Test
    void combinedScores_unknownMaterial_returns200WithFallbackScores() throws Exception {
        String body = """
                { "materials": [ { "material": "Mystery Fibre", "percentage": 100 } ] }
                """;

        mockMvc.perform(post("/api/scores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sustainabilityScore").value(50))
                .andExpect(jsonPath("$.healthScore").value(50))
                .andExpect(jsonPath("$.breakdown[0].known").value(false));
    }

    @Test
    void combinedScores_percentagesNotTotalling100_returns400() throws Exception {
        String body = """
                { "materials": [ { "material": "Cotton", "percentage": 85 } ] }
                """;

        mockMvc.perform(post("/api/scores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void healthScore_emptyMaterials_returns400() throws Exception {
        mockMvc.perform(post("/api/scores/health")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"materials\": [] }"))
                .andExpect(status().isBadRequest());
    }

    // THREAD-17: written breakdown in the same response as the scores

    @Test
    void combinedScores_lowScoringMaterialHasReasons_highScoringHasNone() throws Exception {
        // The ticket's example: 90% Cotton, 10% Elastane
        // Sustainability 0.9 * 70 + 0.1 * 20 = 63 + 2 = 65
        // Health 0.9 * 70 + 0.1 * 25 = 63 + 2.5 = 65.5 -> 66
        String body = """
                { "materials": [
                    { "material": "Cotton", "percentage": 90 },
                    { "material": "Elastane", "percentage": 10 }
                ] }
                """;

        mockMvc.perform(post("/api/scores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sustainabilityScore").value(65))
                .andExpect(jsonPath("$.healthScore").value(66))
                .andExpect(jsonPath("$.breakdown.length()").value(2))
                // Cotton scores 70 on both, so no reasons
                .andExpect(jsonPath("$.breakdown[0].material").value("Cotton"))
                .andExpect(jsonPath("$.breakdown[0].sustainabilityContribution").value(63.0))
                .andExpect(jsonPath("$.breakdown[0].sustainabilityReason").doesNotExist())
                .andExpect(jsonPath("$.breakdown[0].healthReason").doesNotExist())
                // Elastane scores 20 / 25, so both stored reasons come back
                .andExpect(jsonPath("$.breakdown[1].material").value("Elastane"))
                .andExpect(jsonPath("$.breakdown[1].percentage").value(10.0))
                .andExpect(jsonPath("$.breakdown[1].sustainabilityContribution").value(2.0))
                .andExpect(jsonPath("$.breakdown[1].healthContribution").value(2.5))
                .andExpect(jsonPath("$.breakdown[1].sustainabilityReason")
                        .value(startsWith("Made from oil, hard to recycle")))
                .andExpect(jsonPath("$.breakdown[1].healthReason")
                        .value(startsWith("Traps heat and sweat")));
    }

    @Test
    void singleScoreEndpoint_alsoIncludesReasonForLowScorers() throws Exception {
        String body = """
                { "materials": [
                    { "material": "Polyester", "percentage": 60 },
                    { "material": "Linen", "percentage": 40 }
                ] }
                """;

        mockMvc.perform(post("/api/scores/sustainability")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.breakdown[0].reason")
                        .value(startsWith("Made from oil, sheds microplastics")))
                .andExpect(jsonPath("$.breakdown[1].reason").doesNotExist());
    }
}