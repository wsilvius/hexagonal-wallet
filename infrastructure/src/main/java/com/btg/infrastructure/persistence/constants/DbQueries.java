package com.btg.infrastructure.persistence.constants;

public final class DbQueries {

    public static final String FONDO_FIND_LAST_APERTURA =
            "SELECT * FROM fondo_transaccion" +
            " WHERE id_cliente = :idCliente" +
            " AND id_producto = :idProducto" +
            " AND tipo_movimiento = 'APERTURA'" +
            " ORDER BY fecha_creacion DESC" +
            " LIMIT 1";

    private DbQueries() {}
}
