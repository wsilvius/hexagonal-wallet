package com.btg.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import java.math.BigDecimal;

@Getter
@AllArgsConstructor
@Builder
public class Producto {
    private final Long idProducto;
    private final String nombre;
    private final BigDecimal montoMinimo;
    private final String categoria;
}
