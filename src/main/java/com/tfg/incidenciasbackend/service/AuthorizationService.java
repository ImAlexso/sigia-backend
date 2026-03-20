package com.tfg.incidenciasbackend.service;

import com.tfg.incidenciasbackend.entity.Incident;
import com.tfg.incidenciasbackend.entity.User;
import org.springframework.stereotype.Service;

@Service
public interface AuthorizationService {

    boolean isAdmin(User user);

    boolean isManager(User user);

    boolean isTechnician(User user);

    boolean isEndUser(User user);

    boolean canViewIncident(User user, Incident incident);

    void validateIncidentAccess(User user, Incident incident);
}