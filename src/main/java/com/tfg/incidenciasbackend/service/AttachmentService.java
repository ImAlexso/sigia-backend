package com.tfg.incidenciasbackend.service;

import com.tfg.incidenciasbackend.common.enums.AttachmentType;
import com.tfg.incidenciasbackend.dto.attachment.AttachmentResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface AttachmentService {

    AttachmentResponse uploadAttachment(Long incidentId, MultipartFile file, AttachmentType attachmentType);
    String getDownloadUrl(Long attachmentId);
    List<AttachmentResponse> getAttachmentsByIncidentId(Long incidentId);
}