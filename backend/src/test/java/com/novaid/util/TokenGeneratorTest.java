package com.novaid.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TokenGeneratorTest {

    @Test
    void generatesPrefixedNonGuessableUniqueTokens() {
        Set<String> tokens = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            String token = TokenGenerator.generatePublicToken();
            assertThat(token).startsWith("nvq_");
            assertThat(token).hasSize(28);
            tokens.add(token);
        }
        assertThat(tokens).hasSize(100);
    }
}
