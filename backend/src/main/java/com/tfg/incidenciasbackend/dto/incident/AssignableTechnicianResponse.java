package com.tfg.incidenciasbackend.dto.incident;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AssignableTechnicianResponse {
    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private Long teamId;
    private String teamName;
}