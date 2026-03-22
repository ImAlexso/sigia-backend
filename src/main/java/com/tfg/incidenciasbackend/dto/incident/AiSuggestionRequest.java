package com.tfg.incidenciasbackend.dto.incident;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AiSuggestionRequest {

    @NotBlank
    private String title;

    @NotBlank
    private String description;
}