package com.novaid.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.novaid.entity.ActivityLog;
import com.novaid.entity.DigitalItem;
import com.novaid.entity.ItemCategory;
import com.novaid.entity.ItemStatus;
import com.novaid.entity.RecoveryRequest;
import com.novaid.entity.RecoveryStatus;
import com.novaid.entity.Role;
import com.novaid.entity.User;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class SpecificationsPersistenceTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DigitalItemRepository itemRepository;

    @Autowired
    private RecoveryRequestRepository recoveryRequestRepository;

    @Autowired
    private ActivityLogRepository activityLogRepository;

    @Test
    void itemAndRecoverySpecificationsFilterSafelyAndEscapeLikeWildcards() {
        User alice = persistUser("alice@novaid.io", "Alice Spec", "Seattle", Role.USER, true);
        User bob = persistUser("bob.owner@novaid.io", "Bob Plain", "Austin", Role.ADMIN, false);

        DigitalItem laptop = persistItem(
                alice, "NVD-LP-700001", "nvq_spec_1", "100% Genuine Laptop",
                ItemCategory.LAPTOPS, "Dell_XPS", ItemStatus.ACTIVE);
        DigitalItem wallet = persistItem(
                bob, "NVD-WL-700002", "nvq_spec_2", "Carbon Wallet",
                ItemCategory.WALLETS, "Ridge", ItemStatus.LOST);

        persistRecovery(laptop, alice, "Clara Finder", "clara@example.org", RecoveryStatus.PENDING);
        persistRecovery(wallet, bob, "Derek_50%", "derek@example.org", RecoveryStatus.ACCEPTED);

        entityManager.flush();
        entityManager.clear();

        // Owner isolation + category + status
        List<DigitalItem> aliceLaptops = itemRepository.findAll(
                DigitalItemSpecifications.ownedByWithFilters(alice.getId(), null, ItemCategory.LAPTOPS, ItemStatus.ACTIVE));
        assertThat(aliceLaptops).extracting(DigitalItem::getUniqueItemCode).containsExactly("NVD-LP-700001");

        // Literal '%' wildcard matches only "100% Genuine Laptop", not "Carbon Wallet"
        List<DigitalItem> percentSearch = itemRepository.findAll(
                DigitalItemSpecifications.adminWithFilters("%", null, null));
        assertThat(percentSearch).extracting(DigitalItem::getUniqueItemCode).containsExactly("NVD-LP-700001");

        // Literal '_' wildcard matches only "Dell_XPS"
        List<DigitalItem> underscoreSearch = itemRepository.findAll(
                DigitalItemSpecifications.ownedByWithFilters(alice.getId(), "_", null, null));
        assertThat(underscoreSearch).extracting(DigitalItem::getUniqueItemCode).containsExactly("NVD-LP-700001");

        // RecoveryRequest owner + status + admin escaped search
        List<RecoveryRequest> alicePending = recoveryRequestRepository.findAll(
                RecoveryRequestSpecifications.ownedByWithFilters(alice.getId(), laptop.getId(), RecoveryStatus.PENDING));
        assertThat(alicePending).hasSize(1);
        assertThat(alicePending.get(0).getFinderName()).isEqualTo("Clara Finder");

        List<RecoveryRequest> wildcardFinder = recoveryRequestRepository.findAll(
                RecoveryRequestSpecifications.adminWithFilters(RecoveryStatus.ACCEPTED, "_50%"));
        assertThat(wildcardFinder).hasSize(1);
        assertThat(wildcardFinder.get(0).getFinderName()).isEqualTo("Derek_50%");
    }

    @Test
    void userAndActivityLogSpecificationsSupportRolesStatesWildcardEscapingAndAllAction() {
        persistUser("carol@novaid.io", "Carol Active", "Denver", Role.USER, true);
        persistUser("dana_ops@novaid.io", "Dana Admin", "Boston", Role.ADMIN, false);

        persistLog("admin@novaid.io", "ITEM_REGISTERED", "NVD-LP-1", "Registered 100% verified item.");
        persistLog("carol@novaid.io", "USER_LOGIN", "carol@novaid.io", "Standard login session.");

        entityManager.flush();
        entityManager.clear();

        List<User> admins = userRepository.findAll(
                UserSpecifications.adminWithFilters("_ops", Role.ADMIN, false));
        assertThat(admins).extracting(User::getEmail).containsExactly("dana_ops@novaid.io");

        List<ActivityLog> allLogs = activityLogRepository.findAll(
                ActivityLogSpecifications.withFilters("all", "%"),
                PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "timestamp"))).getContent();
        assertThat(allLogs).hasSize(1);
        assertThat(allLogs.get(0).getAction()).isEqualTo("ITEM_REGISTERED");

        List<ActivityLog> loginLogs = activityLogRepository.findAll(
                ActivityLogSpecifications.withFilters("user_login", "carol"));
        assertThat(loginLogs).hasSize(1);
        assertThat(loginLogs.get(0).getTarget()).isEqualTo("carol@novaid.io");
    }

    private User persistUser(String email, String name, String city, Role role, boolean active) {
        User user = new User();
        user.setFullName(name);
        user.setEmail(email);
        user.setCity(city);
        user.setPassword("$2a$12$dummyHashForPersistenceTestOnly000000000000000000");
        user.setRole(role);
        user.setActive(active);
        return userRepository.save(user);
    }

    private DigitalItem persistItem(
            User owner,
            String code,
            String token,
            String name,
            ItemCategory category,
            String brand,
            ItemStatus status) {
        DigitalItem item = new DigitalItem();
        item.setOwner(owner);
        item.setUniqueItemCode(code);
        item.setPublicToken(token);
        item.setName(name);
        item.setCategory(category);
        item.setBrand(brand);
        item.setModel("Pro");
        item.setDescription("Specification persistence test item description.");
        item.setStatus(status);
        item.setLostModeActive(status == ItemStatus.LOST);
        return itemRepository.save(item);
    }

    private RecoveryRequest persistRecovery(
            DigitalItem item, User owner, String finderName, String finderEmail, RecoveryStatus status) {
        RecoveryRequest req = new RecoveryRequest();
        req.setItem(item);
        req.setOwner(owner);
        req.setSubmittedPublicToken(item.getPublicToken());
        req.setFinderName(finderName);
        req.setFinderEmail(finderEmail);
        req.setMessage("Found near library desk with matching sleeve.");
        req.setSubmissionFingerprint("fp_" + System.nanoTime());
        req.setStatus(status);
        return recoveryRequestRepository.save(req);
    }

    private ActivityLog persistLog(String email, String action, String target, String detail) {
        ActivityLog log = new ActivityLog();
        log.setActorEmail(email);
        log.setActorUserId(1L);
        log.setAction(action);
        log.setTarget(target);
        log.setDetail(detail);
        return activityLogRepository.save(log);
    }
}
