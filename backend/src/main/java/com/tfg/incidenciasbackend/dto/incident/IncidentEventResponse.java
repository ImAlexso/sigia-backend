package com.tfg.incidenciasbackend.dto.incident;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class IncidentEventResponse {
    private Long id;
    private Long incidentId;
    private String eventType;
    private String eventDescription;
    private String performedByEmail;
    private LocalDateTime createdAt;
}
