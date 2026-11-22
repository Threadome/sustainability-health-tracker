package com.threadome.tracker.scan;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.threadome.tracker.items.MaterialEntry;
import com.threadome.tracker.scoring.MaterialBreakdown;

// THREAD-19 unit test: only the web layer, with ScanService mocked
@WebMvcTest(ScanController.class)
class ScanControllerTest {

    private static final String COTTON_ELASTANE = """
            { "materials": [
                { "material": "Cotton", "percentage": 90 },
                { "material": "Elastane", "percentage": 10 }
            ] }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ScanService scanService;

    @Test
    void validScan_returns201WithIdCreatedAtAndScores() throws Exception {
        var saved = new ScanResponse(7L, Instant.parse("2026-11-22T20:15:00Z"), 65, 66, List.of(
                new MaterialBreakdown("Cotton", 90.0, true, 70, 63.0, null, 70, 63.0, null),
                new MaterialBreakdown("Elastane", 10.0, true, 20, 2.0, "Made from oil.",
                        25, 2.5, "Traps heat.")));
        when(scanService.save(anyList())).thenReturn(saved);

        mockMvc.perform(post("/api/scans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(COTTON_ELASTANE))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.createdAt").value("2026-11-22T20:15:00Z"))
                .andExpect(jsonPath("$.sustainabilityScore").value(65))
                .andExpect(jsonPath("$.healthScore").value(66))
                .andExpect(jsonPath("$.breakdown.length()").value(2))
                .andExpect(jsonPath("$.breakdown[0].sustainabilityReason").doesNotExist())
                .andExpect(jsonPath("$.breakdown[1].healthReason").value("Traps heat."));

        verify(scanService).save(List.of(
                new MaterialEntry("Cotton", 90.0),
                new MaterialEntry("Elastane", 10.0)));
    }

    @Test
    void emptyMaterials_returns400AndSavesNothing() throws Exception {
        mockMvc.perform(post("/api/scans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"materials\": [] }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation failed"));

        verify(scanService, never()).save(any());
    }

    @Test
    void blankMaterialName_returns400AndSavesNothing() throws Exception {
        mockMvc.perform(post("/api/scans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"materials\": [ { \"material\": \" \", \"percentage\": 100 } ] }"))
                .andExpect(status().isBadRequest());

        verify(scanService, never()).save(any());
    }

    @Test
    void percentagesNotTotalling100_returns400WithMessage() throws Exception {
        when(scanService.save(anyList())).thenThrow(new IllegalArgumentException(
                "Material percentages must total 100%. Current total: 85.0%"));

        mockMvc.perform(post("/api/scans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"materials\": [ { \"material\": \"Cotton\", \"percentage\": 85 } ] }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Material percentages must total 100%. Current total: 85.0%"));
    }
}
