package com.tfg.incidenciasbackend.dto.notification;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class PagedNotificationResponse {

    private List<NotificationResponse> content;
    private long totalElements;
    private int totalPages;
    private int page;
    private int size;
}