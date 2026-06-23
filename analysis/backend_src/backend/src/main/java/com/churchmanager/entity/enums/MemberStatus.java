package com.churchmanager.entity.enums;

import com.fasterxml.jackson.annotation.JsonValue;

public enum MemberStatus {
    ACTIVE("active"), INACTIVE("inactive");
    private final String value;
    MemberStatus(String value) { this.value = value; }
    @JsonValue public String getValue() { return value; }
}
