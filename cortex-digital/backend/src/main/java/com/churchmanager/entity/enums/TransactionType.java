package com.churchmanager.entity.enums;

import com.fasterxml.jackson.annotation.JsonValue;

public enum TransactionType {
    INCOME("income"), EXPENSE("expense");
    private final String value;
    TransactionType(String value) { this.value = value; }
    @JsonValue public String getValue() { return value; }
}
