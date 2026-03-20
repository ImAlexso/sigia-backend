package com.tfg.incidenciasbackend.service.impl;

import com.tfg.incidenciasbackend.common.enums.AttachmentType;
import com.tfg.incidenciasbackend.dto.attachment.AttachmentResponse;
import com.tfg.incidenciasbackend.entity.Attachment;
import com.tfg.incidenciasbackend.entity.Incident;
import com.tfg.incidenciasbackend.entity.User;
import com.tfg.incidenciasbackend.exception.ResourceNotFoundException;
import com.tfg.incidenciasbackend.repository.AttachmentRepository;
import com.tfg.incidenciasbackend.repository.IncidentRepository;
import com.tfg.incidenciasbackend.repository.UserRepository;
import com.tfg.incidenciasbackend.service.AttachmentService;
import com.tfg.incidenciasbackend.service.BlobStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import com.tfg.incidenciasbackend.common.enums.IncidentEventType;
import com.tfg.incidenciasbackend.entity.IncidentEvent;
import com.tfg.incidenciasbackend.repository.IncidentEventRepository;
import com.tfg.incidenciasbackend.service.azure.AzureBlobService;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AttachmentServiceImpl implements AttachmentService {

    private final AzureBlobService azureBlobService;
    private final IncidentEventRepository incidentEventRepository;
    private final AttachmentRepository attachmentRepository;
    private final IncidentRepository incidentRepository;
    private final UserRepository userRepository;
    private final BlobStorageService blobStorageService;

    @Override
    public AttachmentResponse uploadAttachment(Long incidentId, MultipartFile file, AttachmentType attachmentType) {

        Incident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found"));

        User uploadedBy = userRepository.findById(1L)
                .orElseThrow(() -> new ResourceNotFoundException("Default user not found"));

        String blobName = "incidents/" + incidentId + "/" + UUID.randomUUID() + "-" + file.getOriginalFilename();

        blobStorageService.uploadFile(file, blobName);

        Attachment attachment = new Attachment();
        attachment.setIncident(incident);
        attachment.setUploadedBy(uploadedBy);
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
                uploadedBy
        );

        return new AttachmentResponse(
                saved.getId(),
                saved.getIncident().getId(),
                saved.getOriginalFileName(),
                saved.getContentType(),
                saved.getFileSize(),
                saved.getUploadedBy().getEmail(),
                saved.getAttachmentType().name()
        );
    }

    private void createEvent(Incident incident, IncidentEventType type, String description, User user) {

        IncidentEvent event = new IncidentEvent();
        event.setIncident(incident);
        event.setPerformedBy(user);
        event.setEventType(type);
        event.setEventDescription(description);
        event.setCreatedAt(java.time.LocalDateTime.now());

        incidentEventRepository.save(event);
    }

    @Override
    public String getDownloadUrl(Long attachmentId) {
        Attachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment not found"));

        return azureBlobService.generateDownloadSasUrl(attachment.getBlobName());
    }
    @Override
    public List<AttachmentResponse> getAttachmentsByIncidentId(Long incidentId) {

        return attachmentRepository.findByIncidentId(incidentId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private AttachmentResponse mapToResponse(Attachment attachment) {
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

}