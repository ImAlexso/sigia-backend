package com.tfg.incidenciasbackend.service.impl;

import com.tfg.incidenciasbackend.common.enums.IncidentEventType;
import com.tfg.incidenciasbackend.common.enums.MessageVisibility;
import com.tfg.incidenciasbackend.dto.message.CreateIncidentMessageRequest;
import com.tfg.incidenciasbackend.dto.message.IncidentMessageResponse;
import com.tfg.incidenciasbackend.entity.Incident;
import com.tfg.incidenciasbackend.entity.IncidentEvent;
import com.tfg.incidenciasbackend.entity.IncidentMessage;
import com.tfg.incidenciasbackend.entity.User;
import com.tfg.incidenciasbackend.exception.ResourceNotFoundException;
import com.tfg.incidenciasbackend.repository.IncidentEventRepository;
import com.tfg.incidenciasbackend.repository.IncidentMessageRepository;
import com.tfg.incidenciasbackend.repository.IncidentRepository;
import com.tfg.incidenciasbackend.repository.UserRepository;
import com.tfg.incidenciasbackend.service.IncidentMessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class IncidentMessageServiceImpl implements IncidentMessageService {

    private final IncidentEventRepository incidentEventRepository;
    private final IncidentRepository incidentRepository;
    private final IncidentMessageRepository incidentMessageRepository;
    private final UserRepository userRepository;

    @Override
    public IncidentMessageResponse addMessage(Long incidentId, CreateIncidentMessageRequest request) {
        Incident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found"));

        User author = userRepository.findById(1L)
                .orElseThrow(() -> new ResourceNotFoundException("Default user not found"));

        IncidentMessage message = new IncidentMessage();
        message.setIncident(incident);
        message.setAuthor(author);
        message.setMessage(request.getMessage());
        message.setVisibility(request.isInternal() ? MessageVisibility.INTERNAL : MessageVisibility.PUBLIC);

        IncidentMessage saved = incidentMessageRepository.save(message);
        createEvent(
                incident,
                IncidentEventType.MESSAGE_ADDED,
                "Nuevo mensaje añadido",
                author
        );
        return mapToResponse(saved);
    }

    @Override
    public List<IncidentMessageResponse> getMessagesByIncidentId(Long incidentId) {
        return incidentMessageRepository.findByIncidentId(incidentId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private IncidentMessageResponse mapToResponse(IncidentMessage message) {
        return new IncidentMessageResponse(
                message.getId(),
                message.getIncident().getId(),
                message.getAuthor().getEmail(),
                message.getMessage(),
                message.getVisibility().name()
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
}