package com.churchmanager.exception;

import java.util.UUID;

public class FinancialCategoryNotFoundException extends ResourceNotFoundException {
    public FinancialCategoryNotFoundException(UUID id) {
        super("Categoria financeira", "id", id);
    }
    public FinancialCategoryNotFoundException(String message) {
        super(message);
    }
}
