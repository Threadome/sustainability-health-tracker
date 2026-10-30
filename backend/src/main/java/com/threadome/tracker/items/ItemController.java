package com.threadome.tracker.items;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ItemController {

    @PostMapping("/api/items")
    @ResponseStatus(HttpStatus.CREATED)
    public ItemResponse createItem(@Valid @RequestBody ItemRequest request) {
        double total = request.materials().stream()
                .mapToDouble(m -> m.percentage() == null ? 0.0 : m.percentage())
                .sum();

        return new ItemResponse("accepted", request.materials(), total);
    }

}