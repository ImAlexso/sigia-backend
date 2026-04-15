package com.tfg.incidenciasbackend.message;

import com.tfg.incidenciasbackend.common.enums.MessageVisibility;
import com.tfg.incidenciasbackend.dto.message.CreateIncidentMessageRequest;
import com.tfg.incidenciasbackend.dto.message.IncidentMessageResponse;
import com.tfg.incidenciasbackend.entity.Category;
import com.tfg.incidenciasbackend.entity.Incident;
import com.tfg.incidenciasbackend.entity.IncidentMessage;
import com.tfg.incidenciasbackend.entity.IncidentStatus;
import com.tfg.incidenciasbackend.entity.Priority;
import com.tfg.incidenciasbackend.entity.Team;
import com.tfg.incidenciasbackend.entity.User;
import com.tfg.incidenciasbackend.exception.BadRequestException;
import com.tfg.incidenciasbackend.exception.ResourceNotFoundException;
import com.tfg.incidenciasbackend.repository.IncidentEventRepository;
import com.tfg.incidenciasbackend.repository.IncidentMessageRepository;
import com.tfg.incidenciasbackend.repository.IncidentRepository;
import com.tfg.incidenciasbackend.repository.UserRoleRepository;
import com.tfg.incidenciasbackend.service.AuthorizationService;
import com.tfg.incidenciasbackend.service.CurrentUserService;
import com.tfg.incidenciasbackend.service.NotificationService;
import com.tfg.incidenciasbackend.service.impl.IncidentMessageServiceImpl;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

        Team team = createTeam(1L, "IT_SUPPORT");
        User currentUser = createUser(10L, "tecnico@incidencias.com", team);
        Incident incident = createIncident(incidentId, "OPEN", team);

        CreateIncidentMessageRequest request = new CreateIncidentMessageRequest();
        request.setMessage("Mensaje público");
        request.setInternal(false);

        IncidentMessage savedMessage = createMessage(
                100L,
                incident,
                currentUser,
                "Mensaje público",
                MessageVisibility.PUBLIC
        );

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(incidentMessageRepository.save(any(IncidentMessage.class))).thenReturn(savedMessage);
        when(userRoleRepository.findRoleNamesByUserId(currentUser.getId())).thenReturn(List.of("TECHNICIAN"));

        IncidentMessageResponse response = incidentMessageService.addMessage(incidentId, request);

        Assertions.assertEquals(100L, response.getId());
        Assertions.assertEquals(incidentId, response.getIncidentId());
        Assertions.assertEquals("tecnico@incidencias.com", response.getAuthorEmail());
        Assertions.assertEquals("Mensaje público", response.getMessage());
        Assertions.assertEquals("PUBLIC", response.getVisibility());
        Assertions.assertEquals("TECHNICIAN", response.getAuthorRole());

        verify(incidentMessageRepository).save(any(IncidentMessage.class));
        verify(incidentEventRepository).save(any());
        verify(notificationService).notifyPublicMessageAdded(incident, savedMessage);
        verify(notificationService, never()).notifyInternalMessageAdded(any(), any());
    }

    @Test
    void shouldAddInternalMessageSuccessfullyWhenUserIsNotEndUser() {
        Long incidentId = 2L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User currentUser = createUser(11L, "manager@incidencias.com", team);
        Incident incident = createIncident(incidentId, "OPEN", team);

        CreateIncidentMessageRequest request = new CreateIncidentMessageRequest();
        request.setMessage("Mensaje interno");
        request.setInternal(true);

        IncidentMessage savedMessage = createMessage(
                101L,
                incident,
                currentUser,
                "Mensaje interno",
                MessageVisibility.INTERNAL
        );

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(authorizationService.isEndUser(currentUser)).thenReturn(false);
        when(incidentMessageRepository.save(any(IncidentMessage.class))).thenReturn(savedMessage);
        when(userRoleRepository.findRoleNamesByUserId(currentUser.getId())).thenReturn(List.of("MANAGER"));

        IncidentMessageResponse response = incidentMessageService.addMessage(incidentId, request);

        Assertions.assertEquals("INTERNAL", response.getVisibility());
        Assertions.assertEquals("Mensaje interno", response.getMessage());
        Assertions.assertEquals("MANAGER", response.getAuthorRole());

        verify(incidentMessageRepository).save(any(IncidentMessage.class));
        verify(incidentEventRepository).save(any());
        verify(notificationService).notifyInternalMessageAdded(incident, savedMessage);
        verify(notificationService, never()).notifyPublicMessageAdded(any(), any());
    }

    @Test
    void shouldThrowWhenIncidentNotFoundWhileAddingMessage() {
        Long incidentId = 999L;

        CreateIncidentMessageRequest request = new CreateIncidentMessageRequest();
        request.setMessage("Hola");
        request.setInternal(false);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = Assertions.assertThrows(
                ResourceNotFoundException.class,
                () -> incidentMessageService.addMessage(incidentId, request)
        );

        Assertions.assertEquals("Incident not found", exception.getMessage());
        verify(notificationService, never()).notifyPublicMessageAdded(any(), any());
        verify(notificationService, never()).notifyInternalMessageAdded(any(), any());
    }

    @Test
    void shouldThrowWhenAddingMessageToClosedIncident() {
        Long incidentId = 3L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User currentUser = createUser(12L, "tecnico2@incidencias.com", team);
        Incident incident = createIncident(incidentId, "CLOSED", team);

        CreateIncidentMessageRequest request = new CreateIncidentMessageRequest();
        request.setMessage("No debería poder añadirse");
        request.setInternal(false);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);

        BadRequestException exception = Assertions.assertThrows(
                BadRequestException.class,
                () -> incidentMessageService.addMessage(incidentId, request)
        );

        Assertions.assertEquals("Cannot add messages to a closed incident", exception.getMessage());
    }

    @Test
    void shouldThrowWhenEndUserCreatesInternalMessage() {
        Long incidentId = 4L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User currentUser = createUser(13L, "user@incidencias.com", null);
        Incident incident = createIncident(incidentId, "OPEN", team);

        CreateIncidentMessageRequest request = new CreateIncidentMessageRequest();
        request.setMessage("Mensaje interno no permitido");
        request.setInternal(true);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(authorizationService.isEndUser(currentUser)).thenReturn(true);

        BadRequestException exception = Assertions.assertThrows(
                BadRequestException.class,
                () -> incidentMessageService.addMessage(incidentId, request)
        );

        Assertions.assertEquals("End users cannot create internal messages", exception.getMessage());
    }

    @Test
    void shouldThrowWhenUserHasNoAccessWhileAddingMessage() {
        Long incidentId = 5L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User currentUser = createUser(14L, "otro@incidencias.com", null);
        Incident incident = createIncident(incidentId, "OPEN", team);

        CreateIncidentMessageRequest request = new CreateIncidentMessageRequest();
        request.setMessage("No tengo acceso");
        request.setInternal(false);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        doThrow(new AccessDeniedException("You do not have access to this incident"))
                .when(authorizationService)
                .validateIncidentAccess(currentUser, incident);

        AccessDeniedException exception = Assertions.assertThrows(
                AccessDeniedException.class,
                () -> incidentMessageService.addMessage(incidentId, request)
        );

        Assertions.assertEquals("You do not have access to this incident", exception.getMessage());
    }

    @Test
    void shouldReturnOnlyPublicMessagesForEndUser() {
        Long incidentId = 6L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User endUser = createUser(15L, "userfinal@incidencias.com", null);
        Incident incident = createIncident(incidentId, "OPEN", team);

        IncidentMessage publicMessage = createMessage(
                201L,
                incident,
                createUser(20L, "tecnico@incidencias.com", team),
                "Mensaje público",
                MessageVisibility.PUBLIC
        );

        IncidentMessage internalMessage = createMessage(
                202L,
                incident,
                createUser(21L, "manager@incidencias.com", team),
                "Mensaje interno",
                MessageVisibility.INTERNAL
        );

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(endUser);
        when(incidentMessageRepository.findByIncidentId(incidentId))
                .thenReturn(List.of(publicMessage, internalMessage));
        when(authorizationService.isEndUser(endUser)).thenReturn(true);
        when(userRoleRepository.findRoleNamesByUserId(20L)).thenReturn(List.of("TECHNICIAN"));

        List<IncidentMessageResponse> responses = incidentMessageService.getMessagesByIncidentId(incidentId);

        Assertions.assertEquals(1, responses.size());
        Assertions.assertEquals("Mensaje público", responses.get(0).getMessage());
        Assertions.assertEquals("PUBLIC", responses.get(0).getVisibility());
        Assertions.assertEquals("TECHNICIAN", responses.get(0).getAuthorRole());
    }

    @Test
    void shouldReturnPublicAndInternalMessagesForTechnician() {
        Long incidentId = 7L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User technician = createUser(16L, "tecnico@incidencias.com", team);
        Incident incident = createIncident(incidentId, "OPEN", team);

        IncidentMessage publicMessage = createMessage(
                301L,
                incident,
                createUser(30L, "tecnico1@incidencias.com", team),
                "Mensaje público",
                MessageVisibility.PUBLIC
        );

        IncidentMessage internalMessage = createMessage(
                302L,
                incident,
                createUser(31L, "manager1@incidencias.com", team),
                "Mensaje interno",
                MessageVisibility.INTERNAL
        );

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(technician);
        when(incidentMessageRepository.findByIncidentId(incidentId))
                .thenReturn(List.of(publicMessage, internalMessage));
        when(authorizationService.isEndUser(technician)).thenReturn(false);
        when(userRoleRepository.findRoleNamesByUserId(30L)).thenReturn(List.of("TECHNICIAN"));
        when(userRoleRepository.findRoleNamesByUserId(31L)).thenReturn(List.of("MANAGER"));

        List<IncidentMessageResponse> responses = incidentMessageService.getMessagesByIncidentId(incidentId);

        Assertions.assertEquals(2, responses.size());
        Assertions.assertEquals("PUBLIC", responses.get(0).getVisibility());
        Assertions.assertEquals("INTERNAL", responses.get(1).getVisibility());
        Assertions.assertEquals("TECHNICIAN", responses.get(0).getAuthorRole());
        Assertions.assertEquals("MANAGER", responses.get(1).getAuthorRole());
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
    }

    @Test
    void shouldThrowWhenUserHasNoAccessWhileGettingMessages() {
        Long incidentId = 8L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User currentUser = createUser(17L, "sinacceso@incidencias.com", null);
        Incident incident = createIncident(incidentId, "OPEN", team);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        doThrow(new AccessDeniedException("You do not have access to this incident"))
                .when(authorizationService)
                .validateIncidentAccess(currentUser, incident);

        AccessDeniedException exception = Assertions.assertThrows(
                AccessDeniedException.class,
                () -> incidentMessageService.getMessagesByIncidentId(incidentId)
        );

        Assertions.assertEquals("You do not have access to this incident", exception.getMessage());
    }

    private Incident createIncident(Long id, String statusName, Team team) {
        Incident incident = new Incident();
        incident.setId(id);
        incident.setReferenceCode("INC-" + id);
        incident.setTitle("Incidencia de prueba");
        incident.setDescription("Descripción de prueba");
        incident.setCreatedBy(createUser(99L, "creador@incidencias.com", null));
        incident.setCurrentTeam(team);
        incident.setCategory(createCategory(1L, "SOFTWARE"));
        incident.setPriority(createPriority(1L, "MEDIUM"));
        incident.setStatus(createStatus(statusName));
        return incident;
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

    private Priority createPriority(Long id, String name) {
        Priority priority = new Priority();
        priority.setId(id);
        priority.setName(name);
        return priority;
    }

    private Category createCategory(Long id, String name) {
        Category category = new Category();
        category.setId(id);
        category.setName(name);
        return category;
    }

    private User createUser(Long id, String email, Team team) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setTeam(team);
        return user;
    }
}

