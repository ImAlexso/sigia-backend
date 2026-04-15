package com.tfg.incidenciasbackend.service;

import com.tfg.incidenciasbackend.common.enums.MessageVisibility;
import com.tfg.incidenciasbackend.dto.message.CreateIncidentMessageRequest;
import com.tfg.incidenciasbackend.dto.message.IncidentMessageResponse;
import com.tfg.incidenciasbackend.entity.Incident;
import com.tfg.incidenciasbackend.entity.IncidentMessage;
import com.tfg.incidenciasbackend.entity.IncidentStatus;
import com.tfg.incidenciasbackend.entity.Team;
import com.tfg.incidenciasbackend.entity.User;
import com.tfg.incidenciasbackend.exception.BadRequestException;
import com.tfg.incidenciasbackend.exception.ResourceNotFoundException;
import com.tfg.incidenciasbackend.repository.IncidentEventRepository;
import com.tfg.incidenciasbackend.repository.IncidentMessageRepository;
import com.tfg.incidenciasbackend.repository.IncidentRepository;
import com.tfg.incidenciasbackend.repository.UserRoleRepository;
import com.tfg.incidenciasbackend.service.impl.IncidentMessageServiceImpl;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IncidentMessageServiceTest {

    @Mock
    private NotificationService notificationService;

    @Mock
    private AuthorizationService authorizationService;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private IncidentEventRepository incidentEventRepository;

    @Mock
    private IncidentRepository incidentRepository;

    @Mock
    private IncidentMessageRepository incidentMessageRepository;

    @Mock
    private UserRoleRepository userRoleRepository;

    @InjectMocks
    private IncidentMessageServiceImpl incidentMessageService;

    @Test
    void shouldAddPublicMessageSuccessfully() {
        Long incidentId = 1L;

        Incident incident = createIncident(incidentId, "OPEN");
        User currentUser = createUser(10L, "user@incidencias.com", createTeam(1L, "IT_SUPPORT"));

        CreateIncidentMessageRequest request = new CreateIncidentMessageRequest();
        request.setMessage("Necesito ayuda con Outlook");
        request.setInternal(false);

        IncidentMessage savedMessage = new IncidentMessage();
        savedMessage.setId(100L);
        savedMessage.setIncident(incident);
        savedMessage.setAuthor(currentUser);
        savedMessage.setMessage("Necesito ayuda con Outlook");
        savedMessage.setVisibility(MessageVisibility.PUBLIC);
        savedMessage.setCreatedAt(LocalDateTime.now());

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(incidentMessageRepository.save(any(IncidentMessage.class))).thenReturn(savedMessage);
        when(userRoleRepository.findRoleNamesByUserId(currentUser.getId())).thenReturn(List.of("USER"));

        IncidentMessageResponse response = incidentMessageService.addMessage(incidentId, request);

        Assertions.assertEquals(100L, response.getId());
        Assertions.assertEquals(incidentId, response.getIncidentId());
        Assertions.assertEquals("user@incidencias.com", response.getAuthorEmail());
        Assertions.assertEquals("Necesito ayuda con Outlook", response.getMessage());
        Assertions.assertEquals("PUBLIC", response.getVisibility());
        Assertions.assertEquals("USER", response.getAuthorRole());
        Assertions.assertNotNull(response.getCreatedAt());

        ArgumentCaptor<IncidentMessage> captor = ArgumentCaptor.forClass(IncidentMessage.class);
        verify(incidentMessageRepository).save(captor.capture());

        Assertions.assertEquals("Necesito ayuda con Outlook", captor.getValue().getMessage());
        Assertions.assertEquals(MessageVisibility.PUBLIC, captor.getValue().getVisibility());

        verify(authorizationService).validateIncidentAccess(currentUser, incident);
        verify(incidentEventRepository).save(any());
        verify(notificationService).notifyPublicMessageAdded(incident, savedMessage);
        verify(notificationService, never()).notifyInternalMessageAdded(any(), any());
    }

    @Test
    void shouldAddInternalMessageSuccessfullyForNonEndUser() {
        Long incidentId = 2L;

        Incident incident = createIncident(incidentId, "OPEN");
        User currentUser = createUser(20L, "tech@incidencias.com", createTeam(1L, "IT_SUPPORT"));

        CreateIncidentMessageRequest request = new CreateIncidentMessageRequest();
        request.setMessage("Revisado internamente por soporte");
        request.setInternal(true);

        IncidentMessage savedMessage = new IncidentMessage();
        savedMessage.setId(101L);
        savedMessage.setIncident(incident);
        savedMessage.setAuthor(currentUser);
        savedMessage.setMessage("Revisado internamente por soporte");
        savedMessage.setVisibility(MessageVisibility.INTERNAL);
        savedMessage.setCreatedAt(LocalDateTime.now());

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(authorizationService.isEndUser(currentUser)).thenReturn(false);
        when(incidentMessageRepository.save(any(IncidentMessage.class))).thenReturn(savedMessage);
        when(userRoleRepository.findRoleNamesByUserId(currentUser.getId())).thenReturn(List.of("TECHNICIAN"));

        IncidentMessageResponse response = incidentMessageService.addMessage(incidentId, request);

        Assertions.assertEquals("INTERNAL", response.getVisibility());
        Assertions.assertEquals("tech@incidencias.com", response.getAuthorEmail());
        Assertions.assertEquals("TECHNICIAN", response.getAuthorRole());
        Assertions.assertNotNull(response.getCreatedAt());

        verify(authorizationService).validateIncidentAccess(currentUser, incident);
        verify(incidentEventRepository).save(any());
        verify(notificationService).notifyInternalMessageAdded(incident, savedMessage);
        verify(notificationService, never()).notifyPublicMessageAdded(any(), any());
    }

    @Test
    void shouldThrowWhenIncidentNotFoundWhileAddingMessage() {
        Long incidentId = 999L;

        CreateIncidentMessageRequest request = new CreateIncidentMessageRequest();
        request.setMessage("Mensaje");
        request.setInternal(false);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = Assertions.assertThrows(
                ResourceNotFoundException.class,
                () -> incidentMessageService.addMessage(incidentId, request)
        );

        Assertions.assertEquals("Incident not found", exception.getMessage());
        verify(incidentMessageRepository, never()).save(any());
        verify(incidentEventRepository, never()).save(any());
        verify(notificationService, never()).notifyPublicMessageAdded(any(), any());
        verify(notificationService, never()).notifyInternalMessageAdded(any(), any());
    }

    @Test
    void shouldThrowWhenAddingMessageToClosedIncident() {
        Long incidentId = 3L;

        Incident incident = createIncident(incidentId, "CLOSED");
        User currentUser = createUser(30L, "user@incidencias.com", null);

        CreateIncidentMessageRequest request = new CreateIncidentMessageRequest();
        request.setMessage("Mensaje sobre incidencia cerrada");
        request.setInternal(false);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);

        BadRequestException exception = Assertions.assertThrows(
                BadRequestException.class,
                () -> incidentMessageService.addMessage(incidentId, request)
        );

        Assertions.assertEquals("Cannot add messages to a closed incident", exception.getMessage());
        verify(authorizationService).validateIncidentAccess(currentUser, incident);
        verify(incidentMessageRepository, never()).save(any());
        verify(incidentEventRepository, never()).save(any());
        verify(notificationService, never()).notifyPublicMessageAdded(any(), any());
        verify(notificationService, never()).notifyInternalMessageAdded(any(), any());
    }

    @Test
    void shouldThrowWhenEndUserCreatesInternalMessage() {
        Long incidentId = 4L;

        Incident incident = createIncident(incidentId, "OPEN");
        User currentUser = createUser(40L, "user@incidencias.com", null);

        CreateIncidentMessageRequest request = new CreateIncidentMessageRequest();
        request.setMessage("Mensaje interno");
        request.setInternal(true);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(authorizationService.isEndUser(currentUser)).thenReturn(true);

        BadRequestException exception = Assertions.assertThrows(
                BadRequestException.class,
                () -> incidentMessageService.addMessage(incidentId, request)
        );

        Assertions.assertEquals("End users cannot create internal messages", exception.getMessage());
        verify(incidentMessageRepository, never()).save(any());
        verify(incidentEventRepository, never()).save(any());
        verify(notificationService, never()).notifyPublicMessageAdded(any(), any());
        verify(notificationService, never()).notifyInternalMessageAdded(any(), any());
    }

    @Test
    void shouldFilterInternalMessagesForEndUser() {
        Long incidentId = 5L;

        Incident incident = createIncident(incidentId, "OPEN");
        User currentUser = createUser(50L, "user@incidencias.com", null);

        IncidentMessage publicMessage = createMessage(
                1L,
                incident,
                createUser(60L, "tech1@incidencias.com", createTeam(1L, "IT_SUPPORT")),
                "Mensaje público",
                MessageVisibility.PUBLIC
        );
        publicMessage.setCreatedAt(LocalDateTime.now().minusMinutes(5));

        IncidentMessage internalMessage = createMessage(
                2L,
                incident,
                createUser(61L, "tech2@incidencias.com", createTeam(1L, "IT_SUPPORT")),
                "Mensaje interno",
                MessageVisibility.INTERNAL
        );
        internalMessage.setCreatedAt(LocalDateTime.now());

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(incidentMessageRepository.findByIncidentId(incidentId)).thenReturn(List.of(publicMessage, internalMessage));
        when(authorizationService.isEndUser(currentUser)).thenReturn(true);
        when(userRoleRepository.findRoleNamesByUserId(60L)).thenReturn(List.of("TECHNICIAN"));

        List<IncidentMessageResponse> response = incidentMessageService.getMessagesByIncidentId(incidentId);

        Assertions.assertEquals(1, response.size());
        Assertions.assertEquals("Mensaje público", response.get(0).getMessage());
        Assertions.assertEquals("PUBLIC", response.get(0).getVisibility());
        Assertions.assertEquals("TECHNICIAN", response.get(0).getAuthorRole());
        Assertions.assertNotNull(response.get(0).getCreatedAt());
    }

    @Test
    void shouldReturnAllMessagesForNonEndUserIncludingInternal() {
        Long incidentId = 6L;

        Incident incident = createIncident(incidentId, "OPEN");
        User currentUser = createUser(70L, "manager@incidencias.com", createTeam(1L, "IT_SUPPORT"));

        IncidentMessage publicMessage = createMessage(
                1L,
                incident,
                createUser(71L, "tech1@incidencias.com", createTeam(1L, "IT_SUPPORT")),
                "Mensaje público",
                MessageVisibility.PUBLIC
        );
        publicMessage.setCreatedAt(LocalDateTime.now().minusMinutes(5));

        IncidentMessage internalMessage = createMessage(
                2L,
                incident,
                createUser(72L, "tech2@incidencias.com", createTeam(1L, "IT_SUPPORT")),
                "Mensaje interno",
                MessageVisibility.INTERNAL
        );
        internalMessage.setCreatedAt(LocalDateTime.now());

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(incidentMessageRepository.findByIncidentId(incidentId)).thenReturn(List.of(publicMessage, internalMessage));
        when(authorizationService.isEndUser(currentUser)).thenReturn(false);
        when(userRoleRepository.findRoleNamesByUserId(71L)).thenReturn(List.of("TECHNICIAN"));
        when(userRoleRepository.findRoleNamesByUserId(72L)).thenReturn(List.of("MANAGER"));

        List<IncidentMessageResponse> response = incidentMessageService.getMessagesByIncidentId(incidentId);

        Assertions.assertEquals(2, response.size());
        Assertions.assertEquals("Mensaje público", response.get(0).getMessage());
        Assertions.assertEquals("Mensaje interno", response.get(1).getMessage());
        Assertions.assertEquals("INTERNAL", response.get(1).getVisibility());
        Assertions.assertEquals("TECHNICIAN", response.get(0).getAuthorRole());
        Assertions.assertEquals("MANAGER", response.get(1).getAuthorRole());
        Assertions.assertNotNull(response.get(0).getCreatedAt());
        Assertions.assertNotNull(response.get(1).getCreatedAt());
    }

    @Test
    void shouldThrowWhenIncidentNotFoundWhileGettingMessages() {
        Long incidentId = 1000L;

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = Assertions.assertThrows(
                ResourceNotFoundException.class,
                () -> incidentMessageService.getMessagesByIncidentId(incidentId)
        );

        Assertions.assertEquals("Incident not found", exception.getMessage());
        verify(incidentMessageRepository, never()).findByIncidentId(any());
    }

    private Incident createIncident(Long id, String statusName) {
        Incident incident = new Incident();
        incident.setId(id);
        incident.setTitle("Incidencia");
        incident.setDescription("Descripcion");
        incident.setStatus(createStatus(statusName));
        incident.setCurrentTeam(createTeam(1L, "IT_SUPPORT"));
        incident.setCreatedBy(createUser(1L, "creator@incidencias.com", null));
        return incident;
    }

    private IncidentStatus createStatus(String name) {
        IncidentStatus status = new IncidentStatus();
        status.setName(name);
        return status;
    }

    private Team createTeam(Long id, String name) {
        Team team = new Team();
        team.setId(id);
        team.setName(name);
        return team;
    }

    private User createUser(Long id, String email, Team team) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setTeam(team);
        return user;
    }

    private IncidentMessage createMessage(Long id, Incident incident, User author, String text, MessageVisibility visibility) {
        IncidentMessage message = new IncidentMessage();
        message.setId(id);
        message.setIncident(incident);
        message.setAuthor(author);
        message.setMessage(text);
        message.setVisibility(visibility);
        return message;
    }
}

