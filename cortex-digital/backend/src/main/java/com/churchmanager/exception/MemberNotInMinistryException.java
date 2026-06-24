package com.churchmanager.exception;

public class MemberNotInMinistryException extends BadRequestException {
    public MemberNotInMinistryException(String message) {
        super(message);
    }
}
