package com.churchmanager.entity.enums;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Tipos de negócio suportados pela plataforma Cortex Digital.
 * Cada Tenant pertence a exatamente um BusinessType, que determina
 * quais módulos serão exibidos no frontend.
 */
public enum BusinessType {

    /** Clínicas de estética e similares */
    CLINIC("clinic"),

    /** Oficinas mecânicas */
    WORKSHOP("workshop"),

    /** Barbearias */
    BARBERSHOP("barbershop"),

    /** Salões de beleza */
    BEAUTY_SALON("beauty_salon"),

    /** Pet shops */
    PETSHOP("petshop"),

    /** Consultórios médicos/odontológicos */
    MEDICAL_OFFICE("medical_office"),

    /** Pequenos comércios e negócios genéricos (default) */
    COMMERCIAL("commercial");

    private final String value;

    BusinessType(String value) { this.value = value; }

    @JsonValue
    public String getValue() { return value; }

    public static BusinessType fromValue(String value) {
        if (value == null) return COMMERCIAL;
        for (BusinessType bt : values()) {
            if (bt.value.equalsIgnoreCase(value) || bt.name().equalsIgnoreCase(value)) return bt;
        }
        throw new IllegalArgumentException("Unknown businessType: " + value);
    }
}
