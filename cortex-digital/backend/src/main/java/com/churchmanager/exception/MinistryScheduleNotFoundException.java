package com.churchmanager.exception;

import java.util.UUID;

public class MinistryScheduleNotFoundException extends ResourceNotFoundException {
    public MinistryScheduleNotFoundException(UUID id) {
        super("Escala de serviço não encontrada com ID: " + id);
    }
}
