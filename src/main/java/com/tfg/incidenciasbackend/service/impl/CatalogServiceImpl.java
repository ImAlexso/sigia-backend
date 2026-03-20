package com.tfg.incidenciasbackend.service.impl;

import com.tfg.incidenciasbackend.dto.catalog.CategoryResponse;
import com.tfg.incidenciasbackend.dto.catalog.IncidentStatusResponse;
import com.tfg.incidenciasbackend.dto.catalog.PriorityResponse;
import com.tfg.incidenciasbackend.dto.catalog.TeamResponse;
import com.tfg.incidenciasbackend.repository.CategoryRepository;
import com.tfg.incidenciasbackend.repository.IncidentStatusRepository;
import com.tfg.incidenciasbackend.repository.PriorityRepository;
import com.tfg.incidenciasbackend.repository.TeamRepository;
import com.tfg.incidenciasbackend.service.CatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CatalogServiceImpl implements CatalogService {

    private final CategoryRepository categoryRepository;
    private final PriorityRepository priorityRepository;
    private final IncidentStatusRepository incidentStatusRepository;
    private final TeamRepository teamRepository;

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
        return teamRepository.findAll()
                .stream()
                .map(t -> new TeamResponse(
                        t.getId(),
                        t.getName(),
                        t.getDescription(),
                        t.getActive()
                ))
                .toList();
    }
}
