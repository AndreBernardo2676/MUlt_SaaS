package com.churchmanager.entity.enums;

import com.fasterxml.jackson.annotation.JsonValue;

public enum MaritalStatus {
    SINGLE("single"), MARRIED("married"), DIVORCED("divorced"), WIDOWED("widowed");
    private final String value;
    MaritalStatus(String value) { this.value = value; }
    @JsonValue public String getValue() { return value; }
}
