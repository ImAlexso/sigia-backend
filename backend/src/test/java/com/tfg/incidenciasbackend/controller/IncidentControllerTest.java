package com.tfg.incidenciasbackend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tfg.incidenciasbackend.dto.incident.AiSuggestionRequest;
import com.tfg.incidenciasbackend.dto.incident.AiSuggestionResponse;
import com.tfg.incidenciasbackend.dto.incident.AssignTechnicianRequest;
import com.tfg.incidenciasbackend.dto.incident.CreateIncidentRequest;
import com.tfg.incidenciasbackend.dto.incident.IncidentListResponse;
import com.tfg.incidenciasbackend.dto.incident.IncidentResponse;
import com.tfg.incidenciasbackend.dto.incident.PagedIncidentResponse;
import com.tfg.incidenciasbackend.dto.incident.UpdateIncidentPriorityRequest;
import com.tfg.incidenciasbackend.dto.incident.UpdateIncidentStatusRequest;
import com.tfg.incidenciasbackend.dto.incident.UpdateIncidentTeamRequest;
import com.tfg.incidenciasbackend.service.IncidentAiService;
import com.tfg.incidenciasbackend.service.IncidentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class IncidentControllerTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @Mock
    private IncidentService incidentService;

    @Mock
    private IncidentAiService incidentAiService;

    @InjectMocks
    private IncidentController incidentController;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        mockMvc = MockMvcBuilders.standaloneSetup(incidentController).build();
    }

    @Test
    void shouldCreateIncidentSuccessfully() throws Exception {
        CreateIncidentRequest request = new CreateIncidentRequest();
        request.setUseAi(false);
        request.setTitle("No funciona Outlook");
        request.setDescription("Outlook no abre");
        request.setCategoryId(1L);
        request.setPriorityId(2L);
        request.setTeamId(3L);

        IncidentResponse response = new IncidentResponse(
                1L,
                "INC-123",
                "No funciona Outlook",
                "Outlook no abre",
                "user@incidencias.com",
                null,
                "IT_SUPPORT",
                "SOFTWARE",
                "MEDIUM",
                "OPEN"
        );

        when(incidentService.createIncident(any(CreateIncidentRequest.class))).thenReturn(response);

        mockMvc.perform(post("/incidents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.referenceCode").value("INC-123"))
                .andExpect(jsonPath("$.title").value("No funciona Outlook"))
                .andExpect(jsonPath("$.statusName").value("OPEN"));
    }

    @Test
    void shouldSuggestIncidentDataSuccessfully() throws Exception {
        AiSuggestionRequest request = new AiSuggestionRequest();
        request.setTitle("No funciona Outlook");
        request.setDescription("Outlook no abre desde esta mañana");

        AiSuggestionResponse response = new AiSuggestionResponse(
                true,
                "Problema con Outlook",
                "Incidencia relacionada con apertura de Outlook",
                1L,
                "SOFTWARE",
                2L,
                "MEDIUM",
                3L,
                "IT_SUPPORT",
                90,
                "Coincide con problemas típicos de software de puesto"
        );

        when(incidentAiService.suggestIncidentData(any(AiSuggestionRequest.class))).thenReturn(response);

        mockMvc.perform(post("/incidents/ai-suggestions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aiEnabled").value(true))
                .andExpect(jsonPath("$.suggestedTitle").value("Problema con Outlook"))
                .andExpect(jsonPath("$.categoryName").value("SOFTWARE"))
                .andExpect(jsonPath("$.priorityName").value("MEDIUM"))
                .andExpect(jsonPath("$.teamName").value("IT_SUPPORT"));
    }

    @Test
    void shouldGetIncidentByIdSuccessfully() throws Exception {
        IncidentResponse response = new IncidentResponse(
                1L,
                "INC-123",
                "No funciona Outlook",
                "Outlook no abre",
                "user@incidencias.com",
                "tech@incidencias.com",
                "IT_SUPPORT",
                "SOFTWARE",
                "MEDIUM",
                "OPEN"
        );

        when(incidentService.getIncidentById(1L)).thenReturn(response);

        mockMvc.perform(get("/incidents/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.referenceCode").value("INC-123"))
                .andExpect(jsonPath("$.title").value("No funciona Outlook"))
                .andExpect(jsonPath("$.statusName").value("OPEN"));
    }

    @Test
    void shouldGetAllIncidentsSuccessfully() throws Exception {
        PagedIncidentResponse response = new PagedIncidentResponse(
                List.of(
                        new IncidentListResponse(
                                1L,
                                "INC-123",
                                "No funciona Outlook",
                                "OPEN",
                                "MEDIUM",
                                "IT_SUPPORT",
                                null,
                                null,
                                null,
                                false,
                                true,
                                null
                        ),
                        new IncidentListResponse(
                                2L,
                                "INC-456",
                                "Error de red",
                                "RESOLVED",
                                "HIGH",
                                "NETWORK",
                                7L,
                                "tecnico1@incidencias.com",
                                "Tecnico Uno",
                                true,
                                false,
                                null
                        )
                ),
                2,
                1,
                0,
                10
        );

        when(incidentService.getAllIncidents("OPEN", "MEDIUM", null, null, 0, 10)).thenReturn(response);

        mockMvc.perform(get("/incidents")
                        .param("status", "OPEN")
                        .param("priority", "MEDIUM")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].referenceCode").value("INC-123"))
                .andExpect(jsonPath("$.content[0].statusName").value("OPEN"))
                .andExpect(jsonPath("$.content[0].isAssignedToCurrentUser").value(false))
                .andExpect(jsonPath("$.content[0].canAssignToMe").value(true))
                .andExpect(jsonPath("$.content[1].assignedTechnicianName").value("Tecnico Uno"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10));
    }

    @Test
    void shouldUpdateStatusSuccessfully() throws Exception {
        UpdateIncidentStatusRequest request = new UpdateIncidentStatusRequest();
        request.setStatusId(2L);

        IncidentResponse response = new IncidentResponse(
                3L,
                "INC-789",
                "Error login",
                "No deja iniciar sesión",
                "user@incidencias.com",
                null,
                "IT_SUPPORT",
                "AUTH",
                "HIGH",
                "IN_PROGRESS"
        );

        when(incidentService.updateIncidentStatus(eq(3L), any(UpdateIncidentStatusRequest.class)))
                .thenReturn(response);

        mockMvc.perform(patch("/incidents/3/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.statusName").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.priorityName").value("HIGH"));
    }

    @Test
    void shouldUpdatePrioritySuccessfully() throws Exception {
        UpdateIncidentPriorityRequest request = new UpdateIncidentPriorityRequest();
        request.setPriorityId(2L);

        IncidentResponse response = new IncidentResponse(
                3L,
                "INC-789",
                "Error login",
                "No deja iniciar sesión",
                "user@incidencias.com",
                null,
                "IT_SUPPORT",
                "AUTH",
                "HIGH",
                "OPEN"
        );

        when(incidentService.updateIncidentPriority(eq(3L), any(UpdateIncidentPriorityRequest.class)))
                .thenReturn(response);

        mockMvc.perform(patch("/incidents/3/priority")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.priorityName").value("HIGH"))
                .andExpect(jsonPath("$.statusName").value("OPEN"));
    }

    @Test
    void shouldUpdateTeamSuccessfully() throws Exception {
        UpdateIncidentTeamRequest request = new UpdateIncidentTeamRequest();
        request.setTeamId(5L);

        IncidentResponse response = new IncidentResponse(
                4L,
                "INC-999",
                "Cambio de equipo",
                "Reasignación al equipo de redes",
                "user@incidencias.com",
                null,
                "NETWORK",
                "NETWORK",
                "MEDIUM",
                "OPEN"
        );

        when(incidentService.updateIncidentTeam(eq(4L), any(UpdateIncidentTeamRequest.class)))
                .thenReturn(response);

        mockMvc.perform(patch("/incidents/4/team")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.currentTeamName").value("NETWORK"))
                .andExpect(jsonPath("$.statusName").value("OPEN"));
    }

    @Test
    void shouldAssignTechnicianSuccessfully() throws Exception {
        AssignTechnicianRequest request = new AssignTechnicianRequest();
        request.setTechnicianId(7L);

        IncidentResponse response = new IncidentResponse(
                5L,
                "INC-555",
                "Asignación técnico",
                "Asignada a técnico",
                "user@incidencias.com",
                "tech@incidencias.com",
                "IT_SUPPORT",
                "SOFTWARE",
                "MEDIUM",
                "OPEN"
        );

        when(incidentService.assignTechnician(eq(5L), any(AssignTechnicianRequest.class)))
                .thenReturn(response);

        mockMvc.perform(patch("/incidents/5/assign-technician")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.assignedTechnicianEmail").value("tech@incidencias.com"))
                .andExpect(jsonPath("$.currentTeamName").value("IT_SUPPORT"));
    }

    @Test
    void shouldResolveIncidentSuccessfully() throws Exception {
        IncidentResponse response = new IncidentResponse(
                2L,
                "INC-456",
                "Error de red",
                "No hay conectividad",
                "user@incidencias.com",
                "tech@incidencias.com",
                "NETWORK",
                "NETWORK",
                "HIGH",
                "RESOLVED"
        );

        when(incidentService.resolveIncident(2L)).thenReturn(response);

        mockMvc.perform(post("/incidents/2/resolve"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.statusName").value("RESOLVED"))
                .andExpect(jsonPath("$.priorityName").value("HIGH"));
    }

    @Test
    void shouldCloseIncidentSuccessfully() throws Exception {
        IncidentResponse response = new IncidentResponse(
                4L,
                "INC-999",
                "Ticket cerrado",
                "Incidencia ya resuelta y cerrada",
                "user@incidencias.com",
                "manager@incidencias.com",
                "IT_SUPPORT",
                "SOFTWARE",
                "MEDIUM",
                "CLOSED"
        );

        when(incidentService.closeIncident(4L)).thenReturn(response);

        mockMvc.perform(post("/incidents/4/close"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.statusName").value("CLOSED"));
    }
}

/*
TRACKING TESTS

shouldCreateIncidentSuccessfully
- Comprueba que el endpoint POST /incidents crea correctamente una incidencia,
  delega en el service y devuelve 200 con el JSON esperado.

shouldSuggestIncidentDataSuccessfully
- Comprueba que el endpoint POST /incidents/ai-suggestions delega correctamente
  en IncidentAiService y devuelve las sugerencias de IA esperadas en el JSON.

shouldGetIncidentByIdSuccessfully
- Comprueba que el controller devuelve correctamente una incidencia por id.

shouldGetAllIncidentsSuccessfully
- Comprueba que el endpoint GET /incidents devuelve correctamente una respuesta
  paginada con la lista de incidencias y sus metadatos de paginación.

shouldUpdateStatusSuccessfully
- Comprueba que el endpoint PATCH /incidents/{id}/status delega bien al service
  y devuelve el JSON correcto con el nuevo estado.

shouldUpdatePrioritySuccessfully
- Comprueba que el endpoint PATCH /incidents/{id}/priority delega bien al service
  y devuelve el JSON correcto.

shouldUpdateTeamSuccessfully
- Comprueba que el endpoint PATCH /incidents/{id}/team delega bien al service
  y devuelve el JSON correcto con el nuevo equipo asignado.

shouldAssignTechnicianSuccessfully
- Comprueba que el endpoint PATCH /incidents/{id}/assign-technician delega bien
  al service y devuelve el JSON correcto con el técnico asignado.

shouldResolveIncidentSuccessfully
- Comprueba que el endpoint POST /incidents/{id}/resolve devuelve 200
  y el JSON esperado con el estado RESOLVED.

shouldCloseIncidentSuccessfully
- Comprueba que el endpoint POST /incidents/{id}/close devuelve 200
  y el estado CLOSED.
*/