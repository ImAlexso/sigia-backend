package com.tfg.incidenciasbackend.dto.incident;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateIncidentPriorityRequest {
    @NotNull(message = "Priority id is required")
    private Long priorityId;
}