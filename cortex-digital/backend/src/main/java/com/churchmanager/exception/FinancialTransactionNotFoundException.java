package com.churchmanager.exception;

import java.util.UUID;

public class FinancialTransactionNotFoundException extends ResourceNotFoundException {
    public FinancialTransactionNotFoundException(UUID id) {
        super("Transação financeira", "id", id);
    }
    public FinancialTransactionNotFoundException(String message) {
        super(message);
    }
}
