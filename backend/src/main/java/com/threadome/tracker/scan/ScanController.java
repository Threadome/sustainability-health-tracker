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

import com.threadome.tracker.auth.CurrentUser;
import com.threadome.tracker.items.ItemRequest;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/** THREAD-27: every endpoint here needs a logged-in user (401 otherwise) and only sees that user's scans. */
@RestController
public class ScanController {

    private final ScanService scanService;

    public ScanController(ScanService scanService) {
        this.scanService = scanService;
    }

    // THREAD-19: same body as POST /api/scores; the scores are worked out here, not sent by the client
    @PostMapping("/api/scans")
    @ResponseStatus(HttpStatus.CREATED)
    public ScanResponse save(@Valid @RequestBody ItemRequest body, HttpServletRequest request) {
        long userId = CurrentUser.requireId(request);
        return ScanResponse.from(scanService.save(userId, body.materials()));
    }

    // THREAD-20: the history list, newest first (THREAD-27: only the logged-in user's scans)
    @GetMapping("/api/scans")
    public List<ScanResponse> list(HttpServletRequest request) {
        long userId = CurrentUser.requireId(request);
        return scanService.findAllForUser(userId).stream().map(ScanResponse::from).toList();
    }

    // THREAD-20: one saved scan, so the results page can reopen it (THREAD-27: 404 if it isn't yours)
    @GetMapping("/api/scans/{id}")
    public ScanResponse get(@PathVariable long id, HttpServletRequest request) {
        long userId = CurrentUser.requireId(request);
        return ScanResponse.from(scanService.findForUser(id, userId));
    }

    // THREAD-21: 204 when deleted, 404 (via NotFoundException) when there is no such scan
    // THREAD-27: or when the scan belongs to someone else
    @DeleteMapping("/api/scans/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id, HttpServletRequest request) {
        long userId = CurrentUser.requireId(request);
        scanService.delete(id, userId);
    }
}