package com.tfg.incidenciasbackend.controller;

import com.tfg.incidenciasbackend.dto.catalog.CategoryResponse;
import com.tfg.incidenciasbackend.dto.catalog.IncidentStatusResponse;
import com.tfg.incidenciasbackend.dto.catalog.PriorityResponse;
import com.tfg.incidenciasbackend.dto.catalog.TeamResponse;
import com.tfg.incidenciasbackend.service.CatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/catalogs")
@RequiredArgsConstructor
public class CatalogController {

    private final CatalogService catalogService;

    @GetMapping("/categories")
    public List<CategoryResponse> getCategories() {
        return catalogService.getCategories();
    }

    @GetMapping("/priorities")
    public List<PriorityResponse> getPriorities() {
        return catalogService.getPriorities();
    }

    @GetMapping("/statuses")
    public List<IncidentStatusResponse> getStatuses() {
        return catalogService.getStatuses();
    }

    @GetMapping("/teams")
    public List<TeamResponse> getTeams() {
        return catalogService.getTeams();
    }
}