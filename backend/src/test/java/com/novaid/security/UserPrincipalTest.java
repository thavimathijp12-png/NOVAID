package com.novaid.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.novaid.entity.Role;
import com.novaid.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class UserPrincipalTest {

    @Test
    void mapsActiveAndSuspendedStateAndRoleAuthoritiesCorrectly() {
        User activeUser = new User();
        ReflectionTestUtils.setField(activeUser, "id", 7L);
        activeUser.setFullName("Active Member");
        activeUser.setEmail("active@novaid.io");
        activeUser.setPassword("hash");
        activeUser.setRole(Role.USER);
        activeUser.setActive(true);

        UserPrincipal activePrincipal = new UserPrincipal(activeUser);
        assertThat(activePrincipal.getId()).isEqualTo(7L);
        assertThat(activePrincipal.getFullName()).isEqualTo("Active Member");
        assertThat(activePrincipal.isEnabled()).isTrue();
        assertThat(activePrincipal.isAccountNonLocked()).isTrue();
        assertThat(activePrincipal.isAccountNonExpired()).isTrue();
        assertThat(activePrincipal.isCredentialsNonExpired()).isTrue();
        assertThat(activePrincipal.getAuthorities()).extracting(a -> a.getAuthority()).containsExactly("ROLE_USER");

        User suspendedAdmin = new User();
        ReflectionTestUtils.setField(suspendedAdmin, "id", 8L);
        suspendedAdmin.setFullName("Suspended");
        suspendedAdmin.setEmail("suspended@novaid.io");
        suspendedAdmin.setPassword("hash");
        suspendedAdmin.setRole(Role.ADMIN);
        suspendedAdmin.setActive(false);

        UserPrincipal suspendedPrincipal = new UserPrincipal(suspendedAdmin);
        assertThat(suspendedPrincipal.isEnabled()).isFalse();
        assertThat(suspendedPrincipal.isAccountNonLocked()).isFalse();
        assertThat(suspendedPrincipal.getAuthorities()).extracting(a -> a.getAuthority()).containsExactly("ROLE_ADMIN");
    }
}
