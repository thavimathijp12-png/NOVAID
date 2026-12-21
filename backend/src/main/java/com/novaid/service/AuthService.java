package com.novaid.service;

import com.novaid.dto.AuthResponse;
import com.novaid.dto.LoginRequest;
import com.novaid.dto.RegisterRequest;
import com.novaid.dto.UserResponse;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    UserResponse getCurrentUser(String email);
}
