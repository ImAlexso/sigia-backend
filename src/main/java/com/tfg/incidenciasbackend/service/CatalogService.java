package com.tfg.incidenciasbackend.service;

import com.tfg.incidenciasbackend.dto.catalog.CategoryResponse;
import com.tfg.incidenciasbackend.dto.catalog.IncidentStatusResponse;
import com.tfg.incidenciasbackend.dto.catalog.PriorityResponse;
import com.tfg.incidenciasbackend.dto.catalog.TeamResponse;
import com.tfg.incidenciasbackend.dto.catalog.TeamTechnicianResponse;

import java.util.List;

public interface CatalogService {
    List<CategoryResponse> getCategories();
    List<PriorityResponse> getPriorities();
    List<IncidentStatusResponse> getStatuses();
    List<TeamResponse> getTeams();
    List<TeamTechnicianResponse> getActiveTechniciansByTeamId(Long teamId);
}