package com.btg.domain.exception;

public class SaldoInsuficienteException extends RuntimeException {
    public SaldoInsuficienteException(String nombreProducto) {
        super("No tiene saldo disponible para vincularse al fondo " + nombreProducto);
    }
}
