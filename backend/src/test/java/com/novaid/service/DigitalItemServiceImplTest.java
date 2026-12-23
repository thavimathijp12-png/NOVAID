package com.novaid.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.novaid.config.AppProperties;
import com.novaid.dto.CreateItemRequest;
import com.novaid.dto.ItemResponse;
import com.novaid.dto.LostModeRequest;
import com.novaid.dto.PublicQrItemResponse;
import com.novaid.dto.QrDetailsResponse;
import com.novaid.dto.UpdateItemRequest;
import com.novaid.entity.DigitalItem;
import com.novaid.entity.ItemCategory;
import com.novaid.entity.ItemStatus;
import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.exception.BadRequestException;
import com.novaid.exception.ResourceNotFoundException;
import com.novaid.exception.UnauthorizedOperationException;
import com.novaid.repository.DigitalItemRepository;
import com.novaid.repository.RecoveryRequestRepository;
import com.novaid.repository.UserRepository;
import com.novaid.service.impl.DigitalItemServiceImpl;
import com.novaid.service.impl.ZxingQrCodeServiceImpl;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class DigitalItemServiceImplTest {

    private static final byte[] PNG_BYTES = new byte[] {
            (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D
    };

    @TempDir
    Path tempDir;

    private DigitalItemRepository itemRepository;
    private RecoveryRequestRepository recoveryRequestRepository;
    private UserRepository userRepository;
    private NotificationService notificationService;
    private ActivityLogService activityLogService;
    private DigitalItemServiceImpl itemService;
    private User owner;
    private User otherUser;

    @BeforeEach
    void setUp() {
        itemRepository = mock(DigitalItemRepository.class);
        recoveryRequestRepository = mock(RecoveryRequestRepository.class);
        userRepository = mock(UserRepository.class);
        notificationService = mock(NotificationService.class);
        activityLogService = mock(ActivityLogService.class);

        AppProperties props = new AppProperties();
        props.getStorage().setUploadDir(tempDir.toString());
        QrCodeService qrCodeService = new ZxingQrCodeServiceImpl(props);
        itemService = new DigitalItemServiceImpl(
                itemRepository,
                recoveryRequestRepository,
                userRepository,
                qrCodeService,
                notificationService,
                activityLogService,
                props);

        owner = new User();
        ReflectionTestUtils.setField(owner, "id", 1L);
        owner.setFullName("Alex Mercer");
        owner.setEmail("alex@novaid.io");
        owner.setRole(Role.USER);
        owner.setActive(true);

        otherUser = new User();
        ReflectionTestUtils.setField(otherUser, "id", 2L);
        otherUser.setFullName("Marcus Chen");
        otherUser.setEmail("marcus@novaid.io");
        otherUser.setRole(Role.USER);
        otherUser.setActive(true);
    }

    @Test
    void createItemAssociatesAuthenticatedOwnerAndGeneratesCode() {
        when(userRepository.findByEmailIgnoreCase("alex@novaid.io")).thenReturn(Optional.of(owner));
        when(itemRepository.existsByUniqueItemCode(any())).thenReturn(false);
        when(itemRepository.existsByPublicToken(any())).thenReturn(false);
        when(itemRepository.save(any(DigitalItem.class))).thenAnswer(inv -> {
            DigitalItem saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 10L);
            return saved;
        });

        CreateItemRequest req = new CreateItemRequest(
                "  MacBook Pro 14  ",
                ItemCategory.LAPTOPS,
                " Apple ",
                " M3 Pro ",
                " Space Black workstation in charcoal sleeve. ",
                null,
                true,
                "  Please contact desk ");

        ItemResponse response = itemService.createItem("alex@novaid.io", req);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.uniqueItemCode()).startsWith("NVD-LP-");
        assertThat(response.publicToken()).startsWith("nvq_");
        assertThat(response.name()).isEqualTo("MacBook Pro 14");
        assertThat(response.category()).isEqualTo("Laptops");
        assertThat(response.status()).isEqualTo(ItemStatus.ACTIVE);
        assertThat(response.lostModeActive()).isFalse();
        assertThat(response.lostMessage()).isEqualTo("Please contact desk");
    }

    @Test
    void ownershipCheckBlocksCrossUserAccessAndMissingItemsReturnNotFound() {
        DigitalItem item = new DigitalItem();
        ReflectionTestUtils.setField(item, "id", 55L);
        item.setOwner(owner);
        item.setCategory(ItemCategory.WALLETS);

        when(userRepository.findByEmailIgnoreCase("marcus@novaid.io")).thenReturn(Optional.of(otherUser));
        when(itemRepository.findById(55L)).thenReturn(Optional.of(item));
        when(itemRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> itemService.getMyItemById("marcus@novaid.io", 55L))
                .isInstanceOf(UnauthorizedOperationException.class);
        assertThatThrownBy(() -> itemService.deleteMyItem("marcus@novaid.io", 55L))
                .isInstanceOf(UnauthorizedOperationException.class);
        assertThatThrownBy(() -> itemService.getMyItemById("marcus@novaid.io", 999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void uploadAndDeleteCleanUpLocalStoredImageFiles() throws Exception {
        DigitalItem item = new DigitalItem();
        ReflectionTestUtils.setField(item, "id", 77L);
        item.setOwner(owner);
        item.setName("Field Watch");
        item.setCategory(ItemCategory.WATCHES);
        item.setBrand("Seiko");
        item.setModel("SPB155");
        item.setDescription("Stainless steel watch on nylon strap.");

        when(userRepository.findByEmailIgnoreCase("alex@novaid.io")).thenReturn(Optional.of(owner));
        when(itemRepository.findById(77L)).thenReturn(Optional.of(item));
        when(itemRepository.save(any(DigitalItem.class))).thenAnswer(inv -> inv.getArgument(0));

        MockMultipartFile file = new MockMultipartFile("file", "watch.png", "image/png", PNG_BYTES);
        ItemResponse uploaded = itemService.uploadItemImage("alex@novaid.io", 77L, file);

        assertThat(uploaded.imageUrl()).startsWith("/api/items/77/image?file=item-77-");
        String fileName = uploaded.imageUrl().substring("/api/items/77/image?file=".length());
        Path storedFile = tempDir.resolve(fileName);
        assertThat(Files.exists(storedFile)).isTrue();

        itemService.updateMyItem("alex@novaid.io", 77L, new UpdateItemRequest(
                "Field Watch",
                ItemCategory.WATCHES,
                "Seiko",
                "SPB155",
                "Stainless steel watch on nylon strap.",
                "",
                ItemStatus.ARCHIVED,
                true,
                null));
        assertThat(Files.exists(storedFile)).isFalse();
        assertThat(item.getStatus()).isEqualTo(ItemStatus.ARCHIVED);

        itemService.deleteMyItem("alex@novaid.io", 77L);
        verify(itemRepository).delete(item);
    }

    @Test
    void listMyItemsRejectsInvalidPaginationAndSortingParameters() {
        when(userRepository.findByEmailIgnoreCase("alex@novaid.io")).thenReturn(Optional.of(owner));

        assertThatThrownBy(() -> itemService.listMyItems("alex@novaid.io", null, null, null, -1, 10, "updatedAt", "desc"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> itemService.listMyItems("alex@novaid.io", null, null, null, 0, 101, "updatedAt", "desc"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> itemService.listMyItems("alex@novaid.io", null, null, null, 0, 10, "owner.password", "desc"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> itemService.listMyItems("alex@novaid.io", null, null, null, 0, 10, "name", "sideways"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void regenerateQrTokenRotatesTokenAndResolvePublicQrMasksHiddenDetails() {
        DigitalItem item = new DigitalItem();
        ReflectionTestUtils.setField(item, "id", 88L);
        item.setOwner(owner);
        item.setUniqueItemCode("NVD-WL-123456");
        item.setPublicToken("nvq_oldtoken1234567890abcdef");
        item.setName("Leather Wallet");
        item.setCategory(ItemCategory.WALLETS);
        item.setBrand("Bellroy");
        item.setModel("Hide & Seek");
        item.setDescription("Sensitive engraved note");
        item.setShowPublicDescription(false);
        item.setImageUrl("/api/items/88/image?file=item-88-secret.png");

        when(userRepository.findByEmailIgnoreCase("alex@novaid.io")).thenReturn(Optional.of(owner));
        when(itemRepository.findById(88L)).thenReturn(Optional.of(item));
        when(itemRepository.existsByPublicToken(any())).thenReturn(false);
        when(itemRepository.save(any(DigitalItem.class))).thenAnswer(inv -> inv.getArgument(0));
        when(itemRepository.findByPublicToken("nvq_oldtoken1234567890abcdef")).thenReturn(Optional.empty());

        QrDetailsResponse rotated = itemService.regenerateQrToken("alex@novaid.io", 88L);
        assertThat(rotated.publicToken()).startsWith("nvq_");
        assertThat(rotated.publicToken()).isNotEqualTo("nvq_oldtoken1234567890abcdef");
        assertThat(rotated.qrImageUrl()).startsWith("data:image/png;base64,");

        assertThatThrownBy(() -> itemService.resolvePublicQr("nvq_oldtoken1234567890abcdef"))
                .isInstanceOf(ResourceNotFoundException.class);

        when(itemRepository.findByPublicToken(rotated.publicToken())).thenReturn(Optional.of(item));
        PublicQrItemResponse publicView = itemService.resolvePublicQr(rotated.publicToken());
        assertThat(publicView.description()).isEqualTo("Protected item description hidden by owner.");
        assertThat(publicView.imageUrl()).isNull();
        assertThat(publicView.ownerAlias()).isEqualTo("Verified NOVAID Owner");
    }

    @Test
    void toggleLostModeUpdatesStatusLostAtAndBlocksArchivedItems() {
        DigitalItem item = new DigitalItem();
        ReflectionTestUtils.setField(item, "id", 91L);
        item.setOwner(owner);
        item.setUniqueItemCode("NVD-LP-999111");
        item.setPublicToken("nvq_999111222333444555666777");
        item.setName("MacBook Pro");
        item.setCategory(ItemCategory.LAPTOPS);
        item.setBrand("Apple");
        item.setModel("M3");
        item.setDescription("Workstation laptop");
        item.setStatus(ItemStatus.ACTIVE);

        when(userRepository.findByEmailIgnoreCase("alex@novaid.io")).thenReturn(Optional.of(owner));
        when(itemRepository.findById(91L)).thenReturn(Optional.of(item));
        when(itemRepository.save(any(DigitalItem.class))).thenAnswer(inv -> inv.getArgument(0));

        Instant lostDate = Instant.parse("2026-12-20T12:00:00Z");
        ItemResponse activated = itemService.toggleLostMode(
                "alex@novaid.io", 91L, new LostModeRequest(true, lostDate, " Left at Gate B14 "));

        assertThat(activated.lostModeActive()).isTrue();
        assertThat(activated.status()).isEqualTo(ItemStatus.LOST);
        assertThat(activated.lostAt()).isEqualTo(lostDate);
        assertThat(activated.lostMessage()).isEqualTo("Left at Gate B14");

        ItemResponse deactivated = itemService.toggleLostMode(
                "alex@novaid.io", 91L, new LostModeRequest(false, null, null));

        assertThat(deactivated.lostModeActive()).isFalse();
        assertThat(deactivated.status()).isEqualTo(ItemStatus.ACTIVE);
        assertThat(deactivated.lostAt()).isNull();

        item.setStatus(ItemStatus.ARCHIVED);
        assertThatThrownBy(() -> itemService.toggleLostMode(
                "alex@novaid.io", 91L, new LostModeRequest(true, null, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void uploadItemImageCleansUpStagedFileAndPreservesPreviousImageWhenSaveFails() throws Exception {
        Path existingFile = tempDir.resolve("item-78-existing.png");
        Files.write(existingFile, PNG_BYTES);

        DigitalItem item = new DigitalItem();
        ReflectionTestUtils.setField(item, "id", 78L);
        item.setOwner(owner);
        item.setImageUrl("/api/items/78/image?file=item-78-existing.png");

        when(userRepository.findByEmailIgnoreCase("alex@novaid.io")).thenReturn(Optional.of(owner));
        when(itemRepository.findById(78L)).thenReturn(Optional.of(item));
        when(itemRepository.save(any(DigitalItem.class)))
                .thenThrow(new DataIntegrityViolationException("Simulated DB persistence failure"));

        MockMultipartFile replacement = new MockMultipartFile(
                "file", "new-watch.png", "image/png", PNG_BYTES);

        assertThatThrownBy(() -> itemService.uploadItemImage("alex@novaid.io", 78L, replacement))
                .isInstanceOf(DataIntegrityViolationException.class);

        // Previous stored image remains intact and staged replacement file was deleted
        assertThat(Files.exists(existingFile)).isTrue();
        try (var stream = Files.list(tempDir)) {
            assertThat(stream.toList()).containsExactly(existingFile);
        }
    }

    @Test
    void uploadItemImageRegistersRollbackCleanupAndDefersOldFileDeletionUntilCommit() throws Exception {
        Path originalFile = tempDir.resolve("item-79-original.png");
        Files.write(originalFile, PNG_BYTES);

        DigitalItem item = new DigitalItem();
        ReflectionTestUtils.setField(item, "id", 79L);
        item.setOwner(owner);
        item.setCategory(ItemCategory.WATCHES);
        item.setImageUrl("/api/items/79/image?file=item-79-original.png");

        when(userRepository.findByEmailIgnoreCase("alex@novaid.io")).thenReturn(Optional.of(owner));
        when(itemRepository.findById(79L)).thenReturn(Optional.of(item));
        when(itemRepository.save(any(DigitalItem.class))).thenAnswer(inv -> inv.getArgument(0));

        // 1. Simulate active transaction rollback: new upload is deleted, original remains
        TransactionSynchronizationManager.initSynchronization();
        try {
            ItemResponse rolledBackUpload = itemService.uploadItemImage(
                    "alex@novaid.io",
                    79L,
                    new MockMultipartFile("file", "rollback.png", "image/png", PNG_BYTES));
            String stagedName = rolledBackUpload.imageUrl().substring("/api/items/79/image?file=".length());
            Path stagedPath = tempDir.resolve(stagedName);

            assertThat(Files.exists(stagedPath)).isTrue();
            assertThat(Files.exists(originalFile)).isTrue();

            List<TransactionSynchronization> syncs = TransactionSynchronizationManager.getSynchronizations();
            for (TransactionSynchronization sync : syncs) {
                sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
            }

            assertThat(Files.exists(stagedPath)).isFalse();
            assertThat(Files.exists(originalFile)).isTrue();
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }

        // 2. Simulate active transaction commit: new upload remains, original is cleaned up post-commit
        item.setImageUrl("/api/items/79/image?file=item-79-original.png");
        TransactionSynchronizationManager.initSynchronization();
        try {
            ItemResponse committedUpload = itemService.uploadItemImage(
                    "alex@novaid.io",
                    79L,
                    new MockMultipartFile("file", "commit.png", "image/png", PNG_BYTES));
            String newName = committedUpload.imageUrl().substring("/api/items/79/image?file=".length());
            Path newPath = tempDir.resolve(newName);

            // Before commit completes, previous image has not yet been removed
            assertThat(Files.exists(originalFile)).isTrue();
            assertThat(Files.exists(newPath)).isTrue();

            for (TransactionSynchronization sync : TransactionSynchronizationManager.getSynchronizations()) {
                sync.afterCommit();
                sync.afterCompletion(TransactionSynchronization.STATUS_COMMITTED);
            }

            assertThat(Files.exists(originalFile)).isFalse();
            assertThat(Files.exists(newPath)).isTrue();
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void validatesListBoundsSortAndCrossUserDeleteRejection() {
        DigitalItem owned = new DigitalItem();
        ReflectionTestUtils.setField(owned, "id", 81L);
        owned.setOwner(owner);
        owned.setName("Travel Camera");
        owned.setCategory(ItemCategory.OTHER_PERSONAL_BELONGINGS);

        when(userRepository.findByEmailIgnoreCase("alex@novaid.io")).thenReturn(Optional.of(owner));
        when(userRepository.findByEmailIgnoreCase("marcus@novaid.io")).thenReturn(Optional.of(otherUser));
        when(itemRepository.findById(81L)).thenReturn(Optional.of(owned));

        assertThatThrownBy(() -> itemService.deleteMyItem("marcus@novaid.io", 81L))
                .isInstanceOf(UnauthorizedOperationException.class);

        assertThatThrownBy(() -> itemService.listMyItems("alex@novaid.io", null, null, null, -1, 10, "name", "asc"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> itemService.listMyItems("alex@novaid.io", null, null, null, 0, 200, "name", "asc"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> itemService.listMyItems("alex@novaid.io", null, null, null, 0, 10, "invalidField", "asc"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> itemService.listMyItems("alex@novaid.io", null, null, null, 0, 10, "name", "sideways"))
                .isInstanceOf(BadRequestException.class);
    }
}
