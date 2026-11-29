package com.ecocommute.controllers;

import com.ecocommute.entities.Role;
import com.ecocommute.entities.User;
import com.ecocommute.repositories.UserRepository;
import com.ecocommute.security.JwtTokenUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class GamificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtTokenUtil jwtTokenUtil;

    private String userToken;

    @BeforeEach
    void setUp() {
        User user = new User();
        user.setEmail("gamification_user_" + UUID.randomUUID() + "@ecocommute.org");
        user.setPassword("Password123!");
        user.setFullName("Usuario Gamificacion Test");
        user.setRole(Role.ROLE_USER);
        user.setDistrict("San Borja");
        user.setCurrentPoints(150);
        user.setStreakDays(4);
        user = userRepository.save(user);
        userToken = jwtTokenUtil.generateToken(user);
    }

    @Test
    @DisplayName("HU11: Catálogo de insignias exige autenticación y responde 200 con JWT válido")
    void testGetBadgeCatalog_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/gamification/badges/catalog"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/gamification/badges/catalog")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$", not(empty())));
    }

    @Test
    @DisplayName("HU06/HU10: Endpoints personales de gamificación exigen autenticación (401)")
    void testPrivateEndpoints_requireAuth() throws Exception {
        mockMvc.perform(get("/api/v1/gamification/stats")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/gamification/milestones")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/gamification/badges")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("HU06: Consulta de estadísticas personales retorna saldo y métricas con JWT válido")
    void testGetStats_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/gamification/stats")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentPoints").value(150))
                .andExpect(jsonPath("$.streakDays").value(4))
                .andExpect(jsonPath("$.totalCo2SavedKg").exists())
                .andExpect(jsonPath("$.totalTrips").exists());
    }

    @Test
    @DisplayName("HU10: Progreso de hitos calcula siguiente umbral y porcentaje para 150 puntos")
    void testGetMilestones_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/gamification/milestones")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentPoints").value(150))
                .andExpect(jsonPath("$.nextMilestonePoints").value(300))
                .andExpect(jsonPath("$.progressPercentage").value(50));
    }

    @Test
    @DisplayName("HU11: Consulta de medallas desbloqueadas retorna lista con JWT válido")
    void testGetBadges_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/gamification/badges")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
}
