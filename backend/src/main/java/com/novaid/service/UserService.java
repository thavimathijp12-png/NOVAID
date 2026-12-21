package com.novaid.service;

import com.novaid.dto.ChangePasswordRequest;
import com.novaid.dto.UpdateProfileRequest;
import com.novaid.dto.UserResponse;

public interface UserService {

    UserResponse getCurrentUser(String email);

    UserResponse updateProfile(String email, UpdateProfileRequest request);

    void changePassword(String email, ChangePasswordRequest request);
}