/*
TRACKING TESTS

shouldAddPublicMessageSuccessfully
- Comprueba el flujo feliz al crear un mensaje público, incluyendo
  el evento y la notificación pública.

shouldAddInternalMessageSuccessfullyWhenUserIsNotEndUser
- Comprueba el flujo feliz al crear un mensaje interno por técnico/manager,
  incluyendo la notificación interna.

shouldThrowWhenIncidentNotFoundWhileAddingMessage
- Comprueba que addMessage falla si la incidencia no existe.

shouldThrowWhenAddingMessageToClosedIncident
- Comprueba que no se pueden añadir mensajes a incidencias cerradas.

shouldThrowWhenEndUserCreatesInternalMessage
- Comprueba que un usuario final no puede crear mensajes internos.

shouldThrowWhenUserHasNoAccessWhileAddingMessage
- Comprueba que addMessage falla si el usuario no tiene acceso a la incidencia.

shouldReturnOnlyPublicMessagesForEndUser
- Comprueba que un end user solo ve mensajes públicos al listar.

shouldReturnPublicAndInternalMessagesForTechnician
- Comprueba que un técnico/manager ve mensajes públicos e internos.

shouldThrowWhenIncidentNotFoundWhileGettingMessages
- Comprueba que getMessagesByIncidentId falla si la incidencia no existe.

shouldThrowWhenUserHasNoAccessWhileGettingMessages
- Comprueba que getMessagesByIncidentId falla si el usuario no tiene acceso a la incidencia.
*/