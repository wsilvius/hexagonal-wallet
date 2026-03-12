package com.btg.infrastructure.persistence.constants;

public final class DbMessages {

    public static final String CLIENTE_FIND_INFO    = "[DB] cliente.findById - id={}";
    public static final String CLIENTE_FIND_OK      = "[DB] cliente.findById OK - id={}, nombre={}";
    public static final String CLIENTE_FIND_EMPTY   = "[DB] cliente.findById - NO encontrado: id={}";
    public static final String CLIENTE_SAVE_INFO    = "[DB] cliente.save - id={}, montoInicial={}";
    public static final String CLIENTE_SAVE_OK      = "[DB] cliente.save OK - id={}";

    public static final String PRODUCTO_FIND_INFO   = "[DB] producto.findById - id={}";
    public static final String PRODUCTO_FIND_OK     = "[DB] producto.findById OK - id={}, nombre={}";
    public static final String PRODUCTO_FIND_EMPTY  = "[DB] producto.findById - NO encontrado: id={}";

    public static final String FONDO_SAVE_INFO          = "[DB] fondoTransaccion.save - idCliente={}, idProducto={}";
    public static final String FONDO_SAVE_OK            = "[DB] fondoTransaccion.save OK - idTransaccion={}";
    public static final String FONDO_FIND_CLIENTE_INFO  = "[DB] fondoTransaccion.findByIdCliente - idCliente={}";
    public static final String FONDO_FIND_PRODUCTO_INFO = "[DB] fondoTransaccion.findByIdProducto - idProducto={}";
    public static final String FONDO_FIND_LAST_APERTURA = "[DB] fondoTransaccion.findLastApertura - idCliente={}, idProducto={}";

    private DbMessages() {}
}
