package com.novaid.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.novaid.entity.DigitalItem;
import com.novaid.entity.ItemCategory;
import com.novaid.entity.ItemStatus;
import com.novaid.entity.RecoveryRequest;
import com.novaid.entity.RecoveryStatus;
import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.repository.RecoveryRequestRepository.RecoveryStatusCount;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class RecoveryRequestAggregateQueryTest {

    @Autowired
    private RecoveryRequestRepository recoveryRequestRepository;

    @Autowired
    private DigitalItemRepository itemRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void countStatusBreakdownByOwnerIdAggregatesAllStatusesAndIsolatesOwners() {
        User ownerA = persistUser("rec.a@novaid.io", "Owner A");
        User ownerB = persistUser("rec.b@novaid.io", "Owner B");
        User emptyOwner = persistUser("rec.empty@novaid.io", "Empty Owner");

        DigitalItem itemA = persistItem(ownerA, "NVD-LP-400001", "nvq_rec_a");
        DigitalItem itemB = persistItem(ownerB, "NVD-WT-400002", "nvq_rec_b");

        persistRecovery(itemA, ownerA, RecoveryStatus.PENDING, "fp1");
        persistRecovery(itemA, ownerA, RecoveryStatus.PENDING, "fp2");
        persistRecovery(itemA, ownerA, RecoveryStatus.ACCEPTED, "fp3");
        persistRecovery(itemA, ownerA, RecoveryStatus.IN_PROGRESS, "fp4");
        persistRecovery(itemA, ownerA, RecoveryStatus.RECOVERED, "fp5");
        persistRecovery(itemA, ownerA, RecoveryStatus.REJECTED, "fp6");

        persistRecovery(itemB, ownerB, RecoveryStatus.PENDING, "fp7");

        Map<RecoveryStatus, Long> ownerABreakdown = toMap(
                recoveryRequestRepository.countStatusBreakdownByOwnerId(ownerA.getId()));
        assertThat(ownerABreakdown.get(RecoveryStatus.PENDING)).isEqualTo(2L);
        assertThat(ownerABreakdown.get(RecoveryStatus.ACCEPTED)).isEqualTo(1L);
        assertThat(ownerABreakdown.get(RecoveryStatus.IN_PROGRESS)).isEqualTo(1L);
        assertThat(ownerABreakdown.get(RecoveryStatus.RECOVERED)).isEqualTo(1L);
        assertThat(ownerABreakdown.get(RecoveryStatus.REJECTED)).isEqualTo(1L);

        Map<RecoveryStatus, Long> ownerBBreakdown = toMap(
                recoveryRequestRepository.countStatusBreakdownByOwnerId(ownerB.getId()));
        assertThat(ownerBBreakdown).containsExactlyEntriesOf(Map.of(RecoveryStatus.PENDING, 1L));

        assertThat(recoveryRequestRepository.countStatusBreakdownByOwnerId(emptyOwner.getId())).isEmpty();
    }

    @Test
    void countAllStatusBreakdownAggregatesAcrossAllOwners() {
        User ownerA = persistUser("rec.all.a@novaid.io", "All A");
        User ownerB = persistUser("rec.all.b@novaid.io", "All B");

        DigitalItem itemA = persistItem(ownerA, "NVD-LP-400010", "nvq_all_a");
        DigitalItem itemB = persistItem(ownerB, "NVD-MP-400011", "nvq_all_b");

        persistRecovery(itemA, ownerA, RecoveryStatus.PENDING, "fp10");
        persistRecovery(itemA, ownerA, RecoveryStatus.ACCEPTED, "fp11");
        persistRecovery(itemB, ownerB, RecoveryStatus.ACCEPTED, "fp12");
        persistRecovery(itemB, ownerB, RecoveryStatus.RECOVERED, "fp13");

        Map<RecoveryStatus, Long> totals = toMap(recoveryRequestRepository.countAllStatusBreakdown());
        assertThat(totals.get(RecoveryStatus.PENDING)).isEqualTo(1L);
        assertThat(totals.get(RecoveryStatus.ACCEPTED)).isEqualTo(2L);
        assertThat(totals.get(RecoveryStatus.RECOVERED)).isEqualTo(1L);
        assertThat(totals.get(RecoveryStatus.IN_PROGRESS)).isNull();
        assertThat(totals.get(RecoveryStatus.REJECTED)).isNull();
    }

    private Map<RecoveryStatus, Long> toMap(List<RecoveryStatusCount> rows) {
        Map<RecoveryStatus, Long> map = new EnumMap<>(RecoveryStatus.class);
        for (RecoveryStatusCount row : rows) {
            map.put(row.getStatus(), row.getTotal());
        }
        return map;
    }

    private User persistUser(String email, String name) {
        User user = new User();
        user.setFullName(name);
        user.setEmail(email);
        user.setPassword("$2a$12$dummyHashForPersistenceTestOnly000000000000000000");
        user.setRole(Role.USER);
        user.setActive(true);
        return userRepository.save(user);
    }

    private DigitalItem persistItem(User owner, String code, String token) {
        DigitalItem item = new DigitalItem();
        item.setOwner(owner);
        item.setUniqueItemCode(code);
        item.setPublicToken(token);
        item.setName("Item " + code);
        item.setCategory(ItemCategory.LAPTOPS);
        item.setBrand("Brand");
        item.setModel("Model");
        item.setDescription("Recovery aggregate query test item.");
        item.setStatus(ItemStatus.LOST);
        item.setLostModeActive(true);
        return itemRepository.save(item);
    }

    private RecoveryRequest persistRecovery(
            DigitalItem item, User owner, RecoveryStatus status, String fingerprint) {
        RecoveryRequest req = new RecoveryRequest();
        req.setItem(item);
        req.setOwner(owner);
        req.setSubmittedPublicToken(item.getPublicToken());
        req.setFinderName("Finder");
        req.setFinderEmail("finder@example.org");
        req.setMessage("Found this item at reception desk.");
        req.setSubmissionFingerprint(fingerprint + "_" + System.nanoTime());
        req.setStatus(status);
        return recoveryRequestRepository.save(req);
    }
}
