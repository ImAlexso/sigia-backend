package com.tfg.incidenciasbackend.service;

import com.tfg.incidenciasbackend.dto.user.ChangePasswordRequest;
import com.tfg.incidenciasbackend.dto.user.UpdateUserProfileRequest;
import com.tfg.incidenciasbackend.dto.user.UserProfileResponse;
import com.tfg.incidenciasbackend.entity.Role;
import com.tfg.incidenciasbackend.entity.Team;
import com.tfg.incidenciasbackend.entity.User;
import com.tfg.incidenciasbackend.exception.BadRequestException;
import com.tfg.incidenciasbackend.repository.UserRepository;
import com.tfg.incidenciasbackend.service.impl.UserServiceImpl;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import java.util.Set;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    void shouldChangePasswordSuccessfully() {
        User currentUser = createUser(1L, "user1@incidencias.com", "old-hash");

        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword("user123");
        request.setNewPassword("nuevo123");

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(passwordEncoder.matches("user123", "old-hash")).thenReturn(true);
        when(passwordEncoder.matches("nuevo123", "old-hash")).thenReturn(false);
        when(passwordEncoder.encode("nuevo123")).thenReturn("new-hash");

        userService.changePassword(request);

        Assertions.assertEquals("new-hash", currentUser.getPasswordHash());
        verify(userRepository).save(currentUser);
    }

    @Test
    void shouldThrowWhenCurrentPasswordIsIncorrect() {
        User currentUser = createUser(1L, "user1@incidencias.com", "old-hash");

        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword("incorrecta");
        request.setNewPassword("nuevo123");

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(passwordEncoder.matches("incorrecta", "old-hash")).thenReturn(false);

        BadRequestException exception = Assertions.assertThrows(
                BadRequestException.class,
                () -> userService.changePassword(request)
        );

        Assertions.assertEquals("Current password is incorrect", exception.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldThrowWhenNewPasswordIsSameAsCurrentPassword() {
        User currentUser = createUser(1L, "user1@incidencias.com", "old-hash");

        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword("user123");
        request.setNewPassword("user123");

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(passwordEncoder.matches("user123", "old-hash")).thenReturn(true);
        when(passwordEncoder.matches("user123", "old-hash")).thenReturn(true);

        BadRequestException exception = Assertions.assertThrows(
                BadRequestException.class,
                () -> userService.changePassword(request)
        );

        Assertions.assertEquals("New password must be different from current password", exception.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldEncodeNewPasswordBeforeSaving() {
        User currentUser = createUser(2L, "user2@incidencias.com", "old-hash");

        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword("user123");
        request.setNewPassword("otraNueva123");

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(passwordEncoder.matches("user123", "old-hash")).thenReturn(true);
        when(passwordEncoder.matches("otraNueva123", "old-hash")).thenReturn(false);
        when(passwordEncoder.encode("otraNueva123")).thenReturn("encoded-new-hash");

        userService.changePassword(request);

        verify(passwordEncoder).encode("otraNueva123");
        verify(userRepository).save(currentUser);
        Assertions.assertEquals("encoded-new-hash", currentUser.getPasswordHash());
    }

    @Test
    void shouldUpdateUserProfileSuccessfully() {
        User currentUser = createUser(1L, "user@incidencias.com", "hash");

        UpdateUserProfileRequest request = new UpdateUserProfileRequest();
        request.setFirstName("Alex");
        request.setLastName("Serrano");

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);

        userService.updateProfile(request);

        Assertions.assertEquals("Alex", currentUser.getFirstName());
        Assertions.assertEquals("Serrano", currentUser.getLastName());
        verify(userRepository).save(currentUser);
    }

    @Test
    void shouldGetMyProfileSuccessfully() {
        User currentUser = createUser(1L, "user1@incidencias.com", "hash");
        currentUser.setFirstName("Alex");
        currentUser.setLastName("Serrano");

        Team team = new Team();
        team.setId(10L);
        team.setName("IT_SUPPORT");
        currentUser.setTeam(team);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(userRepository.findByIdWithTeam(1L)).thenReturn(java.util.Optional.of(currentUser));

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        "user1@incidencias.com",
                        null,
                        List.of(() -> "ROLE_TECHNICIAN")
                );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        UserProfileResponse response = userService.getMyProfile();

        Assertions.assertEquals(1L, response.getId());
        Assertions.assertEquals("Alex", response.getFirstName());
        Assertions.assertEquals("Serrano", response.getLastName());
        Assertions.assertEquals("user1@incidencias.com", response.getEmail());
        Assertions.assertEquals("TECHNICIAN", response.getRole());
        Assertions.assertEquals(10L, response.getTeamId());
        Assertions.assertEquals("IT_SUPPORT", response.getTeamName());

        SecurityContextHolder.clearContext();
    }

    private User createUser(Long id, String email, String passwordHash) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setPasswordHash(passwordHash);
        user.setActive(true);
        return user;
    }
}

/*
TRACKING TESTS

shouldChangePasswordSuccessfully
- Comprueba el flujo feliz de cambio de contraseña para el usuario autenticado.

shouldThrowWhenCurrentPasswordIsIncorrect
- Comprueba que changePassword falla si la contraseña actual no coincide.

shouldThrowWhenNewPasswordIsSameAsCurrentPassword
- Comprueba que no se permite reutilizar la misma contraseña actual.

shouldEncodeNewPasswordBeforeSaving
- Comprueba que la nueva contraseña se codifica antes de guardarse en base de datos.

shouldUpdateUserProfileSuccessfully
- Comprueba que el usuario autenticado puede actualizar correctamente su nombre y apellidos.

shouldGetMyProfileSuccessfully
- Comprueba que getMyProfile devuelve correctamente los datos del usuario autenticado,
  incluyendo nombre, email, roles y equipo.
*/
