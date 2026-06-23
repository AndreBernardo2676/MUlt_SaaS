package com.churchmanager.exception;

import java.util.UUID;

public class SmallGroupNotFoundException extends ResourceNotFoundException {
    public SmallGroupNotFoundException(UUID id) {
        super("Grupo pequeno (célula) não encontrado com ID: " + id);
    }
}
