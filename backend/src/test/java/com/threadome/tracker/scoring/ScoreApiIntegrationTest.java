package com.threadome.tracker.scoring;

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
}