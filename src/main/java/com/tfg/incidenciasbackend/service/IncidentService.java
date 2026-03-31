package com.tfg.incidenciasbackend.service;

import com.tfg.incidenciasbackend.dto.incident.*;

import java.util.List;

public interface IncidentService {

    IncidentResponse createIncident(CreateIncidentRequest request);

    IncidentResponse getIncidentById(Long id);

    PagedIncidentResponse getAllIncidents(String status, String priority, Boolean mine, Boolean unassigned, int page, int size);

    List<IncidentEventResponse> getEventsByIncidentId(Long incidentId);

    IncidentDetailResponse getIncidentDetailById(Long id);

    IncidentResponse updateIncidentStatus(Long id, UpdateIncidentStatusRequest request);

    IncidentResponse updateIncidentPriority(Long id, UpdateIncidentPriorityRequest request);

    IncidentResponse updateIncidentTeam(Long id, UpdateIncidentTeamRequest request);

    IncidentResponse assignTechnician(Long id, AssignTechnicianRequest request);

    IncidentResponse resolveIncident(Long id);

    IncidentResponse closeIncident(Long id);

    List<AssignableTechnicianResponse> getAssignableTechnicians(Long incidentId);

}
