package com.churchmanager.exception;

public class InvalidScheduleDateException extends BadRequestException {
    public InvalidScheduleDateException(String message) {
        super(message);
    }
}
