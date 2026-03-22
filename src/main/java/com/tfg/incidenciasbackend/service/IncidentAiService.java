package com.tfg.incidenciasbackend.service;

import com.tfg.incidenciasbackend.dto.incident.AiSuggestionRequest;
import com.tfg.incidenciasbackend.dto.incident.AiSuggestionResponse;

public interface IncidentAiService {
    AiSuggestionResponse suggestIncidentData(AiSuggestionRequest request);
}