package com.threadome.tracker.ocr;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

// THREAD-24: POST /api/ocr/parse
@SpringBootTest
@AutoConfigureMockMvc
class OcrParseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void parsesTheTicketExample() throws Exception {
        mockMvc.perform(post("/api/ocr/parse").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"45% COTTON 20% WOOL 15% VISCOSE 15% CASHMERE 5% ELASTANE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(5))
                .andExpect(jsonPath("$.items[0].material").value("Cotton"))
                .andExpect(jsonPath("$.items[0].percentage").value(45.0))
                .andExpect(jsonPath("$.items[0].matchedText").value("COTTON"))
                .andExpect(jsonPath("$.items[0].confidence").value("EXACT"))
                .andExpect(jsonPath("$.total").value(100.0))
                .andExpect(jsonPath("$.warnings.length()").value(0));
    }

    @Test
    void polyamideComesBackAsNylon() throws Exception {
        mockMvc.perform(post("/api/ocr/parse").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"80% Wool 20% Polyamide\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[1].material").value("Nylon"))
                .andExpect(jsonPath("$.items[1].confidence").value("ALIAS"));
    }

    @Test
    void unreadableText_is200WithNoItemsAndAWarning() throws Exception {
        mockMvc.perform(post("/api/ocr/parse").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"~~ ;; Rr //\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.total").value(0.0))
                .andExpect(jsonPath("$.warnings.length()").value(1));
    }

    @Test
    void missingText_is200WithAWarning() throws Exception {
        mockMvc.perform(post("/api/ocr/parse").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.warnings[0]").exists());
    }

    @Test
    void textLongerThan10000Characters_is400() throws Exception {
        String body = "{\"text\": \"" + "x".repeat(10_001) + "\"}";
        mockMvc.perform(post("/api/ocr/parse").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }
}