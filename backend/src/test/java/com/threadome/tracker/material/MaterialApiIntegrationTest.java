package com.threadome.tracker.material;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

// End to end against the Flyway seed data (THREAD-12)
@SpringBootTest
@AutoConfigureMockMvc
class MaterialApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void returnsAllSeededMaterials() throws Exception {
        mockMvc.perform(get("/api/materials"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(18))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Cotton"))
                .andExpect(jsonPath("$[0].sustainabilityScore").value(70))
                .andExpect(jsonPath("$[0].healthScore").value(70))
                .andExpect(jsonPath("$[0].sustainabilityReason").doesNotExist());
    }
}