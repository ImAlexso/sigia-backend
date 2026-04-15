package com.tfg.incidenciasbackend.dto.incident;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class IncidentSummaryResponse {

    private Long id;
    private String referenceCode;
    private String title;
    private String currentTeamName;
    private String priorityName;
    private String statusName;
}