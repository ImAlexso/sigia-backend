package com.tfg.incidenciasbackend.dto.incident;

import com.tfg.incidenciasbackend.dto.attachment.AttachmentResponse;
import com.tfg.incidenciasbackend.dto.message.IncidentMessageResponse;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@AllArgsConstructor
public class IncidentDetailResponse {

    private Long id;
    private String referenceCode;
    private String title;
    private String description;
    private String createdByEmail;

    private Long assignedTechnicianId;
    private String assignedTechnicianEmail;
    private String assignedTechnicianName;

    private String currentTeamName;
    private String categoryName;
    private String priorityName;
    private String statusName;

    private LocalDateTime resolvedAt;
    private LocalDateTime closedAt;

    private Boolean canAssignToMe;
    private Boolean canResolve;
    private Boolean canClose;

    private Boolean canChangePriority;
    private Boolean canChangeTeam;
    private Boolean canAssignTechnician;

    private List<IncidentMessageResponse> messages;
    private List<AttachmentResponse> attachments;
    private List<IncidentEventResponse> events;
}