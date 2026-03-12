package com.btg.infrastructure.api.dto;

import lombok.Data;

@Data
public class CancelacionRequest {
    private Long idCliente;
    private Long idProducto;
}
