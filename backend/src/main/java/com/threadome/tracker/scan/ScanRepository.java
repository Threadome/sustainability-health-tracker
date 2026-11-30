package com.threadome.tracker.scan;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScanRepository extends JpaRepository<Scan, Long> {

    /**
     * THREAD-20: newest first; id breaks ties between scans saved at the same instant.
     * THREAD-27: only the given user's scans.
     */
    @EntityGraph(attributePaths = "materials")
    List<Scan> findByUserIdOrderByCreatedAtDescIdDesc(Long userId);

    /** THREAD-27: a scan only if it belongs to this user. Someone else's scan comes back empty. */
    Optional<Scan> findByIdAndUserId(Long id, Long userId);
}