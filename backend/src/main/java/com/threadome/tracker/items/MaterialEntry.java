package com.threadome.tracker.items;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record MaterialEntry(

        @NotBlank(message = "Material name must not be blank")
        String material,

        @NotNull(message = "Percentage is required")
        @DecimalMin(value = "0.0", message = "Percentage must be at least 0")
        @DecimalMax(value = "100.0", message = "Percentage must be at most 100")
        Double percentage

) {
}