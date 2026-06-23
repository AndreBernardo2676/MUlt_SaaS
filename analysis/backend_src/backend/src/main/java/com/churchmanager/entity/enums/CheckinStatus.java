package com.churchmanager.entity.enums;

import com.fasterxml.jackson.annotation.JsonValue;

public enum CheckinStatus {
    CHECKED_IN("checked_in"), CHECKED_OUT("checked_out");
    private final String value;
    CheckinStatus(String value) { this.value = value; }
    @JsonValue public String getValue() { return value; }
}
