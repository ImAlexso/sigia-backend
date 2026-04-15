package com.tfg.incidenciasbackend.controller;

import com.tfg.incidenciasbackend.dto.user.ChangePasswordRequest;
import com.tfg.incidenciasbackend.dto.user.UpdateUserProfileRequest;
import com.tfg.incidenciasbackend.dto.user.UserProfileResponse;
import com.tfg.incidenciasbackend.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PreAuthorize("isAuthenticated()")
    @PatchMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(request);
    }
    @PreAuthorize("isAuthenticated()")
    @PatchMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateProfile(@Valid @RequestBody UpdateUserProfileRequest request) {
        userService.updateProfile(request);
    }
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/me")
    public UserProfileResponse getMyProfile() {
        return userService.getMyProfile();
    }
}