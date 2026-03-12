package com.btg.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
@Builder
public class FondoTransaccion {
    private final Long idTransaccion;
    private final Long idCliente;
    private final Long idProducto;
    private final String tipoMovimiento;
    private final BigDecimal monto;
    private final String tipoNotificacion;
    private final String telefono;
    private final String email;
    private final LocalDateTime fechaCreacion;
}
