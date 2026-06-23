package com.churchmanager.entity.enums;

import com.fasterxml.jackson.annotation.JsonValue;

public enum MemberType {
    VISITOR("visitor"), CONGREGANT("congregant"), MEMBER("member");
    private final String value;
    MemberType(String value) { this.value = value; }
    @JsonValue public String getValue() { return value; }
}
