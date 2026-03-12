package com.btg.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import java.math.BigDecimal;

@Getter
@AllArgsConstructor
@Builder(toBuilder = true)
public class Cliente {
    private final Long idCliente;
    private final String nombre;
    private final BigDecimal montoInicial;

    public Cliente descontarMonto(BigDecimal monto) {
        return this.toBuilder()
                .montoInicial(this.montoInicial.subtract(monto))
                .build();
    }

    public Cliente sumarMonto(BigDecimal monto) {
        return this.toBuilder()
                .montoInicial(this.montoInicial.add(monto))
                .build();
    }
}
