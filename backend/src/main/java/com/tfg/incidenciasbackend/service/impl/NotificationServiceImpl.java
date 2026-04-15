package com.tfg.incidenciasbackend.service.impl;

import com.tfg.incidenciasbackend.common.enums.NotificationType;
import com.tfg.incidenciasbackend.dto.notification.NotificationResponse;
import com.tfg.incidenciasbackend.dto.notification.PagedNotificationResponse;
import com.tfg.incidenciasbackend.dto.notification.UnreadCountResponse;
import com.tfg.incidenciasbackend.entity.Attachment;
import com.tfg.incidenciasbackend.entity.Incident;
import com.tfg.incidenciasbackend.entity.IncidentMessage;
import com.tfg.incidenciasbackend.entity.Notification;
import com.tfg.incidenciasbackend.entity.User;
import com.tfg.incidenciasbackend.exception.ResourceNotFoundException;
import com.tfg.incidenciasbackend.repository.NotificationRepository;
import com.tfg.incidenciasbackend.repository.UserRepository;
import com.tfg.incidenciasbackend.service.CurrentUserService;
import com.tfg.incidenciasbackend.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final CurrentUserService currentUserService;
    private final UserRepository userRepository;

    @Override
    public PagedNotificationResponse getMyNotifications(Boolean onlyUnread, NotificationType type, int page, int size) {
        User currentUser = currentUserService.getCurrentUser();
        Pageable pageable = PageRequest.of(page, size);

        boolean unread = Boolean.TRUE.equals(onlyUnread);
        Page<Notification> result;

        if (unread && type != null) {
            result = notificationRepository.findByUserIdAndDeletedFalseAndReadFalseAndTypeOrderByCreatedAtDesc(
                    currentUser.getId(), type, pageable
            );
        } else if (unread) {
            result = notificationRepository.findByUserIdAndDeletedFalseAndReadFalseOrderByCreatedAtDesc(
                    currentUser.getId(), pageable
            );
        } else if (type != null) {
            result = notificationRepository.findByUserIdAndDeletedFalseAndTypeOrderByCreatedAtDesc(
                    currentUser.getId(), type, pageable
            );
        } else {
            result = notificationRepository.findByUserIdAndDeletedFalseOrderByCreatedAtDesc(
                    currentUser.getId(), pageable
            );
        }

        return new PagedNotificationResponse(
                result.getContent().stream().map(this::mapToResponse).toList(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.getNumber(),
                result.getSize()
        );
    }

    @Override
    public UnreadCountResponse getUnreadCount() {
        User currentUser = currentUserService.getCurrentUser();
        long count = notificationRepository.countByUserIdAndDeletedFalseAndReadFalse(currentUser.getId());
        return new UnreadCountResponse(count);
    }

    @Override
    public void markAsRead(Long notificationId) {
        User currentUser = currentUserService.getCurrentUser();

        Notification notification = notificationRepository
                .findByIdAndUserIdAndDeletedFalse(notificationId, currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));

        if (!Boolean.TRUE.equals(notification.getRead())) {
            notification.setRead(true);
            notification.setReadAt(LocalDateTime.now());
            notificationRepository.save(notification);
        }
    }

    @Override
    public void markAllAsRead() {
        User currentUser = currentUserService.getCurrentUser();

        List<Notification> notifications =
                notificationRepository.findByUserIdAndDeletedFalseAndReadFalse(currentUser.getId());

        LocalDateTime now = LocalDateTime.now();

        notifications.forEach(notification -> {
            notification.setRead(true);
            notification.setReadAt(now);
        });

        notificationRepository.saveAll(notifications);
    }

    @Override
    public void deleteNotification(Long notificationId) {
        User currentUser = currentUserService.getCurrentUser();

        Notification notification = notificationRepository
                .findByIdAndUserIdAndDeletedFalse(notificationId, currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));

        notification.setDeleted(true);
        notification.setDeletedAt(LocalDateTime.now());

        notificationRepository.save(notification);
    }

    @Override
    public void notifyIncidentCreated(Incident incident) {
        Set<User> recipients = new LinkedHashSet<>();

        addEndUser(recipients, incident);
        addTechnicianRecipients(recipients, incident);
        addManagersOfCurrentTeam(recipients, incident);

        createNotifications(
                recipients,
                incident,
                NotificationType.INCIDENT_CREATED,
                "Incidencia creada: " + incident.getReferenceCode(),
                "Se ha creado la incidencia " + incident.getReferenceCode()
        );
    }

    @Override
    public void notifyStatusChanged(Incident incident, String oldStatus, String newStatus) {
        Set<User> recipients = new LinkedHashSet<>();

        addEndUser(recipients, incident);
        addTechnicianRecipients(recipients, incident);

        createNotifications(
                recipients,
                incident,
                NotificationType.STATUS_CHANGED,
                "Cambio de estado en " + incident.getReferenceCode(),
                "La incidencia ha pasado de " + oldStatus + " a " + newStatus
        );
    }

    @Override
    public void notifyPriorityChanged(Incident incident, String oldPriority, String newPriority) {
        Set<User> recipients = new LinkedHashSet<>();

        addEndUser(recipients, incident);
        addTechnicianRecipients(recipients, incident);

        createNotifications(
                recipients,
                incident,
                NotificationType.PRIORITY_CHANGED,
                "Cambio de prioridad en " + incident.getReferenceCode(),
                "La prioridad ha cambiado de " + oldPriority + " a " + newPriority
        );
    }

    @Override
    public void notifyTeamChanged(Incident incident, String oldTeam, String newTeam, User removedTechnician) {
        Set<User> recipients = new LinkedHashSet<>();

        addEndUser(recipients, incident);
        addTechnicianRecipients(recipients, incident);
        addManagersOfCurrentTeam(recipients, incident);

        if (removedTechnician != null) {
            recipients.add(removedTechnician);
        }

        createNotifications(
                recipients,
                incident,
                NotificationType.TEAM_CHANGED,
                "Cambio de equipo en " + incident.getReferenceCode(),
                "La incidencia ha cambiado del equipo " + oldTeam + " al equipo " + newTeam
        );
    }

    @Override
    public void notifyTechnicianAssigned(Incident incident, User technician) {
        Set<User> recipients = new LinkedHashSet<>();

        addEndUser(recipients, incident);

        if (technician != null) {
            recipients.add(technician);
        }

        addManagersOfCurrentTeam(recipients, incident);

        createNotifications(
                recipients,
                incident,
                NotificationType.TECHNICIAN_ASSIGNED,
                "Técnico asignado en " + incident.getReferenceCode(),
                "Se ha asignado el técnico " + technician.getEmail() + " a la incidencia"
        );
    }

    @Override
    public void notifyAssigneeRemoved(Incident incident, User removedTechnician) {
        if (removedTechnician == null) {
            return;
        }

        Set<User> recipients = new LinkedHashSet<>();
        addEndUser(recipients, incident);
        recipients.add(removedTechnician);

        createNotifications(
                recipients,
                incident,
                NotificationType.ASSIGNEE_REMOVED,
                "Técnico desasignado en " + incident.getReferenceCode(),
                "El técnico " + removedTechnician.getEmail() + " ha sido desasignado de la incidencia"
        );
    }

    @Override
    public void notifyPublicMessageAdded(Incident incident, IncidentMessage message) {
        Set<User> recipients = new LinkedHashSet<>();

        addEndUser(recipients, incident);
        addTechnicianRecipients(recipients, incident);

        createNotifications(
                recipients,
                incident,
                NotificationType.MESSAGE_PUBLIC,
                "Nuevo mensaje público en " + incident.getReferenceCode(),
                "Se ha añadido un nuevo mensaje público en la incidencia"
        );
    }

    @Override
    public void notifyInternalMessageAdded(Incident incident, IncidentMessage message) {
        Set<User> recipients = new LinkedHashSet<>();

        addTechnicianRecipients(recipients, incident);
        addManagersOfCurrentTeam(recipients, incident);

        createNotifications(
                recipients,
                incident,
                NotificationType.MESSAGE_INTERNAL,
                "Nuevo mensaje interno en " + incident.getReferenceCode(),
                "Se ha añadido un nuevo mensaje interno en la incidencia"
        );
    }

    @Override
    public void notifyAttachmentUploaded(Incident incident, Attachment attachment) {
        Set<User> recipients = new LinkedHashSet<>();

        addEndUser(recipients, incident);
        addTechnicianRecipients(recipients, incident);

        createNotifications(
                recipients,
                incident,
                NotificationType.ATTACHMENT_UPLOADED,
                "Nuevo adjunto en " + incident.getReferenceCode(),
                "Se ha subido el archivo " + attachment.getOriginalFileName()
        );
    }

    @Override
    public void notifyIncidentResolved(Incident incident) {
        Set<User> recipients = new LinkedHashSet<>();

        addEndUser(recipients, incident);
        addTechnicianRecipients(recipients, incident);

        createNotifications(
                recipients,
                incident,
                NotificationType.INCIDENT_RESOLVED,
                "Incidencia resuelta: " + incident.getReferenceCode(),
                "La incidencia ha sido resuelta"
        );
    }

    @Override
    public void notifyIncidentClosed(Incident incident) {
        Set<User> recipients = new LinkedHashSet<>();

        addEndUser(recipients, incident);
        addTechnicianRecipients(recipients, incident);

        createNotifications(
                recipients,
                incident,
                NotificationType.INCIDENT_CLOSED,
                "Incidencia cerrada: " + incident.getReferenceCode(),
                "La incidencia ha sido cerrada"
        );
    }

    private void addEndUser(Set<User> recipients, Incident incident) {
        if (incident.getCreatedBy() != null) {
            recipients.add(incident.getCreatedBy());
        }
    }

    private void addTechnicianRecipients(Set<User> recipients, Incident incident) {
        if (incident.getAssignedTechnician() != null) {
            recipients.add(incident.getAssignedTechnician());
            return;
        }

        if (incident.getCurrentTeam() != null) {
            recipients.addAll(userRepository.findActiveTechniciansByTeamId(incident.getCurrentTeam().getId()));
        }
    }

    private void addManagersOfCurrentTeam(Set<User> recipients, Incident incident) {
        if (incident.getCurrentTeam() == null) {
            return;
        }

        recipients.addAll(userRepository.findActiveManagersByTeamId(incident.getCurrentTeam().getId()));
    }

    private void createNotifications(
            Set<User> recipients,
            Incident incident,
            NotificationType type,
            String title,
            String body
    ) {
        if (recipients.isEmpty()) {
            return;
        }

        User actor = currentUserService.getCurrentUser();

        String actorName = buildActorName(actor);

        List<Notification> notifications = recipients.stream()
                .filter(user -> user != null && user.getId() != null)
                .filter(user -> actor == null || !user.getId().equals(actor.getId()))
                .map(user -> {
                    Notification notification = new Notification();
                    notification.setUser(user);
                    notification.setIncident(incident);
                    notification.setType(type);
                    notification.setTitle(title);
                    notification.setBody(body);
                    notification.setRead(false);
                    notification.setDeleted(false);
                    notification.setTargetUrl("/incidents/" + incident.getId());

                    if (actor != null) {
                        notification.setActorId(actor.getId());
                        notification.setActorEmail(actor.getEmail());
                        notification.setActorName(actorName);
                    }

                    return notification;
                })
                .toList();

        notificationRepository.saveAll(notifications);
    }

    private NotificationResponse mapToResponse(Notification notification) {
        Long incidentId = notification.getIncident() != null ? notification.getIncident().getId() : null;
        String referenceCode = notification.getIncident() != null ? notification.getIncident().getReferenceCode() : null;

        return new NotificationResponse(
                notification.getId(),
                incidentId,
                referenceCode,
                notification.getType().name(),
                notification.getTitle(),
                notification.getBody(),
                notification.getRead(),
                notification.getReadAt(),
                notification.getCreatedAt(),
                notification.getTargetUrl(),
                notification.getActorId(),
                notification.getActorEmail(),
                notification.getActorName()
        );
    }
    private String buildActorName(User actor) {
        if (actor == null) {
            return null;
        }

        String firstName = actor.getFirstName() != null ? actor.getFirstName().trim() : "";
        String lastName = actor.getLastName() != null ? actor.getLastName().trim() : "";

        String fullName = (firstName + " " + lastName).trim();

        if (!fullName.isBlank()) {
            return fullName;
        }

        return actor.getEmail();
    }
}
