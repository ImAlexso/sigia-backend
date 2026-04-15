package com.tfg.incidenciasbackend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tfg.incidenciasbackend.dto.catalog.TeamResponse;
import com.tfg.incidenciasbackend.dto.catalog.TeamTechnicianResponse;
import com.tfg.incidenciasbackend.service.CatalogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class CatalogControllerTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @Mock
    private CatalogService catalogService;

    @InjectMocks
    private CatalogController catalogController;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        mockMvc = MockMvcBuilders.standaloneSetup(catalogController).build();
    }

    @Test
    void shouldGetActiveTeamsSuccessfully() throws Exception {
        when(catalogService.getTeams()).thenReturn(List.of(
                new TeamResponse(1L, "IT_SUPPORT", "Soporte IT", true),
                new TeamResponse(2L, "NETWORK", "Redes", true)
        ));

        mockMvc.perform(get("/catalogs/teams"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("IT_SUPPORT"))
                .andExpect(jsonPath("$[1].name").value("NETWORK"));
    }

    @Test
    void shouldGetTechniciansByTeamSuccessfully() throws Exception {
        when(catalogService.getActiveTechniciansByTeamId(1L)).thenReturn(List.of(
                new TeamTechnicianResponse(7L, "Tecnico", "Dos", "tecnico2@incidencias.com", 1L, "IT_SUPPORT"),
                new TeamTechnicianResponse(8L, "Ana", "Garcia", "tecnico3@incidencias.com", 1L, "IT_SUPPORT")
        ));

        mockMvc.perform(get("/catalogs/teams/1/technicians"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].email").value("tecnico2@incidencias.com"))
                .andExpect(jsonPath("$[0].teamName").value("IT_SUPPORT"))
                .andExpect(jsonPath("$[1].id").value(8));
    }
}

/*
TRACKING TESTS

shouldGetActiveTeamsSuccessfully
- Comprueba que GET /catalogs/teams devuelve correctamente los equipos activos.

shouldGetTechniciansByTeamSuccessfully
- Comprueba que GET /catalogs/teams/{teamId}/technicians devuelve correctamente
  los técnicos activos del equipo indicado.
*/