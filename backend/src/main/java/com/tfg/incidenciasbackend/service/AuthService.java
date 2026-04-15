package com.tfg.incidenciasbackend.service;

import com.tfg.incidenciasbackend.dto.auth.LoginRequest;
import com.tfg.incidenciasbackend.dto.auth.LoginResponse;

public interface AuthService {
    LoginResponse login(LoginRequest request);
}