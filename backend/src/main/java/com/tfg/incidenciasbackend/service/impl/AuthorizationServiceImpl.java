package com.tfg.incidenciasbackend.service.impl;

import com.tfg.incidenciasbackend.entity.Incident;
import com.tfg.incidenciasbackend.entity.User;
import com.tfg.incidenciasbackend.repository.UserRoleRepository;
import com.tfg.incidenciasbackend.service.AuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthorizationServiceImpl implements AuthorizationService {

    private final UserRoleRepository userRoleRepository;

    private List<String> getRoles(User user) {
        return userRoleRepository.findRoleNamesByUserId(user.getId());
    }

    @Override
    public boolean isAdmin(User user) {
        return getRoles(user).contains("ADMIN");
    }

    @Override
    public boolean isManager(User user) {
        return getRoles(user).contains("MANAGER");
    }

    @Override
    public boolean isTechnician(User user) {
        return getRoles(user).contains("TECHNICIAN");
    }

    @Override
    public boolean isEndUser(User user) {
        return getRoles(user).contains("USER");
    }

    @Override
    public boolean canViewIncident(User user, Incident incident) {

        if (isAdmin(user)) {
            return true;
        }

        if (isManager(user)) {
            return user.getTeam() != null
                    && incident.getCurrentTeam() != null
                    && incident.getCurrentTeam().getId().equals(user.getTeam().getId());
        }

        if (isTechnician(user)) {

            boolean assignedToMe = incident.getAssignedTechnician() != null
                    && incident.getAssignedTechnician().getId().equals(user.getId());

            boolean unassignedInMyTeam = user.getTeam() != null
                    && incident.getCurrentTeam() != null
                    && incident.getCurrentTeam().getId().equals(user.getTeam().getId())
                    && incident.getAssignedTechnician() == null;

            return assignedToMe || unassignedInMyTeam;
        }

        if (isEndUser(user)) {
            return incident.getCreatedBy() != null
                    && incident.getCreatedBy().getId().equals(user.getId());
        }

        return false;
    }

    @Override
    public boolean canManageIncident(User user, Incident incident) {
        if (isAdmin(user)) {
            return true;
        }

        if (isManager(user)) {
            return user.getTeam() != null
                    && incident.getCurrentTeam() != null
                    && incident.getCurrentTeam().getId().equals(user.getTeam().getId());
        }

        if (isTechnician(user)) {
            return incident.getAssignedTechnician() != null
                    && incident.getAssignedTechnician().getId().equals(user.getId());
        }

        return false;
    }

    @Override
    public boolean canResolveIncident(User user, Incident incident) {
        if (isAdmin(user)) {
            return true;
        }

        if (isManager(user)) {
            return user.getTeam() != null
                    && incident.getCurrentTeam() != null
                    && incident.getCurrentTeam().getId().equals(user.getTeam().getId());
        }

        if (isTechnician(user)) {
            return incident.getAssignedTechnician() != null
                    && incident.getAssignedTechnician().getId().equals(user.getId());
        }

        return false;
    }

    @Override
    public boolean canCloseIncident(User user, Incident incident) {
        if (isAdmin(user)) {
            return true;
        }

        if (isManager(user)) {
            return user.getTeam() != null
                    && incident.getCurrentTeam() != null
                    && incident.getCurrentTeam().getId().equals(user.getTeam().getId());
        }

        return false;
    }

    @Override
    public boolean canAssignTechnician(User user, Incident incident) {
        if (isAdmin(user)) {
            return true;
        }

        if (isManager(user)) {
            return user.getTeam() != null
                    && incident.getCurrentTeam() != null
                    && incident.getCurrentTeam().getId().equals(user.getTeam().getId());
        }

        if (isTechnician(user)) {
            boolean sameTeam = user.getTeam() != null
                    && incident.getCurrentTeam() != null
                    && incident.getCurrentTeam().getId().equals(user.getTeam().getId());

            boolean unassigned = incident.getAssignedTechnician() == null;
            boolean alreadyAssignedToMe = incident.getAssignedTechnician() != null
                    && incident.getAssignedTechnician().getId().equals(user.getId());

            return sameTeam && (unassigned || alreadyAssignedToMe);
        }

        return false;
    }


    @Override
    public void validateIncidentAccess(User user, Incident incident) {
        if (!canViewIncident(user, incident)) {
            throw new AccessDeniedException("You do not have access to this incident");
        }
    }

    @Override
    public void validateCanManageIncident(User user, Incident incident) {
        if (!canManageIncident(user, incident)) {
            throw new AccessDeniedException("You do not have permission to manage this incident");
        }
    }

    @Override
    public void validateCanResolveIncident(User user, Incident incident) {
        if (!canResolveIncident(user, incident)) {
            throw new AccessDeniedException("You do not have permission to resolve this incident");
        }
    }

    @Override
    public void validateCanCloseIncident(User user, Incident incident) {
        if (!canCloseIncident(user, incident)) {
            throw new AccessDeniedException("You do not have permission to close this incident");
        }
    }

    @Override
    public void validateCanAssignTechnician(User user, Incident incident) {
        if (!canAssignTechnician(user, incident)) {
            throw new AccessDeniedException("You do not have permission to assign this incident");
        }
    }
}
