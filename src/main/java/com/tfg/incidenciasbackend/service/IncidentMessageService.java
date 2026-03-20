package com.tfg.incidenciasbackend.service;

import com.tfg.incidenciasbackend.dto.message.CreateIncidentMessageRequest;
import com.tfg.incidenciasbackend.dto.message.IncidentMessageResponse;

import java.util.List;

public interface IncidentMessageService {

    IncidentMessageResponse addMessage(Long incidentId, CreateIncidentMessageRequest request);

    List<IncidentMessageResponse> getMessagesByIncidentId(Long incidentId);
}