package com.tfg.incidenciasbackend.service;

import com.tfg.incidenciasbackend.entity.Incident;
import com.tfg.incidenciasbackend.entity.IncidentStatus;
import com.tfg.incidenciasbackend.entity.User;
import com.tfg.incidenciasbackend.exception.BadRequestException;
import com.tfg.incidenciasbackend.repository.AttachmentRepository;
import com.tfg.incidenciasbackend.repository.CategoryRepository;
import com.tfg.incidenciasbackend.repository.IncidentEventRepository;
import com.tfg.incidenciasbackend.repository.IncidentMessageRepository;
import com.tfg.incidenciasbackend.repository.IncidentRepository;
import com.tfg.incidenciasbackend.repository.IncidentStatusRepository;
import com.tfg.incidenciasbackend.repository.PriorityRepository;
import com.tfg.incidenciasbackend.repository.TeamRepository;
import com.tfg.incidenciasbackend.repository.UserRepository;
import com.tfg.incidenciasbackend.service.impl.IncidentServiceImpl;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncidentServiceTest {

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private AuthorizationService authorizationService;

    @Mock
    private IncidentStatusRepository incidentStatusRepository;

    @Mock
    private IncidentMessageRepository incidentMessageRepository;

    @Mock
    private AttachmentRepository attachmentRepository;

    @Mock
    private IncidentEventRepository incidentEventRepository;

    @Mock
    private IncidentRepository incidentRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private PriorityRepository priorityRepository;

    @Mock
    private TeamRepository teamRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private IncidentServiceImpl incidentService;

    @Test
    void testPlaceholder() {
    }

    @Test
    void shouldThrowWhenResolvingIncidentWithoutAssignedTechnician() {
        Long incidentId = 1L;

        Incident incident = new Incident();
        incident.setId(incidentId);

        IncidentStatus currentStatus = new IncidentStatus();
        currentStatus.setName("OPEN");
        incident.setStatus(currentStatus);

        incident.setAssignedTechnician(null);

        IncidentStatus resolvedStatus = new IncidentStatus();
        resolvedStatus.setName("RESOLVED");

        User currentUser = new User();
        currentUser.setId(99L);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(incidentStatusRepository.findByName("RESOLVED")).thenReturn(Optional.of(resolvedStatus));

        BadRequestException exception = Assertions.assertThrows(
                BadRequestException.class,
                () -> incidentService.resolveIncident(incidentId)
        );

        Assertions.assertEquals(
                "Incident cannot be resolved without an assigned technician",
                exception.getMessage()
        );
    }
}