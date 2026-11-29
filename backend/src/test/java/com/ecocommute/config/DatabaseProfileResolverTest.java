package com.ecocommute.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DatabaseProfileResolverTest {

    private final DatabaseProfileResolver resolver = new DatabaseProfileResolver();

    private StandardEnvironment environmentWith(Map<String, Object> values) {
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
        environment.getPropertySources().addFirst(new MapPropertySource("test", values));
        return environment;
    }

    @Test
    @DisplayName("Con DB_HOST (Render) se activa el perfil prod")
    void activatesProdWhenDbHostPresent() {
        StandardEnvironment env = environmentWith(Map.of("DB_HOST", "dpg-example.oregon-postgres.render.com"));
        resolver.postProcessEnvironment(env, new SpringApplication());
        assertEquals("prod", env.getProperty("spring.profiles.active"));
    }

    @Test
    @DisplayName("Con SPRING_DATASOURCE_URL se activa el perfil prod")
    void activatesProdWhenDatasourceUrlPresent() {
        StandardEnvironment env = environmentWith(Map.of("SPRING_DATASOURCE_URL", "jdbc:postgresql://db:5432/eco_commute"));
        resolver.postProcessEnvironment(env, new SpringApplication());
        assertEquals("prod", env.getProperty("spring.profiles.active"));
    }

    @Test
    @DisplayName("Sin base configurada se mantiene el perfil local por defecto")
    void keepsDefaultProfileWithoutDatabase() {
        StandardEnvironment env = environmentWith(Map.of());
        resolver.postProcessEnvironment(env, new SpringApplication());
        assertNull(env.getProperty("spring.profiles.active"));
    }

    @Test
    @DisplayName("Un perfil definido explicitamente no se sobrescribe")
    void respectsExplicitProfile() {
        StandardEnvironment env = environmentWith(Map.of("spring.profiles.active", "local", "DB_HOST", "db"));
        resolver.postProcessEnvironment(env, new SpringApplication());
        assertEquals("local", env.getProperty("spring.profiles.active"));
    }
}
