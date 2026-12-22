package com.novaid.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.novaid.dto.ActivityLogResponse;
import com.novaid.dto.PagedResponse;
import com.novaid.entity.ActivityLog;
import com.novaid.exception.BadRequestException;
import com.novaid.repository.ActivityLogRepository;
import com.novaid.service.impl.ActivityLogServiceImpl;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

class ActivityLogServiceImplTest {

    private ActivityLogRepository activityLogRepository;
    private ActivityLogServiceImpl activityLogService;

    @BeforeEach
    void setUp() {
        activityLogRepository = mock(ActivityLogRepository.class);
        activityLogService = new ActivityLogServiceImpl(activityLogRepository);
    }

    @Test
    void recordNormalizesDefaultsAndTruncatesOversizedFields() {
        String longEmail = "A".repeat(200);
        String longAction = "x".repeat(100);
        String longTarget = "t".repeat(150);
        String longDetail = "d".repeat(550);

        activityLogService.record(longEmail, 42L, longAction, longTarget, longDetail);

        ArgumentCaptor<ActivityLog> captor = ArgumentCaptor.forClass(ActivityLog.class);
        verify(activityLogRepository).save(captor.capture());

        ActivityLog saved = captor.getValue();
        assertThat(saved.getActorUserId()).isEqualTo(42L);
        assertThat(saved.getActorEmail()).hasSize(180).isEqualTo("a".repeat(180));
        assertThat(saved.getAction()).hasSize(80).isEqualTo("X".repeat(80));
        assertThat(saved.getTarget()).hasSize(120);
        assertThat(saved.getDetail()).hasSize(500);

        activityLogService.record("   ", null, null, null, null);
        verify(activityLogRepository, org.mockito.Mockito.times(2)).save(captor.capture());
        ActivityLog fallback = captor.getValue();
        assertThat(fallback.getActorEmail()).isEqualTo("system");
        assertThat(fallback.getAction()).isEqualTo("UNKNOWN");
        assertThat(fallback.getTarget()).isEqualTo("SYSTEM");
        assertThat(fallback.getDetail()).isEmpty();
    }

    @Test
    void getRecentLogsAndListLogsMapPagedResultsAndRejectInvalidBounds() {
        ActivityLog entry = new ActivityLog();
        ReflectionTestUtils.setField(entry, "id", 11L);
        entry.setActorEmail("admin@novaid.io");
        entry.setActorUserId(1L);
        entry.setAction("USER_STATUS_UPDATED");
        entry.setTarget("user@novaid.io");
        entry.setDetail("Set user account status to SUSPENDED.");

        when(activityLogRepository.findTop10ByOrderByTimestampDesc()).thenReturn(List.of(entry));
        List<ActivityLogResponse> recent = activityLogService.getRecentLogs();
        assertThat(recent).hasSize(1);
        assertThat(recent.get(0).action()).isEqualTo("USER_STATUS_UPDATED");

        assertThatThrownBy(() -> activityLogService.listLogs("ALL", null, -1, 20))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> activityLogService.listLogs("ALL", null, 0, 0))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> activityLogService.listLogs("ALL", null, 0, 101))
                .isInstanceOf(BadRequestException.class);

        when(activityLogRepository.findAll(
                ArgumentMatchers.<Specification<ActivityLog>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(entry)));

        PagedResponse<ActivityLogResponse> page = activityLogService.listLogs("USER_STATUS_UPDATED", "user", 0, 10);
        assertThat(page.totalElements()).isEqualTo(1L);
        assertThat(page.content().get(0).target()).isEqualTo("user@novaid.io");

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(activityLogRepository).findAll(
                ArgumentMatchers.<Specification<ActivityLog>>any(), pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getSort().getOrderFor("timestamp").getDirection())
                .isEqualTo(Sort.Direction.DESC);
    }
}
