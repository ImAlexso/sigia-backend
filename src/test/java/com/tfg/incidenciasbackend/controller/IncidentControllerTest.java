package com.tfg.incidenciasbackend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tfg.incidenciasbackend.dto.incident.IncidentResponse;
import com.tfg.incidenciasbackend.dto.incident.UpdateIncidentPriorityRequest;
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

    @InjectMocks
    private IncidentController incidentController;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        mockMvc = MockMvcBuilders.standaloneSetup(incidentController).build();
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

shouldGetIncidentByIdSuccessfully
- Comprueba que el controller devuelve correctamente una incidencia por id.

shouldResolveIncidentSuccessfully
- Comprueba que el endpoint /incidents/{id}/resolve devuelve 200 y el JSON esperado.

shouldUpdatePrioritySuccessfully
- Comprueba que el endpoint PATCH /incidents/{id}/priority delega bien al service
  y devuelve el JSON correcto.

shouldCloseIncidentSuccessfully
- Comprueba que el endpoint /incidents/{id}/close devuelve 200 y el estado CLOSED.
*/
