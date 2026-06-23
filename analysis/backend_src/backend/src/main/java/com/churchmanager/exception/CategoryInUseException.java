package com.churchmanager.exception;

public class CategoryInUseException extends BadRequestException {
    public CategoryInUseException(long transactionCount) {
        super(String.format(
            "Não é possível excluir esta categoria pois existem %d transação(ões) associada(s) a ela. " +
            "Considere desativá-la em vez de excluí-la.", transactionCount));
    }
    public CategoryInUseException(String message) {
        super(message);
    }
}
