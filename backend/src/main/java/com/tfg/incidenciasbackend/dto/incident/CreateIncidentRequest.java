package com.tfg.incidenciasbackend.dto.incident;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateIncidentRequest {

    private Boolean useAi;

    @NotBlank
    private String title;

    @NotBlank
    private String description;

    private Long categoryId;

    private Long priorityId;

    private Long teamId;
}