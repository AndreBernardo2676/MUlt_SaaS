package com.churchmanager.exception;

public class DuplicateMemberException extends BadRequestException {
    public DuplicateMemberException(String field, String value) {
        super(String.format("Já existe um membro com %s: '%s'", field, value));
    }
}
