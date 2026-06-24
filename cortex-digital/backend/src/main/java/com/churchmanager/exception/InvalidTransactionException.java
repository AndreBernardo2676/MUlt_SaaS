package com.churchmanager.exception;

public class InvalidTransactionException extends BadRequestException {
    public InvalidTransactionException(String message) {
        super(message);
    }
}
