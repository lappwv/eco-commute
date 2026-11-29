package com.ecocommute.controllers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class RouteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("HU03: Planificación de ruta válida entre Miraflores y San Isidro retorna opciones y CO2")
    void testPlanRoutes_validRequest() throws Exception {
        String body = """
                {
                  "origin": { "latitude": -12.1215, "longitude": -77.0298 },
                  "destination": { "latitude": -12.0965, "longitude": -77.0285 },
                  "selectedProfile": "BICYCLE",
                  "enableAiOptimization": true
                }
                """;

        mockMvc.perform(post("/api/v1/routes/plan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.baselineCarRoute").exists())
                .andExpect(jsonPath("$.standardProfileRoute").exists())
                .andExpect(jsonPath("$.aiGreenCorridorRoute").exists())
                .andExpect(jsonPath("$.recommendedRouteId", not(emptyString())));
    }

    @Test
    @DisplayName("HU03: Solicitud sin destino o con perfil inválido retorna 400 Bad Request")
    void testPlanRoutes_invalidPayloadReturnsBadRequest() throws Exception {
        String invalidBody = """
                {
                  "origin": { "latitude": -12.1215, "longitude": -77.0298 },
                  "selectedProfile": "HELICOPTER"
                }
                """;

        mockMvc.perform(post("/api/v1/routes/plan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest());
    }
}
