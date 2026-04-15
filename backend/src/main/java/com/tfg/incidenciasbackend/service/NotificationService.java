package com.tfg.incidenciasbackend.service;

import com.tfg.incidenciasbackend.common.enums.NotificationType;
import com.tfg.incidenciasbackend.dto.notification.PagedNotificationResponse;
import com.tfg.incidenciasbackend.dto.notification.UnreadCountResponse;
import com.tfg.incidenciasbackend.entity.Attachment;
import com.tfg.incidenciasbackend.entity.Incident;
import com.tfg.incidenciasbackend.entity.IncidentMessage;
import com.tfg.incidenciasbackend.entity.User;

public interface NotificationService {

    PagedNotificationResponse getMyNotifications(Boolean onlyUnread, NotificationType type, int page, int size);

    UnreadCountResponse getUnreadCount();

    void markAsRead(Long notificationId);

    void markAllAsRead();

    void deleteNotification(Long notificationId);

    void notifyIncidentCreated(Incident incident);

    void notifyStatusChanged(Incident incident, String oldStatus, String newStatus);

    void notifyPriorityChanged(Incident incident, String oldPriority, String newPriority);

    void notifyTeamChanged(Incident incident, String oldTeam, String newTeam, User removedTechnician);

    void notifyTechnicianAssigned(Incident incident, User technician);

    void notifyAssigneeRemoved(Incident incident, User removedTechnician);

    void notifyPublicMessageAdded(Incident incident, IncidentMessage message);

    void notifyInternalMessageAdded(Incident incident, IncidentMessage message);

    void notifyAttachmentUploaded(Incident incident, Attachment attachment);

    void notifyIncidentResolved(Incident incident);

    void notifyIncidentClosed(Incident incident);
}