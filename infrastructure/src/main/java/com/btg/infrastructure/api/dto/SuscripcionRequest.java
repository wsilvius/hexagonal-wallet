package com.btg.infrastructure.api.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class SuscripcionRequest {
    private Long idCliente;
    private Long idProducto;
    private BigDecimal monto;
    private String tipoNotificacion;
    private String telefono;
    private String email;
}
