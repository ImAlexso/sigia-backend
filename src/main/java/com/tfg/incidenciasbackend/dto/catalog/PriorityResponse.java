package com.tfg.incidenciasbackend.dto.catalog;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class PriorityResponse {
    private Long id;
    private String name;
    private Integer level;
    private String description;
    private Boolean active;
}