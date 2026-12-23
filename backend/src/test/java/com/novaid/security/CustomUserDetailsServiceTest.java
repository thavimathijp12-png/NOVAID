package com.novaid.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.util.ReflectionTestUtils;

class CustomUserDetailsServiceTest {

    @Test
    void loadUserByUsernameReturnsUserPrincipalOrThrowsWhenMissing() {
        UserRepository userRepository = mock(UserRepository.class);
        CustomUserDetailsService service = new CustomUserDetailsService(userRepository);

        User user = new User();
        ReflectionTestUtils.setField(user, "id", 15L);
        user.setFullName("Nadia Patel");
        user.setEmail("nadia@novaid.io");
        user.setPassword("encodedHash");
        user.setRole(Role.ADMIN);
        user.setActive(true);

        when(userRepository.findByEmailIgnoreCase("nadia@novaid.io")).thenReturn(Optional.of(user));
        when(userRepository.findByEmailIgnoreCase("missing@novaid.io")).thenReturn(Optional.empty());

        UserDetails loaded = service.loadUserByUsername("nadia@novaid.io");
        assertThat(loaded).isInstanceOf(UserPrincipal.class);
        assertThat(loaded.getUsername()).isEqualTo("nadia@novaid.io");
        assertThat(loaded.getAuthorities()).extracting(a -> a.getAuthority()).containsExactly("ROLE_ADMIN");

        assertThatThrownBy(() -> service.loadUserByUsername("missing@novaid.io"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
