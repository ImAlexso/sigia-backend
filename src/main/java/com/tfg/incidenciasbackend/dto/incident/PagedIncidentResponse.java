package com.tfg.incidenciasbackend.dto.incident;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class PagedIncidentResponse {

    private List<IncidentListResponse> content;
    private long totalElements;
    private int totalPages;
    private int page;
    private int size;
}