package com.threadome.tracker.scan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

// THREAD-27: two real users through the real endpoints. Ben must never see or delete Ana's scans.
@SpringBootTest
@AutoConfigureMockMvc
class ScanOwnershipApiTest {

    private static final String COTTON = """
            { "materials": [ { "material": "Cotton", "percentage": 100 } ] }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ScanRepository scanRepository;

    @Autowired
    private UserRepository userRepository;

    private User ana;
    private MockHttpSession anaSession;
    private MockHttpSession benSession;
    private Scan anasScan;

    @BeforeEach
    void twoUsers() {
        scanRepository.deleteAll();
        userRepository.deleteAll();
        ana = TestUsers.create(userRepository, "ana@example.com");
        anaSession = TestUsers.loggedInAs(ana);
        benSession = TestUsers.loggedInAs(TestUsers.create(userRepository, "ben@example.com"));
        anasScan = scanRepository.save(new Scan(ana.getId(), List.of(new ScanMaterial("Linen", 100.0)), 90, 90));
    }

    @Test
    void history_onlyShowsTheLoggedInUsersScans() throws Exception {
        mockMvc.perform(get("/api/scans").session(anaSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].materials[0].material").value("Linen"));

        mockMvc.perform(get("/api/scans").session(benSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void save_belongsToWhoeverSavedIt() throws Exception {
        mockMvc.perform(post("/api/scans").session(benSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(COTTON))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/scans").session(benSession))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].materials[0].material").value("Cotton"));
        mockMvc.perform(get("/api/scans").session(anaSession))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].materials[0].material").value("Linen"));
    }

    @Test
    void otherUser_cannotViewTheScan_gets404AndNoData() throws Exception {
        mockMvc.perform(get("/api/scans/" + anasScan.getId()).session(benSession))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Scan " + anasScan.getId() + " not found"))
                .andExpect(jsonPath("$.materials").doesNotExist())
                .andExpect(jsonPath("$.sustainabilityScore").doesNotExist());
    }

    @Test
    void otherUser_cannotDeleteTheScan_gets404AndTheScanStays() throws Exception {
        mockMvc.perform(delete("/api/scans/" + anasScan.getId()).session(benSession))
                .andExpect(status().isNotFound());

        assertThat(scanRepository.existsById(anasScan.getId())).isTrue();
        mockMvc.perform(get("/api/scans/" + anasScan.getId()).session(anaSession))
                .andExpect(status().isOk());
    }

    @Test
    void notLoggedIn_everyScansEndpointReturns401() throws Exception {
        mockMvc.perform(get("/api/scans"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("You are not logged in."));
        mockMvc.perform(get("/api/scans/" + anasScan.getId()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/scans/" + anasScan.getId()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/scans").contentType(MediaType.APPLICATION_JSON).content(COTTON))
                .andExpect(status().isUnauthorized());

        assertThat(scanRepository.count()).isEqualTo(1);
    }

    @Test
    void deletingAUser_deletesTheirScansToo() {
        userRepository.delete(ana);

        assertThat(scanRepository.existsById(anasScan.getId())).isFalse();
    }
}