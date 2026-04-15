package com.tfg.incidenciasbackend.dto.incident;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AiSuggestionResponse {

    private boolean aiEnabled;
    private String suggestedTitle;
    private String summary;
    private Long categoryId;
    private String categoryName;
    private Long priorityId;
    private String priorityName;
    private Long teamId;
    private String teamName;
    private Integer confidence;
    private String reasoning;
}