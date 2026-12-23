package com.novaid.service.impl;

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
import com.novaid.repository.DigitalItemSpecifications;
import com.novaid.repository.RecoveryRequestRepository;
import com.novaid.repository.RecoveryRequestRepository.RecoveryStatusCount;
import com.novaid.repository.RecoveryRequestSpecifications;
import com.novaid.repository.UserRepository;
import com.novaid.repository.UserSpecifications;
import com.novaid.service.ActivityLogService;
import com.novaid.service.AdminService;
import com.novaid.util.CsvExportUtil;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminServiceImpl implements AdminService {

    private static final Logger log = LoggerFactory.getLogger(AdminServiceImpl.class);
    private static final Set<String> USER_SORT_FIELDS =
            Set.of("createdAt", "updatedAt", "fullName", "email", "role", "active");
    private static final Set<String> ITEM_SORT_FIELDS =
            Set.of("createdAt", "updatedAt", "name", "category", "status", "uniqueItemCode");
    private static final Set<String> RECOVERY_SORT_FIELDS =
            Set.of("createdAt", "updatedAt", "status");

    private final UserRepository userRepository;
    private final DigitalItemRepository itemRepository;
    private final RecoveryRequestRepository recoveryRequestRepository;
    private final ActivityLogService activityLogService;

    public AdminServiceImpl(
            UserRepository userRepository,
            DigitalItemRepository itemRepository,
            RecoveryRequestRepository recoveryRequestRepository,
            ActivityLogService activityLogService) {
        this.userRepository = userRepository;
        this.itemRepository = itemRepository;
        this.recoveryRequestRepository = recoveryRequestRepository;
        this.activityLogService = activityLogService;
    }

    @Override
    @Transactional(readOnly = true)
    public AdminOverviewResponse getOverview() {
        long totalUsers = userRepository.count();
        long activeUsers = userRepository.countByActiveTrue();
        long suspendedUsers = Math.max(0L, totalUsers - activeUsers);

        Map<ItemStatus, Long> itemCounts = new EnumMap<>(ItemStatus.class);
        long totalItems = 0L;
        for (ItemStatusCount row : itemRepository.countAllStatusBreakdown()) {
            itemCounts.put(row.getStatus(), row.getTotal());
            totalItems += row.getTotal();
        }
        long activeItems = itemCounts.getOrDefault(ItemStatus.ACTIVE, 0L);
        long lostItems = itemRepository.countAllLostItems();
        long recoveredItems = itemCounts.getOrDefault(ItemStatus.RECOVERED, 0L);
        long archivedItems = itemCounts.getOrDefault(ItemStatus.ARCHIVED, 0L);

        Map<RecoveryStatus, Long> recoveryCounts = new EnumMap<>(RecoveryStatus.class);
        long totalRecoveryRequests = 0L;
        for (RecoveryStatusCount row : recoveryRequestRepository.countAllStatusBreakdown()) {
            recoveryCounts.put(row.getStatus(), row.getTotal());
            totalRecoveryRequests += row.getTotal();
        }
        long pendingRecoveries = recoveryCounts.getOrDefault(RecoveryStatus.PENDING, 0L);
        long acceptedRecoveries = recoveryCounts.getOrDefault(RecoveryStatus.ACCEPTED, 0L);
        long inProgressRecoveries = recoveryCounts.getOrDefault(RecoveryStatus.IN_PROGRESS, 0L);
        long recoveredRequests = recoveryCounts.getOrDefault(RecoveryStatus.RECOVERED, 0L);
        long rejectedRecoveries = recoveryCounts.getOrDefault(RecoveryStatus.REJECTED, 0L);

        List<ActivityLogResponse> recentLogs = activityLogService.getRecentLogs();

        return new AdminOverviewResponse(
                totalUsers,
                activeUsers,
                suspendedUsers,
                totalItems,
                activeItems,
                lostItems,
                recoveredItems,
                archivedItems,
                totalRecoveryRequests,
                pendingRecoveries,
                acceptedRecoveries,
                inProgressRecoveries,
                recoveredRequests,
                rejectedRecoveries,
                recentLogs);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<AdminUserSummaryResponse> listUsers(
            String search, String role, Boolean active, int page, int size, String sortBy, String sortDir) {
        Pageable pageable = buildPageable(page, size, sortBy, sortDir, "createdAt", USER_SORT_FIELDS);
        Role parsedRole = parseOptionalRole(role);

        Page<User> usersPage = userRepository.findAll(
                UserSpecifications.adminWithFilters(search, parsedRole, active), pageable);

        List<Long> ownerIds = usersPage.getContent().stream().map(User::getId).toList();
        Map<Long, Long> itemCounts = new HashMap<>();
        if (!ownerIds.isEmpty()) {
            for (Object[] row : itemRepository.countItemsByOwnerIds(ownerIds)) {
                itemCounts.put((Long) row[0], (Long) row[1]);
            }
        }

        Page<AdminUserSummaryResponse> mapped = usersPage.map(
                u -> AdminUserSummaryResponse.from(u, itemCounts.getOrDefault(u.getId(), 0L)));
        return PagedResponse.from(mapped);
    }

    @Override
    @Transactional
    public AdminUserSummaryResponse toggleUserStatus(String adminEmail, Long userId) {
        User admin = userRepository.findByEmailIgnoreCase(
                        adminEmail == null ? "" : adminEmail.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated admin not found."));

        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        if (target.getRole() == Role.ADMIN) {
            throw new BadRequestException("Cannot suspend an administrator account.");
        }

        target.setActive(!target.isActive());
        User saved = userRepository.save(target);
        String newStatus = saved.isActive() ? "ACTIVE" : "SUSPENDED";

        activityLogService.record(
                admin.getEmail(),
                admin.getId(),
                "USER_STATUS_UPDATED",
                saved.getEmail(),
                "Set user account status to " + newStatus + ".");
        log.info("Admin id={} set userId={} active={}", admin.getId(), saved.getId(), saved.isActive());

        long itemCount = itemRepository.countByOwnerId(saved.getId());
        return AdminUserSummaryResponse.from(saved, itemCount);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<AdminItemSummaryResponse> listItems(
            String search, String category, String status, int page, int size, String sortBy, String sortDir) {
        Pageable pageable = buildPageable(page, size, sortBy, sortDir, "createdAt", ITEM_SORT_FIELDS);
        ItemCategory parsedCategory = (category == null || category.isBlank() || "ALL".equalsIgnoreCase(category.trim()))
                ? null
                : ItemCategory.fromValue(category);
        ItemStatus parsedStatus = (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status.trim()))
                ? null
                : ItemStatus.fromValue(status);

        Page<DigitalItem> items = itemRepository.findAll(
                DigitalItemSpecifications.adminWithFilters(search, parsedCategory, parsedStatus), pageable);
        return PagedResponse.from(items.map(AdminItemSummaryResponse::from));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<AdminRecoverySummaryResponse> listRecoveryRequests(
            String status, String search, int page, int size, String sortBy, String sortDir) {
        Pageable pageable = buildPageable(page, size, sortBy, sortDir, "createdAt", RECOVERY_SORT_FIELDS);
        RecoveryStatus parsedStatus = (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status.trim()))
                ? null
                : RecoveryStatus.fromValue(status);

        Page<RecoveryRequest> requests = recoveryRequestRepository.findAll(
                RecoveryRequestSpecifications.adminWithFilters(parsedStatus, search), pageable);
        return PagedResponse.from(requests.map(AdminRecoverySummaryResponse::from));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ActivityLogResponse> listActivityLogs(String action, String search, int page, int size) {
        return activityLogService.listLogs(action, search, page, size);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] exportActivityLogsCsv(String action, String search) {
        List<String> headers = List.of(
                "id", "timestamp", "action", "actorEmail", "actorUserId", "target", "detail");
        List<List<String>> rows = new ArrayList<>();
        int maxPages = 5;
        for (int page = 0; page < maxPages; page++) {
            PagedResponse<ActivityLogResponse> chunk = activityLogService.listLogs(action, search, page, 100);
            for (ActivityLogResponse entry : chunk.content()) {
                rows.add(List.of(
                        entry.id() == null ? "" : String.valueOf(entry.id()),
                        entry.timestamp() == null ? "" : entry.timestamp().toString(),
                        entry.action() == null ? "" : entry.action(),
                        entry.actorEmail() == null ? "" : entry.actorEmail(),
                        entry.actorUserId() == null ? "" : String.valueOf(entry.actorUserId()),
                        entry.target() == null ? "" : entry.target(),
                        entry.detail() == null ? "" : entry.detail()));
            }
            if (chunk.last() || chunk.content().isEmpty()) {
                break;
            }
        }
        return CsvExportUtil.toUtf8Csv(headers, rows);
    }

    private Role parseOptionalRole(String role) {
        if (role == null || role.isBlank() || "ALL".equalsIgnoreCase(role.trim())) {
            return null;
        }
        String normalized = role.trim().toUpperCase(Locale.ROOT);
        if (normalized.startsWith("ROLE_")) {
            normalized = normalized.substring("ROLE_".length());
        }
        return switch (normalized) {
            case "USER" -> Role.USER;
            case "ADMIN" -> Role.ADMIN;
            default -> throw new BadRequestException("Unsupported role filter: " + role);
        };
    }

    private Pageable buildPageable(
            int page,
            int size,
            String sortBy,
            String sortDir,
            String defaultSortBy,
            Set<String> allowedSortFields) {
        if (page < 0) {
            throw new BadRequestException("Page index must not be negative.");
        }
        if (size < 1 || size > 100) {
            throw new BadRequestException("Page size must be between 1 and 100.");
        }
        String field = (sortBy == null || sortBy.isBlank()) ? defaultSortBy : sortBy.trim();
        if (!allowedSortFields.contains(field)) {
            throw new BadRequestException("Unsupported sort field: " + field);
        }
        Sort.Direction direction;
        if (sortDir == null || sortDir.isBlank() || "desc".equalsIgnoreCase(sortDir.trim())) {
            direction = Sort.Direction.DESC;
        } else if ("asc".equalsIgnoreCase(sortDir.trim())) {
            direction = Sort.Direction.ASC;
        } else {
            throw new BadRequestException("Unsupported sort direction: " + sortDir);
        }
        return PageRequest.of(page, size, Sort.by(direction, field));
    }
}
