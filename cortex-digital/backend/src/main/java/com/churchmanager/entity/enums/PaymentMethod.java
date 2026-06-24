package com.churchmanager.entity.enums;

import com.fasterxml.jackson.annotation.JsonValue;

public enum PaymentMethod {
    CASH("cash"),
    DEBIT("debit"),
    CREDIT("credit"),
    PIX("pix"),
    TRANSFER("transfer"),
    CHECK("check");

    private final String value;
    PaymentMethod(String value) { this.value = value; }
    @JsonValue public String getValue() { return value; }
}
