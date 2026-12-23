package com.novaid.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.novaid.dto.ActivityLogResponse;
import com.novaid.dto.AdminItemSummaryResponse;
import com.novaid.dto.AdminOverviewResponse;
import com.novaid.dto.AdminRecoverySummaryResponse;
import com.novaid.dto.AdminUserSummaryResponse;
import com.novaid.dto.PagedResponse;
import com.novaid.entity.DigitalItem;
import com.novaid.entity.ItemCategory;
import com.novaid.entity.ItemStatus;
import com.novaid.entity.RecoveryRequest;
import com.novaid.entity.RecoveryStatus;
import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.exception.BadRequestException;
import com.novaid.exception.ResourceNotFoundException;
import com.novaid.repository.DigitalItemRepository;
import com.novaid.repository.DigitalItemRepository.ItemStatusCount;
import com.novaid.repository.RecoveryRequestRepository;
import com.novaid.repository.RecoveryRequestRepository.RecoveryStatusCount;
import com.novaid.repository.UserRepository;
import com.novaid.service.impl.AdminServiceImpl;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

class AdminServiceImplTest {

    private UserRepository userRepository;
    private DigitalItemRepository itemRepository;
    private RecoveryRequestRepository recoveryRequestRepository;
    private ActivityLogService activityLogService;
    private AdminServiceImpl adminService;
    private User admin;
    private User member;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        itemRepository = mock(DigitalItemRepository.class);
        recoveryRequestRepository = mock(RecoveryRequestRepository.class);
        activityLogService = mock(ActivityLogService.class);
        adminService = new AdminServiceImpl(
                userRepository, itemRepository, recoveryRequestRepository, activityLogService);

        admin = new User();
        ReflectionTestUtils.setField(admin, "id", 1L);
        admin.setFullName("Elena Vance");
        admin.setEmail("admin@novaid.io");
        admin.setRole(Role.ADMIN);
        admin.setActive(true);

