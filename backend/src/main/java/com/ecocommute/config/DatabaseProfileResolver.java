package com.ecocommute.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.util.StringUtils;

import java.util.Map;

/**
 * Activa el perfil "prod" (PostgreSQL) cuando el entorno trae una base de datos configurada
 * (DB_HOST o SPRING_DATASOURCE_URL, como hace Render) y nadie definio SPRING_PROFILES_ACTIVE.
 * Sin base configurada se mantiene el perfil por defecto "local" (H2 en memoria).
 * Corre antes de que Spring lea application.yml para que el perfil elegido se aplique completo.
 */
public class DatabaseProfileResolver implements EnvironmentPostProcessor, Ordered {

    static final String PROD_PROFILE = "prod";
    static final String PROPERTY_SOURCE_NAME = "ecocommuteDatabaseProfile";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (StringUtils.hasText(environment.getProperty("spring.profiles.active"))) {
            return;
        }
        if (hasDatabaseConfigured(environment)) {
            environment.getPropertySources().addFirst(
                    new MapPropertySource(PROPERTY_SOURCE_NAME, Map.of("spring.profiles.active", PROD_PROFILE)));
        }
    }

    static boolean hasDatabaseConfigured(ConfigurableEnvironment environment) {
        return StringUtils.hasText(environment.getProperty("DB_HOST"))
                || StringUtils.hasText(environment.getProperty("SPRING_DATASOURCE_URL"));
    }

    @Override
    public int getOrder() {
        // Antes de ConfigDataEnvironmentPostProcessor (HIGHEST_PRECEDENCE + 10)
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
