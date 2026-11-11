package com.threadome.tracker.material;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MaterialController {

    private final MaterialRepository repository;

    public MaterialController(MaterialRepository repository) {
        this.repository = repository;
    }

    // THREAD-13: feeds the frontend dropdown (THREAD-9) and the scoring engine (Epic 3).
    // An empty table returns [] with 200, not an error.
    @GetMapping("/api/materials")
    public List<MaterialResponse> getMaterials() {
        return repository.findAll(Sort.by("id")).stream()
                .map(MaterialResponse::from)
                .toList();
    }
}