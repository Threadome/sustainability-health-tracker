package com.threadome.tracker.items;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ItemController {

    private static final double EXPECTED_TOTAL = 100.0;
    private static final double TOLERANCE = 0.01; // floating point rounding

    @PostMapping("/api/items")
    @ResponseStatus(HttpStatus.CREATED)
    public ItemResponse createItem(@Valid @RequestBody ItemRequest request) {
        double total = request.materials().stream()
                .mapToDouble(m -> m.percentage() == null ? 0.0 : m.percentage())
                .sum();

        if (Math.abs(total - EXPECTED_TOTAL) > TOLERANCE) {
            // Caught automatically by ApiExceptionHandler.handleIllegalArgument -> 400
            throw new IllegalArgumentException(
                    "Material percentages must total 100%. Current total: " + total + "%");
        }

        return new ItemResponse("accepted", request.materials(), total);
    }

}