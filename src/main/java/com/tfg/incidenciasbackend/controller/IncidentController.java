package com.tfg.incidenciasbackend.controller;

import com.tfg.incidenciasbackend.dto.incident.*;
import com.tfg.incidenciasbackend.service.IncidentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/incidents")
@RequiredArgsConstructor
public class IncidentController {

    private final IncidentService incidentService;

    @PostMapping
    public IncidentResponse createIncident(@Valid @RequestBody CreateIncidentRequest request) {
        return incidentService.createIncident(request);
    }

    @GetMapping("/{id}")
    public IncidentResponse getIncidentById(@PathVariable Long id) {
        return incidentService.getIncidentById(id);
    }

    @GetMapping
    public PagedIncidentResponse getAllIncidents(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return incidentService.getAllIncidents(status, priority, page, size);
    }

    @GetMapping("/{id}/events")
    public List<IncidentEventResponse> getEventsByIncidentId(@PathVariable Long id) {
        return incidentService.getEventsByIncidentId(id);
    }

    @GetMapping("/{id}/detail")
    public IncidentDetailResponse getIncidentDetailById(@PathVariable Long id) {
        return incidentService.getIncidentDetailById(id);
    }

    @PatchMapping("/{id}/status")
    public IncidentResponse updateIncidentStatus(
            @PathVariable Long id,
            @RequestBody UpdateIncidentStatusRequest request
    ) {
        return incidentService.updateIncidentStatus(id, request);
    }

    @PatchMapping("/{id}/priority")
    public IncidentResponse updateIncidentPriority(
            @PathVariable Long id,
            @RequestBody UpdateIncidentPriorityRequest request
    ) {
        return incidentService.updateIncidentPriority(id, request);
    }

    @PatchMapping("/{id}/team")
    public IncidentResponse updateIncidentTeam(
            @PathVariable Long id,
            @RequestBody UpdateIncidentTeamRequest request
    ) {
        return incidentService.updateIncidentTeam(id, request);
    }

    @PatchMapping("/{id}/assign-technician")
    public IncidentResponse assignTechnician(
            @PathVariable Long id,
            @RequestBody AssignTechnicianRequest request
    ) {
        return incidentService.assignTechnician(id, request);
    }

    @PatchMapping("/{id}/resolve")
    public IncidentResponse resolveIncident(@PathVariable Long id) {
        return incidentService.resolveIncident(id);
    }

    @PatchMapping("/{id}/close")
    public IncidentResponse closeIncident(@PathVariable Long id) {
        return incidentService.closeIncident(id);
    }
}