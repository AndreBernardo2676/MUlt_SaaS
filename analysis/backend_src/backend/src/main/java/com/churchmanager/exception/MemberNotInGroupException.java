package com.churchmanager.exception;

public class MemberNotInGroupException extends BadRequestException {
    public MemberNotInGroupException(String message) {
        super(message);
    }
}
