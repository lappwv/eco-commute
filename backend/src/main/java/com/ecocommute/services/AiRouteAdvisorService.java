package com.ecocommute.services;

import com.ecocommute.dto.AiInsightDTO;
import com.ecocommute.entities.TransportMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Clock;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

@Service
public class AiRouteAdvisorService {

    private static final Logger log = LoggerFactory.getLogger(AiRouteAdvisorService.class);

    private static final ZoneId LIMA_ZONE = ZoneId.of("America/Lima");

    @Value("${app.openai.api-key:}")
    private String openAiApiKey;

    @Value("${app.gemini.api-key:}")
    private String geminiApiKey;

    @Value("${app.gemini.model:gemini-flash-latest}")
    private String geminiModel;

    private final RestClient restClient;
    private final Clock clock;

    public AiRouteAdvisorService() {
        this(RestClient.builder().build(), Clock.system(LIMA_ZONE));
    }

    AiRouteAdvisorService(RestClient restClient) {
        this(restClient, Clock.system(LIMA_ZONE));
    }

    AiRouteAdvisorService(RestClient restClient, Clock clock) {
        this.restClient = restClient;
        this.clock = clock;
    }

    public AiInsightDTO generateRouteInsight(double originLat, double originLng,
                                                    double destLat, double destLng,
                                                    TransportMode selectedMode,
                                                    double distanceKm,
                                                    double co2SavedGrams,
                                                    int durationMinutes,
                                                    boolean userHasBicycle) {

        int currentHour = LocalTime.now(clock).getHour();
        boolean isRushHour = (currentHour >= 7 && currentHour <= 9) || (currentHour >= 17 && currentHour <= 20);

        double treesSavedFraction = (co2SavedGrams / 1000.0) / 21.77;
        int calories = (int) Math.round(distanceKm * selectedMode.getCaloriesPerKm());
        String prompt = String.format(
                "Actúa como el motor de IA de EcoCommute para Lima y el ODS 11. " +
                "El usuario eligió viajar en %s por la alternativa de menor tráfico y emisiones. " +
                "Distancia: %.2f km, CO2 ahorrado frente al auto: %.0f g, duración estimada: %d min, hora punta: %s. " +
                "Usa únicamente estos datos y no inventes clima, infraestructura ni otros hechos. " +
                "Responde en español con un título atractivo y una explicación breve de máximo dos oraciones.",
                selectedMode.getDisplayName(), distanceKm, co2SavedGrams, durationMinutes, isRushHour ? "sí" : "no"
        );

        if (geminiApiKey != null && !geminiApiKey.isBlank()) {
            try {
                String geminiText = requestGeminiInsight(prompt);
                if (geminiText != null && !geminiText.isBlank()) {
                    return baseInsight(selectedMode, calories, treesSavedFraction, geminiText.trim());
                }
            } catch (Exception e) {
                log.warn("Gemini API call failed, using the next available advisor: {}", e.getMessage());
            }
        }

        if (openAiApiKey != null && !openAiApiKey.isBlank()) {
            try {
                Map<String, Object> requestBody = Map.of(
                        "model", "gpt-4o-mini",
                        "messages", List.of(
                                Map.of("role", "system", "content", "Eres un asesor de movilidad sostenible claro y breve."),
                                Map.of("role", "user", "content", prompt)
                        ),
                        "temperature", 0.6
                );

                Map response = restClient.post()
                        .uri("https://api.openai.com/v1/chat/completions")
                        .header("Authorization", "Bearer " + openAiApiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(requestBody)
                        .retrieve()
                        .body(Map.class);

                String aiText = extractOpenAiText(response);
                if (aiText != null && !aiText.isBlank()) {
                    return baseInsight(selectedMode, calories, treesSavedFraction, aiText.trim());
                }
            } catch (Exception e) {
                log.warn("OpenAI API call failed, using heuristic advisor: {}", e.getMessage());
            }
        }

        String fallbackTitle = switch (selectedMode) {
            case BICYCLE -> "Corredor Verde Optimizado con IA";
            case WALKING -> "Senda Peatonal Saludable";
            default -> "Ruta con Menor Tráfico y Emisiones";
        };

        String scheduleNote = isRushHour ? "en hora punta" : "fuera de hora punta";
        String fallbackExplanation = String.format(
                "Ruta de %.1f km (%d min) recomendada %s. Ahorra %.2f kg de CO2 frente a un auto convencional.",
                distanceKm, durationMinutes, scheduleNote, (co2SavedGrams / 1000.0)
        );

        return baseInsight(selectedMode, calories, treesSavedFraction, fallbackTitle + "\n" + fallbackExplanation);
    }

    private String requestGeminiInsight(String prompt) {
        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(Map.of("text", prompt)))
                )
        );

        Map response = restClient.post()
                .uri("https://generativelanguage.googleapis.com/v1beta/models/" + geminiModel + ":generateContent?key=" + geminiApiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .body(Map.class);

        return extractGeminiText(response);
    }

    String extractOpenAiText(Map response) {
        if (response == null || !response.containsKey("choices")) {
            return null;
        }

        List choices = (List) response.get("choices");
        if (choices.isEmpty()) {
            return null;
        }

        Map first = (Map) choices.get(0);
        Map message = (Map) first.get("message");
        return message != null ? (String) message.get("content") : null;
    }

    String extractGeminiText(Map response) {
        if (response == null || !(response.get("candidates") instanceof List<?> candidates) || candidates.isEmpty()) {
            return null;
        }

        Object candidate = candidates.get(0);
        if (!(candidate instanceof Map<?, ?> candidateMap) || !(candidateMap.get("content") instanceof Map<?, ?> content)) {
            return null;
        }

        Object partsValue = content.get("parts");
        if (!(partsValue instanceof List<?> parts) || parts.isEmpty() || !(parts.get(0) instanceof Map<?, ?> part)) {
            return null;
        }

        Object text = part.get("text");
        return text instanceof String value ? value : null;
    }

    private AiInsightDTO baseInsight(TransportMode selectedMode, int calories,
                                     double treesSavedFraction, String ecoReasoning) {
        boolean activeMode = selectedMode == TransportMode.BICYCLE || selectedMode == TransportMode.WALKING;
        return new AiInsightDTO(
                activeMode ? 95 : 65,
                selectedMode == TransportMode.BICYCLE ? 90 : 85,
                65.0,
                selectedMode == TransportMode.BICYCLE ? "Óptima con ciclovías" : "N/A",
                String.format("%d kcal quemadas", calories),
                treesSavedFraction,
                ecoReasoning);
    }
}

