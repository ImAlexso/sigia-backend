package com.tfg.incidenciasbackend.dto.incident;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateIncidentStatusRequest {
    @NotNull(message = "Status id is required")
    private Long statusId;
}