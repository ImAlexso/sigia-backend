package com.tfg.incidenciasbackend.service.impl;

import com.tfg.incidenciasbackend.dto.incident.CreateIncidentRequest;
import com.tfg.incidenciasbackend.dto.incident.IncidentResponse;
import com.tfg.incidenciasbackend.entity.*;
import com.tfg.incidenciasbackend.repository.*;
import com.tfg.incidenciasbackend.service.IncidentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.tfg.incidenciasbackend.dto.incident.IncidentListResponse;
import java.util.List;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class IncidentServiceImpl implements IncidentService {

    private final IncidentRepository incidentRepository;
    private final CategoryRepository categoryRepository;
    private final PriorityRepository priorityRepository;
    private final IncidentStatusRepository statusRepository;
    private final TeamRepository teamRepository;
    private final UserRepository userRepository;

    @Override
    public IncidentResponse createIncident(CreateIncidentRequest request) {

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new RuntimeException("Category not found"));

        Priority priority = priorityRepository.findById(request.getPriorityId())
                .orElseThrow(() -> new RuntimeException("Priority not found"));

        IncidentStatus status = statusRepository.findById(1L)
                .orElseThrow(() -> new RuntimeException("Default status not found"));

        Team defaultTeam = teamRepository.findById(1L)
                .orElseThrow(() -> new RuntimeException("Default team not found"));

        User createdBy = userRepository.findById(1L)
                .orElseThrow(() -> new RuntimeException("Default user not found"));

        Incident incident = new Incident();
        incident.setReferenceCode(generateReferenceCode());
        incident.setTitle(request.getTitle());
        incident.setDescription(request.getDescription());
        incident.setCategory(category);
        incident.setPriority(priority);
        incident.setStatus(status);
        incident.setCurrentTeam(defaultTeam);
        incident.setCreatedBy(createdBy);

        Incident saved = incidentRepository.save(incident);

        return mapToResponse(saved);
    }

    @Override
    public IncidentResponse getIncidentById(Long id) {
        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Incident not found"));

        return mapToResponse(incident);
    }

    private String generateReferenceCode() {
        return "INC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private IncidentResponse mapToResponse(Incident incident) {
        return new IncidentResponse(
                incident.getId(),
                incident.getReferenceCode(),
                incident.getTitle(),
                incident.getDescription(),
                incident.getCreatedBy().getEmail(),
                incident.getAssignedTechnician() != null ? incident.getAssignedTechnician().getEmail() : null,
                incident.getCurrentTeam().getName(),
                incident.getCategory().getName(),
                incident.getPriority().getName(),
                incident.getStatus().getName()
        );
    }
    @Override
    public List<IncidentListResponse> getAllIncidents() {
        return incidentRepository.findAll()
                .stream()
                .map(this::mapToListResponse)
                .toList();
    }

    private IncidentListResponse mapToListResponse(Incident incident) {
        return new IncidentListResponse(
                incident.getId(),
                incident.getReferenceCode(),
                incident.getTitle(),
                incident.getStatus().getName(),
                incident.getPriority().getName(),
                incident.getCurrentTeam().getName()
        );
    }
}