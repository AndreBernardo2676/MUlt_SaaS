package com.churchmanager.entity.enums;

import com.fasterxml.jackson.annotation.JsonValue;

public enum ScheduleStatus {
    SCHEDULED("scheduled"), CONFIRMED("confirmed"), ABSENT("absent"), REPLACED("replaced");
    private final String value;
    ScheduleStatus(String value) { this.value = value; }
    @JsonValue public String getValue() { return value; }
}
