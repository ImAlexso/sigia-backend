package com.tfg.incidenciasbackend.service.impl;

import com.tfg.incidenciasbackend.entity.User;
import com.tfg.incidenciasbackend.exception.BadRequestException;
import com.tfg.incidenciasbackend.service.CurrentUserService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserServiceImpl implements CurrentUserService {

    @Override
    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || authentication.getPrincipal() == null) {
            throw new BadRequestException("No authenticated user found");
        }

        Object principal = authentication.getPrincipal();

        if (!(principal instanceof User user)) {
            throw new BadRequestException("Invalid authenticated user");
        }

        return user;
    }
}
