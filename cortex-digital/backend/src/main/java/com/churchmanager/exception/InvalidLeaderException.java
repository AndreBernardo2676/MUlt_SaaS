package com.churchmanager.exception;

public class InvalidLeaderException extends BadRequestException {
    public InvalidLeaderException(String message) {
        super(message);
    }
}