        member = new User();
        ReflectionTestUtils.setField(member, "id", 2L);
        member.setFullName("Alex Mercer");
        member.setEmail("alex@novaid.io");
        member.setRole(Role.USER);
        member.setActive(true);
    }

    @Test
    void getOverviewUsesGroupByAggregatesAndComputesPlatformTotals() {
        when(userRepository.count()).thenReturn(12L);
        when(userRepository.countByActiveTrue()).thenReturn(10L);

        when(itemRepository.countAllStatusBreakdown()).thenReturn(List.of(
                itemStatusCount(ItemStatus.ACTIVE, 7L),
                itemStatusCount(ItemStatus.LOST, 2L),
                itemStatusCount(ItemStatus.RECOVERED, 3L)));
        when(itemRepository.countAllLostItems()).thenReturn(2L);

        when(recoveryRequestRepository.countAllStatusBreakdown()).thenReturn(List.of(
                recoveryStatusCount(RecoveryStatus.PENDING, 1L),
                recoveryStatusCount(RecoveryStatus.ACCEPTED, 2L),
                recoveryStatusCount(RecoveryStatus.RECOVERED, 4L)));

        when(activityLogService.getRecentLogs()).thenReturn(List.of(
                new ActivityLogResponse(1L, "admin@novaid.io", 1L, "USER_LOGIN", "admin@novaid.io",
                        "Logged in.", Instant.now())));

        AdminOverviewResponse overview = adminService.getOverview();

        assertThat(overview.totalUsers()).isEqualTo(12L);
        assertThat(overview.activeUsers()).isEqualTo(10L);
        assertThat(overview.suspendedUsers()).isEqualTo(2L);
        assertThat(overview.totalItems()).isEqualTo(12L);
        assertThat(overview.activeItems()).isEqualTo(7L);
        assertThat(overview.lostItems()).isEqualTo(2L);
        assertThat(overview.recoveredItems()).isEqualTo(3L);
        assertThat(overview.archivedItems()).isZero();
        assertThat(overview.totalRecoveryRequests()).isEqualTo(7L);
        assertThat(overview.pendingRecoveries()).isEqualTo(1L);
        assertThat(overview.acceptedRecoveries()).isEqualTo(2L);
        assertThat(overview.inProgressRecoveries()).isZero();
        assertThat(overview.recoveredRequests()).isEqualTo(4L);
        assertThat(overview.rejectedRecoveries()).isZero();
        assertThat(overview.recentLogs()).hasSize(1);

        verify(itemRepository, never()).count();
        verify(itemRepository, never()).countByStatus(any());
        verify(recoveryRequestRepository, never()).count();
        verify(recoveryRequestRepository, never()).countByStatus(any());
    }

    @Test
    void listUsersMapsItemCountsAndValidatesFilterAndPaginationParameters() {
        when(userRepository.findAll(
                ArgumentMatchers.<Specification<User>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(member)));
        when(itemRepository.countItemsByOwnerIds(List.of(2L)))
                .thenReturn(Collections.singletonList(new Object[] {2L, 4L}));

        PagedResponse<AdminUserSummaryResponse> users = adminService.listUsers(
                "alex", "ROLE_USER", true, 0, 20, "createdAt", "desc");
        assertThat(users.totalElements()).isEqualTo(1L);
        assertThat(users.content().get(0).itemCount()).isEqualTo(4L);

        assertThatThrownBy(() -> adminService.listUsers(null, "SUPERUSER", null, 0, 20, "createdAt", "desc"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> adminService.listUsers(null, null, null, -1, 20, "createdAt", "desc"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> adminService.listUsers(null, null, null, 0, 10, "password", "desc"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void toggleUserStatusBlocksAdminSuspensionAndLogsMemberToggle() {
        when(userRepository.findByEmailIgnoreCase("admin@novaid.io")).thenReturn(Optional.of(admin));
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(userRepository.findById(2L)).thenReturn(Optional.of(member));
        when(userRepository.save(member)).thenReturn(member);
        when(itemRepository.countByOwnerId(2L)).thenReturn(3L);

        assertThatThrownBy(() -> adminService.toggleUserStatus("admin@novaid.io", 1L))
                .isInstanceOf(BadRequestException.class);

        AdminUserSummaryResponse updated = adminService.toggleUserStatus("admin@novaid.io", 2L);
        assertThat(updated.active()).isFalse();
        assertThat(updated.status()).isEqualTo("SUSPENDED");
        assertThat(updated.itemCount()).isEqualTo(3L);
        verify(activityLogService).record(
                "admin@novaid.io",
                1L,
                "USER_STATUS_UPDATED",
                "alex@novaid.io",
                "Set user account status to SUSPENDED.");

        AdminUserSummaryResponse reactivated = adminService.toggleUserStatus("admin@novaid.io", 2L);
        assertThat(reactivated.active()).isTrue();
        assertThat(reactivated.status()).isEqualTo("ACTIVE");

        when(userRepository.findById(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> adminService.toggleUserStatus("admin@novaid.io", 999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void listItemsRecoveryRequestsAndActivityLogsValidateFiltersAndBounds() {
        DigitalItem item = new DigitalItem();
        ReflectionTestUtils.setField(item, "id", 10L);
        item.setOwner(member);
        item.setName("Laptop Pro");
        item.setCategory(ItemCategory.LAPTOPS);
        item.setStatus(ItemStatus.LOST);
        item.setLostModeActive(true);
        item.setUniqueItemCode("NVD-LP-101010");
        item.setPublicToken("tok_item_10");
        item.setBrand("Apple");
        item.setModel("M3");
        item.setDescription("Work laptop");

        RecoveryRequest request = new RecoveryRequest();
        ReflectionTestUtils.setField(request, "id", 20L);
        request.setItem(item);
        request.setOwner(member);
        request.setFinderName("Sam");
        request.setFinderEmail("sam@example.org");
        request.setMessage("Found laptop at cafe.");
        request.setSubmittedPublicToken("tok_item_10");
        request.setSubmissionFingerprint("fp");
        request.setStatus(RecoveryStatus.PENDING);

        when(itemRepository.findAll(
                ArgumentMatchers.<Specification<DigitalItem>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(item)));
        when(recoveryRequestRepository.findAll(
                ArgumentMatchers.<Specification<RecoveryRequest>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(request)));
        when(activityLogService.listLogs("ALL", "laptop", 0, 20))
                .thenReturn(new PagedResponse<>(List.of(), 0, 20, 0, 0, true, true));

        PagedResponse<AdminItemSummaryResponse> items = adminService.listItems(
                "laptop", "LAPTOPS", "LOST", 0, 20, "name", "asc");
        assertThat(items.totalElements()).isEqualTo(1L);
        assertThat(items.content().get(0).uniqueItemCode()).isEqualTo("NVD-LP-101010");

        PagedResponse<AdminRecoverySummaryResponse> recoveries = adminService.listRecoveryRequests(
                "PENDING", "Sam", 0, 20, "createdAt", "desc");
        assertThat(recoveries.totalElements()).isEqualTo(1L);
        assertThat(recoveries.content().get(0).finderName()).isEqualTo("Sam");

        adminService.listActivityLogs("ALL", "laptop", 0, 20);
        verify(activityLogService).listLogs("ALL", "laptop", 0, 20);

        assertThatThrownBy(() -> adminService.listItems(null, null, null, 0, 0, "createdAt", "desc"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> adminService.listItems(null, null, null, 0, 101, "createdAt", "desc"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> adminService.listItems(null, null, null, 0, 20, "createdAt", "diagonal"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> adminService.listRecoveryRequests("INVALID_STATE", null, 0, 20, "createdAt", "desc"))
                .isInstanceOf(BadRequestException.class);
    }

    private ItemStatusCount itemStatusCount(ItemStatus status, long total) {
        return new ItemStatusCount() {
            @Override
            public ItemStatus getStatus() {
                return status;
            }

            @Override
            public long getTotal() {
                return total;
            }
        };
    }

    private RecoveryStatusCount recoveryStatusCount(RecoveryStatus status, long total) {
        return new RecoveryStatusCount() {
            @Override
            public RecoveryStatus getStatus() {
                return status;
            }

            @Override
            public long getTotal() {
                return total;
            }
        };
    }
}
