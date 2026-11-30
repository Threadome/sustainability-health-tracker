package com.threadome.tracker.scan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import com.threadome.tracker.auth.TestUsers;
import com.threadome.tracker.auth.User;
import com.threadome.tracker.auth.UserRepository;

// THREAD-20: GET /api/scans (newest first) and GET /api/scans/{id} (THREAD-27: logged in as Ana)
@SpringBootTest
@AutoConfigureMockMvc
class ScanHistoryTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ScanRepository scanRepository;

    @Autowired
    private UserRepository userRepository;

    // THREAD-27: the scans endpoints need a logged-in user
    private User ana;
    private MockHttpSession anaSession;

    @BeforeEach
    void clearScansAndLogIn() {
        scanRepository.deleteAll();
        userRepository.deleteAll();
        ana = TestUsers.create(userRepository, "ana@example.com");
        anaSession = TestUsers.loggedInAs(ana);
    }

    private Scan saveScan(String material, int score, String createdAt) {
        return scanRepository.save(new Scan(ana.getId(), List.of(new ScanMaterial(material, 100.0)),
                score, score, Instant.parse(createdAt)));
    }

    @Test
    void repository_returnsScansNewestFirst() {
        // Saved out of order on purpose, so insertion order can't make the test pass
        saveScan("Wool", 60, "2026-11-02T09:00:00Z");
        saveScan("Linen", 90, "2026-11-20T09:00:00Z");
        saveScan("Polyester", 30, "2026-10-15T09:00:00Z");

        assertThat(scanRepository.findByUserIdOrderByCreatedAtDescIdDesc(ana.getId()))
                .extracting(scan -> scan.getMaterials().get(0).getMaterial())
                .containsExactly("Linen", "Wool", "Polyester");
    }

    @Test
    void list_returnsScansOrderedByCreatedAtDesc() throws Exception {
        saveScan("Wool", 60, "2026-11-02T09:00:00Z");
        saveScan("Linen", 90, "2026-11-20T09:00:00Z");
        saveScan("Polyester", 30, "2026-10-15T09:00:00Z");

        mockMvc.perform(get("/api/scans").session(anaSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].materials[0].material").value("Linen"))
                .andExpect(jsonPath("$[0].createdAt").value("2026-11-20T09:00:00Z"))
                .andExpect(jsonPath("$[0].sustainabilityScore").value(90))
                .andExpect(jsonPath("$[1].materials[0].material").value("Wool"))
                .andExpect(jsonPath("$[2].materials[0].material").value("Polyester"));
    }

    @Test
    void list_putsAJustSavedScanFirst() throws Exception {
        saveScan("Wool", 60, "2026-01-01T00:00:00Z");

        mockMvc.perform(post("/api/scans").session(anaSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "materials": [ { "material": "Cotton", "percentage": 100 } ] }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/scans").session(anaSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].materials[0].material").value("Cotton"))
                .andExpect(jsonPath("$[1].materials[0].material").value("Wool"));
    }

    @Test
    void list_isEmptyWhenNothingSaved() throws Exception {
        mockMvc.perform(get("/api/scans").session(anaSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void getById_returnsTheScan() throws Exception {
        var scan = saveScan("Linen", 90, "2026-11-20T09:00:00Z");

        mockMvc.perform(get("/api/scans/" + scan.getId()).session(anaSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(scan.getId()))
                .andExpect(jsonPath("$.materials[0].material").value("Linen"))
                .andExpect(jsonPath("$.materials[0].percentage").value(100.0))
                .andExpect(jsonPath("$.healthScore").value(90));
    }

    @Test
    void getById_unknownId_returns404() throws Exception {
        mockMvc.perform(get("/api/scans/999999").session(anaSession))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Scan 999999 not found"));
    }
}