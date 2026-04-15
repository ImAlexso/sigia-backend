package com.tfg.incidenciasbackend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tfg.incidenciasbackend.dto.user.ChangePasswordRequest;
import com.tfg.incidenciasbackend.dto.user.UpdateUserProfileRequest;
import com.tfg.incidenciasbackend.dto.user.UserProfileResponse;
import com.tfg.incidenciasbackend.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @Mock
    private UserService userService;

    @InjectMocks
    private UserController userController;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        mockMvc = MockMvcBuilders.standaloneSetup(userController).build();
    }

    @Test
    void shouldGetMyProfileSuccessfully() throws Exception {
        UserProfileResponse response = new UserProfileResponse(
                1L,
                "Alex",
                "Serrano",
                "user1@incidencias.com",
                "USER",
                null,
                null
        );

        when(userService.getMyProfile()).thenReturn(response);

        mockMvc.perform(get("/users/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.firstName").value("Alex"))
                .andExpect(jsonPath("$.lastName").value("Serrano"))
                .andExpect(jsonPath("$.email").value("user1@incidencias.com"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.teamId").doesNotExist())
                .andExpect(jsonPath("$.teamName").doesNotExist());
    }

    @Test
    void shouldUpdateUserProfileSuccessfully() throws Exception {
        UpdateUserProfileRequest request = new UpdateUserProfileRequest();
        request.setFirstName("Alex");
        request.setLastName("Serrano");

        mockMvc.perform(patch("/users/me")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent());

        verify(userService).updateProfile(any(UpdateUserProfileRequest.class));
    }

    @Test
    void shouldChangePasswordSuccessfully() throws Exception {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword("user123");
        request.setNewPassword("nuevo123");

        mockMvc.perform(patch("/users/me/password")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent());

        verify(userService).changePassword(any(ChangePasswordRequest.class));
    }
}

/*
TRACKING TESTS

shouldGetMyProfileSuccessfully
- Comprueba que el endpoint GET /users/me devuelve correctamente
  los datos del usuario autenticado.

shouldUpdateUserProfileSuccessfully
- Comprueba que el endpoint PATCH /users/me delega correctamente
  en el service y devuelve 204 No Content al actualizar el perfil.

shouldChangePasswordSuccessfully
- Comprueba que el endpoint PATCH /users/me/password delega correctamente
  en el service y devuelve 204 No Content cuando el cambio de contraseña es correcto.
*/