package com.tfg.incidenciasbackend.service.impl;

import com.tfg.incidenciasbackend.common.enums.AttachmentType;
import com.tfg.incidenciasbackend.common.enums.IncidentEventType;
import com.tfg.incidenciasbackend.dto.attachment.AttachmentResponse;
import com.tfg.incidenciasbackend.entity.Attachment;
import com.tfg.incidenciasbackend.entity.Incident;
import com.tfg.incidenciasbackend.entity.IncidentEvent;
import com.tfg.incidenciasbackend.entity.User;
import com.tfg.incidenciasbackend.exception.BadRequestException;
import com.tfg.incidenciasbackend.exception.ResourceNotFoundException;
import com.tfg.incidenciasbackend.repository.AttachmentRepository;
import com.tfg.incidenciasbackend.repository.IncidentEventRepository;
import com.tfg.incidenciasbackend.repository.IncidentRepository;
import com.tfg.incidenciasbackend.service.AttachmentService;
import com.tfg.incidenciasbackend.service.AuthorizationService;
import com.tfg.incidenciasbackend.service.BlobStorageService;
import com.tfg.incidenciasbackend.service.CurrentUserService;
import com.tfg.incidenciasbackend.service.azure.AzureBlobService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import com.tfg.incidenciasbackend.service.NotificationService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AttachmentServiceImpl implements AttachmentService {

    private final NotificationService notificationService;
    private final AuthorizationService authorizationService;
    private final CurrentUserService currentUserService;
    private final AzureBlobService azureBlobService;
    private final IncidentEventRepository incidentEventRepository;
    private final AttachmentRepository attachmentRepository;
    private final IncidentRepository incidentRepository;
    private final BlobStorageService blobStorageService;

    @Override
    public AttachmentResponse uploadAttachment(Long incidentId, MultipartFile file, AttachmentType attachmentType) {

        Incident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found"));

        User currentUser = currentUserService.getCurrentUser();

        authorizationService.validateIncidentAccess(currentUser, incident);

        if ("CLOSED".equals(incident.getStatus().getName())) {
            throw new BadRequestException("Cannot upload attachments to a closed incident");
        }

        if (attachmentType == AttachmentType.TECHNICIAN_EVIDENCE
                && !authorizationService.isTechnician(currentUser)
                && !authorizationService.isManager(currentUser)
                && !authorizationService.isAdmin(currentUser)) {
            throw new BadRequestException("Only technicians, managers or admins can upload technician evidence");
        }

        if (attachmentType == AttachmentType.MANAGER_EVIDENCE
                && !authorizationService.isManager(currentUser)
                && !authorizationService.isAdmin(currentUser)) {
            throw new BadRequestException("Only managers or admins can upload manager evidence");
        }

        String blobName = "incidents/" + incidentId + "/" + UUID.randomUUID() + "-" + file.getOriginalFilename();

        blobStorageService.uploadFile(file, blobName);

        Attachment attachment = new Attachment();
        attachment.setIncident(incident);
        attachment.setUploadedBy(currentUser);
        attachment.setAttachmentType(attachmentType);
        attachment.setBlobName(blobName);
        attachment.setOriginalFileName(file.getOriginalFilename());
        attachment.setContentType(file.getContentType());
        attachment.setFileSize(file.getSize());
        attachment.setIsDeleted(false);

        Attachment saved = attachmentRepository.save(attachment);

        createEvent(
                incident,
                IncidentEventType.ATTACHMENT_UPLOADED,
                "Adjunto subido: " + saved.getOriginalFileName(),
                currentUser
        );
        notificationService.notifyAttachmentUploaded(incident, saved);

        return mapToResponse(saved);
    }

    @Override
    public String getDownloadUrl(Long incidentId, Long attachmentId) {

        Attachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment not found"));

        if (!attachment.getIncident().getId().equals(incidentId)) {
            throw new BadRequestException("Attachment does not belong to the incident");
        }

        User currentUser = currentUserService.getCurrentUser();

        authorizationService.validateIncidentAccess(currentUser, attachment.getIncident());

        if (attachment.getIsDeleted()) {
            throw new ResourceNotFoundException("Attachment not found");
        }

        return azureBlobService.generateDownloadSasUrl(attachment.getBlobName());
    }

    @Override
    public List<AttachmentResponse> getAttachmentsByIncidentId(Long incidentId) {

        Incident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found"));

        User currentUser = currentUserService.getCurrentUser();

        authorizationService.validateIncidentAccess(currentUser, incident);

        return attachmentRepository.findByIncidentId(incidentId)
                .stream()
                .filter(att -> !att.getIsDeleted())
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public void deleteAttachment(Long incidentId, Long attachmentId) {

        Attachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment not found"));

        if (!attachment.getIncident().getId().equals(incidentId)) {
            throw new BadRequestException("Attachment does not belong to the incident");
        }

        User currentUser = currentUserService.getCurrentUser();

        authorizationService.validateIncidentAccess(currentUser, attachment.getIncident());

        if ("CLOSED".equals(attachment.getIncident().getStatus().getName())) {
            throw new BadRequestException("Cannot delete attachments from a closed incident");
        }

        if (!authorizationService.isManager(currentUser) && !authorizationService.isAdmin(currentUser)) {
            throw new AccessDeniedException("You are not allowed to delete attachments");
        }

        if (attachment.getIsDeleted()) {
            throw new BadRequestException("Attachment already deleted");
        }

        attachment.setIsDeleted(true);
        attachment.setDeletedAt(LocalDateTime.now());
        attachment.setDeletedBy(currentUser);

        attachmentRepository.save(attachment);

        createEvent(
                attachment.getIncident(),
                IncidentEventType.ATTACHMENT_DELETED,
                "Adjunto eliminado: " + attachment.getOriginalFileName(),
                currentUser
        );
    }

    private AttachmentResponse mapToResponse(Attachment attachment) {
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

    private void createEvent(Incident incident, IncidentEventType type, String description, User user) {
        IncidentEvent event = new IncidentEvent();
        event.setIncident(incident);
        event.setPerformedBy(user);
        event.setEventType(type);
        event.setEventDescription(description);
        event.setCreatedAt(LocalDateTime.now());

        incidentEventRepository.save(event);
    }
}
