package com.tfg.incidenciasbackend.dto.notification;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class NotificationResponse {

    private Long id;
    private Long incidentId;
    private String referenceCode;
    private String type;
    private String title;
    private String body;
    private Boolean read;
    private LocalDateTime readAt;
    private LocalDateTime createdAt;
    private String targetUrl;

    private Long actorId;
    private String actorEmail;
    private String actorName;
}