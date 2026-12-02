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
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class AiRouteAdvisorService {

    private static final Logger log = LoggerFactory.getLogger(AiRouteAdvisorService.class);

    private static final ZoneId LIMA_ZONE = ZoneId.of("America/Lima");

    @Value("${app.openai.api-key:}")
    private String openAiApiKey;

    @Value("${app.gemini.api-key:}")
    private String geminiApiKey;

    @Value("${app.gemini.model:gemini-3.8-flash}")
    private String geminiModel;

    @Value("${app.gemini.fallback-models:gemini-3.5-flash-lite,gemini-3.1-flash-lite}")
    private String geminiFallbackModels;

    private record GeminiResult(String model, String text) {}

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
            GeminiResult geminiResult = requestGeminiInsight(prompt);
            if (geminiResult != null && !geminiResult.text().isBlank()) {
                return baseInsight(selectedMode, calories, treesSavedFraction, geminiResult.text().trim(), "Gemini");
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
                    return baseInsight(selectedMode, calories, treesSavedFraction, aiText.trim(), "OpenAI");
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

        return baseInsight(selectedMode, calories, treesSavedFraction, fallbackTitle + "\n" + fallbackExplanation, "Heuristic fallback");
    }

    /** Recomendacion personalizada del dashboard (HU09): Gemini, luego OpenAI, luego heuristica con los datos del usuario. */
    public Map<String, String> generateDashboardRecommendation(String firstName, double totalDistanceKm,
                                                               double totalCo2SavedKg, int totalTrips,
                                                               Map<String, Long> tripsByMode) {
        String topMode = tripsByMode == null || tripsByMode.isEmpty() ? null
                : tripsByMode.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
        String prompt = String.format(
                "Actua como el asesor de movilidad sostenible de EcoCommute en Lima (ODS 11). " +
                "Datos reales del usuario %s: %d viajes registrados, %.1f km recorridos, %.2f kg de CO2 evitados, medio mas usado: %s. " +
                "Usa solo estos datos, no inventes cifras ni lugares. " +
                "Responde en espanol con UNA recomendacion concreta de maximo dos oraciones para reducir mas su huella de carbono.",
                firstName, totalTrips, totalDistanceKm, totalCo2SavedKg, topMode == null ? "ninguno aun" : topMode);

        String title = "Corredor Verde Optimizado con IA";
        if (geminiApiKey != null && !geminiApiKey.isBlank()) {
            GeminiResult result = requestGeminiInsight(prompt);
            if (result != null && !result.text().isBlank()) {
                return Map.of("title", title, "recommendation", result.text().trim(), "advisor", "Google Gemini (" + result.model() + ")");
            }
        }
        if (openAiApiKey != null && !openAiApiKey.isBlank()) {
            try {
                String text = requestOpenAiText(prompt);
                if (text != null && !text.isBlank()) {
                    return Map.of("title", title, "recommendation", text.trim(), "advisor", "OpenAI (gpt-4o-mini)");
                }
            } catch (Exception e) {
                log.warn("OpenAI API call failed for dashboard recommendation: {}", e.getMessage());
            }
        }
        return Map.of("title", title,
                "recommendation", heuristicRecommendation(totalTrips, totalDistanceKm, totalCo2SavedKg, topMode),
                "advisor", "Asesor heuristico EcoCommute");
    }

    static String heuristicRecommendation(int totalTrips, double totalDistanceKm, double totalCo2SavedKg, String topMode) {
        if (totalTrips == 0) {
            return "Registra tu primer viaje en bicicleta o caminando: un trayecto de 5 km evita cerca de 0.85 kg de CO2 frente al auto y te da tus primeros EcoPuntos.";
        }
        if ("CAR_SOLO".equals(topMode)) {
            return String.format(Locale.ROOT, "La mayoria de tus %d viajes fueron en auto. Cambiar uno corto por semana a bicicleta o caminata sumaria ahorro de CO2 a los %.2f kg que ya evitaste.",
                    totalTrips, totalCo2SavedKg);
        }
        if ("WALKING".equals(topMode)) {
            return String.format(Locale.ROOT, "Llevas %.1f km caminando y %.2f kg de CO2 evitados. Para trayectos de mas de 3 km prueba la bicicleta: llegas antes y ganas el triple de EcoPuntos.",
                    totalDistanceKm, totalCo2SavedKg);
        }
        return String.format(Locale.ROOT, "Ya evitaste %.2f kg de CO2 en %d viajes (%.1f km). Mantener tu racha diaria en horas valle te da hasta 50%% mas de EcoPuntos por viaje.",
                totalCo2SavedKg, totalTrips, totalDistanceKm);
    }

    private String requestOpenAiText(String prompt) {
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
        return extractOpenAiText(response);
    }

    private List<String> candidateGeminiModels() {
        Set<String> models = new LinkedHashSet<>();
        if (geminiModel != null && !geminiModel.isBlank()) {
            models.add(geminiModel.trim());
        }
        if (geminiFallbackModels != null && !geminiFallbackModels.isBlank()) {
            for (String candidate : geminiFallbackModels.split(",")) {
                String trimmed = candidate.trim();
                if (!trimmed.isEmpty()) {
                    models.add(trimmed);
                }
            }
        }
        return new ArrayList<>(models);
    }

    private GeminiResult requestGeminiInsight(String prompt) {
        Map<String, Object> requestBody = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                "generationConfig", Map.of(
                        "maxOutputTokens", 4096,
                        "thinkingConfig", Map.of("thinkingLevel", "low")
                )
        );

        for (String model : candidateGeminiModels()) {
            try {
                Map response = restClient.post()
                        .uri("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent")
                        .header("x-goog-api-key", geminiApiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(requestBody)
                        .retrieve()
                        .body(Map.class);

                String text = extractGeminiText(response);
                if (text != null && !text.isBlank()) {
                    return new GeminiResult(model, text);
                }
                log.warn("Gemini ({}) returned empty text (candidates={})", model,
                        response != null ? response.get("candidates") : null);
            } catch (Exception e) {
                log.warn("Gemini model {} failed, trying next available model: {}", model, e.getMessage());
            }
        }
        return null;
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

        StringBuilder result = new StringBuilder();
        for (Object partValue : parts) {
            if (!(partValue instanceof Map<?, ?> partMap)) continue;
            if (Boolean.TRUE.equals(partMap.get("thought"))) continue;
            Object text = partMap.get("text");
            if (text instanceof String value && !value.isBlank()) {
                if (!result.isEmpty()) result.append("\n");
                result.append(value);
            }
        }
        return result.isEmpty() ? null : result.toString();
    }

    private AiInsightDTO baseInsight(TransportMode selectedMode, int calories,
                                     double treesSavedFraction, String ecoReasoning, String advisor) {
        boolean activeMode = selectedMode == TransportMode.BICYCLE || selectedMode == TransportMode.WALKING;
        return new AiInsightDTO(
                activeMode ? 95 : 65,
                selectedMode == TransportMode.BICYCLE ? 90 : 85,
                65.0,
                selectedMode == TransportMode.BICYCLE ? "Óptima con ciclovías" : "N/A",
                String.format("%d kcal quemadas", calories),
                treesSavedFraction,
                ecoReasoning,
                advisor);
    }
}

