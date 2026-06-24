package com.churchmanager.exception;

import java.util.UUID;

public class MemberNotFoundException extends ResourceNotFoundException {
    public MemberNotFoundException(UUID id) {
        super("Membro", "id", id);
    }
    public MemberNotFoundException(String message) {
        super(message);
    }
}
