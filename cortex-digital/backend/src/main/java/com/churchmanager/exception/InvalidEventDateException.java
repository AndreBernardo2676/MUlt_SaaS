package com.churchmanager.exception;

public class InvalidEventDateException extends BadRequestException {
    public InvalidEventDateException(String message) {
        super(message);
    }
}
