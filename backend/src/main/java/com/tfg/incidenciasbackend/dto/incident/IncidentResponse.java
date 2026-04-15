package com.tfg.incidenciasbackend.dto.incident;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class IncidentResponse {

    private Long id;
    private String referenceCode;
    private String title;
    private String description;
    private String createdByEmail;
    private String assignedTechnicianEmail;
    private String currentTeamName;
    private String categoryName;
    private String priorityName;
    private String statusName;
}
