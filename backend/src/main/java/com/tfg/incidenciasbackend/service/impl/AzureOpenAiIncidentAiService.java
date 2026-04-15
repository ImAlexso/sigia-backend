package com.tfg.incidenciasbackend.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tfg.incidenciasbackend.config.AiProperties;
import com.tfg.incidenciasbackend.dto.incident.AiSuggestionRequest;
import com.tfg.incidenciasbackend.dto.incident.AiSuggestionResponse;
import com.tfg.incidenciasbackend.entity.Category;
import com.tfg.incidenciasbackend.entity.Priority;
import com.tfg.incidenciasbackend.entity.Team;
import com.tfg.incidenciasbackend.exception.BadRequestException;
import com.tfg.incidenciasbackend.repository.CategoryRepository;
import com.tfg.incidenciasbackend.repository.PriorityRepository;
import com.tfg.incidenciasbackend.repository.TeamRepository;
import com.tfg.incidenciasbackend.service.IncidentAiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AzureOpenAiIncidentAiService implements IncidentAiService {

    private final AiProperties aiProperties;
    private final CategoryRepository categoryRepository;
    private final PriorityRepository priorityRepository;
    private final TeamRepository teamRepository;
    private final ObjectMapper objectMapper;

    @Override
    public AiSuggestionResponse suggestIncidentData(AiSuggestionRequest request) {

        if (!aiProperties.isEnabled()) {
            return new AiSuggestionResponse(
                    false,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null
            );
        }

        validateConfiguration();

        List<Category> categories = categoryRepository.findAll();
        List<Priority> priorities = priorityRepository.findAll();
        List<Team> teams = teamRepository.findAll();

        String prompt = buildPrompt(request, categories, priorities, teams);

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(aiProperties.getTimeoutMs());
        requestFactory.setReadTimeout(aiProperties.getTimeoutMs());

        RestTemplate restTemplate = new RestTemplate(requestFactory);

        Map<String, Object> body = buildAzureRequestBody(prompt);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("api-key", aiProperties.getApiKey());

        HttpEntity<Map<String, Object>> httpEntity = new HttpEntity<>(body, headers);

        String url = normalizeEndpoint(aiProperties.getEndpoint())
                + "/openai/deployments/"
                + aiProperties.getDeploymentName()
                + "/chat/completions?api-version="
                + aiProperties.getApiVersion();

        ResponseEntity<Map> responseEntity = restTemplate.exchange(
                url,
                HttpMethod.POST,
                httpEntity,
                Map.class
        );

        Map<?, ?> response = responseEntity.getBody();

        String content = extractContent(response);
        Map<String, Object> parsed = parseModelJson(content);

        Long categoryId = extractLong(parsed.get("categoryId"));
        Long priorityId = extractLong(parsed.get("priorityId"));
        Long teamId = extractLong(parsed.get("teamId"));
        Integer confidence = extractInteger(parsed.get("confidence"));

        Category category = categoryId != null
                ? categoryRepository.findById(categoryId).orElse(null)
                : null;

        Priority priority = priorityId != null
                ? priorityRepository.findById(priorityId).orElse(null)
                : null;

        Team team = teamId != null
                ? teamRepository.findById(teamId).orElse(null)
                : null;

        return new AiSuggestionResponse(
                true,
                asString(parsed.get("suggestedTitle")),
                asString(parsed.get("summary")),
                category != null ? category.getId() : null,
                category != null ? category.getName() : null,
                priority != null ? priority.getId() : null,
                priority != null ? priority.getName() : null,
                team != null ? team.getId() : null,
                team != null ? team.getName() : null,
                confidence,
                asString(parsed.get("reasoning"))
        );
    }

    private void validateConfiguration() {
        if (isBlank(aiProperties.getEndpoint())
                || isBlank(aiProperties.getDeploymentName())
                || isBlank(aiProperties.getApiKey())) {
            throw new BadRequestException("AI configuration is incomplete");
        }
    }

    private String buildPrompt(
            AiSuggestionRequest request,
            List<Category> categories,
            List<Priority> priorities,
            List<Team> teams
    ) {
        String categoriesText = categories.stream()
                .map(c -> c.getId() + " -> " + c.getName())
                .reduce((a, b) -> a + "\n" + b)
                .orElse("");

        String prioritiesText = priorities.stream()
                .map(p -> p.getId() + " -> " + p.getName())
                .reduce((a, b) -> a + "\n" + b)
                .orElse("");

        String teamsText = teams.stream()
                .map(t -> t.getId() + " -> " + t.getName())
                .reduce((a, b) -> a + "\n" + b)
                .orElse("");

        return """
                Eres un asistente de clasificación de incidencias IT.

                Debes analizar el título y la descripción y devolver ÚNICAMENTE un JSON válido.
                No añadas explicación fuera del JSON.

                Catálogos disponibles:

                CATEGORÍAS:
                %s

                PRIORIDADES:
                %s

                EQUIPOS:
                %s

                Reglas:
                - suggestedTitle: título mejorado, breve y profesional.
                - summary: resumen corto en una frase.
                - categoryId: uno de los IDs de categoría disponibles.
                - priorityId: uno de los IDs de prioridad disponibles.
                - teamId: uno de los IDs de equipo disponibles.
                - confidence: entero entre 0 y 100.
                - reasoning: justificación muy breve.

                Reglas de prioridad:
                - CRITICAL: caída total del servicio, afecta a múltiples usuarios o bloquea completamente la actividad sin alternativa.
                - HIGH: bloquea a un único usuario en una tarea importante.
                - MEDIUM: problema relevante pero permite seguir trabajando parcialmente.
                - LOW: impacto menor o existe alternativa clara.
                
                Entrada:
                title: %s
                description: %s

                Formato de salida exacto:
                {
                  "suggestedTitle": "string",
                  "summary": "string",
                  "categoryId": 0,
                  "priorityId": 0,
                  "teamId": 0,
                  "confidence": 0,
                  "reasoning": "string"
                }
                """.formatted(
                categoriesText,
                prioritiesText,
                teamsText,
                request.getTitle(),
                request.getDescription()
        );
    }

    private Map<String, Object> buildAzureRequestBody(String prompt) {
        Map<String, Object> systemMessage = Map.of(
                "role", "system",
                "content", "Responde siempre con JSON válido y sin texto adicional."
        );

        Map<String, Object> userMessage = Map.of(
                "role", "user",
                "content", prompt
        );

        Map<String, Object> body = new HashMap<>();
        body.put("messages", List.of(systemMessage, userMessage));
        body.put("temperature", 0.2);
        body.put("max_tokens", 300);

        return body;
    }

    @SuppressWarnings("unchecked")
    private String extractContent(Map<?, ?> response) {
        if (response == null || response.get("choices") == null) {
            throw new BadRequestException("Invalid response from AI provider");
        }

        List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
        if (choices.isEmpty()) {
            throw new BadRequestException("AI provider returned no choices");
        }

        Map<String, Object> firstChoice = choices.get(0);
        Map<String, Object> message = (Map<String, Object>) firstChoice.get("message");

        if (message == null || message.get("content") == null) {
            throw new BadRequestException("AI provider returned empty content");
        }

        return message.get("content").toString();
    }

    private Map<String, Object> parseModelJson(String content) {
        try {
            return objectMapper.readValue(
                    cleanJson(content),
                    objectMapper.getTypeFactory().constructMapType(Map.class, String.class, Object.class)
            );
        } catch (JsonProcessingException e) {
            log.error("Could not parse AI JSON response: {}", content, e);
            throw new BadRequestException("AI response could not be parsed");
        }
    }

    private String cleanJson(String content) {
        String cleaned = content.trim();

        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7).trim();
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3).trim();
        }

        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - 3).trim();
        }

        return cleaned;
    }

    private String normalizeEndpoint(String endpoint) {
        if (endpoint == null) {
            return "";
        }

        if (endpoint.endsWith("/")) {
            return endpoint.substring(0, endpoint.length() - 1);
        }

        return endpoint;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String asString(Object value) {
        return value == null ? null : value.toString();
    }

    private Long extractLong(Object value) {
        if (value == null) {
            return null;
        }

        if (value instanceof Number number) {
            return number.longValue();
        }

        return Long.parseLong(value.toString());
    }

    private Integer extractInteger(Object value) {
        if (value == null) {
            return null;
        }

        if (value instanceof Number number) {
            return number.intValue();
        }

        return Integer.parseInt(value.toString());
    }
}