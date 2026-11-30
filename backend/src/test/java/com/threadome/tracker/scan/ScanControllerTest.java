package com.threadome.tracker.scan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

// THREAD-19: POST /api/scans, against the Flyway seed data (THREAD-27: logged in as Ana)
@SpringBootTest
@AutoConfigureMockMvc
class ScanControllerTest {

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

    @Test
    void validItem_returns201AndSavesTheScan() throws Exception {
        String body = """
                { "materials": [
                    { "material": "Cotton", "percentage": 90 },
                    { "material": "Elastane", "percentage": 10 }
                ] }
                """;

        mockMvc.perform(post("/api/scans").session(anaSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(notNullValue()))
                .andExpect(jsonPath("$.sustainabilityScore").value(65))
                .andExpect(jsonPath("$.healthScore").value(66))
                .andExpect(jsonPath("$.materials.length()").value(2))
                .andExpect(jsonPath("$.materials[0].material").value("Cotton"))
                .andExpect(jsonPath("$.materials[0].percentage").value(90.0))
                .andExpect(jsonPath("$.materials[1].material").value("Elastane"))
                .andExpect(jsonPath("$.createdAt").value(notNullValue()));

        var saved = scanRepository.findAll();
        assertThat(saved).hasSize(1);
        var scan = saved.get(0);
        assertThat(scan.getSustainabilityScore()).isEqualTo(65);
        assertThat(scan.getHealthScore()).isEqualTo(66);
        assertThat(scan.getCreatedAt()).isNotNull();
        assertThat(scan.getUserId()).isEqualTo(ana.getId());
        assertThat(scan.getMaterials()).extracting(ScanMaterial::getMaterial)
                .containsExactly("Cotton", "Elastane");
        assertThat(scan.getMaterials()).extracting(ScanMaterial::getPercentage)
                .containsExactly(90.0, 10.0);
    }

    @Test
    void unknownMaterial_isSavedWithFallbackScore() throws Exception {
        String body = """
                { "materials": [ { "material": "Mystery Fibre", "percentage": 100 } ] }
                """;

        mockMvc.perform(post("/api/scans").session(anaSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sustainabilityScore").value(50))
                .andExpect(jsonPath("$.healthScore").value(50));

        assertThat(scanRepository.count()).isEqualTo(1);
    }

    @Test
    void percentagesNotTotalling100_returns400AndSavesNothing() throws Exception {
        String body = """
                { "materials": [ { "material": "Cotton", "percentage": 85 } ] }
                """;

        mockMvc.perform(post("/api/scans").session(anaSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", startsWith("Material percentages must total 100%")));

        assertThat(scanRepository.count()).isZero();
    }

    @Test
    void noMaterials_returns400AndSavesNothing() throws Exception {
        mockMvc.perform(post("/api/scans").session(anaSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "materials": [] }
                                """))
                .andExpect(status().isBadRequest());

        assertThat(scanRepository.count()).isZero();
    }
}