/*
TRACKING TESTS

shouldAddPublicMessageSuccessfully
- Comprueba que addMessage crea correctamente un mensaje público,
  lo guarda con visibilidad PUBLIC, genera el evento correspondiente
  y lanza la notificación pública.

shouldAddInternalMessageSuccessfullyForNonEndUser
- Comprueba que addMessage permite crear mensajes internos cuando
  el usuario actual no es end user y lanza la notificación interna.

shouldThrowWhenIncidentNotFoundWhileAddingMessage
- Comprueba que addMessage falla si la incidencia no existe.

shouldThrowWhenAddingMessageToClosedIncident
- Comprueba que no se pueden añadir mensajes a una incidencia cerrada.

shouldThrowWhenEndUserCreatesInternalMessage
- Comprueba que un end user no puede crear mensajes internos.

shouldFilterInternalMessagesForEndUser
- Comprueba que getMessagesByIncidentId oculta los mensajes internos
  cuando el usuario actual es un end user.

shouldReturnAllMessagesForNonEndUserIncludingInternal
- Comprueba que getMessagesByIncidentId devuelve tanto mensajes públicos
  como internos cuando el usuario actual no es end user.

shouldThrowWhenIncidentNotFoundWhileGettingMessages
- Comprueba que getMessagesByIncidentId falla si la incidencia no existe.
*/