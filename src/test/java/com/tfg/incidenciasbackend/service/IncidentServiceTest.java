package com.tfg.incidenciasbackend.service;

import com.tfg.incidenciasbackend.dto.incident.AssignTechnicianRequest;
import com.tfg.incidenciasbackend.dto.incident.IncidentResponse;
import com.tfg.incidenciasbackend.dto.incident.UpdateIncidentPriorityRequest;
import com.tfg.incidenciasbackend.dto.incident.UpdateIncidentTeamRequest;
import com.tfg.incidenciasbackend.entity.Category;
import com.tfg.incidenciasbackend.entity.Incident;
import com.tfg.incidenciasbackend.entity.IncidentStatus;
import com.tfg.incidenciasbackend.entity.Priority;
import com.tfg.incidenciasbackend.entity.Team;
import com.tfg.incidenciasbackend.entity.User;
import com.tfg.incidenciasbackend.exception.BadRequestException;
import com.tfg.incidenciasbackend.exception.ResourceNotFoundException;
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
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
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
    void shouldThrowWhenResolvingIncidentWithoutAssignedTechnician() {
        Long incidentId = 1L;

        Incident incident = new Incident();
        incident.setId(incidentId);
        incident.setTitle("Incidencia");
        incident.setDescription("Descripcion");
        incident.setCreatedBy(createUser(10L, "user@incidencias.com", null));
        incident.setCurrentTeam(createTeam(1L, "IT_SUPPORT"));
        incident.setCategory(createCategory(1L, "SOFTWARE"));
        incident.setPriority(createPriority(1L, "MEDIUM"));
        incident.setStatus(createStatus("OPEN"));
        incident.setAssignedTechnician(null);

        IncidentStatus resolvedStatus = createStatus("RESOLVED");
        User currentUser = createUser(99L, "manager-it@incidencias.com", createTeam(1L, "IT_SUPPORT"));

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

    @Test
    void shouldResolveIncidentWhenAssignedTechnicianExists() {
        Long incidentId = 2L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User createdBy = createUser(20L, "user@incidencias.com", null);
        User technician = createUser(30L, "tecnico1@incidencias.com", team);
        User currentUser = technician;

        Incident incident = new Incident();
        incident.setId(incidentId);
        incident.setTitle("Incidencia");
        incident.setDescription("Descripcion");
        incident.setCreatedBy(createdBy);
        incident.setCurrentTeam(team);
        incident.setCategory(createCategory(1L, "SOFTWARE"));
        incident.setPriority(createPriority(1L, "MEDIUM"));
        incident.setStatus(createStatus("OPEN"));
        incident.setAssignedTechnician(technician);

        IncidentStatus resolvedStatus = createStatus("RESOLVED");

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(incidentStatusRepository.findByName("RESOLVED")).thenReturn(Optional.of(resolvedStatus));
        when(incidentRepository.save(any(Incident.class))).thenAnswer(invocation -> invocation.getArgument(0));

        IncidentResponse response = incidentService.resolveIncident(incidentId);

        Assertions.assertEquals("RESOLVED", response.getStatusName());
        Assertions.assertNotNull(incident.getResolvedAt());
        verify(incidentRepository).save(incident);
        verify(incidentEventRepository).save(any());
    }

    @Test
    void shouldThrowWhenIncidentNotFoundWhileResolving() {
        Long incidentId = 999L;

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = Assertions.assertThrows(
                ResourceNotFoundException.class,
                () -> incidentService.resolveIncident(incidentId)
        );

        Assertions.assertEquals("Incident not found", exception.getMessage());
    }

    @Test
    void shouldThrowWhenResolvedStatusNotFound() {
        Long incidentId = 8L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User createdBy = createUser(20L, "user@incidencias.com", null);
        User technician = createUser(30L, "tecnico1@incidencias.com", team);

        Incident incident = new Incident();
        incident.setId(incidentId);
        incident.setTitle("Incidencia");
        incident.setDescription("Descripcion");
        incident.setCreatedBy(createdBy);
        incident.setCurrentTeam(team);
        incident.setCategory(createCategory(1L, "SOFTWARE"));
        incident.setPriority(createPriority(1L, "MEDIUM"));
        incident.setStatus(createStatus("OPEN"));
        incident.setAssignedTechnician(technician);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(technician);
        when(incidentStatusRepository.findByName("RESOLVED")).thenReturn(Optional.empty());

        ResourceNotFoundException exception = Assertions.assertThrows(
                ResourceNotFoundException.class,
                () -> incidentService.resolveIncident(incidentId)
        );

        Assertions.assertEquals("Resolved status not found", exception.getMessage());
    }

    @Test
    void shouldThrowWhenClosingIncidentThatIsNotResolved() {
        Long incidentId = 3L;

        Incident incident = new Incident();
        incident.setId(incidentId);
        incident.setTitle("Incidencia");
        incident.setDescription("Descripcion");
        incident.setCreatedBy(createUser(10L, "user@incidencias.com", null));
        incident.setCurrentTeam(createTeam(1L, "IT_SUPPORT"));
        incident.setCategory(createCategory(1L, "SOFTWARE"));
        incident.setPriority(createPriority(1L, "MEDIUM"));
        incident.setStatus(createStatus("OPEN"));

        User currentUser = createUser(99L, "manager-it@incidencias.com", createTeam(1L, "IT_SUPPORT"));

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(incidentStatusRepository.findByName("CLOSED")).thenReturn(Optional.of(createStatus("CLOSED")));

        BadRequestException exception = Assertions.assertThrows(
                BadRequestException.class,
                () -> incidentService.closeIncident(incidentId)
        );

        Assertions.assertEquals("Only resolved incidents can be closed", exception.getMessage());
    }

    @Test
    void shouldCloseResolvedIncident() {
        Long incidentId = 4L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User createdBy = createUser(20L, "user@incidencias.com", null);
        User manager = createUser(99L, "manager-it@incidencias.com", team);

        Incident incident = new Incident();
        incident.setId(incidentId);
        incident.setTitle("Incidencia");
        incident.setDescription("Descripcion");
        incident.setCreatedBy(createdBy);
        incident.setCurrentTeam(team);
        incident.setCategory(createCategory(1L, "SOFTWARE"));
        incident.setPriority(createPriority(1L, "MEDIUM"));
        incident.setStatus(createStatus("RESOLVED"));
        incident.setResolvedAt(LocalDateTime.now().minusMinutes(5));

        IncidentStatus closedStatus = createStatus("CLOSED");

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(manager);
        when(incidentStatusRepository.findByName("CLOSED")).thenReturn(Optional.of(closedStatus));
        when(incidentRepository.save(any(Incident.class))).thenAnswer(invocation -> invocation.getArgument(0));

        IncidentResponse response = incidentService.closeIncident(incidentId);

        Assertions.assertEquals("CLOSED", response.getStatusName());
        Assertions.assertNotNull(incident.getClosedAt());
        verify(incidentRepository).save(incident);
        verify(incidentEventRepository).save(any());
    }

    @Test
    void shouldThrowWhenIncidentNotFoundWhileClosing() {
        Long incidentId = 1000L;

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = Assertions.assertThrows(
                ResourceNotFoundException.class,
                () -> incidentService.closeIncident(incidentId)
        );

        Assertions.assertEquals("Incident not found", exception.getMessage());
    }

    @Test
    void shouldRemoveAssignedTechnicianWhenChangingToDifferentTeam() {
        Long incidentId = 5L;

        Team oldTeam = createTeam(1L, "IT_SUPPORT");
        Team newTeam = createTeam(2L, "NETWORK");

        User createdBy = createUser(20L, "user@incidencias.com", null);
        User technician = createUser(30L, "tecnico1@incidencias.com", oldTeam);
        User manager = createUser(99L, "manager-it@incidencias.com", oldTeam);

        Incident incident = new Incident();
        incident.setId(incidentId);
        incident.setTitle("Incidencia");
        incident.setDescription("Descripcion");
        incident.setCreatedBy(createdBy);
        incident.setCurrentTeam(oldTeam);
        incident.setCategory(createCategory(1L, "SOFTWARE"));
        incident.setPriority(createPriority(1L, "MEDIUM"));
        incident.setStatus(createStatus("OPEN"));
        incident.setAssignedTechnician(technician);

        UpdateIncidentTeamRequest request = new UpdateIncidentTeamRequest();
        request.setTeamId(2L);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(manager);
        when(teamRepository.findById(2L)).thenReturn(Optional.of(newTeam));
        when(incidentRepository.save(any(Incident.class))).thenAnswer(invocation -> invocation.getArgument(0));

        IncidentResponse response = incidentService.updateIncidentTeam(incidentId, request);

        Assertions.assertEquals("NETWORK", response.getCurrentTeamName());
        Assertions.assertNull(incident.getAssignedTechnician());
        verify(incidentRepository).save(incident);
        verify(incidentEventRepository, times(2)).save(any());
    }

    @Test
    void shouldThrowWhenIncidentNotFoundWhileUpdatingTeam() {
        Long incidentId = 1001L;

        UpdateIncidentTeamRequest request = new UpdateIncidentTeamRequest();
        request.setTeamId(2L);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = Assertions.assertThrows(
                ResourceNotFoundException.class,
                () -> incidentService.updateIncidentTeam(incidentId, request)
        );

        Assertions.assertEquals("Incident not found", exception.getMessage());
    }

    @Test
    void shouldThrowWhenNewTeamNotFoundWhileUpdatingTeam() {
        Long incidentId = 9L;

        Team oldTeam = createTeam(1L, "IT_SUPPORT");
        User createdBy = createUser(20L, "user@incidencias.com", null);
        User manager = createUser(99L, "manager-it@incidencias.com", oldTeam);

        Incident incident = new Incident();
        incident.setId(incidentId);
        incident.setTitle("Incidencia");
        incident.setDescription("Descripcion");
        incident.setCreatedBy(createdBy);
        incident.setCurrentTeam(oldTeam);
        incident.setCategory(createCategory(1L, "SOFTWARE"));
        incident.setPriority(createPriority(1L, "MEDIUM"));
        incident.setStatus(createStatus("OPEN"));

        UpdateIncidentTeamRequest request = new UpdateIncidentTeamRequest();
        request.setTeamId(999L);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(manager);
        when(teamRepository.findById(999L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = Assertions.assertThrows(
                ResourceNotFoundException.class,
                () -> incidentService.updateIncidentTeam(incidentId, request)
        );

        Assertions.assertEquals("Team not found", exception.getMessage());
    }

    @Test
    void shouldThrowWhenTechnicianTriesToAssignIncidentToAnotherTechnician() {
        Long incidentId = 6L;

        Team team = createTeam(1L, "IT_SUPPORT");

        User createdBy = createUser(20L, "user@incidencias.com", null);
        User currentTechnician = createUser(6L, "tecnico1@incidencias.com", team);

        Incident incident = new Incident();
        incident.setId(incidentId);
        incident.setTitle("Incidencia");
        incident.setDescription("Descripcion");
        incident.setCreatedBy(createdBy);
        incident.setCurrentTeam(team);
        incident.setCategory(createCategory(1L, "SOFTWARE"));
        incident.setPriority(createPriority(1L, "MEDIUM"));
        incident.setStatus(createStatus("OPEN"));
        incident.setAssignedTechnician(null);

        AssignTechnicianRequest request = new AssignTechnicianRequest();
        request.setTechnicianId(7L);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentTechnician);
        when(authorizationService.isTechnician(currentTechnician)).thenReturn(true);

        BadRequestException exception = Assertions.assertThrows(
                BadRequestException.class,
                () -> incidentService.assignTechnician(incidentId, request)
        );

        Assertions.assertEquals(
                "Technicians can only assign incidents to themselves",
                exception.getMessage()
        );
    }

    @Test
    void shouldThrowWhenIncidentNotFoundWhileAssigningTechnician() {
        Long incidentId = 1002L;

        AssignTechnicianRequest request = new AssignTechnicianRequest();
        request.setTechnicianId(7L);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = Assertions.assertThrows(
                ResourceNotFoundException.class,
                () -> incidentService.assignTechnician(incidentId, request)
        );

        Assertions.assertEquals("Incident not found", exception.getMessage());
    }

    @Test
    void shouldThrowWhenManagerFromAnotherTeamTriesToManageIncident() {
        Long incidentId = 7L;

        Team incidentTeam = createTeam(1L, "IT_SUPPORT");
        Team anotherTeam = createTeam(2L, "NETWORK");

        User createdBy = createUser(20L, "user@incidencias.com", null);
        User managerNetwork = createUser(99L, "manager-network@incidencias.com", anotherTeam);

        Incident incident = new Incident();
        incident.setId(incidentId);
        incident.setTitle("Incidencia");
        incident.setDescription("Descripcion");
        incident.setCreatedBy(createdBy);
        incident.setCurrentTeam(incidentTeam);
        incident.setCategory(createCategory(1L, "SOFTWARE"));
        incident.setPriority(createPriority(1L, "MEDIUM"));
        incident.setStatus(createStatus("OPEN"));

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(managerNetwork);
        doThrow(new AccessDeniedException("You do not have permission to manage this incident"))
                .when(authorizationService)
                .validateCanManageIncident(managerNetwork, incident);

        UpdateIncidentPriorityRequest request = new UpdateIncidentPriorityRequest();
        request.setPriorityId(2L);

        AccessDeniedException exception = Assertions.assertThrows(
                AccessDeniedException.class,
                () -> incidentService.updateIncidentPriority(incidentId, request)
        );

        Assertions.assertEquals(
                "You do not have permission to manage this incident",
                exception.getMessage()
        );
    }

    @Test
    void shouldThrowWhenIncidentNotFoundWhileUpdatingPriority() {
        Long incidentId = 1003L;

        UpdateIncidentPriorityRequest request = new UpdateIncidentPriorityRequest();
        request.setPriorityId(2L);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = Assertions.assertThrows(
                ResourceNotFoundException.class,
                () -> incidentService.updateIncidentPriority(incidentId, request)
        );

        Assertions.assertEquals("Incident not found", exception.getMessage());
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

shouldThrowWhenResolvingIncidentWithoutAssignedTechnician
- Comprueba que no se puede resolver una incidencia sin técnico asignado.

shouldResolveIncidentWhenAssignedTechnicianExists
- Comprueba el flujo feliz de resolver una incidencia con técnico asignado.

shouldThrowWhenIncidentNotFoundWhileResolving
- Comprueba que resolveIncident falla si la incidencia no existe.

shouldThrowWhenResolvedStatusNotFound
- Comprueba que resolveIncident falla si no existe el estado RESOLVED en base de datos.

shouldThrowWhenClosingIncidentThatIsNotResolved
- Comprueba que solo se pueden cerrar incidencias en estado RESOLVED.

shouldCloseResolvedIncident
- Comprueba el flujo feliz de cerrar una incidencia resuelta.

shouldThrowWhenIncidentNotFoundWhileClosing
- Comprueba que closeIncident falla si la incidencia no existe.

shouldRemoveAssignedTechnicianWhenChangingToDifferentTeam
- Comprueba que al cambiar la incidencia a otro equipo se elimina el técnico asignado
  y se generan dos eventos: cambio de equipo y desasignación.

shouldThrowWhenIncidentNotFoundWhileUpdatingTeam
- Comprueba que updateIncidentTeam falla si la incidencia no existe.

shouldThrowWhenNewTeamNotFoundWhileUpdatingTeam
- Comprueba que updateIncidentTeam falla si el equipo destino no existe.

shouldThrowWhenTechnicianTriesToAssignIncidentToAnotherTechnician
- Comprueba que un técnico no puede asignar la incidencia a otro técnico distinto de sí mismo.

shouldThrowWhenIncidentNotFoundWhileAssigningTechnician
- Comprueba que assignTechnician falla si la incidencia no existe.

shouldThrowWhenManagerFromAnotherTeamTriesToManageIncident
- Comprueba que un manager de otro equipo no puede gestionar la incidencia.

shouldThrowWhenIncidentNotFoundWhileUpdatingPriority
- Comprueba que updateIncidentPriority falla si la incidencia no existe.
*/