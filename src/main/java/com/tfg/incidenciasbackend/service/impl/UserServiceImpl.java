package com.tfg.incidenciasbackend.service.impl;

import com.tfg.incidenciasbackend.dto.user.ChangePasswordRequest;
import com.tfg.incidenciasbackend.dto.user.UpdateUserProfileRequest;
import com.tfg.incidenciasbackend.dto.user.UserProfileResponse;
import com.tfg.incidenciasbackend.entity.User;
import com.tfg.incidenciasbackend.exception.BadRequestException;
import com.tfg.incidenciasbackend.repository.UserRepository;
import com.tfg.incidenciasbackend.service.CurrentUserService;
import com.tfg.incidenciasbackend.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final CurrentUserService currentUserService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void changePassword(ChangePasswordRequest request) {
        User currentUser = currentUserService.getCurrentUser();

        if (!passwordEncoder.matches(request.getCurrentPassword(), currentUser.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }

        if (passwordEncoder.matches(request.getNewPassword(), currentUser.getPasswordHash())) {
            throw new BadRequestException("New password must be different from current password");
        }

        currentUser.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(currentUser);
    }

    @Override
    public void updateProfile(UpdateUserProfileRequest request) {
        User currentUser = currentUserService.getCurrentUser();

        currentUser.setFirstName(request.getFirstName());
        currentUser.setLastName(request.getLastName());

        userRepository.save(currentUser);
    }

    @Override
    public UserProfileResponse getMyProfile() {
        User currentUser = currentUserService.getCurrentUser();

        return new UserProfileResponse(
                currentUser.getId(),
                currentUser.getFirstName(),
                currentUser.getLastName(),
                currentUser.getEmail(),
                currentUser.getTeam() != null ? currentUser.getTeam().getName() : null
        );
    }
}