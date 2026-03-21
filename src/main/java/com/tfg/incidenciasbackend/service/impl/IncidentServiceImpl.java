package com.tfg.incidenciasbackend.service.impl;

import com.tfg.incidenciasbackend.common.enums.IncidentEventType;
import com.tfg.incidenciasbackend.common.enums.MessageVisibility;
import com.tfg.incidenciasbackend.dto.attachment.AttachmentResponse;
import com.tfg.incidenciasbackend.dto.incident.AssignTechnicianRequest;
import com.tfg.incidenciasbackend.dto.incident.CreateIncidentRequest;
import com.tfg.incidenciasbackend.dto.incident.IncidentDetailResponse;
import com.tfg.incidenciasbackend.dto.incident.IncidentEventResponse;
import com.tfg.incidenciasbackend.dto.incident.IncidentListResponse;
import com.tfg.incidenciasbackend.dto.incident.IncidentResponse;
import com.tfg.incidenciasbackend.dto.incident.PagedIncidentResponse;
import com.tfg.incidenciasbackend.dto.incident.UpdateIncidentPriorityRequest;
import com.tfg.incidenciasbackend.dto.incident.UpdateIncidentStatusRequest;
import com.tfg.incidenciasbackend.dto.incident.UpdateIncidentTeamRequest;
import com.tfg.incidenciasbackend.dto.message.IncidentMessageResponse;
import com.tfg.incidenciasbackend.entity.Attachment;
import com.tfg.incidenciasbackend.entity.Category;
import com.tfg.incidenciasbackend.entity.Incident;
import com.tfg.incidenciasbackend.entity.IncidentEvent;
import com.tfg.incidenciasbackend.entity.IncidentMessage;
import com.tfg.incidenciasbackend.entity.IncidentStatus;
import com.tfg.incidenciasbackend.entity.Priority;
import com.tfg.incidenciasbackend.entity.Team;
import com.tfg.incidenciasbackend.entity.User;
import com.tfg.incidenciasbackend.exception.BadRequestException;
import com.tfg.incidenciasbackend.exception.ResourceNotFoundException;
import com.tfg.incidenciasbackend.repository.AttachmentRepository;
import com.tfg.incidenciasbackend.repository.CategoryRepository;
import com.tfg.incidenciasbackend.repository.IncidentEventRepository;
import com.tfg.incidenciasbackend.repository.IncidentMessageRepository;
import com.tfg.incidenciasbackend.repository.IncidentRepository;
import com.tfg.incidenciasbackend.repository.IncidentStatusRepository;
import com.tfg.incidenciasbackend.repository.PriorityRepository;
import com.tfg.incidenciasbackend.repository.TeamRepository;
import com.tfg.incidenciasbackend.repository.UserRepository;
import com.tfg.incidenciasbackend.service.AuthorizationService;
import com.tfg.incidenciasbackend.service.CurrentUserService;
import com.tfg.incidenciasbackend.service.IncidentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class IncidentServiceImpl implements IncidentService {

    private final CurrentUserService currentUserService;
    private final AuthorizationService authorizationService;
    private final IncidentStatusRepository incidentStatusRepository;
    private final IncidentMessageRepository incidentMessageRepository;
    private final AttachmentRepository attachmentRepository;
    private final IncidentEventRepository incidentEventRepository;
    private final IncidentRepository incidentRepository;
    private final CategoryRepository categoryRepository;
    private final PriorityRepository priorityRepository;
    private final TeamRepository teamRepository;
    private final UserRepository userRepository;

    @Override
    public IncidentResponse createIncident(CreateIncidentRequest request) {

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        Priority priority = priorityRepository.findById(request.getPriorityId())
                .orElseThrow(() -> new ResourceNotFoundException("Priority not found"));

        IncidentStatus status = incidentStatusRepository.findByName("OPEN")
                .orElseThrow(() -> new ResourceNotFoundException("Default status not found"));

        Team defaultTeam = teamRepository.findByName("IT_SUPPORT")
                .orElseThrow(() -> new ResourceNotFoundException("Default team not found"));

        User createdBy = currentUserService.getCurrentUser();

        Incident incident = new Incident();
        incident.setReferenceCode(generateReferenceCode());
        incident.setTitle(request.getTitle());
        incident.setDescription(request.getDescription());
        incident.setCategory(category);
        incident.setPriority(priority);
        incident.setStatus(status);
        incident.setCurrentTeam(defaultTeam);
        incident.setCreatedBy(createdBy);

        Incident saved = incidentRepository.save(incident);

        createEvent(
                saved,
                IncidentEventType.INCIDENT_CREATED,
                "Incidencia creada",
                createdBy
        );

        createTeamAssignedEvent(saved, createdBy);

        return mapToResponse(saved);
    }

    @Override
    public IncidentResponse getIncidentById(Long id) {
        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found"));

        User currentUser = currentUserService.getCurrentUser();
        authorizationService.validateIncidentAccess(currentUser, incident);

        return mapToResponse(incident);
    }

    @Override
    public PagedIncidentResponse getAllIncidents(String status, String priority, int page, int size) {

        Pageable pageable = PageRequest.of(page, size);
        Page<Incident> incidentsPage;

        User currentUser = currentUserService.getCurrentUser();

        if (authorizationService.isAdmin(currentUser)) {
            if (status != null && priority != null) {
                incidentsPage = incidentRepository.findByStatusNameAndPriorityName(status, priority, pageable);
            } else if (status != null) {
                incidentsPage = incidentRepository.findByStatusName(status, pageable);
            } else if (priority != null) {
                incidentsPage = incidentRepository.findByPriorityName(priority, pageable);
            } else {
                incidentsPage = incidentRepository.findAll(pageable);
            }
        } else if (authorizationService.isManager(currentUser)) {
            if (currentUser.getTeam() == null) {
                throw new BadRequestException("Manager does not belong to any team");
            }

            incidentsPage = incidentRepository.findVisibleForManager(
                    currentUser.getTeam().getId(),
                    status,
                    priority,
                    pageable
            );
        } else if (authorizationService.isTechnician(currentUser)) {
            if (currentUser.getTeam() == null) {
                throw new BadRequestException("Technician does not belong to any team");
            }

            incidentsPage = incidentRepository.findVisibleForTechnician(
                    currentUser.getId(),
                    currentUser.getTeam().getId(),
                    status,
                    priority,
                    pageable
            );
        } else if (authorizationService.isEndUser(currentUser)) {
            incidentsPage = incidentRepository.findVisibleForUser(
                    currentUser.getId(),
                    status,
                    priority,
                    pageable
            );
        } else {
            throw new BadRequestException("Authenticated user does not have a valid role");
        }

        return new PagedIncidentResponse(
                incidentsPage.getContent().stream()
                        .map(this::mapToListResponse)
                        .toList(),
                incidentsPage.getTotalElements(),
                incidentsPage.getTotalPages(),
                incidentsPage.getNumber(),
                incidentsPage.getSize()
        );
    }

    @Override
    public List<IncidentEventResponse> getEventsByIncidentId(Long incidentId) {
        Incident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found"));

        User currentUser = currentUserService.getCurrentUser();
        authorizationService.validateIncidentAccess(currentUser, incident);

        return incidentEventRepository.findByIncidentIdOrderByCreatedAtDesc(incidentId)
                .stream()
                .filter(event -> isEventVisibleToCurrentUser(event, currentUser))
                .map(this::mapToEventResponse)
                .toList();
    }

    @Override
    public IncidentDetailResponse getIncidentDetailById(Long id) {
        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found"));

        User currentUser = currentUserService.getCurrentUser();
        authorizationService.validateIncidentAccess(currentUser, incident);

        List<IncidentMessageResponse> messages = incidentMessageRepository.findByIncidentId(id)
                .stream()
                .filter(message -> {
                    if (authorizationService.isEndUser(currentUser)) {
                        return message.getVisibility() == MessageVisibility.PUBLIC;
                    }
                    return true;
                })
                .map(this::mapToMessageResponse)
                .toList();

        List<AttachmentResponse> attachments = attachmentRepository.findByIncidentId(id)
                .stream()
                .filter(att -> !att.getIsDeleted())
                .map(this::mapToAttachmentResponse)
                .toList();

        List<IncidentEventResponse> events = incidentEventRepository.findByIncidentIdOrderByCreatedAtDesc(id)
                .stream()
                .filter(event -> isEventVisibleToCurrentUser(event, currentUser))
                .map(this::mapToEventResponse)
                .toList();

        return new IncidentDetailResponse(
                incident.getId(),
                incident.getReferenceCode(),
                incident.getTitle(),
                incident.getDescription(),
                incident.getCreatedBy().getEmail(),
                incident.getAssignedTechnician() != null ? incident.getAssignedTechnician().getEmail() : null,
                incident.getCurrentTeam().getName(),
                incident.getCategory().getName(),
                incident.getPriority().getName(),
                incident.getStatus().getName(),
                incident.getResolvedAt(),
                incident.getClosedAt(),
                messages,
                attachments,
                events
        );
    }

    private boolean isEventVisibleToCurrentUser(IncidentEvent event, User currentUser) {
        if (authorizationService.isEndUser(currentUser)) {
            return event.getEventType() != IncidentEventType.MESSAGE_ADDED
                    && event.getEventType() != IncidentEventType.ATTACHMENT_UPLOADED
                    && event.getEventType() != IncidentEventType.ATTACHMENT_DELETED;
        }
        return true;
    }

    @Override
    public IncidentResponse updateIncidentStatus(Long id, UpdateIncidentStatusRequest request) {

        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found"));

        User currentUser = currentUserService.getCurrentUser();
        authorizationService.validateCanManageIncident(currentUser, incident);

        IncidentStatus newStatus = incidentStatusRepository.findById(request.getStatusId())
                .orElseThrow(() -> new ResourceNotFoundException("Status not found"));

        String oldStatusName = incident.getStatus().getName();
        String newStatusName = newStatus.getName();

        validateStatusTransition(oldStatusName, newStatusName);

        incident.setStatus(newStatus);

        Incident saved = incidentRepository.save(incident);

        createStatusChangedEvent(saved, currentUser, oldStatusName, newStatusName);

        return mapToResponse(saved);
    }

    @Override
    public IncidentResponse updateIncidentPriority(Long id, UpdateIncidentPriorityRequest request) {

        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found"));

        User currentUser = currentUserService.getCurrentUser();
        authorizationService.validateCanManageIncident(currentUser, incident);

        Priority newPriority = priorityRepository.findById(request.getPriorityId())
                .orElseThrow(() -> new ResourceNotFoundException("Priority not found"));

        validateIncidentNotClosed(incident);

        if (incident.getPriority().getId().equals(newPriority.getId())) {
            throw new BadRequestException("Incident already has the specified priority");
        }

        String oldPriorityName = incident.getPriority().getName();
        String newPriorityName = newPriority.getName();

        incident.setPriority(newPriority);

        Incident saved = incidentRepository.save(incident);

        createPriorityChangedEvent(saved, currentUser, oldPriorityName, newPriorityName);

        return mapToResponse(saved);
    }

    @Override
    public IncidentResponse updateIncidentTeam(Long id, UpdateIncidentTeamRequest request) {

        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found"));

        User currentUser = currentUserService.getCurrentUser();
        authorizationService.validateCanManageIncident(currentUser, incident);

        Team newTeam = teamRepository.findById(request.getTeamId())
                .orElseThrow(() -> new ResourceNotFoundException("Team not found"));

        validateIncidentNotClosed(incident);

        if (incident.getCurrentTeam().getId().equals(newTeam.getId())) {
            throw new BadRequestException("Incident already has the specified team");
        }

        String oldTeamName = incident.getCurrentTeam().getName();
        String newTeamName = newTeam.getName();

        incident.setCurrentTeam(newTeam);

        String removedTechnicianEmail = null;

        if (incident.getAssignedTechnician() != null
                && incident.getAssignedTechnician().getTeam() != null
                && !incident.getAssignedTechnician().getTeam().getId().equals(newTeam.getId())) {
            removedTechnicianEmail = incident.getAssignedTechnician().getEmail();
            incident.setAssignedTechnician(null);
        }

        Incident saved = incidentRepository.save(incident);

        createTeamChangedEvent(saved, currentUser, oldTeamName, newTeamName);

        if (removedTechnicianEmail != null) {
            createAssigneeRemovedEvent(saved, currentUser, removedTechnicianEmail);
        }

        return mapToResponse(saved);
    }

    @Override
    public IncidentResponse assignTechnician(Long id, AssignTechnicianRequest request) {

        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found"));

        User currentUser = currentUserService.getCurrentUser();
        authorizationService.validateCanAssignTechnician(currentUser, incident);

        if (authorizationService.isTechnician(currentUser)
                && !currentUser.getId().equals(request.getTechnicianId())) {
            throw new BadRequestException("Technicians can only assign incidents to themselves");
        }

        User technician = userRepository.findById(request.getTechnicianId())
                .orElseThrow(() -> new ResourceNotFoundException("Technician not found"));

        validateIncidentNotClosed(incident);

        if (!authorizationService.isTechnician(technician)) {
            throw new BadRequestException("Assigned user is not a technician");
        }

        if (technician.getTeam() == null) {
            throw new BadRequestException("Technician does not belong to any team");
        }

        if (!technician.getTeam().getId().equals(incident.getCurrentTeam().getId())) {
            throw new BadRequestException("Technician does not belong to the current incident team");
        }

        if (incident.getAssignedTechnician() != null
                && incident.getAssignedTechnician().getId().equals(technician.getId())) {
            throw new BadRequestException("Incident already has the specified technician");
        }

        String oldTechnician = incident.getAssignedTechnician() != null
                ? incident.getAssignedTechnician().getEmail()
                : null;

        String newTechnician = technician.getEmail();

        incident.setAssignedTechnician(technician);

        Incident saved = incidentRepository.save(incident);

        createTechnicianAssignedEvent(saved, currentUser, oldTechnician, newTechnician);

        return mapToResponse(saved);
    }

    @Override
    public IncidentResponse resolveIncident(Long id) {

        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found"));

        User currentUser = currentUserService.getCurrentUser();
        authorizationService.validateCanResolveIncident(currentUser, incident);

        IncidentStatus resolvedStatus = incidentStatusRepository.findByName("RESOLVED")
                .orElseThrow(() -> new ResourceNotFoundException("Resolved status not found"));

        String oldStatus = incident.getStatus().getName();

        if ("RESOLVED".equals(oldStatus)) {
            throw new BadRequestException("Incident is already resolved");
        }

        if ("CLOSED".equals(oldStatus)) {
            throw new BadRequestException("Cannot resolve a closed incident");
        }

        validateIncidentHasAssignedTechnician(incident);

        incident.setStatus(resolvedStatus);
        incident.setResolvedAt(LocalDateTime.now());

        Incident saved = incidentRepository.save(incident);

        createIncidentResolvedEvent(saved, currentUser, oldStatus);

        return mapToResponse(saved);
    }

    private void validateIncidentHasAssignedTechnician(Incident incident) {
        if (incident.getAssignedTechnician() == null) {
            throw new BadRequestException("Incident cannot be resolved without an assigned technician");
        }
    }

    @Override
    public IncidentResponse closeIncident(Long id) {

        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found"));

        User currentUser = currentUserService.getCurrentUser();
        authorizationService.validateCanCloseIncident(currentUser, incident);

        IncidentStatus closedStatus = incidentStatusRepository.findByName("CLOSED")
                .orElseThrow(() -> new ResourceNotFoundException("Closed status not found"));

        String oldStatus = incident.getStatus().getName();

        if ("CLOSED".equals(oldStatus)) {
            throw new BadRequestException("Incident is already closed");
        }

        if (!"RESOLVED".equals(oldStatus)) {
            throw new BadRequestException("Only resolved incidents can be closed");
        }

        incident.setStatus(closedStatus);
        incident.setClosedAt(LocalDateTime.now());

        Incident saved = incidentRepository.save(incident);

        createIncidentClosedEvent(saved, currentUser, oldStatus);

        return mapToResponse(saved);
    }

    private String generateReferenceCode() {
        return "INC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private IncidentResponse mapToResponse(Incident incident) {
        return new IncidentResponse(
                incident.getId(),
                incident.getReferenceCode(),
                incident.getTitle(),
                incident.getDescription(),
                incident.getCreatedBy().getEmail(),
                incident.getAssignedTechnician() != null ? incident.getAssignedTechnician().getEmail() : null,
                incident.getCurrentTeam().getName(),
                incident.getCategory().getName(),
                incident.getPriority().getName(),
                incident.getStatus().getName()
        );
    }

    private IncidentListResponse mapToListResponse(Incident incident) {
        return new IncidentListResponse(
                incident.getId(),
                incident.getReferenceCode(),
                incident.getTitle(),
                incident.getStatus().getName(),
                incident.getPriority().getName(),
                incident.getCurrentTeam().getName()
        );
    }

    private IncidentEventResponse mapToEventResponse(IncidentEvent event) {
        return new IncidentEventResponse(
                event.getId(),
                event.getIncident().getId(),
                event.getEventType().name(),
                event.getEventDescription(),
                event.getPerformedBy().getEmail(),
                event.getCreatedAt()
        );
    }

    private IncidentMessageResponse mapToMessageResponse(IncidentMessage message) {
        return new IncidentMessageResponse(
                message.getId(),
                message.getIncident().getId(),
                message.getAuthor().getEmail(),
                message.getMessage(),
                message.getVisibility().name()
        );
    }

    private AttachmentResponse mapToAttachmentResponse(Attachment attachment) {
        return new AttachmentResponse(
                attachment.getId(),
                attachment.getIncident().getId(),
                attachment.getOriginalFileName(),
                attachment.getContentType(),
                attachment.getFileSize(),
                attachment.getUploadedBy().getEmail(),
                attachment.getAttachmentType().name()
        );
    }

    private void createEvent(Incident incident, IncidentEventType type, String description, User user) {
        IncidentEvent event = new IncidentEvent();
        event.setIncident(incident);
        event.setPerformedBy(user);
        event.setEventType(type);
        event.setEventDescription(description);
        event.setCreatedAt(LocalDateTime.now());

        incidentEventRepository.save(event);
    }

    private void createStatusChangedEvent(Incident incident, User user, String oldValue, String newValue) {
        IncidentEvent event = new IncidentEvent();
        event.setIncident(incident);
        event.setPerformedBy(user);
        event.setEventType(IncidentEventType.STATUS_CHANGED);
        event.setEventDescription("Estado cambiado de " + oldValue + " a " + newValue);
        event.setOldValue(oldValue);
        event.setNewValue(newValue);
        event.setCreatedAt(LocalDateTime.now());

        incidentEventRepository.save(event);
    }

    private void createPriorityChangedEvent(Incident incident, User user, String oldValue, String newValue) {
        IncidentEvent event = new IncidentEvent();
        event.setIncident(incident);
        event.setPerformedBy(user);
        event.setEventType(IncidentEventType.PRIORITY_CHANGED);
        event.setEventDescription("Prioridad cambiada de " + oldValue + " a " + newValue);
        event.setOldValue(oldValue);
        event.setNewValue(newValue);
        event.setCreatedAt(LocalDateTime.now());

        incidentEventRepository.save(event);
    }

    private void createTeamChangedEvent(Incident incident, User user, String oldValue, String newValue) {
        IncidentEvent event = new IncidentEvent();
        event.setIncident(incident);
        event.setPerformedBy(user);
        event.setEventType(IncidentEventType.TEAM_CHANGED);
        event.setEventDescription("Equipo cambiado de " + oldValue + " a " + newValue);
        event.setOldValue(oldValue);
        event.setNewValue(newValue);
        event.setCreatedAt(LocalDateTime.now());

        incidentEventRepository.save(event);
    }

    private void createTechnicianAssignedEvent(Incident incident, User user, String oldValue, String newValue) {
        IncidentEvent event = new IncidentEvent();
        event.setIncident(incident);
        event.setPerformedBy(user);
        event.setEventType(IncidentEventType.TECHNICIAN_ASSIGNED);
        event.setEventDescription("Técnico asignado: " + newValue);
        event.setOldValue(oldValue);
        event.setNewValue(newValue);
        event.setCreatedAt(LocalDateTime.now());

        incidentEventRepository.save(event);
    }

    private void createIncidentResolvedEvent(Incident incident, User user, String oldValue) {
        IncidentEvent event = new IncidentEvent();
        event.setIncident(incident);
        event.setPerformedBy(user);
        event.setEventType(IncidentEventType.INCIDENT_RESOLVED);
        event.setEventDescription("Incidencia resuelta. Estado anterior: " + oldValue);
        event.setOldValue(oldValue);
        event.setNewValue("RESOLVED");
        event.setCreatedAt(LocalDateTime.now());

        incidentEventRepository.save(event);
    }

    private void createTeamAssignedEvent(Incident incident, User user) {
        if (incident.getCurrentTeam() == null) {
            return;
        }

        IncidentEvent event = new IncidentEvent();
        event.setIncident(incident);
        event.setPerformedBy(user);
        event.setEventType(IncidentEventType.TEAM_ASSIGNED);
        event.setEventDescription("Equipo asignado: " + incident.getCurrentTeam().getName());
        event.setOldValue(null);
        event.setNewValue(incident.getCurrentTeam().getName());
        event.setCreatedAt(LocalDateTime.now());

        incidentEventRepository.save(event);
    }

    private void createIncidentClosedEvent(Incident incident, User user, String oldValue) {
        IncidentEvent event = new IncidentEvent();
        event.setIncident(incident);
        event.setPerformedBy(user);
        event.setEventType(IncidentEventType.INCIDENT_CLOSED);
        event.setEventDescription("Incidencia cerrada. Estado anterior: " + oldValue);
        event.setOldValue(oldValue);
        event.setNewValue("CLOSED");
        event.setCreatedAt(LocalDateTime.now());

        incidentEventRepository.save(event);
    }

    private void validateStatusTransition(String currentStatus, String newStatus) {

        if (currentStatus.equals(newStatus)) {
            throw new BadRequestException("Incident already has the specified status");
        }

        if ("CLOSED".equals(currentStatus)) {
            throw new BadRequestException("Cannot change status of a closed incident");
        }

        if ("RESOLVED".equals(newStatus)) {
            throw new BadRequestException("RESOLVED status must be set through the resolve endpoint");
        }

        if ("CLOSED".equals(newStatus)) {
            throw new BadRequestException("CLOSED status must be set through the close endpoint");
        }

        if ("RESOLVED".equals(currentStatus) && "OPEN".equals(newStatus)) {
            throw new BadRequestException("Cannot move a resolved incident back to OPEN");
        }
    }

    private void validateIncidentNotClosed(Incident incident) {
        if ("CLOSED".equals(incident.getStatus().getName())) {
            throw new BadRequestException("Cannot modify a closed incident");
        }
    }

    private void createAssigneeRemovedEvent(Incident incident, User user, String removedTechnicianEmail) {
        IncidentEvent event = new IncidentEvent();
        event.setIncident(incident);
        event.setPerformedBy(user);
        event.setEventType(IncidentEventType.ASSIGNEE_REMOVED);
        event.setEventDescription("Técnico desasignado automáticamente: " + removedTechnicianEmail);
        event.setOldValue(removedTechnicianEmail);
        event.setNewValue(null);
        event.setCreatedAt(LocalDateTime.now());

        incidentEventRepository.save(event);
    }
}
