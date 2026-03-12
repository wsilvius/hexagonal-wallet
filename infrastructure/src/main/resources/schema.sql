-- =============================================================
-- Script de creación de tablas para btg_db
-- Base de datos: PostgreSQL 15+
-- =============================================================

-- Crear la base de datos
CREATE DATABASE btg_db; 

-- Tabla: cliente
CREATE TABLE IF NOT EXISTS cliente (
    id_cliente    BIGSERIAL    PRIMARY KEY,
    nombre        VARCHAR(100) NOT NULL,
    monto_inicial DECIMAL(15,2) NOT NULL DEFAULT 0.00
);

-- Tabla: producto
CREATE TABLE IF NOT EXISTS producto (
    id_producto   BIGSERIAL    PRIMARY KEY,
    nombre        VARCHAR(100) NOT NULL,
    monto_minimo  DECIMAL(15,2) NOT NULL,
    categoria     VARCHAR(50)  NOT NULL
);

-- Tabla: fondo_transaccion
CREATE TABLE IF NOT EXISTS fondo_transaccion (
    id_transaccion    BIGSERIAL    PRIMARY KEY,
    id_cliente        BIGINT       NOT NULL REFERENCES cliente(id_cliente),
    id_producto       BIGINT       NOT NULL REFERENCES producto(id_producto),
    tipo_movimiento   VARCHAR(20)  NOT NULL,   -- APERTURA | CANCELACION
    monto             DECIMAL(15,2) NOT NULL,
    tipo_notificacion VARCHAR(10)  NOT NULL,   -- SMS | EMAIL
    telefono          VARCHAR(20),
    email             VARCHAR(100),
    fecha_creacion    TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- =============================================================
-- Datos de ejemplo
-- =============================================================

-- Clientes
INSERT INTO cliente (nombre, monto_inicial) VALUES
    ('Juan García',   500000.00),
    ('María López',   500000.00),
    ('Carlos Ruiz',   500000.00);

-- Productos
INSERT INTO producto (nombre, monto_minimo, categoria) VALUES
    ('FPV_BTG_PACTUAL_RECAUDADORA',       75000.00,  'FPV'),
    ('FPV_BTG_PACTUAL_ECOPETROL',        125000.00,  'FPV'),
    ('DEUDA PRIVADA',                     50000.00,  'FIC'),
    ('FDO-ACCIONES',                     250000.00,  'FIC'),
    ('FPV_BTG_PACTUAL_DINAMICA',         100000.00,  'FPV');

--select * from cliente;
--select * from producto;
--select * from fondo_transaccion;
