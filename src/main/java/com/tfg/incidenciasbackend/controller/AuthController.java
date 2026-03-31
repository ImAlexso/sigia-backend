package com.tfg.incidenciasbackend.controller;

import com.tfg.incidenciasbackend.dto.auth.LoginRequest;
import com.tfg.incidenciasbackend.dto.auth.LoginResponse;
import com.tfg.incidenciasbackend.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}