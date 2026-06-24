package com.churchmanager.entity.enums;

import com.fasterxml.jackson.annotation.JsonValue;

public enum EventType {
    WORSHIP("worship"),
    CONFERENCE("conference"),
    SEMINAR("seminar"),
    MEETING("meeting"),
    REHEARSAL("rehearsal"),
    EVENT("event"),
    OTHER("other");

    private final String value;
    EventType(String value) { this.value = value; }
    @JsonValue public String getValue() { return value; }
}
