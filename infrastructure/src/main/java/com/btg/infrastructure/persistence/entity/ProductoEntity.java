package com.btg.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;
import java.math.BigDecimal;

@Table("producto")
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductoEntity {
    @Id
    @Column("id_producto")
    private Long idProducto;

    @Column("nombre")
    private String nombre;

    @Column("monto_minimo")
    private BigDecimal montoMinimo;

    @Column("categoria")
    private String categoria;
}
