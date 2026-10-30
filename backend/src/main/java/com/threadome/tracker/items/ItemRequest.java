package com.threadome.tracker.items;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record ItemRequest(

        @NotEmpty(message = "At least one material is required")
        @Valid
        List<MaterialEntry> materials

) {
}