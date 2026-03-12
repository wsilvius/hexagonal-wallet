package com.btg.infrastructure.api.constants;

public final class HttpMessages {

    public static final String SUSCRIBIR_INFO          = "[HTTP] POST /fondos/suscribir - idCliente={}, idProducto={}";
    public static final String SUSCRIBIR_OK            = "[HTTP] POST /fondos/suscribir OK - idTransaccion={}";
    public static final String SUSCRIBIR_ERROR         = "[HTTP] POST /fondos/suscribir ERROR - idCliente={}: {}";

    public static final String CANCELAR_INFO           = "[HTTP] POST /fondos/cancelar - idCliente={}, idProducto={}";
    public static final String CANCELAR_OK             = "[HTTP] POST /fondos/cancelar OK - idTransaccion={}";
    public static final String CANCELAR_ERROR          = "[HTTP] POST /fondos/cancelar ERROR - idCliente={}: {}";

    public static final String CONSULTAR_CLIENTE_INFO  = "[HTTP] GET /fondos/transacciones/cliente/{}";
    public static final String CONSULTAR_PRODUCTO_INFO = "[HTTP] GET /fondos/transacciones/producto/{}";

    private HttpMessages() {}
}
