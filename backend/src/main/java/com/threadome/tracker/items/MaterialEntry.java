package com.threadome.tracker.items;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MaterialEntry(

        @NotBlank(message = "Material name must not be blank")
        // THREAD-19: saved scans store the name in a VARCHAR(100) column
        @Size(max = 100, message = "Material name must be at most 100 characters")
        String material,

        @NotNull(message = "Percentage is required")
        @DecimalMin(value = "0.0", message = "Percentage must be at least 0")
        @DecimalMax(value = "100.0", message = "Percentage must be at most 100")
        Double percentage

) {
}