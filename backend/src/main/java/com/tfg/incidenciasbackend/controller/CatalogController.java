package com.tfg.incidenciasbackend.controller;

import com.tfg.incidenciasbackend.dto.catalog.CategoryResponse;
import com.tfg.incidenciasbackend.dto.catalog.IncidentStatusResponse;
import com.tfg.incidenciasbackend.dto.catalog.PriorityResponse;
import com.tfg.incidenciasbackend.dto.catalog.TeamResponse;
import com.tfg.incidenciasbackend.dto.catalog.TeamTechnicianResponse;
import com.tfg.incidenciasbackend.service.CatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/catalogs")
@RequiredArgsConstructor
public class CatalogController {

    private final CatalogService catalogService;

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/categories")
    public List<CategoryResponse> getCategories() {
        return catalogService.getCategories();
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/priorities")
    public List<PriorityResponse> getPriorities() {
        return catalogService.getPriorities();
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/statuses")
    public List<IncidentStatusResponse> getStatuses() {
        return catalogService.getStatuses();
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/teams")
    public List<TeamResponse> getTeams() {
        return catalogService.getTeams();
    }

    @PreAuthorize("hasAnyRole('TECHNICIAN','MANAGER','ADMIN')")
    @GetMapping("/teams/{teamId}/technicians")
    public List<TeamTechnicianResponse> getTechniciansByTeam(@PathVariable Long teamId) {
        return catalogService.getActiveTechniciansByTeamId(teamId);
    }
}