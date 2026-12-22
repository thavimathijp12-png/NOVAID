package com.novaid.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.novaid.entity.DigitalItem;
import com.novaid.entity.ItemCategory;
import com.novaid.entity.ItemStatus;
import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.repository.DigitalItemRepository.ItemStatusCount;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class DigitalItemAggregateQueryTest {

    @Autowired
    private DigitalItemRepository itemRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void countStatusBreakdownByOwnerIdAggregatesEachStatusAndIsolatesOwners() {
        User ownerA = persistUser("owner.a@novaid.io", "Owner A");
        User ownerB = persistUser("owner.b@novaid.io", "Owner B");

        persistItem(ownerA, "NVD-LP-100001", "nvq_agg_a_1", ItemStatus.ACTIVE, false);
        persistItem(ownerA, "NVD-LP-100002", "nvq_agg_a_2", ItemStatus.ACTIVE, false);
        persistItem(ownerA, "NVD-WT-100003", "nvq_agg_a_3", ItemStatus.LOST, true);
        persistItem(ownerA, "NVD-DC-100004", "nvq_agg_a_4", ItemStatus.RECOVERED, false);
        persistItem(ownerA, "NVD-BG-100005", "nvq_agg_a_5", ItemStatus.ARCHIVED, false);

        persistItem(ownerB, "NVD-MP-200001", "nvq_agg_b_1", ItemStatus.LOST, true);

        Map<ItemStatus, Long> ownerABreakdown = toMap(
                itemRepository.countStatusBreakdownByOwnerId(ownerA.getId()));
        assertThat(ownerABreakdown.get(ItemStatus.ACTIVE)).isEqualTo(2L);
        assertThat(ownerABreakdown.get(ItemStatus.LOST)).isEqualTo(1L);
        assertThat(ownerABreakdown.get(ItemStatus.RECOVERED)).isEqualTo(1L);
        assertThat(ownerABreakdown.get(ItemStatus.ARCHIVED)).isEqualTo(1L);

        Map<ItemStatus, Long> ownerBBreakdown = toMap(
                itemRepository.countStatusBreakdownByOwnerId(ownerB.getId()));
        assertThat(ownerBBreakdown).containsExactlyEntriesOf(Map.of(ItemStatus.LOST, 1L));

        User emptyOwner = persistUser("owner.empty@novaid.io", "Empty Owner");
        assertThat(itemRepository.countStatusBreakdownByOwnerId(emptyOwner.getId())).isEmpty();
    }

    @Test
    void countAllStatusBreakdownAggregatesAcrossAllOwners() {
        User ownerA = persistUser("all.a@novaid.io", "All A");
        User ownerB = persistUser("all.b@novaid.io", "All B");

        persistItem(ownerA, "NVD-LP-300001", "nvq_all_1", ItemStatus.ACTIVE, false);
        persistItem(ownerA, "NVD-WT-300002", "nvq_all_2", ItemStatus.LOST, true);
        persistItem(ownerB, "NVD-MP-300003", "nvq_all_3", ItemStatus.LOST, true);
        persistItem(ownerB, "NVD-WL-300004", "nvq_all_4", ItemStatus.RECOVERED, false);

        Map<ItemStatus, Long> platformBreakdown = toMap(itemRepository.countAllStatusBreakdown());
        assertThat(platformBreakdown.get(ItemStatus.ACTIVE)).isEqualTo(1L);
        assertThat(platformBreakdown.get(ItemStatus.LOST)).isEqualTo(2L);
        assertThat(platformBreakdown.get(ItemStatus.RECOVERED)).isEqualTo(1L);
        assertThat(platformBreakdown.get(ItemStatus.ARCHIVED)).isNull();
    }

    private Map<ItemStatus, Long> toMap(java.util.List<ItemStatusCount> rows) {
        Map<ItemStatus, Long> result = new EnumMap<>(ItemStatus.class);
        for (ItemStatusCount row : rows) {
            result.put(row.getStatus(), row.getTotal());
        }
        return result;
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

    private void persistItem(
            User owner, String uniqueCode, String token, ItemStatus status, boolean lostActive) {
        DigitalItem item = new DigitalItem();
        item.setOwner(owner);
        item.setUniqueItemCode(uniqueCode);
        item.setPublicToken(token);
        item.setName("Item " + uniqueCode);
        item.setCategory(ItemCategory.LAPTOPS);
        item.setBrand("BrandX");
        item.setModel("ModelY");
        item.setDescription("Persistence aggregate query test item.");
        item.setStatus(status);
        item.setLostModeActive(lostActive);
        itemRepository.save(item);
    }
}
