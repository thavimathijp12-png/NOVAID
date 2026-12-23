package com.novaid.repository;

import static org.assertj.core.api.Assertions.assertThat;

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
class UserRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private UserRepository userRepository;

    @Test
    void lookupCountAndAdminSpecificationsFilterUsersAccurately() {
        persistUser("admin.repo@novaid.io", "Elena Admin", "Chennai", Role.ADMIN, true);
        persistUser("active.user@novaid.io", "Kiran User_50%", "Madurai", Role.USER, true);
        persistUser("suspended.user@novaid.io", "Meera Suspended", "Coimbatore", Role.USER, false);

        entityManager.flush();
        entityManager.clear();

        assertThat(userRepository.findByEmailIgnoreCase("active.user@novaid.io")).isPresent();
        assertThat(userRepository.existsByEmailIgnoreCase("suspended.user@novaid.io")).isTrue();
        assertThat(userRepository.existsByRole(Role.ADMIN)).isTrue();
        assertThat(userRepository.countByActiveTrue()).isEqualTo(2L);

        List<User> activeMembers = userRepository.findAll(
                UserSpecifications.adminWithFilters(null, Role.USER, true));
        assertThat(activeMembers).extracting(User::getEmail).containsExactly("active.user@novaid.io");

        // Underscore and percent in search query must be treated as literals, not SQL wildcards
        List<User> literalUnderscoreMatch = userRepository.findAll(
                UserSpecifications.adminWithFilters("50%", null, null));
        assertThat(literalUnderscoreMatch).extracting(User::getEmail).containsExactly("active.user@novaid.io");

        List<User> cityMatch = userRepository.findAll(
                UserSpecifications.adminWithFilters("coimba", Role.USER, false),
                PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "fullName"))).getContent();
        assertThat(cityMatch).extracting(User::getEmail).containsExactly("suspended.user@novaid.io");
    }

    private User persistUser(String email, String fullName, String city, Role role, boolean active) {
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setCity(city);
        user.setPassword("$2a$12$dummyHashForUserRepositoryTest0000000000000000000");
        user.setRole(role);
        user.setActive(active);
        return userRepository.save(user);
    }
}
