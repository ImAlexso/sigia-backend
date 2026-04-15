package com.tfg.incidenciasbackend.dto.message;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class IncidentMessageResponse {

    private Long id;
    private Long incidentId;

    private Long authorId;
    private String authorName;
    private String authorEmail;
    private String authorRole;

    private String message;
    private String visibility;
    private LocalDateTime createdAt;
}