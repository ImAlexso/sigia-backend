package com.tfg.incidenciasbackend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tfg.incidenciasbackend.dto.message.CreateIncidentMessageRequest;
import com.tfg.incidenciasbackend.dto.message.IncidentMessageResponse;
import com.tfg.incidenciasbackend.service.IncidentMessageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class IncidentMessageControllerTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @Mock
    private IncidentMessageService incidentMessageService;

    @InjectMocks
    private IncidentMessageController incidentMessageController;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        mockMvc = MockMvcBuilders.standaloneSetup(incidentMessageController).build();
    }

    @Test
    void shouldAddPublicMessageSuccessfully() throws Exception {
        CreateIncidentMessageRequest request = new CreateIncidentMessageRequest();
        request.setMessage("He reiniciado el equipo y sigue fallando");
        request.setInternal(false);

        IncidentMessageResponse response = new IncidentMessageResponse(
                1L,
                10L,
                5L,
                "Usuario Uno",
                "user@incidencias.com",
                "USER",
                "He reiniciado el equipo y sigue fallando",
                "PUBLIC",
                java.time.LocalDateTime.now()
        );

        when(incidentMessageService.addMessage(eq(10L), any(CreateIncidentMessageRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/incidents/10/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.incidentId").value(10))
                .andExpect(jsonPath("$.authorId").value(5))
                .andExpect(jsonPath("$.authorName").value("Usuario Uno"))
                .andExpect(jsonPath("$.authorEmail").value("user@incidencias.com"))
                .andExpect(jsonPath("$.authorRole").value("USER"))
                .andExpect(jsonPath("$.message").value("He reiniciado el equipo y sigue fallando"))
                .andExpect(jsonPath("$.visibility").value("PUBLIC"))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void shouldAddInternalMessageSuccessfully() throws Exception {
        CreateIncidentMessageRequest request = new CreateIncidentMessageRequest();
        request.setMessage("Revisar con prioridad por posible incidencia masiva");
        request.setInternal(true);

        IncidentMessageResponse response = new IncidentMessageResponse(
                2L,
                20L,
                7L,
                "Técnico Uno",
                "tech@incidencias.com",
                "TECHNICIAN",
                "Revisar con prioridad por posible incidencia masiva",
                "INTERNAL",
                java.time.LocalDateTime.now()
        );

        when(incidentMessageService.addMessage(eq(20L), any(CreateIncidentMessageRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/incidents/20/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.incidentId").value(20))
                .andExpect(jsonPath("$.authorId").value(7))
                .andExpect(jsonPath("$.authorName").value("Técnico Uno"))
                .andExpect(jsonPath("$.authorEmail").value("tech@incidencias.com"))
                .andExpect(jsonPath("$.authorRole").value("TECHNICIAN"))
                .andExpect(jsonPath("$.message").value("Revisar con prioridad por posible incidencia masiva"))
                .andExpect(jsonPath("$.visibility").value("INTERNAL"))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void shouldGetMessagesByIncidentIdSuccessfully() throws Exception {
        List<IncidentMessageResponse> response = List.of(
                new IncidentMessageResponse(
                        1L,
                        30L,
                        5L,
                        "Usuario Uno",
                        "user@incidencias.com",
                        "USER",
                        "No me funciona la VPN",
                        "PUBLIC",
                        java.time.LocalDateTime.now()
                ),
                new IncidentMessageResponse(
                        2L,
                        30L,
                        7L,
                        "Técnico Uno",
                        "tech@incidencias.com",
                        "TECHNICIAN",
                        "Estamos revisándolo",
                        "PUBLIC",
                        java.time.LocalDateTime.now()
                )
        );

        when(incidentMessageService.getMessagesByIncidentId(30L)).thenReturn(response);

        mockMvc.perform(get("/incidents/30/messages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].incidentId").value(30))
                .andExpect(jsonPath("$[0].authorId").value(5))
                .andExpect(jsonPath("$[0].authorName").value("Usuario Uno"))
                .andExpect(jsonPath("$[0].authorEmail").value("user@incidencias.com"))
                .andExpect(jsonPath("$[0].authorRole").value("USER"))
                .andExpect(jsonPath("$[0].message").value("No me funciona la VPN"))
                .andExpect(jsonPath("$[0].visibility").value("PUBLIC"))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].incidentId").value(30))
                .andExpect(jsonPath("$[1].authorId").value(7))
                .andExpect(jsonPath("$[1].authorName").value("Técnico Uno"))
                .andExpect(jsonPath("$[1].authorEmail").value("tech@incidencias.com"))
                .andExpect(jsonPath("$[1].authorRole").value("TECHNICIAN"))
                .andExpect(jsonPath("$[1].message").value("Estamos revisándolo"))
                .andExpect(jsonPath("$[1].visibility").value("PUBLIC"))
                .andExpect(jsonPath("$[0].createdAt").exists());
    }

    @Test
    void shouldGetEmptyMessagesListSuccessfully() throws Exception {
        when(incidentMessageService.getMessagesByIncidentId(40L)).thenReturn(List.of());

        mockMvc.perform(get("/incidents/40/messages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void shouldDelegateAddMessageWithCorrectIncidentIdAndRequest() throws Exception {
        CreateIncidentMessageRequest request = new CreateIncidentMessageRequest();
        request.setMessage("Mensaje de prueba");
        request.setInternal(true);

        IncidentMessageResponse response = new IncidentMessageResponse(
                3L,
                50L,
                7L,
                "Técnico Uno",
                "tech@incidencias.com",
                "TECHNICIAN",
                "Mensaje de prueba",
                "INTERNAL",
                java.time.LocalDateTime.now()
        );

        when(incidentMessageService.addMessage(eq(50L), any(CreateIncidentMessageRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/incidents/50/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        ArgumentCaptor<CreateIncidentMessageRequest> captor =
                ArgumentCaptor.forClass(CreateIncidentMessageRequest.class);

        verify(incidentMessageService).addMessage(eq(50L), captor.capture());

        assertEquals("Mensaje de prueba", captor.getValue().getMessage());
        assertTrue(captor.getValue().isInternal());
    }

    @Test
    void shouldDelegateGetMessagesByIncidentIdWithCorrectId() throws Exception {
        when(incidentMessageService.getMessagesByIncidentId(60L)).thenReturn(List.of());

        mockMvc.perform(get("/incidents/60/messages"))
                .andExpect(status().isOk());

        verify(incidentMessageService).getMessagesByIncidentId(60L);
    }

    @Test
    void shouldDelegateAddPublicMessageWithInternalFalse() throws Exception {
        CreateIncidentMessageRequest request = new CreateIncidentMessageRequest();
        request.setMessage("Mensaje público");
        request.setInternal(false);

        IncidentMessageResponse response = new IncidentMessageResponse(
                4L,
                70L,
                5L,
                "Usuario Uno",
                "user@incidencias.com",
                "USER",
                "Mensaje público",
                "PUBLIC",
                java.time.LocalDateTime.now()
        );

        when(incidentMessageService.addMessage(eq(70L), any(CreateIncidentMessageRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/incidents/70/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        ArgumentCaptor<CreateIncidentMessageRequest> captor =
                ArgumentCaptor.forClass(CreateIncidentMessageRequest.class);

        verify(incidentMessageService).addMessage(eq(70L), captor.capture());

        assertEquals("Mensaje público", captor.getValue().getMessage());
        assertFalse(captor.getValue().isInternal());
    }
}

/*
TRACKING TESTS

shouldAddPublicMessageSuccessfully
- Comprueba que el endpoint POST /incidents/{incidentId}/messages crea correctamente
  un mensaje público, delega en el service y devuelve 200 con el JSON esperado.

shouldAddInternalMessageSuccessfully
- Comprueba que el endpoint POST /incidents/{incidentId}/messages crea correctamente
  un mensaje interno, delega en el service y devuelve 200 con el JSON esperado.

shouldGetMessagesByIncidentIdSuccessfully
- Comprueba que el endpoint GET /incidents/{incidentId}/messages devuelve
  correctamente la lista de mensajes asociados a una incidencia.

shouldGetEmptyMessagesListSuccessfully
- Comprueba que el endpoint GET /incidents/{incidentId}/messages devuelve
  correctamente una lista vacía cuando la incidencia no tiene mensajes.

shouldDelegateAddMessageWithCorrectIncidentIdAndRequest
- Comprueba que el controller delega correctamente en el service al crear
  un mensaje, usando el incidentId correcto y pasando bien el request recibido.

shouldDelegateGetMessagesByIncidentIdWithCorrectId
- Comprueba que el controller delega correctamente en el service al obtener
  los mensajes de una incidencia usando el incidentId correcto.

shouldDelegateAddPublicMessageWithInternalFalse
- Comprueba que el controller delega correctamente en el service al crear
  un mensaje público y conserva el valor internal=false en el request.
*/