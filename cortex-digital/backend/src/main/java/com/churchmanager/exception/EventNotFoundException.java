package com.churchmanager.exception;

import java.util.UUID;

public class EventNotFoundException extends ResourceNotFoundException {
    public EventNotFoundException(UUID id) {
        super("Evento não encontrado com ID: " + id);
    }
}
