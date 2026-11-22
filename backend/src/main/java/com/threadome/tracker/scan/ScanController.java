package com.threadome.tracker.scan;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.threadome.tracker.items.ItemRequest;

import jakarta.validation.Valid;

@RestController
public class ScanController {

    private final ScanService scanService;

    public ScanController(ScanService scanService) {
        this.scanService = scanService;
    }

    // THREAD-19: same body as POST /api/scores; returns the saved scan with 201 Created
    @PostMapping("/api/scans")
    @ResponseStatus(HttpStatus.CREATED)
    public ScanResponse save(@Valid @RequestBody ItemRequest request) {
        return scanService.save(request.materials());
    }
}
