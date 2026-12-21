package com.novaid.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class AdminBootstrapInitializerTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private AdminBootstrapProperties properties;
    private AdminBootstrapInitializer initializer;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = new BCryptPasswordEncoder(4);
        properties = new AdminBootstrapProperties();
        initializer = new AdminBootstrapInitializer(properties, userRepository, passwordEncoder);
    }

    @Test
    void doesNothingWhenDisabled() {
        properties.setEnabled(false);

        initializer.run(new DefaultApplicationArguments());

        verify(userRepository, never()).save(any());
    }

    @Test
    void failsSafelyWhenEnabledWithoutPassword() {
        properties.setEnabled(true);
        properties.setEmail("admin@novaid.io");
        properties.setPassword("");

        assertThatThrownBy(() -> initializer.run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ADMIN_BOOTSTRAP_PASSWORD");
    }

    @Test
    void createsInitialAdminWhenEnabledAndNoneExists() {
        properties.setEnabled(true);
        properties.setFullName("Elena Vance");
        properties.setEmail("Admin@Novaid.io");
        properties.setPassword("StrongAdmin@1234");

        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("admin@novaid.io")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        initializer.run(new DefaultApplicationArguments());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertThat(saved.getEmail()).isEqualTo("admin@novaid.io");
        assertThat(saved.getRole()).isEqualTo(Role.ADMIN);
        assertThat(saved.isActive()).isTrue();
        assertThat(passwordEncoder.matches("StrongAdmin@1234", saved.getPassword())).isTrue();
    }

    @Test
    void skipsWhenAdminAlreadyExistsWithoutOverwriting() {
        properties.setEnabled(true);
        properties.setEmail("admin@novaid.io");
        properties.setPassword("StrongAdmin@1234");

        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(true);

        initializer.run(new DefaultApplicationArguments());

        verify(userRepository, never()).save(any());
    }
}
