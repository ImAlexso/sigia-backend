package com.tfg.incidenciasbackend.dto.message;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateIncidentMessageRequest {

    @NotBlank
    private String message;

    private boolean internal;
}