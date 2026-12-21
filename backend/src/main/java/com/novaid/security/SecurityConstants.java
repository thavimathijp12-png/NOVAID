package com.novaid.security;

public final class SecurityConstants {

    private SecurityConstants() {
    }

    public static final String[] PUBLIC_ENDPOINTS = {
            "/api/health",
            "/api/auth/**",
            "/api/public/**"
    };
}
