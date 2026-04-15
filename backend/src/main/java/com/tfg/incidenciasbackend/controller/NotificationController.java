package com.tfg.incidenciasbackend.controller;

import com.tfg.incidenciasbackend.common.enums.NotificationType;
import com.tfg.incidenciasbackend.dto.notification.PagedNotificationResponse;
import com.tfg.incidenciasbackend.dto.notification.UnreadCountResponse;
import com.tfg.incidenciasbackend.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @PreAuthorize("hasAnyRole('USER','TECHNICIAN','MANAGER')")
    @GetMapping
    public PagedNotificationResponse getMyNotifications(
            @RequestParam(required = false) Boolean onlyUnread,
            @RequestParam(required = false) NotificationType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return notificationService.getMyNotifications(onlyUnread, type, page, size);
    }

    @PreAuthorize("hasAnyRole('USER','TECHNICIAN','MANAGER')")
    @GetMapping("/unread-count")
    public UnreadCountResponse getUnreadCount() {
        return notificationService.getUnreadCount();
    }

    @PreAuthorize("hasAnyRole('USER','TECHNICIAN','MANAGER')")
    @PatchMapping("/{id}/read")
    public ResponseEntity<Void> markAsRead(@PathVariable Long id) {
        notificationService.markAsRead(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyRole('USER','TECHNICIAN','MANAGER')")
    @PatchMapping("/read-all")
    public ResponseEntity<Void> markAllAsRead() {
        notificationService.markAllAsRead();
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyRole('USER','TECHNICIAN','MANAGER')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteNotification(@PathVariable Long id) {
        notificationService.deleteNotification(id);
        return ResponseEntity.noContent().build();
    }
}