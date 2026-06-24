package com.churchmanager.entity.converter;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Converte um {@code Map<String, Object>} (campo customData do Customer) em
 * uma String JSON e vice-versa, persistido como {@code jsonb} no PostgreSQL.
 *
 * Zero dependências extras: usa Jackson (já incluso via Spring Boot).
 *
 * Em testes com H2 (MODE=PostgreSQL), o tipo jsonb é tratado como TEXT/CLOB
 * automaticamente, mantendo a mesma serialização.
 */
@Slf4j
@Converter
public class JsonbMapConverter implements AttributeConverter<Map<String, Object>, String> {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<Map<String, Object>> TYPE_REF = new TypeReference<>() {};

    @Override
    public String convertToDatabaseColumn(Map<String, Object> attribute) {
        if (attribute == null || attribute.isEmpty()) {
            return "{}";
        }
        try {
            return MAPPER.writeValueAsString(attribute);
        } catch (Exception e) {
            log.error("Erro ao serializar customData para JSON", e);
            return "{}";
        }
    }

    @Override
    public Map<String, Object> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return new HashMap<>();
        }
        try {
            Map<String, Object> result = MAPPER.readValue(dbData, TYPE_REF);
            return result != null ? result : new HashMap<>();
        } catch (Exception e) {
            log.error("Erro ao desserializar customData: {}", dbData, e);
            return new HashMap<>();
        }
    }

    public static Map<String, Object> emptyData() {
        return Collections.emptyMap();
    }
}
