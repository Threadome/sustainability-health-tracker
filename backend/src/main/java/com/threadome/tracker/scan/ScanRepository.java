package com.threadome.tracker.scan;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScanRepository extends JpaRepository<Scan, Long> {

    /** THREAD-20: newest first; id breaks ties between scans saved at the same instant. */
    @EntityGraph(attributePaths = "materials")
    List<Scan> findAllByOrderByCreatedAtDescIdDesc();
}
