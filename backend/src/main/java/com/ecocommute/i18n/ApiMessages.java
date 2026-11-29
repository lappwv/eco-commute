package com.ecocommute.i18n;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Locale;
import java.util.Map;

/**
 * i18n de los mensajes del API (es_419 / en_US). El idioma fuente es el espanol latinoamericano:
 * cada mensaje se escribe en espanol en el codigo y el catalogo i18n/messages_en_US.json lo traduce
 * cuando el cliente envia Accept-Language: en. Si falta una traduccion se responde en espanol.
 */
@Component
public class ApiMessages {

    static final String CATALOG = "i18n/messages_en_US.json";

    private final Map<String, String> english;

    public ApiMessages(ObjectMapper objectMapper) {
        this.english = loadCatalog(objectMapper);
    }

    static Map<String, String> loadCatalog(ObjectMapper objectMapper) {
        try (InputStream in = new ClassPathResource(CATALOG).getInputStream()) {
            return objectMapper.readValue(in, new TypeReference<>() {});
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer " + CATALOG, e);
        }
    }

    /** Traduce segun el idioma de la peticion actual (Accept-Language). */
    public String translate(String spanish) {
        return translate(spanish, LocaleContextHolder.getLocale());
    }

    public String translate(String spanish, Locale locale) {
        if (spanish == null || locale == null || !"en".equals(locale.getLanguage())) {
            return spanish;
        }
        return english.getOrDefault(spanish, spanish);
    }
}
