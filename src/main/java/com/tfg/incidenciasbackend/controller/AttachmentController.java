package com.tfg.incidenciasbackend.controller;

import com.tfg.incidenciasbackend.common.enums.AttachmentType;
import com.tfg.incidenciasbackend.dto.attachment.AttachmentResponse;
import com.tfg.incidenciasbackend.service.AttachmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/incidents/{incidentId}/attachments")
public class AttachmentController {

    private final AttachmentService attachmentService;

    @PostMapping
    public AttachmentResponse uploadAttachment(
            @PathVariable Long incidentId,
            @RequestParam("file") MultipartFile file,
            @RequestParam("type") AttachmentType type
    ) {
        return attachmentService.uploadAttachment(incidentId, file, type);
    }

    @GetMapping("/{attachmentId}/download-url")
    public String getDownloadUrl(
            @PathVariable Long incidentId,
            @PathVariable Long attachmentId
    ) {
        return attachmentService.getDownloadUrl(attachmentId);
    }

    @GetMapping
    public List<AttachmentResponse> getAttachmentsByIncidentId(
            @PathVariable Long incidentId
    ) {
        return attachmentService.getAttachmentsByIncidentId(incidentId);
    }
}