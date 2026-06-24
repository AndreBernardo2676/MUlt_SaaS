package com.churchmanager.exception;

public class InvalidMemberStatusException extends BadRequestException {
    public InvalidMemberStatusException(String status) {
        super(String.format("Status de membro inválido: '%s'. Valores permitidos: ACTIVE, INACTIVE", status));
    }
    public InvalidMemberStatusException(String currentStatus, String newStatus) {
        super(String.format("Não é possível alterar o status de '%s' para '%s'", currentStatus, newStatus));
    }
}
