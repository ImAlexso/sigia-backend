package com.tfg.incidenciasbackend.service;

import com.tfg.incidenciasbackend.dto.user.ChangePasswordRequest;
import com.tfg.incidenciasbackend.dto.user.UpdateUserProfileRequest;
import com.tfg.incidenciasbackend.dto.user.UserProfileResponse;

public interface UserService {
    void changePassword(ChangePasswordRequest request);
    void updateProfile(UpdateUserProfileRequest request);
    UserProfileResponse getMyProfile();
}