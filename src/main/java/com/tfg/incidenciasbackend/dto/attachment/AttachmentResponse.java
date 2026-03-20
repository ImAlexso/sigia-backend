package com.tfg.incidenciasbackend.dto.attachment;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AttachmentResponse {

    private Long id;
    private Long incidentId;
    private String originalFileName;
    private String contentType;
    private Long fileSize;
    private String uploadedByEmail;
    private String attachmentType;
}