package com.threadome.tracker.scan;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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

    // THREAD-19: same body as POST /api/scores; the scores are worked out here, not sent by the client
    @PostMapping("/api/scans")
    @ResponseStatus(HttpStatus.CREATED)
    public ScanResponse save(@Valid @RequestBody ItemRequest request) {
        return ScanResponse.from(scanService.save(request.materials()));
    }

    // THREAD-20: the history list, newest first
    @GetMapping("/api/scans")
    public List<ScanResponse> list() {
        return scanService.findAll().stream().map(ScanResponse::from).toList();
    }

    // THREAD-20: one saved scan, so the results page can reopen it
    @GetMapping("/api/scans/{id}")
    public ScanResponse get(@PathVariable long id) {
        return ScanResponse.from(scanService.findById(id));
    }

    // THREAD-21: 204 when deleted, 404 (via NotFoundException) when there is no such scan
    @DeleteMapping("/api/scans/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        scanService.delete(id);
    }
}
