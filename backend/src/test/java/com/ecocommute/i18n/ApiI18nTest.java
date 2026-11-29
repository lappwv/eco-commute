package com.ecocommute.i18n;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ApiI18nTest {

    @Autowired
    private MockMvc mockMvc;

    private static final String BAD_LOGIN = "{\"email\":\"nadie@ecocommute.org\",\"password\":\"Clave1234\"}";

    @Test
    @DisplayName("Sin Accept-Language el API responde en espanol latinoamericano (es_419)")
    void defaultsToLatinAmericanSpanish() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(BAD_LOGIN))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Credenciales invalidas"));
    }

    @Test
    @DisplayName("Con Accept-Language en-US el API responde en ingles")
    void answersInEnglish() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login").header("Accept-Language", "en-US")
                        .contentType(MediaType.APPLICATION_JSON).content(BAD_LOGIN))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid credentials"));
    }

    @Test
    @DisplayName("Los mensajes de validacion por campo tambien se traducen")
    void translatesValidationDetails() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register").header("Accept-Language", "en-US")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"no-es-correo\",\"password\":\"x\",\"fullName\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The request contains invalid fields"))
                .andExpect(jsonPath("$.details.email").value("Email must have a valid format"));
    }

    @Test
    @DisplayName("El 401 sin token respeta el idioma pedido")
    void translatesUnauthorizedEntryPoint() throws Exception {
        mockMvc.perform(get("/api/v1/users/me").header("Accept-Language", "en-US"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Unauthorized access"));
        mockMvc.perform(get("/api/v1/users/me").header("Accept-Language", "es-419"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Acceso no autorizado"));
    }
}
