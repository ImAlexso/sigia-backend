package com.tfg.incidenciasbackend.service.impl;

import com.tfg.incidenciasbackend.common.enums.IncidentEventType;
import com.tfg.incidenciasbackend.common.enums.MessageVisibility;
import com.tfg.incidenciasbackend.dto.attachment.AttachmentResponse;
import com.tfg.incidenciasbackend.dto.incident.*;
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
import com.tfg.incidenciasbackend.config.AiProperties;
import com.tfg.incidenciasbackend.service.IncidentAiService;
import com.tfg.incidenciasbackend.service.NotificationService;
import com.tfg.incidenciasbackend.repository.UserRoleRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class IncidentServiceImpl implements IncidentService {

    private final UserRoleRepository userRoleRepository;
    private final NotificationService notificationService;
    private final IncidentAiService incidentAiService;
    private final AiProperties aiProperties;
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

        boolean useAi = Boolean.TRUE.equals(request.getUseAi());

        IncidentClassificationData classificationData;

        if (useAi) {
            classificationData = classifyWithAiOrFallback(request);
        } else {
            classificationData = classifyManually(request);
        }

        IncidentStatus status = incidentStatusRepository.findByName("OPEN")
                .orElseThrow(() -> new ResourceNotFoundException("Default status not found"));

        User createdBy = currentUserService.getCurrentUser();

        Incident incident = new Incident();
        incident.setReferenceCode(generateReferenceCode());
        incident.setTitle(classificationData.title());
        incident.setDescription(request.getDescription());
        incident.setCategory(classificationData.category());
        incident.setPriority(classificationData.priority());
        incident.setStatus(status);
        incident.setCurrentTeam(classificationData.team());
        incident.setCreatedBy(createdBy);

        Incident saved = incidentRepository.save(incident);

        if (useAi && aiProperties.isEnabled()) {
            createAiClassificationAttemptedEvent(saved, createdBy);

            if (classificationData.aiUsed()) {
                createAiClassificationAppliedEvent(saved, createdBy, classificationData);
            } else {
                createAiClassificationFailedEvent(saved, createdBy, classificationData);
            }
        }

        createEvent(
                saved,
                IncidentEventType.INCIDENT_CREATED,
                "Incident created",
                createdBy
        );

        createTeamAssignedEvent(saved, createdBy);
        notificationService.notifyIncidentCreated(saved);

        return mapToResponse(saved);
    }

    private IncidentClassificationData classifyManually(CreateIncidentRequest request) {

        if (request.getCategoryId() == null) {
            throw new BadRequestException("categoryId is required when useAi is false");
        }

        if (request.getPriorityId() == null) {
            throw new BadRequestException("priorityId is required when useAi is false");
        }

        if (request.getTeamId() == null) {
            throw new BadRequestException("teamId is required when useAi is false");
        }

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        Priority priority = priorityRepository.findById(request.getPriorityId())
                .orElseThrow(() -> new ResourceNotFoundException("Priority not found"));

        Team team = teamRepository.findById(request.getTeamId())
                .orElseThrow(() -> new ResourceNotFoundException("Team not found"));

        return new IncidentClassificationData(
                request.getTitle(),
                category,
                priority,
                team,
                null,
                null,
                false
        );
    }

    private record IncidentClassificationData(
            String title,
            Category category,
            Priority priority,
            Team team,
            String reasoning,
            Integer confidence,
            boolean aiUsed
    ){}

    private IncidentClassificationData classifyWithAiOrFallback(CreateIncidentRequest request) {

        User currentUser = currentUserService.getCurrentUser();

        if (!aiProperties.isEnabled()) {
            return buildFallbackClassification(request.getTitle());
        }

        try {
            AiSuggestionRequest aiRequest = new AiSuggestionRequest();
            aiRequest.setTitle(request.getTitle());
            aiRequest.setDescription(request.getDescription());

            AiSuggestionResponse aiResponse = incidentAiService.suggestIncidentData(aiRequest);

            Category category = resolveCategoryFromAiResponse(aiResponse);
            Priority priority = resolvePriorityFromAiResponse(aiResponse);
            Team team = resolveTeamFromAiResponse(aiResponse);

            String finalTitle = aiResponse.getSuggestedTitle() != null && !aiResponse.getSuggestedTitle().isBlank()
                    ? aiResponse.getSuggestedTitle()
                    : request.getTitle();

            return new IncidentClassificationData(
                    finalTitle,
                    category,
                    priority,
                    team,
                    aiResponse.getReasoning(),
                    aiResponse.getConfidence(),
                    true
            );

        } catch (Exception ex) {
            IncidentClassificationData fallback = buildFallbackClassification(request.getTitle());

            createPrePersistenceAiFailureEvent(currentUser, ex);

            return fallback;
        }
    }

    private void createAiClassificationAttemptedEvent(Incident incident, User user) {
        IncidentEvent event = new IncidentEvent();
        event.setIncident(incident);
        event.setPerformedBy(user);
        event.setEventType(IncidentEventType.AI_CLASSIFICATION_ATTEMPTED);
        event.setEventDescription("Automatic classification was attempted");
        event.setOldValue(null);
        event.setNewValue(null);
        event.setCreatedAt(LocalDateTime.now());

        incidentEventRepository.save(event);
    }

    private void createAiClassificationAppliedEvent(
            Incident incident,
            User user,
            IncidentClassificationData classificationData
    ) {
        IncidentEvent event = new IncidentEvent();
        event.setIncident(incident);
        event.setPerformedBy(user);
        event.setEventType(IncidentEventType.AI_CLASSIFICATION_APPLIED);
        event.setEventDescription("Automatic classification was successfully applied");
        event.setOldValue(null);
        event.setNewValue(
                "category=" + classificationData.category().getName()
                        + ", priority=" + classificationData.priority().getName()
                        + ", team=" + classificationData.team().getName()
                        + ", confidence=" + classificationData.confidence()
                        + ", reasoning=" + classificationData.reasoning()
        );
        event.setCreatedAt(LocalDateTime.now());

        incidentEventRepository.save(event);
    }

    private void createAiClassificationFailedEvent(
            Incident incident,
            User user,
            IncidentClassificationData classificationData
    ) {
        IncidentEvent event = new IncidentEvent();
        event.setIncident(incident);
        event.setPerformedBy(user);
        event.setEventType(IncidentEventType.AI_CLASSIFICATION_FAILED);
        event.setEventDescription("Automatic classification failed and fallback values were applied");
        event.setOldValue(null);
        event.setNewValue(
                "category=" + classificationData.category().getName()
                        + ", priority=" + classificationData.priority().getName()
                        + ", team=" + classificationData.team().getName()
                        + ", confidence=" + classificationData.confidence()
                        + ", reasoning=" + classificationData.reasoning()
        );
        event.setCreatedAt(LocalDateTime.now());

        incidentEventRepository.save(event);
    }

    private void createPrePersistenceAiFailureEvent(User user, Exception ex) {
        // de momento log, porque aún no existe incident_id
        System.err.println("AI classification failed for user " + user.getEmail() + ": " + ex.getMessage());
    }

    private Category resolveCategoryFromAiResponse(AiSuggestionResponse aiResponse) {
        if (aiResponse.getCategoryId() != null) {
            return categoryRepository.findById(aiResponse.getCategoryId())
                    .orElseGet(this::getDefaultCategory);
        }
        return getDefaultCategory();
    }

    private Priority resolvePriorityFromAiResponse(AiSuggestionResponse aiResponse) {
        if (aiResponse.getPriorityId() != null) {
            return priorityRepository.findById(aiResponse.getPriorityId())
                    .orElseGet(this::getDefaultPriority);
        }
        return getDefaultPriority();
    }

    private Team resolveTeamFromAiResponse(AiSuggestionResponse aiResponse) {
        if (aiResponse.getTeamId() != null) {
            return teamRepository.findById(aiResponse.getTeamId())
                    .orElseGet(this::getDefaultTeam);
        }
        return getDefaultTeam();
    }

    private Category getDefaultCategory() {
        return categoryRepository.findByName("SOFTWARE")
                .orElseThrow(() -> new ResourceNotFoundException("Default category not found"));
    }

    private Priority getDefaultPriority() {
        return priorityRepository.findByName("MEDIUM")
                .orElseThrow(() -> new ResourceNotFoundException("Default priority not found"));
    }

    private Team getDefaultTeam() {
        return teamRepository.findByName("IT_SUPPORT")
                .orElseThrow(() -> new ResourceNotFoundException("Default team not found"));
    }

    private IncidentClassificationData buildFallbackClassification(String originalTitle) {
        return new IncidentClassificationData(
                originalTitle,
                getDefaultCategory(),
                getDefaultPriority(),
                getDefaultTeam(),
                "Fallback applied due to AI error or unavailability",
                0,
                false
        );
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
    public PagedIncidentResponse getAllIncidents(String status, String priority, Boolean mine, Boolean unassigned, int page, int size) {

        if (Boolean.TRUE.equals(mine) && Boolean.TRUE.equals(unassigned)) {
            throw new BadRequestException("mine and unassigned cannot both be true");
        }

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

            if (Boolean.TRUE.equals(mine)) {
                incidentsPage = incidentRepository.findAssignedToTechnician(
                        currentUser.getId(),
                        status,
                        priority,
                        pageable
                );
            } else if (Boolean.TRUE.equals(unassigned)) {
                incidentsPage = incidentRepository.findUnassignedInTeam(
                        currentUser.getTeam().getId(),
                        status,
                        priority,
                        pageable
                );
            } else {
                incidentsPage = incidentRepository.findVisibleForTechnician(
                        currentUser.getId(),
                        currentUser.getTeam().getId(),
                        status,
                        priority,
                        pageable
                );
            }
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
                        .map(incident -> mapToListResponse(incident, currentUser))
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

                // técnico
                incident.getAssignedTechnician() != null ? incident.getAssignedTechnician().getId() : null,
                incident.getAssignedTechnician() != null ? incident.getAssignedTechnician().getEmail() : null,
                incident.getAssignedTechnician() != null ? buildUserDisplayName(incident.getAssignedTechnician()) : null,

                // ⚠️ SOLO UNA VEZ
                incident.getCurrentTeam().getName(),

                // resto
                incident.getCategory().getName(),
                incident.getPriority().getName(),
                incident.getStatus().getName(),

                incident.getResolvedAt(),
                incident.getClosedAt(),

                canAssignToMe(currentUser, incident),
                canResolveFromDetail(currentUser, incident),
                canCloseFromDetail(currentUser, incident),

                canChangePriorityFromDetail(currentUser, incident),
                canChangeTeamFromDetail(currentUser, incident),
                canAssignTechnicianFromDetail(currentUser, incident),

                messages,
                attachments,
                events
        );
    }

    private boolean canAssignToMe(User currentUser, Incident incident) {
        if (!authorizationService.isTechnician(currentUser)) {
            return false;
        }

        if ("CLOSED".equals(incident.getStatus().getName())) {
            return false;
        }

        if (incident.getCurrentTeam() == null || currentUser.getTeam() == null) {
            return false;
        }

        boolean sameTeam = incident.getCurrentTeam().getId().equals(currentUser.getTeam().getId());
        boolean unassigned = incident.getAssignedTechnician() == null;

        return sameTeam && unassigned;
    }

    private boolean canResolveFromDetail(User currentUser, Incident incident) {
        if ("CLOSED".equals(incident.getStatus().getName())) {
            return false;
        }

        if ("RESOLVED".equals(incident.getStatus().getName())) {
            return false;
        }

        if (incident.getAssignedTechnician() == null) {
            return false;
        }

        return authorizationService.canResolveIncident(currentUser, incident);
    }

    private boolean canCloseFromDetail(User currentUser, Incident incident) {
        if (!"RESOLVED".equals(incident.getStatus().getName())) {
            return false;
        }

        if ("CLOSED".equals(incident.getStatus().getName())) {
            return false;
        }

        return authorizationService.canCloseIncident(currentUser, incident);
    }

    private boolean canChangePriorityFromDetail(User currentUser, Incident incident) {
        if ("CLOSED".equals(incident.getStatus().getName())) {
            return false;
        }

        return authorizationService.canManageIncident(currentUser, incident);
    }

    private boolean canChangeTeamFromDetail(User currentUser, Incident incident) {
        if ("CLOSED".equals(incident.getStatus().getName())) {
            return false;
        }

        return authorizationService.canManageIncident(currentUser, incident);
    }

    private boolean canAssignTechnicianFromDetail(User currentUser, Incident incident) {
        if ("CLOSED".equals(incident.getStatus().getName())) {
            return false;
        }

        return authorizationService.canAssignTechnician(currentUser, incident);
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
        notificationService.notifyStatusChanged(saved, oldStatusName, newStatusName);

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
        notificationService.notifyPriorityChanged(saved, oldPriorityName, newPriorityName);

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
        User removedTechnician = null;

        if (incident.getAssignedTechnician() != null
                && incident.getAssignedTechnician().getTeam() != null
                && !incident.getAssignedTechnician().getTeam().getId().equals(newTeam.getId())) {
            removedTechnician = incident.getAssignedTechnician();
            removedTechnicianEmail = incident.getAssignedTechnician().getEmail();
            incident.setAssignedTechnician(null);
        }

        Incident saved = incidentRepository.save(incident);

        createTeamChangedEvent(saved, currentUser, oldTeamName, newTeamName);

        if (removedTechnicianEmail != null) {
            createAssigneeRemovedEvent(saved, currentUser, removedTechnicianEmail);
        }
        notificationService.notifyTeamChanged(saved, oldTeamName, newTeamName, removedTechnician);

        if (removedTechnician != null) {
            notificationService.notifyAssigneeRemoved(saved, removedTechnician);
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
        notificationService.notifyTechnicianAssigned(saved, technician);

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
        notificationService.notifyIncidentResolved(saved);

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
        notificationService.notifyIncidentClosed(saved);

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

    private IncidentListResponse mapToListResponse(Incident incident, User currentUser) {
        Long assignedTechnicianId = incident.getAssignedTechnician() != null
                ? incident.getAssignedTechnician().getId()
                : null;

        String assignedTechnicianEmail = incident.getAssignedTechnician() != null
                ? incident.getAssignedTechnician().getEmail()
                : null;

        String assignedTechnicianName = incident.getAssignedTechnician() != null
                ? buildUserDisplayName(incident.getAssignedTechnician())
                : null;

        boolean isAssignedToCurrentUser = assignedTechnicianId != null
                && assignedTechnicianId.equals(currentUser.getId());

        return new IncidentListResponse(
                incident.getId(),
                incident.getReferenceCode(),
                incident.getTitle(),
                incident.getStatus().getName(),
                incident.getPriority().getName(),
                incident.getCurrentTeam().getName(),

                assignedTechnicianId,
                assignedTechnicianEmail,
                assignedTechnicianName,

                isAssignedToCurrentUser,
                canAssignToMe(currentUser, incident),

                incident.getCreatedAt()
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
                message.getAuthor() != null ? message.getAuthor().getId() : null,
                buildUserDisplayName(message.getAuthor()),
                message.getAuthor() != null ? message.getAuthor().getEmail() : null,
                resolvePrimaryRoleName(message.getAuthor()),
                message.getMessage(),
                message.getVisibility().name(),
                message.getCreatedAt()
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
                attachment.getAttachmentType().name(),
                attachment.getCreatedAt()
        );
    }

    private String buildUserDisplayName(User user) {
        if (user == null) {
            return null;
        }

        String firstName = user.getFirstName() != null ? user.getFirstName().trim() : "";
        String lastName = user.getLastName() != null ? user.getLastName().trim() : "";

        String fullName = (firstName + " " + lastName).trim();

        if (!fullName.isBlank()) {
            return fullName;
        }

        return user.getEmail();
    }

    private String resolvePrimaryRoleName(User user) {
        if (user == null || user.getId() == null) {
            return null;
        }

        return userRoleRepository.findRoleNamesByUserId(user.getId()).stream()
                .findFirst()
                .orElse(null);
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
        event.setEventDescription("Status changed from " + oldValue + " to " + newValue);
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
        event.setEventDescription("Priority changed from " + oldValue + " to " + newValue);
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
        event.setEventDescription("Team changed from " + oldValue + " to " + newValue);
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
        event.setEventDescription("Technician assigned: " + newValue);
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
        event.setEventDescription("Incident resolved. Previous status: " + oldValue);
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
        event.setEventDescription("Team assigned: " + incident.getCurrentTeam().getName());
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
        event.setEventDescription("Incident closed. Previous status: " + oldValue);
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
        event.setEventDescription("Technician automatically unassigned: " + removedTechnicianEmail);
        event.setOldValue(removedTechnicianEmail);
        event.setNewValue(null);
        event.setCreatedAt(LocalDateTime.now());

        incidentEventRepository.save(event);
    }

    @Override
    public List<AssignableTechnicianResponse> getAssignableTechnicians(Long incidentId) {
        Incident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found"));

        User currentUser = currentUserService.getCurrentUser();
        authorizationService.validateCanAssignTechnician(currentUser, incident);

        if (incident.getCurrentTeam() == null) {
            throw new BadRequestException("Incident does not have a current team");
        }

        return userRepository.findActiveTechniciansByTeamId(incident.getCurrentTeam().getId())
                .stream()
                .map(this::mapToAssignableTechnicianResponse)
                .toList();
    }

    private AssignableTechnicianResponse mapToAssignableTechnicianResponse(User user) {
        return new AssignableTechnicianResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getTeam() != null ? user.getTeam().getId() : null,
                user.getTeam() != null ? user.getTeam().getName() : null
        );
    }
}
