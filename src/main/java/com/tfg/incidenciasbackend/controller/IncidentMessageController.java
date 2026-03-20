package com.tfg.incidenciasbackend.controller;

import com.tfg.incidenciasbackend.dto.message.CreateIncidentMessageRequest;
import com.tfg.incidenciasbackend.dto.message.IncidentMessageResponse;
import com.tfg.incidenciasbackend.service.IncidentMessageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/incidents/{incidentId}/messages")
@RequiredArgsConstructor
public class IncidentMessageController {

    private final IncidentMessageService incidentMessageService;

    @PostMapping
    public IncidentMessageResponse addMessage(
            @PathVariable Long incidentId,
            @Valid @RequestBody CreateIncidentMessageRequest request
    ) {
        return incidentMessageService.addMessage(incidentId, request);
    }

    @GetMapping
    public List<IncidentMessageResponse> getMessagesByIncidentId(@PathVariable Long incidentId) {
        return incidentMessageService.getMessagesByIncidentId(incidentId);
    }
}