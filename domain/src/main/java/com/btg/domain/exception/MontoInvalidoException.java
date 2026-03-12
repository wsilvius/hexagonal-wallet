package com.btg.domain.exception;

import java.math.BigDecimal;

public class MontoInvalidoException extends RuntimeException {
    public MontoInvalidoException(BigDecimal monto, BigDecimal montoMinimo, String nombreProducto) {
        super("El monto " + monto + " es inferior al monto minimo " + montoMinimo + " del fondo " + nombreProducto);
    }
}
