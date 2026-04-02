package com.tfg.incidenciasbackend.service.impl;

import com.tfg.incidenciasbackend.dto.catalog.CategoryResponse;
import com.tfg.incidenciasbackend.dto.catalog.IncidentStatusResponse;
import com.tfg.incidenciasbackend.dto.catalog.PriorityResponse;
import com.tfg.incidenciasbackend.dto.catalog.TeamResponse;
import com.tfg.incidenciasbackend.dto.catalog.TeamTechnicianResponse;
import com.tfg.incidenciasbackend.entity.Team;
import com.tfg.incidenciasbackend.entity.User;
import com.tfg.incidenciasbackend.exception.ResourceNotFoundException;
import com.tfg.incidenciasbackend.repository.CategoryRepository;
import com.tfg.incidenciasbackend.repository.IncidentStatusRepository;
import com.tfg.incidenciasbackend.repository.PriorityRepository;
import com.tfg.incidenciasbackend.repository.TeamRepository;
import com.tfg.incidenciasbackend.repository.UserRepository;
import com.tfg.incidenciasbackend.service.AuthorizationService;
import com.tfg.incidenciasbackend.service.CatalogService;
import com.tfg.incidenciasbackend.service.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CatalogServiceImpl implements CatalogService {

    private final CategoryRepository categoryRepository;
    private final PriorityRepository priorityRepository;
    private final IncidentStatusRepository incidentStatusRepository;
    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;
    private final AuthorizationService authorizationService;

    @Override
    public List<CategoryResponse> getCategories() {
        return categoryRepository.findAll()
                .stream()
                .map(c -> new CategoryResponse(
                        c.getId(),
                        c.getName(),
                        c.getDescription(),
                        c.getActive()
                ))
                .toList();
    }

    @Override
    public List<PriorityResponse> getPriorities() {
        return priorityRepository.findAll()
                .stream()
                .map(p -> new PriorityResponse(
                        p.getId(),
                        p.getName(),
                        p.getLevel(),
                        p.getDescription(),
                        p.getActive()
                ))
                .toList();
    }

    @Override
    public List<IncidentStatusResponse> getStatuses() {
        return incidentStatusRepository.findAll()
                .stream()
                .map(s -> new IncidentStatusResponse(
                        s.getId(),
                        s.getName(),
                        s.getDescription(),
                        s.getActive()
                ))
                .toList();
    }

    @Override
    public List<TeamResponse> getTeams() {
        return teamRepository.findByActiveTrueOrderByNameAsc()
                .stream()
                .map(t -> new TeamResponse(
                        t.getId(),
                        t.getName(),
                        t.getDescription(),
                        t.getActive()
                ))
                .toList();
    }

    @Override
    public List<TeamTechnicianResponse> getActiveTechniciansByTeamId(Long teamId) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found"));

        if (!Boolean.TRUE.equals(team.getActive())) {
            throw new ResourceNotFoundException("Team not found");
        }

        User currentUser = currentUserService.getCurrentUser();
        validateCanReadTeamTechnicians(currentUser, team);

        return userRepository.findActiveTechniciansByTeamId(teamId)
                .stream()
                .map(user -> new TeamTechnicianResponse(
                        user.getId(),
                        user.getFirstName(),
                        user.getLastName(),
                        user.getEmail(),
                        user.getTeam() != null ? user.getTeam().getId() : null,
                        user.getTeam() != null ? user.getTeam().getName() : null
                ))
                .toList();
    }

    private void validateCanReadTeamTechnicians(User currentUser, Team team) {
        if (authorizationService.isAdmin(currentUser)) {
            return;
        }

        boolean staff = authorizationService.isManager(currentUser) || authorizationService.isTechnician(currentUser);
        boolean sameTeam = currentUser.getTeam() != null
                && team.getId().equals(currentUser.getTeam().getId());

        if (staff && sameTeam) {
            return;
        }

        throw new AccessDeniedException("You do not have permission to view technicians for this team");
    }
}