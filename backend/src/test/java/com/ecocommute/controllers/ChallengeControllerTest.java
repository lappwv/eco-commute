package com.ecocommute.controllers;

import com.ecocommute.entities.Challenge;
import com.ecocommute.entities.Role;
import com.ecocommute.entities.User;
import com.ecocommute.repositories.ChallengeRepository;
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

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ChallengeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ChallengeRepository challengeRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtTokenUtil jwtTokenUtil;

    private String userToken;

    @BeforeEach
    void setUp() {
        User user = new User();
        user.setEmail("challenge_user_" + UUID.randomUUID() + "@ecocommute.org");
        user.setPassword("Password123!");
        user.setFullName("Usuario Retos Test");
        user.setRole(Role.ROLE_USER);
        user.setDistrict("Miraflores");
        user = userRepository.save(user);
        userToken = jwtTokenUtil.generateToken(user);
    }

    @Test
    @DisplayName("HU13: Consulta de retos sin token retorna 401 Unauthorized")
    void testGetActiveChallenges_requiresAuth() throws Exception {
        mockMvc.perform(get("/api/v1/challenges")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("HU13: Listado de retos comunitarios activos con JWT válido")
    void testGetActiveChallenges() throws Exception {
        Challenge saved = challengeRepository.save(new Challenge(
                "Reto Ciclovía Arequipa",
                "Acumular 50 km en bicicleta durante la semana",
                50,
                "km",
                LocalDate.now().minusDays(2),
                LocalDate.now().plusDays(5)
        ));

        mockMvc.perform(get("/api/v1/challenges")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[*].id", hasItem(saved.getId().intValue())))
                .andExpect(jsonPath("$[*].active", everyItem(is(true))));
    }

    @Test
    @DisplayName("HU13: Detalle de un reto existente por ID retorna 200 OK")
    void testGetChallengeById_found() throws Exception {
        Challenge saved = challengeRepository.save(new Challenge(
                "Reto Lima Sin Auto",
                "Evitar 25 kg de CO2 en el distrito",
                25,
                "kg_co2",
                LocalDate.now().minusDays(1),
                LocalDate.now().plusDays(10)
        ));

        mockMvc.perform(get("/api/v1/challenges/{id}", saved.getId())
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(saved.getId()))
                .andExpect(jsonPath("$.title").value("Reto Lima Sin Auto"))
                .andExpect(jsonPath("$.goalValue").value(25));
    }

    @Test
    @DisplayName("HU13: Consulta de reto inexistente retorna 404 Not Found")
    void testGetChallengeById_notFound() throws Exception {
        mockMvc.perform(get("/api/v1/challenges/{id}", 999999L)
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }
}
