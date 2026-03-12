package com.btg.application.usecase.constants;

public final class UseCaseMessages {

    // suscribirFondo
    public static final String SUSCRIBIR_INFO               = "[UseCase] suscribir - idCliente={}, idProducto={}";
    public static final String SUSCRIBIR_SALDO_INSUFICIENTE = "[UseCase] suscribir - saldo insuficiente: idCliente={}, producto={}";
    public static final String SUSCRIBIR_MONTO_INVALIDO     = "[UseCase] suscribir - monto invalido: idCliente={}, monto={}, minimo={}";
    public static final String SUSCRIBIR_CLIENTE_ACTUALIZADO = "[UseCase] suscribir - cliente actualizado: id={}, montoInicial={}";
    public static final String SUSCRIBIR_OK                  = "[UseCase] suscribir OK - idTransaccion={}";
    public static final String SUSCRIBIR_ERROR               = "[UseCase] suscribir ERROR - idCliente={}, idProducto={}: {}";

    // cancelarFondo
    public static final String CANCELAR_INFO                 = "[UseCase] cancelar - idCliente={}, idProducto={}";
    public static final String CANCELAR_CLIENTE_ACTUALIZADO  = "[UseCase] cancelar - cliente actualizado: id={}, montoInicial={}";
    public static final String CANCELAR_OK                   = "[UseCase] cancelar OK - idTransaccion={}";
    public static final String CANCELAR_ERROR                = "[UseCase] cancelar ERROR - idCliente={}, idProducto={}: {}";

    // consultarTransacciones
    public static final String CONSULTAR_CLIENTE_INFO        = "[UseCase] consultarTransacciones - idCliente={}";
    public static final String CONSULTAR_PRODUCTO_INFO       = "[UseCase] consultarTransacciones - idProducto={}";
    public static final String CONSULTAR_OK                  = "[UseCase] consultarTransacciones - encontrado: idTransaccion={}";
    public static final String CONSULTAR_ERROR               = "[UseCase] consultarTransacciones ERROR: {}";

    // mensajes de notificacion
    public static final String NOTIFICACION_APERTURA     = "Se ha suscrito exitosamente al fondo %s. Monto vinculado: $%s";
    public static final String NOTIFICACION_CANCELACION  = "Se ha cancelado su suscripcion al fondo %s. Monto devuelto: $%s";

    // mensajes de excepcion
    public static final String CLIENTE_NO_FOUND             = "No existe cliente con ID: ";
    public static final String PRODUCTO_NO_FOUND            = "No existe producto con ID: ";
    public static final String TRANSACCION_NO_FOUND_CLIENTE  = "No existen transacciones para el cliente con ID: ";
    public static final String TRANSACCION_NO_FOUND_PRODUCTO = "No existen transacciones para el producto con ID: ";
    public static final String CANCELACION_SIN_APERTURA      = "No existe suscripcion activa para cancelar - idCliente=";

    private UseCaseMessages() {}
}
