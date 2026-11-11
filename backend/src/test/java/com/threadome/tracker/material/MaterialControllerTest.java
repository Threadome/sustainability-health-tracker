package com.threadome.tracker.material;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// Unit test: only the web layer, with the repository mocked
@WebMvcTest(MaterialController.class)
class MaterialControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MaterialRepository repository;

    @Test
    void returnsMaterialsWithExpectedShape() throws Exception {
        Material cotton = material(1L, "Cotton", 70, 70);
        when(repository.findAll(any(Sort.class))).thenReturn(List.of(cotton));

        mockMvc.perform(get("/api/materials"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        [ { "id": 1, "name": "Cotton", "sustainabilityScore": 70, "healthScore": 70 } ]
                        """, true)); // strict: no extra fields such as the reasons
    }

    @Test
    void emptyTableReturnsEmptyArray() throws Exception {
        when(repository.findAll(any(Sort.class))).thenReturn(List.of());

        mockMvc.perform(get("/api/materials"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private static Material material(Long id, String name, int sustainability, int health) {
        Material m = mock(Material.class);
        when(m.getId()).thenReturn(id);
        when(m.getName()).thenReturn(name);
        when(m.getSustainabilityScore()).thenReturn(sustainability);
        when(m.getHealthScore()).thenReturn(health);
        return m;
    }
}