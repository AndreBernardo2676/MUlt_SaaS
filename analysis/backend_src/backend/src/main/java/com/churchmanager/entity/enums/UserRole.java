package com.churchmanager.entity.enums;

import com.fasterxml.jackson.annotation.JsonValue;

public enum UserRole {
    ADMIN("admin"),
    PASTOR("pastor"),
    TREASURER("treasurer"),
    SECRETARY("secretary"),
    LEADER("leader"),
    RECEPTION("reception"),
    VIEWER("viewer");

    private final String value;

    UserRole(String value) { this.value = value; }

    @JsonValue
    public String getValue() { return value; }

    public static UserRole fromValue(String value) {
        for (UserRole role : values()) {
            if (role.value.equalsIgnoreCase(value)) return role;
        }
        throw new IllegalArgumentException("Unknown role: " + value);
    }
}
