package com.threadome.tracker.items;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ItemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void validSubmission_totalIs100_returns201() throws Exception {
        String body = """
                { "materials": [
                    { "material": "Cotton", "percentage": 60 },
                    { "material": "Polyester", "percentage": 40 }
                ] }
                """;

        mockMvc.perform(post("/api/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void total85_returns400() throws Exception {
        String body = """
                { "materials": [
                    { "material": "Cotton", "percentage": 85 }
                ] }
                """;

        mockMvc.perform(post("/api/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void total110_returns400() throws Exception {
        String body = """
                { "materials": [
                    { "material": "Cotton", "percentage": 60 },
                    { "material": "Wool", "percentage": 50 }
                ] }
                """;

        mockMvc.perform(post("/api/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void emptyMaterialsList_returns400() throws Exception {
        String body = """
                { "materials": [] }
                """;

        mockMvc.perform(post("/api/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void blankMaterialName_returns400() throws Exception {
        String body = """
                { "materials": [
                    { "material": "", "percentage": 100 }
                ] }
                """;

        mockMvc.perform(post("/api/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

}