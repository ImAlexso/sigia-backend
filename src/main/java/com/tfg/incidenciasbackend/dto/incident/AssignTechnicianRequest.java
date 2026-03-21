package com.tfg.incidenciasbackend.dto.incident;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AssignTechnicianRequest {
    @NotNull(message = "Technician id is required")
    private Long technicianId;
}