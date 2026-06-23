package com.churchmanager.entity.enums;

import com.fasterxml.jackson.annotation.JsonValue;

public enum EventStatus {
    SCHEDULED("scheduled"), ONGOING("ongoing"), COMPLETED("completed"), CANCELLED("cancelled");
    private final String value;
    EventStatus(String value) { this.value = value; }
    @JsonValue public String getValue() { return value; }
}
