package com.tfg.incidenciasbackend.dto.catalog;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class IncidentStatusResponse {
    private Long id;
    private String name;
    private String description;
    private Boolean active;
}