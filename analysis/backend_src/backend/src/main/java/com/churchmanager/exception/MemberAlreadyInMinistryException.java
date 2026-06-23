package com.churchmanager.exception;

public class MemberAlreadyInMinistryException extends BadRequestException {
    public MemberAlreadyInMinistryException(String message) {
        super(message);
    }
}
