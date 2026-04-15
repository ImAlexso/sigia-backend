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

    boolean canManageIncident(User user, Incident incident);

    boolean canResolveIncident(User user, Incident incident);

    boolean canCloseIncident(User user, Incident incident);

    boolean canAssignTechnician(User user, Incident incident);

    void validateIncidentAccess(User user, Incident incident);

    void validateCanManageIncident(User user, Incident incident);

    void validateCanResolveIncident(User user, Incident incident);

    void validateCanCloseIncident(User user, Incident incident);

    void validateCanAssignTechnician(User user, Incident incident);
}