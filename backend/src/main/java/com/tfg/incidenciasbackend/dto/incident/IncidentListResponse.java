package com.tfg.incidenciasbackend.dto.incident;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class IncidentListResponse {

    private Long id;
    private String referenceCode;
    private String title;
    private String statusName;
    private String priorityName;
    private String currentTeamName;

    private Long assignedTechnicianId;
    private String assignedTechnicianEmail;
    private String assignedTechnicianName;

    private Boolean isAssignedToCurrentUser;
    private Boolean canAssignToMe;

    private LocalDateTime createdAt;
}