package com.novaid.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.novaid.entity.Role;
import com.novaid.entity.User;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String TEST_SECRET =
            "test-only-signing-key-placeholder-not-used-in-prod-256bit";

    private JwtService jwtService;
    private User user;

    @BeforeEach
    void setUp() {
        JwtProperties props = new JwtProperties();
        props.setSecret(TEST_SECRET);
        props.setExpirationMs(3600000L);
        jwtService = new JwtService(props);

        user = new User();
        user.setFullName("Alex Mercer");
        user.setEmail("alex.mercer@novaid.io");
        user.setPassword("$2a$12$hashed");
        user.setRole(Role.USER);
        user.setActive(true);
    }

    @Test
    void generatesAndValidatesSignedJwt() {
        String token = jwtService.generateToken(user);
        UserPrincipal principal = new UserPrincipal(user);

        assertThat(jwtService.extractUsername(token)).isEqualTo("alex.mercer@novaid.io");
        assertThat(jwtService.isTokenValid(token, principal)).isTrue();
    }

    @Test
    void rejectsExpiredJwtToken() {
        String expiredToken = Jwts.builder()
                .subject(user.getEmail())
                .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();

        assertThatThrownBy(() -> jwtService.extractUsername(expiredToken))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void rejectsTamperedJwtSignature() {
        String token = jwtService.generateToken(user);
        String tampered = token.substring(0, token.length() - 4) + "XXXX";

        assertThatThrownBy(() -> jwtService.extractUsername(tampered))
                .isInstanceOf(JwtException.class);
    }
}
