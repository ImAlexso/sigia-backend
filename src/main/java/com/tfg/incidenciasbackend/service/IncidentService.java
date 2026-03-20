package com.tfg.incidenciasbackend.service;

import com.tfg.incidenciasbackend.dto.incident.CreateIncidentRequest;
import com.tfg.incidenciasbackend.dto.incident.IncidentListResponse;
import com.tfg.incidenciasbackend.dto.incident.IncidentResponse;

import java.util.List;

public interface IncidentService {

    IncidentResponse createIncident(CreateIncidentRequest request);

    IncidentResponse getIncidentById(Long id);

    List<IncidentListResponse> getAllIncidents();
}