package com.threadome.tracker.scan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


import java.util.Arrays;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

// THREAD-21: DELETE /api/scans/{id}
@SpringBootTest
@AutoConfigureMockMvc
class ScanDeleteTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ScanRepository scanRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void clearScans() {
        scanRepository.deleteAll();
    }

    private Scan saveScan(String... materials) {
        double each = 100.0 / materials.length;
        var rows = Arrays.stream(materials).map(m -> new ScanMaterial(m, each)).toList();
        return scanRepository.save(new Scan(rows, 70, 70));
    }

    private int scanMaterialRows() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM scan_materials", Integer.class);
    }

    @Test
    void delete_removesTheScanAndItsMaterials_returns204() throws Exception {
        var scan = saveScan("Cotton", "Linen");
        assertThat(scanMaterialRows()).isEqualTo(2);

        mockMvc.perform(delete("/api/scans/" + scan.getId()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        assertThat(scanRepository.existsById(scan.getId())).isFalse();
        assertThat(scanMaterialRows()).isZero();
        mockMvc.perform(get("/api/scans/" + scan.getId())).andExpect(status().isNotFound());
    }

    @Test
    void delete_leavesOtherScansAlone() throws Exception {
        var keep = saveScan("Wool");
        var remove = saveScan("Polyester");

        mockMvc.perform(delete("/api/scans/" + remove.getId())).andExpect(status().isNoContent());

        assertThat(scanRepository.findAll()).extracting(Scan::getId).containsExactly(keep.getId());
        assertThat(scanMaterialRows()).isEqualTo(1);
    }

    @Test
    void delete_nonExistentId_returns404NotACrash() throws Exception {
        saveScan("Cotton");

        mockMvc.perform(delete("/api/scans/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Scan 999999 not found"));

        assertThat(scanRepository.count()).isEqualTo(1);
    }

    @Test
    void delete_twice_secondReturns404() throws Exception {
        var scan = saveScan("Cotton");

        mockMvc.perform(delete("/api/scans/" + scan.getId())).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/scans/" + scan.getId())).andExpect(status().isNotFound());
    }

    @Test
    void delete_nonNumericId_returns400() throws Exception {
        mockMvc.perform(delete("/api/scans/abc")).andExpect(status().isBadRequest());
    }
}
