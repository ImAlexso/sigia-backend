package com.tfg.incidenciasbackend.controller;

import com.tfg.incidenciasbackend.common.enums.AttachmentType;
import com.tfg.incidenciasbackend.dto.attachment.AttachmentResponse;
import com.tfg.incidenciasbackend.service.AttachmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.tfg.incidenciasbackend.dto.attachment.DownloadUrlResponse;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/incidents/{incidentId}/attachments")
public class AttachmentController {

    private final AttachmentService attachmentService;

    @PreAuthorize("isAuthenticated()")
    @PostMapping
    public AttachmentResponse uploadAttachment(
            @PathVariable Long incidentId,
            @RequestParam("file") MultipartFile file,
            @RequestParam("type") AttachmentType type
    ) {
        return attachmentService.uploadAttachment(incidentId, file, type);
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{attachmentId}/download-url")
    public DownloadUrlResponse getDownloadUrl(
            @PathVariable Long incidentId,
            @PathVariable Long attachmentId
    ) {
        return new DownloadUrlResponse(
                attachmentService.getDownloadUrl(incidentId, attachmentId)
        );
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public List<AttachmentResponse> getAttachmentsByIncidentId(
            @PathVariable Long incidentId
    ) {
        return attachmentService.getAttachmentsByIncidentId(incidentId);
    }

    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    @DeleteMapping("/{attachmentId}")
    public void deleteAttachment(
            @PathVariable Long incidentId,
            @PathVariable Long attachmentId
    ) {
        attachmentService.deleteAttachment(incidentId, attachmentId);
    }
}