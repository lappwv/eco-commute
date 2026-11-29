package com.ecocommute.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiDocumentationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private JsonNode apiDocs() throws Exception {
        String body = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body);
    }

    @Test
    @DisplayName("Cada endpoint documentado tiene un ejemplo en openapi/examples.json y viceversa")
    void examplesCoverEveryOperation() throws Exception {
        Set<String> documented = new TreeSet<>();
        apiDocs().get("paths").fields().forEachRemaining(path ->
                path.getValue().fieldNames().forEachRemaining(method ->
                        documented.add(method.toUpperCase() + " " + path.getKey())));

        Set<String> withExamples = new TreeSet<>(OpenApiExamplesCustomizer.loadExamples(objectMapper).keySet());
        assertEquals(documented, withExamples);
    }

    @Test
    @DisplayName("Todos los endpoints tienen descripcion, ejemplo de request (si llevan body) y ejemplo de respuesta")
    void everyOperationHasDescriptionAndExamples() throws Exception {
        List<String> problems = new ArrayList<>();
        apiDocs().get("paths").fields().forEachRemaining(path ->
                path.getValue().fields().forEachRemaining(op -> {
                    String key = op.getKey().toUpperCase() + " " + path.getKey();
                    JsonNode operation = op.getValue();
                    if (!operation.path("description").asText().contains("Acceso:")) {
                        problems.add(key + " sin descripcion de acceso");
                    }
                    if (operation.has("requestBody")
                            && !operation.path("requestBody").path("content").elements().next().has("example")) {
                        problems.add(key + " sin ejemplo de request");
                    }
                    JsonNode responses = operation.path("responses");
                    if (key.startsWith("DELETE")) {
                        if (!responses.has("204")) problems.add(key + " sin respuesta 204");
                    } else if (!responses.path("200").path("content").elements().next().has("example")) {
                        problems.add(key + " sin ejemplo de respuesta 200");
                    }
                }));
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    @Test
    @DisplayName("Los endpoints publicos no exigen token y los de admin documentan el 403")
    void documentsAccessLevels() throws Exception {
        JsonNode paths = apiDocs().get("paths");
        JsonNode login = paths.path("/api/v1/auth/login").path("post");
        assertTrue(login.path("security").isArray() && login.path("security").isEmpty());
        assertTrue(paths.path("/api/v1/admin/rewards").path("get").path("responses").has("403"));
        assertTrue(paths.path("/api/v1/users/me").path("get").path("responses").has("401"));
    }
}
