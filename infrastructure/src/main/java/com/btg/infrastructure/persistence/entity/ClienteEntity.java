package com.btg.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;
import java.math.BigDecimal;

@Table("cliente")
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ClienteEntity {
    @Id
    @Column("id_cliente")
    private Long idCliente;

    @Column("nombre")
    private String nombre;

    @Column("monto_inicial")
    private BigDecimal montoInicial;
}
