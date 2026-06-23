package com.churchmanager.exception;

import java.util.UUID;

public class MinistryDepartmentNotFoundException extends ResourceNotFoundException {
    public MinistryDepartmentNotFoundException(UUID id) {
        super("Departamento ministerial não encontrado com ID: " + id);
    }
}
