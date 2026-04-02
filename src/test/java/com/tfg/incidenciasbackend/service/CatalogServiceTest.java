package com.tfg.incidenciasbackend.service;

import com.tfg.incidenciasbackend.dto.catalog.TeamResponse;
import com.tfg.incidenciasbackend.dto.catalog.TeamTechnicianResponse;
import com.tfg.incidenciasbackend.entity.Team;
import com.tfg.incidenciasbackend.entity.User;
import com.tfg.incidenciasbackend.exception.ResourceNotFoundException;
import com.tfg.incidenciasbackend.repository.CategoryRepository;
import com.tfg.incidenciasbackend.repository.IncidentStatusRepository;
import com.tfg.incidenciasbackend.repository.PriorityRepository;
import com.tfg.incidenciasbackend.repository.TeamRepository;
import com.tfg.incidenciasbackend.repository.UserRepository;
import com.tfg.incidenciasbackend.service.impl.CatalogServiceImpl;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private PriorityRepository priorityRepository;

    @Mock
    private IncidentStatusRepository incidentStatusRepository;

    @Mock
    private TeamRepository teamRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private AuthorizationService authorizationService;

    @InjectMocks
    private CatalogServiceImpl catalogService;

    @Test
    void shouldReturnOnlyActiveTeamsOrderedByName() {
        Team it = createTeam(1L, "IT_SUPPORT", "Soporte IT", true);
        Team net = createTeam(2L, "NETWORK", "Redes", true);

        when(teamRepository.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(it, net));

        List<TeamResponse> response = catalogService.getTeams();

        Assertions.assertEquals(2, response.size());
        Assertions.assertEquals("IT_SUPPORT", response.get(0).getName());
        Assertions.assertEquals("NETWORK", response.get(1).getName());
        verify(teamRepository).findByActiveTrueOrderByNameAsc();
    }

    @Test
    void shouldReturnTechniciansOfTeamForAdmin() {
        Team team = createTeam(1L, "IT_SUPPORT", "Soporte IT", true);
        User admin = createUser(99L, "admin@incidencias.com", null);
        User tech = createUser(7L, "tecnico2@incidencias.com", team);
        tech.setFirstName("Tecnico");
        tech.setLastName("Dos");

        when(teamRepository.findById(1L)).thenReturn(Optional.of(team));
        when(currentUserService.getCurrentUser()).thenReturn(admin);
        when(authorizationService.isAdmin(admin)).thenReturn(true);
        when(userRepository.findActiveTechniciansByTeamId(1L)).thenReturn(List.of(tech));

        List<TeamTechnicianResponse> response = catalogService.getActiveTechniciansByTeamId(1L);

        Assertions.assertEquals(1, response.size());
        Assertions.assertEquals(7L, response.get(0).getId());
        Assertions.assertEquals("tecnico2@incidencias.com", response.get(0).getEmail());
        Assertions.assertEquals("IT_SUPPORT", response.get(0).getTeamName());
    }

    @Test
    void shouldReturnTechniciansOfOwnTeamForManager() {
        Team team = createTeam(1L, "IT_SUPPORT", "Soporte IT", true);
        User manager = createUser(10L, "manager@incidencias.com", team);
        User tech = createUser(7L, "tecnico2@incidencias.com", team);

        when(teamRepository.findById(1L)).thenReturn(Optional.of(team));
        when(currentUserService.getCurrentUser()).thenReturn(manager);
        when(authorizationService.isAdmin(manager)).thenReturn(false);
        when(authorizationService.isManager(manager)).thenReturn(true);
        when(userRepository.findActiveTechniciansByTeamId(1L)).thenReturn(List.of(tech));

        List<TeamTechnicianResponse> response = catalogService.getActiveTechniciansByTeamId(1L);

        Assertions.assertEquals(1, response.size());
        Assertions.assertEquals(7L, response.get(0).getId());
    }

    @Test
    void shouldThrowWhenTeamNotFoundWhileGettingTechnicians() {
        when(teamRepository.findById(999L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = Assertions.assertThrows(
                ResourceNotFoundException.class,
                () -> catalogService.getActiveTechniciansByTeamId(999L)
        );

        Assertions.assertEquals("Team not found", exception.getMessage());
    }

    @Test
    void shouldThrowWhenTeamIsInactiveWhileGettingTechnicians() {
        Team inactive = createTeam(9L, "OLD_TEAM", "Inactivo", false);

        when(teamRepository.findById(9L)).thenReturn(Optional.of(inactive));

        ResourceNotFoundException exception = Assertions.assertThrows(
                ResourceNotFoundException.class,
                () -> catalogService.getActiveTechniciansByTeamId(9L)
        );

        Assertions.assertEquals("Team not found", exception.getMessage());
    }

    @Test
    void shouldThrowWhenManagerRequestsTechniciansFromAnotherTeam() {
        Team ownTeam = createTeam(1L, "IT_SUPPORT", "Soporte IT", true);
        Team otherTeam = createTeam(2L, "NETWORK", "Redes", true);
        User manager = createUser(10L, "manager@incidencias.com", ownTeam);

        when(teamRepository.findById(2L)).thenReturn(Optional.of(otherTeam));
        when(currentUserService.getCurrentUser()).thenReturn(manager);
        when(authorizationService.isAdmin(manager)).thenReturn(false);
        when(authorizationService.isManager(manager)).thenReturn(true);

        AccessDeniedException exception = Assertions.assertThrows(
                AccessDeniedException.class,
                () -> catalogService.getActiveTechniciansByTeamId(2L)
        );

        Assertions.assertEquals("You do not have permission to view technicians for this team", exception.getMessage());
    }

    private Team createTeam(Long id, String name, String description, Boolean active) {
        Team team = new Team();
        team.setId(id);
        team.setName(name);
        team.setDescription(description);
        team.setActive(active);
        return team;
    }

    private User createUser(Long id, String email, Team team) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setTeam(team);
        user.setActive(true);
        return user;
    }
}

/*
TRACKING TESTS

shouldReturnOnlyActiveTeamsOrderedByName
- Comprueba que getTeams devuelve únicamente equipos activos ordenados por nombre.

shouldReturnTechniciansOfTeamForAdmin
- Comprueba que un ADMIN puede consultar los técnicos activos de cualquier equipo.

shouldReturnTechniciansOfOwnTeamForManager
- Comprueba que un MANAGER puede consultar los técnicos activos de su propio equipo.

shouldThrowWhenTeamNotFoundWhileGettingTechnicians
- Comprueba que falla si el equipo no existe.

shouldThrowWhenTeamIsInactiveWhileGettingTechnicians
- Comprueba que falla si el equipo existe pero está inactivo.

shouldThrowWhenManagerRequestsTechniciansFromAnotherTeam
- Comprueba que un MANAGER no puede consultar técnicos de otro equipo.
*/