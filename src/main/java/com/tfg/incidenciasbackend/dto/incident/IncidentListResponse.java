package com.tfg.incidenciasbackend.dto.incident;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class IncidentListResponse {
    private Long id;
    private String referenceCode;
    private String title;
    private String statusName;
    private String priorityName;
    private String currentTeamName;
}
