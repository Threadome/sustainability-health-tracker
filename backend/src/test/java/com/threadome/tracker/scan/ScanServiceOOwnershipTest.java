package com.threadome.tracker.scan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.threadome.tracker.common.NotFoundException;
import com.threadome.tracker.scoring.HealthScoreService;
import com.threadome.tracker.scoring.SustainabilityScoreService;

// THREAD-27 unit tests: cross-user access is blocked. The database is faked with Mockito.
class ScanServiceOwnershipTest {

    private static final long ANA = 1L;
    private static final long BEN = 2L;
    private static final long ANAS_SCAN = 10L;

    private ScanRepository scanRepository;
    private ScanService scanService;
    private Scan anasScan;

    @BeforeEach
    void setUp() {
        scanRepository = mock(ScanRepository.class);
        scanService = new ScanService(mock(SustainabilityScoreService.class),
                mock(HealthScoreService.class), scanRepository);

        anasScan = new Scan(ANA, List.of(new ScanMaterial("Cotton", 100.0)), 65, 66);
        // The repository only finds a scan when both the id and the owner match
        when(scanRepository.findByIdAndUserId(ANAS_SCAN, ANA)).thenReturn(Optional.of(anasScan));
        when(scanRepository.findByIdAndUserId(ANAS_SCAN, BEN)).thenReturn(Optional.empty());
    }

    @Test
    void owner_canOpenTheirScan() {
        assertThat(scanService.findForUser(ANAS_SCAN, ANA)).isSameAs(anasScan);
    }

    @Test
    void otherUser_cannotOpenTheScan_getsNotFound() {
        assertThatThrownBy(() -> scanService.findForUser(ANAS_SCAN, BEN))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Scan 10 not found");
    }

    @Test
    void otherUser_cannotDeleteTheScan_andNothingIsDeleted() {
        assertThatThrownBy(() -> scanService.delete(ANAS_SCAN, BEN))
                .isInstanceOf(NotFoundException.class);
        verify(scanRepository, never()).delete(any());
    }

    @Test
    void owner_canDeleteTheirScan() {
        scanService.delete(ANAS_SCAN, ANA);

        verify(scanRepository).delete(anasScan);
    }

    @Test
    void history_onlyAsksForTheLoggedInUsersScans() {
        when(scanRepository.findByUserIdOrderByCreatedAtDescIdDesc(BEN)).thenReturn(List.of());

        assertThat(scanService.findAllForUser(BEN)).isEmpty();
        verify(scanRepository).findByUserIdOrderByCreatedAtDescIdDesc(BEN);
    }
}