package com.tfg.incidenciasbackend.dto.catalog;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class TeamTechnicianResponse {
    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private Long teamId;
    private String teamName;
}