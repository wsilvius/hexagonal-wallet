package com.btg.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Table("fondo_transaccion")
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FondoTransaccionEntity {
    @Id
    @Column("id_transaccion")
    private Long idTransaccion;

    @Column("id_cliente")
    private Long idCliente;

    @Column("id_producto")
    private Long idProducto;

    @Column("tipo_movimiento")
    private String tipoMovimiento;

    @Column("monto")
    private BigDecimal monto;

    @Column("tipo_notificacion")
    private String tipoNotificacion;

    @Column("telefono")
    private String telefono;

    @Column("email")
    private String email;

    @Column("fecha_creacion")
    private LocalDateTime fechaCreacion;
}
