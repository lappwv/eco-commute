package com.ecocommute.i18n;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.util.List;
import java.util.Locale;

/** Idiomas soportados por el API: es_419 (por defecto) y en_US, elegidos con el header Accept-Language. */
@Configuration
public class LocaleConfig {

    public static final Locale ES_419 = Locale.forLanguageTag("es-419");
    public static final Locale EN_US = Locale.US;

    @Bean
    public LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver resolver = new AcceptHeaderLocaleResolver();
        resolver.setSupportedLocales(List.of(ES_419, EN_US));
        resolver.setDefaultLocale(ES_419);
        return resolver;
    }
}
