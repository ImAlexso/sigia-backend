package com.tfg.incidenciasbackend.dto.incident;

import lombok.Getter;
import lombok.Setter;
import jakarta.validation.constraints.NotNull;

@Getter
@Setter
public class UpdateIncidentTeamRequest {
    @NotNull(message = "Team id is required")
    private Long teamId;
}