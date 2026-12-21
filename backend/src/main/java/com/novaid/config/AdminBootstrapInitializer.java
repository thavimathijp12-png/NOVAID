package com.novaid.config;

import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.repository.UserRepository;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Provisions an initial ADMIN account only when explicitly enabled via environment configuration.
 * Never hardcodes credentials and never overwrites an existing administrator account.
 */
@Component
public class AdminBootstrapInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapInitializer.class);

    private final AdminBootstrapProperties properties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminBootstrapInitializer(
            AdminBootstrapProperties properties,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.isEnabled()) {
            return;
        }

        String email = properties.getEmail() == null
                ? ""
                : properties.getEmail().trim().toLowerCase(Locale.ROOT);
        String password = properties.getPassword();
        String fullName = properties.getFullName() == null || properties.getFullName().isBlank()
                ? "NOVAID Administrator"
                : properties.getFullName().trim();

        if (email.isEmpty()) {
            throw new IllegalStateException(
                    "Admin bootstrap is enabled, but ADMIN_BOOTSTRAP_EMAIL is not configured.");
        }
        if (password == null || password.isBlank() || password.length() < 8) {
            throw new IllegalStateException(
                    "Admin bootstrap is enabled, but ADMIN_BOOTSTRAP_PASSWORD is missing or shorter than 8 characters.");
        }

        if (userRepository.existsByRole(Role.ADMIN)) {
            log.info("Initial admin bootstrap skipped: an administrator account already exists.");
            return;
        }

        if (userRepository.existsByEmailIgnoreCase(email)) {
            log.warn("Initial admin bootstrap skipped: configured email already belongs to an existing account.");
            return;
        }

        User admin = new User();
        admin.setFullName(fullName);
        admin.setEmail(email);
        admin.setPassword(passwordEncoder.encode(password));
        admin.setRole(Role.ADMIN);
        admin.setActive(true);

        User saved = userRepository.save(admin);
        log.info("Initial ADMIN account provisioned id={} email={}", saved.getId(), saved.getEmail());
    }
}
