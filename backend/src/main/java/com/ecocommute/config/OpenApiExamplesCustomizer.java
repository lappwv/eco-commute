package com.ecocommute.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Completa la documentacion OpenAPI de todos los endpoints: descripcion con el nivel de acceso,
 * ejemplos reales de request y response (src/main/resources/openapi/examples.json) y las respuestas
 * de error 400/401/403/404 con el cuerpo que devuelve el backend.
 */
@Component
public class OpenApiExamplesCustomizer implements OpenApiCustomizer {

    static final String EXAMPLES_FILE = "openapi/examples.json";

    /** Endpoints abiertos sin token (deben coincidir con WebSecurityConfig). */
    private static final Set<String> PUBLIC_OPERATIONS = Set.of(
            "POST /api/v1/auth/login",
            "POST /api/v1/auth/register",
            "POST /api/v1/routes/plan",
            "GET /api/v1/dashboard/community-impact",
            "GET /api/v1/leaderboard",
            "GET /api/v1/leaderboard/users",
            "GET /api/v1/leaderboard/districts",
            "GET /api/v1/leaderboard/districts/summary",
            "GET /health"
    );

    private static final Map<String, Object> VALIDATION_ERROR = Map.of(
            "code", "VALIDATION_ERROR",
            "message", "La solicitud contiene campos invalidos",
            "details", Map.of("email", "El correo no tiene un formato valido"),
            "timestamp", "2026-11-29T17:36:38.753Z");
    private static final Map<String, Object> UNAUTHORIZED = Map.of(
            "error", "Unauthorized",
            "message", "Acceso no autorizado");
    private static final Map<String, Object> FORBIDDEN = Map.of(
            "timestamp", "2026-11-29T17:39:34.386+00:00",
            "status", 403,
            "error", "Forbidden",
            "path", "/api/v1/admin/rewards");
    private static final Map<String, Object> TRIP_NOT_FOUND = Map.of(
            "code", "BAD_REQUEST",
            "message", "Viaje no encontrado",
            "details", Map.of(),
            "timestamp", "2026-11-29T17:39:35.062Z");

    private final Map<String, Map<String, Object>> examples;

    public OpenApiExamplesCustomizer(ObjectMapper objectMapper) {
        this.examples = loadExamples(objectMapper);
    }

    static Map<String, Map<String, Object>> loadExamples(ObjectMapper objectMapper) {
        try (InputStream in = new ClassPathResource(EXAMPLES_FILE).getInputStream()) {
            return objectMapper.readValue(in, new TypeReference<>() {});
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer " + EXAMPLES_FILE, e);
        }
    }

    @Override
    public void customise(OpenAPI openApi) {
        if (openApi.getPaths() == null) {
            return;
        }
        openApi.getPaths().forEach((path, item) -> item.readOperationsMap()
                .forEach((method, operation) -> document(method, path, operation)));
    }

    private void document(PathItem.HttpMethod method, String path, Operation operation) {
        String key = method.name() + " " + path;
        boolean isPublic = PUBLIC_OPERATIONS.contains(key);
        boolean isAdmin = path.startsWith("/api/v1/admin/");
        Map<String, Object> example = examples.getOrDefault(key, Map.of());

        if (isPublic) {
            operation.setSecurity(List.of());
        }
        operation.setDescription(describe(operation, isPublic, isAdmin));

        if (operation.getRequestBody() != null && example.containsKey("request")) {
            Content content = operation.getRequestBody().getContent();
            if (content != null) {
                content.values().forEach(media -> media.setExample(example.get("request")));
            }
        }

        ApiResponses responses = operation.getResponses() != null ? operation.getResponses() : new ApiResponses();
        operation.setResponses(responses);

        if (method == PathItem.HttpMethod.DELETE) {
            responses.remove("200");
            responses.addApiResponse("204", new ApiResponse().description("Eliminado correctamente, sin contenido"));
        } else if (example.containsKey("response")) {
            ApiResponse ok = responses.computeIfAbsent("200", code -> new ApiResponse().description("OK"));
            if (ok.getContent() == null || ok.getContent().isEmpty()) {
                ok.setContent(new Content().addMediaType("application/json", new MediaType()));
            }
            ok.getContent().values().forEach(media -> media.setExample(example.get("response")));
        }

        if (operation.getRequestBody() != null || operation.getParameters() != null) {
            addError(responses, "400", "Datos invalidos (validacion de campos)",
                    path.startsWith("/api/v1/trips/{") ? TRIP_NOT_FOUND : VALIDATION_ERROR);
        }
        if (!isPublic) {
            addError(responses, "401", "Falta el token JWT o es invalido", UNAUTHORIZED);
        }
        if (isAdmin) {
            addError(responses, "403", "El usuario no tiene rol ROLE_ADMIN", FORBIDDEN);
        }
        if (path.contains("{") && !path.startsWith("/api/v1/trips/")) {
            responses.computeIfAbsent("404", code -> new ApiResponse().description("Recurso no encontrado"));
        }
    }

    private static String describe(Operation operation, boolean isPublic, boolean isAdmin) {
        String base = operation.getDescription() != null && !operation.getDescription().isBlank()
                ? operation.getDescription()
                : operation.getSummary();
        String access = isPublic ? "Publico, no requiere token."
                : isAdmin ? "Requiere JWT con rol ROLE_ADMIN (header Authorization: Bearer <token>)."
                : "Requiere JWT (header Authorization: Bearer <token>).";
        return (base == null ? "" : base + "\n\n") + "**Acceso:** " + access;
    }

    private static void addError(ApiResponses responses, String code, String description, Object body) {
        ApiResponse response = responses.computeIfAbsent(code, c -> new ApiResponse().description(description));
        if (response.getContent() == null || response.getContent().isEmpty()) {
            response.setContent(new Content().addMediaType("application/json", new MediaType()));
        }
        response.getContent().values().forEach(media -> {
            if (media.getExample() == null) {
                media.setExample(body);
            }
        });
    }

    Map<String, Map<String, Object>> examples() {
        return examples;
    }
}
