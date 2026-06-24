package com.churchmanager.exception;

public class MemberAlreadyInGroupException extends BadRequestException {
    public MemberAlreadyInGroupException(String message) {
        super(message);
    }
}
