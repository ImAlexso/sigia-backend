package com.tfg.incidenciasbackend.controller;

import com.tfg.incidenciasbackend.dto.incident.*;
import com.tfg.incidenciasbackend.service.IncidentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.tfg.incidenciasbackend.service.IncidentAiService;

import java.util.List;

@RestController
@RequestMapping("/incidents")
@RequiredArgsConstructor
public class IncidentController {

    private final IncidentService incidentService;
    private final IncidentAiService incidentAiService;

    @PreAuthorize("hasAnyRole('USER','MANAGER','ADMIN')")
    @PostMapping
    public IncidentResponse createIncident(@Valid @RequestBody CreateIncidentRequest request) {
        return incidentService.createIncident(request);
    }

    @PreAuthorize("hasAnyRole('USER','MANAGER','ADMIN')")
    @PostMapping("/ai-suggestions")
    public AiSuggestionResponse suggestIncidentData(@Valid @RequestBody AiSuggestionRequest request) {
        return incidentAiService.suggestIncidentData(request);
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public IncidentResponse getIncidentById(@PathVariable Long id) {
        return incidentService.getIncidentById(id);
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public PagedIncidentResponse getAllIncidents(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) Boolean mine,
            @RequestParam(required = false) Boolean unassigned,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return incidentService.getAllIncidents(status, priority, mine, unassigned, page, size);
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}/events")
    public List<IncidentEventResponse> getEventsByIncidentId(@PathVariable Long id) {
        return incidentService.getEventsByIncidentId(id);
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}/detail")
    public IncidentDetailResponse getIncidentDetailById(@PathVariable Long id) {
        return incidentService.getIncidentDetailById(id);
    }

    @PreAuthorize("hasAnyRole('TECHNICIAN','MANAGER','ADMIN')")
    @PatchMapping("/{id}/status")
    public IncidentResponse updateIncidentStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateIncidentStatusRequest request
    ) {
        return incidentService.updateIncidentStatus(id, request);
    }

    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    @PatchMapping("/{id}/priority")
    public IncidentResponse updateIncidentPriority(
            @PathVariable Long id,
            @Valid @RequestBody UpdateIncidentPriorityRequest request
    ) {
        return incidentService.updateIncidentPriority(id, request);
    }

    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    @PatchMapping("/{id}/team")
    public IncidentResponse updateIncidentTeam(
            @PathVariable Long id,
            @Valid @RequestBody UpdateIncidentTeamRequest request
    ) {
        return incidentService.updateIncidentTeam(id, request);
    }

    @PreAuthorize("hasAnyRole('TECHNICIAN','MANAGER','ADMIN')")
    @PatchMapping("/{id}/assign-technician")
    public IncidentResponse assignTechnician(
            @PathVariable Long id,
            @Valid @RequestBody AssignTechnicianRequest request
    ) {
        return incidentService.assignTechnician(id, request);
    }

    @PreAuthorize("hasAnyRole('TECHNICIAN','MANAGER','ADMIN')")
    @PostMapping("/{id}/resolve")
    public IncidentResponse resolveIncident(@PathVariable Long id) {
        return incidentService.resolveIncident(id);
    }

    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    @PostMapping("/{id}/close")
    public IncidentResponse closeIncident(@PathVariable Long id) {
        return incidentService.closeIncident(id);
    }

    @PreAuthorize("hasAnyRole('TECHNICIAN','MANAGER','ADMIN')")
    @GetMapping("/{id}/assignable-technicians")
    public List<AssignableTechnicianResponse> getAssignableTechnicians(@PathVariable Long id) {
        return incidentService.getAssignableTechnicians(id);
    }

}
