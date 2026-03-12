# BTG Fondos – Documentación del Proyecto

## Tabla de contenido

**Guía de uso**
1. [Descripción general](#1-descripción-general)
2. [Datos de ejemplo disponibles](#2-datos-de-ejemplo-disponibles)
3. [Autenticación JWT](#3-autenticación-jwt)
4. [Endpoints de la API](#4-endpoints-de-la-api)
   - 4.1 [POST /api/fondos/suscribir](#41-post-apifondossuscribir)
   - 4.2 [POST /api/fondos/cancelar](#42-post-apifondoscancelar)
   - 4.3 [GET /api/fondos/transacciones/cliente/{idCliente}](#43-get-apifondostransaccionesclienteidcliente)
   - 4.4 [GET /api/fondos/transacciones/producto/{idProducto}](#44-get-apifondostransaccionesproductoidproducto)
   - 4.5 [GET /health](#45-get-health)
5. [Esquema de respuestas de error](#5-esquema-de-respuestas-de-error)
6. [Casos de uso y reglas de negocio](#6-casos-de-uso-y-reglas-de-negocio)
7. [Interacción con la base de datos](#7-interacción-con-la-base-de-datos)

**Documentación técnica**

8. [Arquitectura hexagonal](#8-arquitectura-hexagonal)
9. [Programación reactiva con Project Reactor](#9-programación-reactiva-con-project-reactor)
10. [Módulos y estructura de paquetes](#10-módulos-y-estructura-de-paquetes)
11. [Modelos de dominio](#11-modelos-de-dominio)
12. [Puertos (interfaces del dominio)](#12-puertos-interfaces-del-dominio)
13. [Adaptadores de persistencia](#13-adaptadores-de-persistencia)
14. [Seguridad y JWT](#14-seguridad-y-jwt)
15. [Control de excepciones](#15-control-de-excepciones)
16. [Servicio de notificaciones](#16-servicio-de-notificaciones)
17. [Inyección de dependencias](#17-inyección-de-dependencias)
18. [Configuración YAML](#18-configuración-yaml)
19. [Dependencias del proyecto](#19-dependencias-del-proyecto)
20. [Cómo ejecutar localmente](#20-cómo-ejecutar-localmente)

---

# Guía de uso

## 1. Descripción general

**BTG Fondos** es un backend para la gestión de fondos de inversión de BTG Pactual. Permite a los clientes:

- **Suscribirse** a un fondo de inversión vinculando un monto de su saldo.
- **Cancelar** la suscripción a un fondo, recuperando el monto vinculado.
- **Consultar** el historial de transacciones por cliente o por producto (uso administrativo).

La aplicación está construida con **Spring Boot 3.2.3 + Java 17** usando un modelo **completamente reactivo** (Spring WebFlux + R2DBC). Toda la comunicación es asíncrona y no bloqueante.

### URL base local

```
http://localhost:8080
```

---

## 2. Datos de ejemplo disponibles

La base de datos se inicializa con los siguientes registros de prueba.

### Clientes

| `idCliente` | `nombre` | `montoInicial` |
|---|---|---|
| 1 | Juan García | 500,000.00 |
| 2 | María López | 500,000.00 |
| 3 | Carlos Ruiz | 500,000.00 |

### Productos (Fondos de Inversión)

| `idProducto` | `nombre` | `montoMinimo` | `categoria` |
|---|---|---|---|
| 1 | FPV_BTG_PACTUAL_RECAUDADORA | 75,000.00 | FPV |
| 2 | FPV_BTG_PACTUAL_ECOPETROL | 125,000.00 | FPV |
| 3 | DEUDA PRIVADA | 50,000.00 | FIC |
| 4 | FDO-ACCIONES | 250,000.00 | FIC |
| 5 | FPV_BTG_PACTUAL_DINAMICA | 100,000.00 | FPV |

---

## 3. Autenticación JWT

Todos los endpoints de `/api/fondos/**` requieren un **Bearer Token JWT** en el encabezado `Authorization`.

```
Authorization: Bearer <token>
```

### Estructura del token JWT

El token debe estar firmado con el mismo secreto configurado en `jwt.secret` y contener el siguiente claim personalizado:

| Claim | Tipo | Valores posibles | Descripción |
|---|---|---|---|
| `perfil` | `String` | `"CLIENTE"` o `"ADMIN"` | Define el rol del usuario |

El algoritmo de firma es **HMAC-SHA256** (`HS256`).

### Roles y permisos

| Endpoint | `CLIENTE` | `ADMIN` |
|---|---|---|
| `POST /api/fondos/suscribir` | ✅ | ✅ |
| `POST /api/fondos/cancelar` | ✅ | ✅ |
| `GET /api/fondos/transacciones/cliente/{id}` | ❌ | ✅ |
| `GET /api/fondos/transacciones/producto/{id}` | ❌ | ✅ |
| `GET /health` | ✅ (sin token) | ✅ (sin token) |

### Respuestas de seguridad

| Situación | Código HTTP |
|---|---|
| Token ausente o sin formato `Bearer ` | `401 Unauthorized` |
| Token con firma inválida o expirado | `401 Unauthorized` |
| Token válido pero sin permisos para el endpoint | `403 Forbidden` |

### Generar un token de prueba (fragmento Java)

```java
// Requiere la librería io.jsonwebtoken:jjwt-api:0.12.6
String token = Jwts.builder()
    .claim("perfil", "ADMIN")           // o "CLIENTE"
    .signWith(Keys.hmacShaKeyFor(
        "btg-secret-key-2026-secret-at-least-256-bits-long"
            .getBytes(StandardCharsets.UTF_8)
    ))
    .compact();
```

---

## 4. Endpoints de la API

### 4.1 `POST /api/fondos/suscribir`

Suscribe a un cliente a un fondo de inversión. Descuenta el monto del saldo del cliente, registra la transacción de tipo `APERTURA` y envía una notificación.

**Roles requeridos:** `CLIENTE`, `ADMIN`

**Código de respuesta exitosa:** `201 Created`

#### Request body

```json
{
  "idCliente": 1,
  "idProducto": 3,
  "monto": 75000.00,
  "tipoNotificacion": "EMAIL",
  "telefono": null,
  "email": "juan.garcia@email.com"
}
```

| Campo | Tipo | Requerido | Descripción |
|---|---|---|---|
| `idCliente` | `Long` | ✅ | ID del cliente (ver tabla de datos de ejemplo) |
| `idProducto` | `Long` | ✅ | ID del producto/fondo |
| `monto` | `BigDecimal` | ✅ | Monto a vincular. Debe ser ≥ `montoMinimo` del producto |
| `tipoNotificacion` | `String` | ✅ | `"EMAIL"` o `"SMS"` |
| `telefono` | `String` | Condicional | Requerido si `tipoNotificacion = "SMS"` |
| `email` | `String` | Condicional | Requerido si `tipoNotificacion = "EMAIL"` |

#### Response body (éxito — 201)

Devuelve el objeto `FondoTransaccion` creado:

```json
{
  "idTransaccion": 1,
  "idCliente": 1,
  "idProducto": 3,
  "tipoMovimiento": "APERTURA",
  "monto": 75000.00,
  "tipoNotificacion": "EMAIL",
  "telefono": null,
  "email": "juan.garcia@email.com",
  "fechaCreacion": "2026-03-11T15:30:00"
}
```

#### Ejemplos de error

**Monto inferior al mínimo del fondo (HTTP 400):**
```json
{
  "timestamp": "2026-03-11T15:30:00.000-05:00",
  "path": "/api/fondos/suscribir",
  "status": 400,
  "error": "El monto 40000 es inferior al monto minimo 50000.00 del fondo DEUDA PRIVADA",
  "technical": "com.btg.domain.exception.MontoInvalidoException: ..."
}
```

**Saldo insuficiente (HTTP 422):**
```json
{
  "timestamp": "2026-03-11T15:30:00.000-05:00",
  "path": "/api/fondos/suscribir",
  "status": 422,
  "error": "No tiene saldo disponible para vincularse al fondo FDO-ACCIONES",
  "technical": "com.btg.domain.exception.SaldoInsuficienteException: ..."
}
```

**Cliente o producto no encontrado (HTTP 404):**
```json
{
  "timestamp": "2026-03-11T15:30:00.000-05:00",
  "path": "/api/fondos/suscribir",
  "status": 404,
  "error": "No existe cliente con ID: 99",
  "technical": "com.btg.domain.exception.BusinessNotFoundException: ..."
}
```

---

### 4.2 `POST /api/fondos/cancelar`

Cancela la suscripción activa más reciente (`APERTURA`) de un cliente a un fondo. Devuelve el monto original al saldo del cliente, registra la transacción de tipo `CANCELACION` y envía una notificación usando el mismo medio configurado en la apertura.

**Roles requeridos:** `CLIENTE`, `ADMIN`

**Código de respuesta exitosa:** `200 OK`

#### Request body

```json
{
  "idCliente": 1,
  "idProducto": 3
}
```

| Campo | Tipo | Requerido | Descripción |
|---|---|---|---|
| `idCliente` | `Long` | ✅ | ID del cliente |
| `idProducto` | `Long` | ✅ | ID del producto/fondo a cancelar |

#### Response body (éxito — 200)

```json
{
  "idTransaccion": 2,
  "idCliente": 1,
  "idProducto": 3,
  "tipoMovimiento": "CANCELACION",
  "monto": 75000.00,
  "tipoNotificacion": "EMAIL",
  "telefono": null,
  "email": "juan.garcia@email.com",
  "fechaCreacion": "2026-03-11T16:00:00"
}
```

> **Nota:** El `monto`, `tipoNotificacion`, `telefono` y `email` de la cancelación se copian automáticamente de la transacción de apertura original.

#### Ejemplos de error

**Sin suscripción activa para cancelar (HTTP 404):**
```json
{
  "timestamp": "2026-03-11T16:00:00.000-05:00",
  "path": "/api/fondos/cancelar",
  "status": 404,
  "error": "No existe suscripcion activa para cancelar - idCliente=1, idProducto=3",
  "technical": "com.btg.domain.exception.BusinessNotFoundException: ..."
}
```

---

### 4.3 `GET /api/fondos/transacciones/cliente/{idCliente}`

Devuelve todas las transacciones (aperturas y cancelaciones) asociadas a un cliente.

**Roles requeridos:** `ADMIN`

**Código de respuesta exitosa:** `200 OK`

#### Request

```
GET /api/fondos/transacciones/cliente/1
Authorization: Bearer <token_admin>
```

#### Response body (éxito — 200)

Array de transacciones:

```json
[
  {
    "idTransaccion": 1,
    "idCliente": 1,
    "idProducto": 3,
    "tipoMovimiento": "APERTURA",
    "monto": 75000.00,
    "tipoNotificacion": "EMAIL",
    "telefono": null,
    "email": "juan.garcia@email.com",
    "fechaCreacion": "2026-03-11T15:30:00"
  },
  {
    "idTransaccion": 2,
    "idCliente": 1,
    "idProducto": 3,
    "tipoMovimiento": "CANCELACION",
    "monto": 75000.00,
    "tipoNotificacion": "EMAIL",
    "telefono": null,
    "email": "juan.garcia@email.com",
    "fechaCreacion": "2026-03-11T16:00:00"
  }
]
```

#### Error — sin transacciones (HTTP 404)

```json
{
  "status": 404,
  "error": "No existen transacciones para el cliente con ID: 99"
}
```

---

### 4.4 `GET /api/fondos/transacciones/producto/{idProducto}`

Devuelve todas las transacciones asociadas a un producto/fondo.

**Roles requeridos:** `ADMIN`

**Código de respuesta exitosa:** `200 OK`

#### Request

```
GET /api/fondos/transacciones/producto/1
Authorization: Bearer <token_admin>
```

#### Response body (éxito — 200)

Idéntica estructura al endpoint anterior, pero filtrada por producto.

#### Error — sin transacciones (HTTP 404)

```json
{
  "status": 404,
  "error": "No existen transacciones para el producto con ID: 99"
}
```

---

### 4.5 `GET /health`

Endpoint de verificación del estado del servicio. No requiere autenticación.

```
GET /health
```

**Response (200 OK):**
```
BTG funcionando!
```

---

## 5. Esquema de respuestas de error

Todos los errores de negocio siguen el mismo formato `ErrorResponse`:

| Campo | Tipo | Descripción |
|---|---|---|
| `timestamp` | `String (ISO 8601)` | Momento exacto del error. Ej: `"2026-03-11T15:30:00.000-05:00"` |
| `path` | `String` | Ruta del endpoint que produjo el error |
| `status` | `int` | Código HTTP numérico |
| `error` | `String` | Mensaje legible para el usuario/consumidor |
| `technical` | `String` | Nombre completo de la excepción (útil para debugging) |

### Tabla de códigos de error por escenario

| Escenario | HTTP | Excepción |
|---|---|---|
| Cliente o producto no encontrado | `404` | `BusinessNotFoundException` |
| No hay suscripción activa para cancelar | `404` | `BusinessNotFoundException` |
| No hay transacciones para ese cliente/producto | `404` | `BusinessNotFoundException` |
| Monto enviado < monto mínimo del fondo | `400` | `MontoInvalidoException` |
| Saldo del cliente insuficiente | `422` | `SaldoInsuficienteException` |
| Token JWT ausente | `401` | — |
| Token JWT inválido o expirado | `401` | — |
| Rol sin permisos para el endpoint | `403` | — |

---

## 6. Casos de uso y reglas de negocio

### UC-01: Suscribir a un fondo (`SuscribirFondoUseCase`)

**Flujo completo:**

```
1. [Paralelo] Buscar cliente por idCliente
               Buscar producto por idProducto
       ↓
2. Validar: monto >= producto.montoMinimo
       ↓ (falla) → MontoInvalidoException (400)
3. Validar: cliente.montoInicial >= monto
       ↓ (falla) → SaldoInsuficienteException (422)
4. Descontar monto del saldo del cliente
       → cliente.montoInicial = montoInicial - monto
5. Guardar cliente actualizado en BD
6. Crear y guardar FondoTransaccion (tipo: APERTURA)
7. Enviar notificación (SMS o EMAIL)
8. Retornar la transacción creada
```

**Reglas de negocio:**

| # | Regla |
|---|---|
| RN-01 | El monto a vincular debe ser **mayor o igual** al `montoMinimo` del producto. |
| RN-02 | El cliente debe tener **saldo suficiente** (`montoInicial >= monto`). |
| RN-03 | El cliente y el producto deben **existir** en la base de datos. |
| RN-04 | El saldo del cliente se **descuenta inmediatamente** al suscribirse. |
| RN-05 | Se envía una notificación al canal configurado: `"Se ha suscrito exitosamente al fondo {nombre}. Monto vinculado: ${monto}"` |

---

### UC-02: Cancelar una suscripción (`CancelarFondoUseCase`)

**Flujo completo:**

```
1. [Paralelo] Buscar cliente por idCliente
               Buscar producto por idProducto
               Buscar última transacción APERTURA activa (cliente + producto)
       ↓ (no existe apertura) → BusinessNotFoundException (404)
2. Sumar el monto original de la apertura al saldo del cliente
       → cliente.montoInicial = montoInicial + apertura.monto
3. Guardar cliente actualizado en BD
4. Crear y guardar FondoTransaccion (tipo: CANCELACION)
       → Copia tipoNotificacion, telefono, email de la apertura original
5. Enviar notificación usando el mismo canal de la apertura
6. Retornar la transacción de cancelación creada
```

**Reglas de negocio:**

| # | Regla |
|---|---|
| RN-06 | Sólo se puede cancelar si existe una transacción `APERTURA` para ese cliente y producto. |
| RN-07 | El monto devuelto es **exactamente** el mismo que se vinculó en la apertura. |
| RN-08 | El canal de notificación (SMS/EMAIL) y el destinatario se **heredan** de la apertura. |
| RN-09 | Se cancela la apertura **más reciente** si hubiera múltiples. |
| RN-10 | Se envía una notificación: `"Se ha cancelado su suscripcion al fondo {nombre}. Monto devuelto: ${monto}"` |

---

### UC-03: Consultar transacciones (`ConsultarTransaccionesUseCase`)

**Flujo:**

```
Consulta por cliente:  findByIdCliente(idCliente)  → Flux<FondoTransaccion>
Consulta por producto: findByIdProducto(idProducto) → Flux<FondoTransaccion>
```

Ambos métodos lanzan `BusinessNotFoundException (404)` si no existen registros.

**Reglas de negocio:**

| # | Regla |
|---|---|
| RN-11 | Solo usuarios con rol `ADMIN` pueden consultar transacciones. |
| RN-12 | Retorna **todas** las transacciones (APERTURAS y CANCELACIONES) del cliente/producto. |

---

## 7. Interacción con la base de datos

### Esquema de tablas

#### `cliente`

```sql
CREATE TABLE cliente (
    id_cliente    BIGSERIAL     PRIMARY KEY,
    nombre        VARCHAR(100)  NOT NULL,
    monto_inicial DECIMAL(15,2) NOT NULL DEFAULT 0.00
);
```

| Columna | Tipo | Descripción |
|---|---|---|
| `id_cliente` | `BIGSERIAL` | PK autoincremental |
| `nombre` | `VARCHAR(100)` | Nombre completo del cliente |
| `monto_inicial` | `DECIMAL(15,2)` | Saldo disponible actual. Se modifica en suscripción y cancelación |

#### `producto`

```sql
CREATE TABLE producto (
    id_producto  BIGSERIAL     PRIMARY KEY,
    nombre       VARCHAR(100)  NOT NULL,
    monto_minimo DECIMAL(15,2) NOT NULL,
    categoria    VARCHAR(50)   NOT NULL
);
```

| Columna | Tipo | Descripción |
|---|---|---|
| `id_producto` | `BIGSERIAL` | PK autoincremental |
| `nombre` | `VARCHAR(100)` | Nombre del fondo |
| `monto_minimo` | `DECIMAL(15,2)` | Monto mínimo exigido para suscribirse |
| `categoria` | `VARCHAR(50)` | Categoría del fondo: `FPV` o `FIC` |

#### `fondo_transaccion`

```sql
CREATE TABLE fondo_transaccion (
    id_transaccion    BIGSERIAL     PRIMARY KEY,
    id_cliente        BIGINT        NOT NULL REFERENCES cliente(id_cliente),
    id_producto       BIGINT        NOT NULL REFERENCES producto(id_producto),
    tipo_movimiento   VARCHAR(20)   NOT NULL,    -- 'APERTURA' | 'CANCELACION'
    monto             DECIMAL(15,2) NOT NULL,
    tipo_notificacion VARCHAR(10)   NOT NULL,    -- 'SMS' | 'EMAIL'
    telefono          VARCHAR(20),
    email             VARCHAR(100),
    fecha_creacion    TIMESTAMP     NOT NULL DEFAULT NOW()
);
```

### Operaciones de base de datos por caso de uso

#### Suscribir fondo

| Paso | Operación | Tabla |
|---|---|---|
| 1 | `SELECT * FROM cliente WHERE id_cliente = ?` | `cliente` |
| 2 | `SELECT * FROM producto WHERE id_producto = ?` | `producto` |
| 3 | `UPDATE cliente SET monto_inicial = ? WHERE id_cliente = ?` | `cliente` |
| 4 | `INSERT INTO fondo_transaccion (...)` | `fondo_transaccion` |

Los pasos 1 y 2 se ejecutan **en paralelo** usando `Mono.zip()`.

#### Cancelar fondo

| Paso | Operación | Tabla |
|---|---|---|
| 1 | `SELECT * FROM cliente WHERE id_cliente = ?` | `cliente` |
| 2 | `SELECT * FROM producto WHERE id_producto = ?` | `producto` |
| 3 | `SELECT * FROM fondo_transaccion WHERE id_cliente=? AND id_producto=? AND tipo_movimiento='APERTURA' ORDER BY fecha_creacion DESC LIMIT 1` | `fondo_transaccion` |
| 4 | `UPDATE cliente SET monto_inicial = ? WHERE id_cliente = ?` | `cliente` |
| 5 | `INSERT INTO fondo_transaccion (...)` | `fondo_transaccion` |

Los pasos 1, 2 y 3 se ejecutan **en paralelo** usando `Mono.zip()`.

#### Consultar transacciones

| Operación | Query |
|---|---|
| Por cliente | `SELECT * FROM fondo_transaccion WHERE id_cliente = ?` |
| Por producto | `SELECT * FROM fondo_transaccion WHERE id_producto = ?` |

---

---

# Documentación técnica

## 8. Arquitectura hexagonal

El proyecto implementa **Arquitectura Hexagonal** (también conocida como Ports & Adapters),
propuesta por Alistair Cockburn. La idea central es que la lógica de negocio
(dominio + casos de uso) sea completamente independiente de la tecnología (HTTP, base de datos,
frameworks).

### Capas y sus responsabilidades

```
┌──────────────────────────────────────────────────────┐
│                    INFRASTRUCTURE                    │
│  Spring Boot, WebFlux, R2DBC, Security, JPA, etc.   │
│                                                      │
│  ┌──────────────────────────────────────────────┐   │
│  │              APPLICATION                     │   │
│  │   Casos de uso: orquestación del negocio     │   │
│  │                                              │   │
│  │  ┌──────────────────────────────────────┐   │   │
│  │  │             DOMAIN                   │   │   │
│  │  │  Modelos, Ports, Excepciones,        │   │   │
│  │  │  Constantes. SIN dependencias de     │   │   │
│  │  │  frameworks.                         │   │   │
│  │  └──────────────────────────────────────┘   │   │
│  └──────────────────────────────────────────────┘   │
└──────────────────────────────────────────────────────┘
```

### Por módulo Gradle

| Módulo | Paquete base | Responsabilidad | Puede depender de |
|---|---|---|---|
| `domain` | `com.btg.domain` | Modelo puro, puertos (interfaces), excepciones de negocio | Nada (solo Java + Reactor) |
| `application` | `com.btg.application` | Casos de uso; coordina puertos del dominio | `domain` |
| `infrastructure` | `com.btg.infrastructure` | Adaptadores REST, persistencia R2DBC, seguridad JWT, Spring Boot runner | `domain`, `application` |

### Regla fundamental de dependencias

Las dependencias solo fluyen **hacia adentro**:

```
infrastructure → application → domain
```

El `domain` nunca importa nada de `application` ni de `infrastructure`.
Los casos de uso nunca importan clases de Spring.

### Puertos y adaptadores

En la arquitectura hexagonal, el dominio define **interfaces** (puertos) y la infraestructura
provee las **implementaciones** (adaptadores):

| Puerto (interfaz en `domain`) | Adaptador (implementación en `infrastructure`) |
|---|---|
| `ClienteRepository` | `ClientePersistenceAdapter` → `ClienteR2dbcRepository` |
| `ProductoRepository` | `ProductoPersistenceAdapter` → `ProductoR2dbcRepository` |
| `FondoTransaccionRepository` | `FondoTransaccionPersistenceAdapter` → `FondoTransaccionR2dbcRepository` |
| `NotificacionService` | `NotificacionServiceMock` |

Los casos de uso solo conocen las interfaces. Si mañana se cambia PostgreSQL por MongoDB,
o se reemplaza el mock por un SMS real, los casos de uso no cambian.

---

## 9. Programación reactiva con Project Reactor

La aplicación usa **Spring WebFlux** y **Project Reactor** para un modelo completamente
no bloqueante. Esto significa que ningún hilo queda bloqueado esperando una respuesta
de la base de datos o de servicios externos.

### Tipos reactivos utilizados

| Tipo | Descripción | Uso en el proyecto |
|---|---|---|
| `Mono<T>` | Emite 0 ó 1 elemento | Buscar un cliente/producto, guardar una transacción |
| `Flux<T>` | Emite 0 ó N elementos | Consultar múltiples transacciones |
| `Mono<Void>` | Completa sin valor | Enviar notificación |

### Operadores clave del proyecto

| Operador | Dónde se usa | Qué hace |
|---|---|---|
| `Mono.zip(a, b, c)` | `SuscribirFondoUseCase`, `CancelarFondoUseCase` | Ejecuta 2-3 consultas en **paralelo** y combina los resultados |
| `flatMap` | Cadenas de persistencia | Encadena operaciones asíncronas dependientes |
| `switchIfEmpty` | Búsquedas | Si el Mono está vacío, lanza una excepción de negocio |
| `thenReturn(t)` | Notificación | Espera que termine el `Mono<Void>` y luego retorna la transacción |
| `doOnNext` | Logs de debug | Efecto secundario sin interrumpir la cadena |
| `doOnError` | Logs de error | Registra el error sin modificar el flujo |

### Ventajas del modelo reactivo

- **Alta concurrencia con pocos hilos**: un pool de ~8 hilos puede manejar miles de peticiones simultáneas.
- **Backpressure nativo**: el productor no puede saturar al consumidor.
- **Integración con R2DBC**: la consulta a PostgreSQL nunca bloquea un hilo.

---

## 10. Módulos y estructura de paquetes

```
btg-fondos/
│
├── domain/
│   └── src/main/java/com/btg/domain/
│       ├── model/
│       │   ├── Cliente.java              ← Entidad del dominio
│       │   ├── Producto.java             ← Entidad del dominio
│       │   └── FondoTransaccion.java     ← Entidad del dominio
│       ├── port/
│       │   ├── ClienteRepository.java    ← Puerto de salida
│       │   ├── ProductoRepository.java   ← Puerto de salida
│       │   ├── FondoTransaccionRepository.java ← Puerto de salida
│       │   └── NotificacionService.java  ← Puerto de salida
│       ├── exception/
│       │   ├── BusinessNotFoundException.java
│       │   ├── MontoInvalidoException.java
│       │   └── SaldoInsuficienteException.java
│       └── constants/
│           ├── TipoMovimiento.java       ← APERTURA | CANCELACION
│           └── TipoNotificacion.java     ← SMS | EMAIL
│
├── application/
│   └── src/main/java/com/btg/application/
│       └── usecase/
│           ├── SuscribirFondoUseCase.java
│           ├── CancelarFondoUseCase.java
│           ├── ConsultarTransaccionesUseCase.java
│           └── constants/
│               └── UseCaseMessages.java  ← Mensajes de log y excepciones
│
└── infrastructure/
    └── src/main/java/com/btg/infrastructure/
        ├── BtgApplication.java           ← @SpringBootApplication (main)
        ├── api/
        │   ├── FondoController.java      ← @RestController, adaptador REST
        │   ├── HealthController.java     ← GET /health (sin auth)
        │   ├── GlobalExceptionHandler.java ← @RestControllerAdvice
        │   ├── dto/
        │   │   ├── SuscripcionRequest.java
        │   │   ├── CancelacionRequest.java
        │   │   └── ErrorResponse.java
        │   └── constants/
        │       └── HttpMessages.java
        ├── security/
        │   ├── SecurityConfig.java       ← Reglas de autorización WebFlux
        │   ├── JwtUtil.java              ← Extrae claim 'perfil' del token
        │   ├── JwtReactiveAuthManager.java ← Autentica el token JWT
        │   ├── JwtAuthenticationFilter.java
        │   ├── JwtSecurityContextRepository.java
        │   └── constants/
        │       └── SecurityMessages.java
        ├── persistence/
        │   ├── ClientePersistenceAdapter.java
        │   ├── ProductoPersistenceAdapter.java
        │   ├── FondoTransaccionPersistenceAdapter.java
        │   ├── entity/
        │   │   ├── ClienteEntity.java
        │   │   ├── ProductoEntity.java
        │   │   └── FondoTransaccionEntity.java
        │   ├── repository/
        │   │   ├── ClienteR2dbcRepository.java
        │   │   ├── ProductoR2dbcRepository.java
        │   │   └── FondoTransaccionR2dbcRepository.java
        │   └── constants/
        │       ├── DbMessages.java
        │       └── DbQueries.java        ← Query nativa SQL
        ├── notification/
        │   ├── NotificacionServiceMock.java ← Implementación mock (logs)
        │   └── constants/
        │       └── NotificacionMessages.java
        └── config/
            ├── BeanConfiguration.java    ← Inyección manual de casos de uso
            └── ConnectionTest.java       ← Verificación de conexión al arrancar
```

---

## 11. Modelos de dominio

Los modelos del dominio son clases **inmutables** (solo `@Getter`, sin setters),
construidas con el patrón Builder de Lombok. No tienen anotaciones de frameworks.

### `Cliente`

```java
public class Cliente {
    Long idCliente;
    String nombre;
    BigDecimal montoInicial;

    // Métodos de dominio (devuelven nuevas instancias, inmutabilidad):
    Cliente descontarMonto(BigDecimal monto)  // → montoInicial - monto
    Cliente sumarMonto(BigDecimal monto)       // → montoInicial + monto
}
```

### `Producto`

```java
public class Producto {
    Long idProducto;
    String nombre;
    BigDecimal montoMinimo;
    String categoria;  // "FPV" | "FIC"
}
```

### `FondoTransaccion`

```java
public class FondoTransaccion {
    Long idTransaccion;
    Long idCliente;
    Long idProducto;
    String tipoMovimiento;    // "APERTURA" | "CANCELACION"
    BigDecimal monto;
    String tipoNotificacion;  // "SMS" | "EMAIL"
    String telefono;
    String email;
    LocalDateTime fechaCreacion;
}
```

---

## 12. Puertos (interfaces del dominio)

Los puertos son las **interfaces** que el dominio define y que la infraestructura implementa.
Siguen el patrón Dependency Inversion (DIP) del principio SOLID.

```java
// Puerto de repositorio de clientes
interface ClienteRepository {
    Mono<Cliente> findById(Long idCliente);
    Mono<Cliente> save(Cliente cliente);
}

// Puerto de repositorio de transacciones
interface FondoTransaccionRepository {
    Mono<FondoTransaccion> save(FondoTransaccion transaccion);
    Flux<FondoTransaccion> findByIdCliente(Long idCliente);
    Flux<FondoTransaccion> findByIdProducto(Long idProducto);
    Mono<FondoTransaccion> findLastAperturaByClienteAndProducto(Long idCliente, Long idProducto);
}

// Puerto del servicio de notificaciones
interface NotificacionService {
    Mono<Void> enviar(String tipoNotificacion, String destinatario, String mensaje);
}
```

---

## 13. Adaptadores de persistencia

Cada adaptador actúa como **traductor** entre el modelo de dominio y el modelo de base de datos.

### Entidades R2DBC (`*Entity`)

Las entidades tienen anotaciones de Spring Data R2DBC:

```java
@Table("fondo_transaccion")          // nombre exacto de la tabla SQL
public class FondoTransaccionEntity {
    @Id
    @Column("id_transaccion") Long idTransaccion;
    @Column("id_cliente")     Long idCliente;
    // ...
}
```

### Repositorios R2DBC (`*R2dbcRepository`)

Extienden `ReactiveCrudRepository` de Spring Data. Las operaciones de búsqueda derivadas
se generan automáticamente por convención de nombre:

```java
interface FondoTransaccionR2dbcRepository
    extends ReactiveCrudRepository<FondoTransaccionEntity, Long> {

    Flux<FondoTransaccionEntity> findByIdCliente(Long idCliente);    // generado automático
    Flux<FondoTransaccionEntity> findByIdProducto(Long idProducto);  // generado automático

    @Query("SELECT * FROM fondo_transaccion " +
           "WHERE id_cliente = :idCliente AND id_producto = :idProducto " +
           "AND tipo_movimiento = 'APERTURA' " +
           "ORDER BY fecha_creacion DESC LIMIT 1")
    Mono<FondoTransaccionEntity> findLastAperturaByClienteAndProducto(...); // query nativa
}
```

### Adaptadores (`*PersistenceAdapter`)

Implementan el puerto del dominio, convierten entre dominio y entidad:

```
Domain model ←→ PersistenceAdapter ←→ R2dbcRepository ←→ PostgreSQL
```

---

## 14. Seguridad y JWT

La seguridad está basada en **Spring Security WebFlux** con autenticación stateless (sin sesión).

### Flujo de autenticación

```
Request HTTP
    ↓
JwtAuthenticationFilter
    │ Extrae "Bearer <token>" del header Authorization
    ↓
JwtReactiveAuthManager
    │ JwtUtil.extractPerfil(token) → "CLIENTE" | "ADMIN"
    │ Crea UsernamePasswordAuthenticationToken con ROLE_CLIENTE | ROLE_ADMIN
    ↓
ReactiveSecurityContextHolder
    │ Propaga el contexto de seguridad al reactor context
    ↓
SecurityConfig (authorizeExchange)
    │ Verifica el rol contra las reglas de autorización
    ↓
FondoController / Handler
```

### Configuración de autorización (`SecurityConfig`)

```java
.authorizeExchange(exchanges -> exchanges
    .pathMatchers("/api/fondos/transacciones/**").hasRole("ADMIN")
    .pathMatchers("/api/fondos/suscribir", "/api/fondos/cancelar")
            .hasAnyRole("CLIENTE", "ADMIN")
    .anyExchange().denyAll()    // Todo lo demás → 403
)
```

### Parsing del token (`JwtUtil`)

- Biblioteca: `io.jsonwebtoken:jjwt-api:0.12.6`
- Algoritmo: HMAC-SHA256 (`HS256`)
- Clave: generada a partir del secreto en `jwt.secret` como bytes UTF-8
- Claim leído: `"perfil"` → decide el rol asignado

### Consideraciones de seguridad

- No se usan sesiones (`NoOpServerSecurityContextRepository`)
- CSRF desactivado (API REST sin estado, basada en tokens)
- HTTP Basic y FormLogin desactivados
- Los tokens inválidos/expirados devuelven `401` sin revelar detalles internos

---

## 15. Control de excepciones

Todas las excepciones de negocio se manejan en `GlobalExceptionHandler` con
`@RestControllerAdvice`, garantizando respuestas uniformes en formato `ErrorResponse`.

### Excepciones de dominio

| Clase | Cuándo se lanza | HTTP |
|---|---|---|
| `BusinessNotFoundException` | Cliente, producto o transacción no encontrados | `404` |
| `MontoInvalidoException` | `monto < producto.montoMinimo` | `400` |
| `SaldoInsuficienteException` | `cliente.montoInicial < monto` | `422` |

### Mensajes de error

Los mensajes son cadenas **hardcodeadas** en `UseCaseMessages.java` para consistencia:

```java
"No existe cliente con ID: "           + id
"No existe producto con ID: "          + id
"No tiene saldo disponible para vincularse al fondo " + nombreProducto
"El monto " + monto + " es inferior al monto minimo " + minimo + " del fondo " + nombre
"No existe suscripcion activa para cancelar - idCliente=" + id
"No existen transacciones para el cliente con ID: "  + id
"No existen transacciones para el producto con ID: " + id
```

### Flujo en la cadena reactiva

Las excepciones se lanzan como `Mono.error(...)` dentro de los operadores reactivos,
lo que permite que el flujo no bloqueante las propague correctamente hasta el handler:

```java
clienteRepository.findById(idCliente)
    .switchIfEmpty(Mono.error(new BusinessNotFoundException(...)))
    // ↑ Si findById devuelve Mono vacío, se eleva la excepción
    // GlobalExceptionHandler la captura y devuelve ErrorResponse
```

---

## 16. Servicio de notificaciones

La implementación actual es un **mock** que simula las notificaciones mediante logs.

### `NotificacionServiceMock`

```java
@Component
public class NotificacionServiceMock implements NotificacionService {
    public Mono<Void> enviar(String tipoNotificacion, String destinatario, String mensaje) {
        return Mono.fromRunnable(() -> {
            if ("SMS".equalsIgnoreCase(tipoNotificacion))
                log.info("[SMS] → {}: {}", destinatario, mensaje);
            else if ("EMAIL".equalsIgnoreCase(tipoNotificacion))
                log.info("[EMAIL] → {}: {}", destinatario, mensaje);
            else
                log.warn("[Notificación] Tipo desconocido: {} → {}", tipoNotificacion, destinatario);
        });
    }
}
```

### Para reemplazar por una implementación real

Gracias a la arquitectura hexagonal, se reemplaza únicamente el componente adaptador.
Los casos de uso no cambian en absoluto:

```java
// Reemplazar el mock por una implementación real de AWS SNS, Twilio, SendGrid, etc.
@Component
@Primary
public class SnsNotificacionServiceAdapter implements NotificacionService {
    // implementación con AWS SNS para SMS y SES para EMAIL
}
```

---

## 17. Inyección de dependencias

Los casos de uso **no son beans de Spring** (no tienen `@Service` ni `@Component`).
Se instancian manualmente en `BeanConfiguration` con `@Bean`, lo que refuerza la
independencia del dominio y la aplicación del framework:

```java
@Configuration
public class BeanConfiguration {

    @Bean
    public SuscribirFondoUseCase suscribirFondoUseCase(
            ClienteRepository clienteRepository,      // ← inyectado por Spring (adaptador)
            ProductoRepository productoRepository,
            FondoTransaccionRepository fondoTransaccionRepository,
            NotificacionService notificacionService) {
        return new SuscribirFondoUseCase(              // ← instanciación explícita, sin Spring
                clienteRepository, productoRepository,
                fondoTransaccionRepository, notificacionService);
    }

    // ídem para CancelarFondoUseCase y ConsultarTransaccionesUseCase
}
```

Spring inyecta los adaptadores (que sí son `@Component`) y `BeanConfiguration`
los pasa manualmente al constructor de cada caso de uso.

---

## 18. Configuración YAML

### `application.yaml` (infraestructura)

```yaml
server:
  port: 8080                          # Puerto HTTP del servidor

spring:
  application:
    name: btg-fondos

  r2dbc:
    url: r2dbc:postgresql://localhost:5432/btg_db  # Conexión reactiva a PostgreSQL
    username: admin
    password: admin                   # ⚠️ En producción usar Secrets Manager

jwt:
  secret: btg-secret-key-2026-secret-at-least-256-bits-long
  # ⚠️ En producción: mínimo 256 bits (32 bytes), rotación periódica

logging:
  level:
    root: INFO
    com.btg: DEBUG                    # Logs detallados de la aplicación
    org.springframework.data.r2dbc: INFO
    org.springframework.security: INFO
```

### Variables de entorno para producción (AWS ECS)

| Variable de entorno | Propiedad Spring | Descripción |
|---|---|---|
| `SPRING_R2DBC_URL` | `spring.r2dbc.url` | URL de conexión R2DBC a RDS |
| `SPRING_R2DBC_USERNAME` | `spring.r2dbc.username` | Usuario de BD |
| `SPRING_R2DBC_PASSWORD` | `spring.r2dbc.password` | Contraseña (desde Secrets Manager) |
| `JWT_SECRET` | `jwt.secret` | Clave JWT (desde Secrets Manager) |
| `SERVER_PORT` | `server.port` | Puerto HTTP (default `8080`) |

Spring Boot soporta **relaxed binding**: `SPRING_R2DBC_URL` se mapea automáticamente a
`spring.r2dbc.url`, y `JWT_SECRET` a `jwt.secret`.

---

## 19. Dependencias del proyecto

### Root `build.gradle` (todas las capas heredan)

| Dependencia | Versión | Uso |
|---|---|---|
| `org.springframework.boot` | `3.2.3` | Framework base |
| `org.projectlombok:lombok` | `1.18.30` | Generación de boilerplate (`@Getter`, `@Builder`, etc.) |
| `io.projectreactor:reactor-core` | BOM | `Mono` y `Flux` |
| `spring-boot-starter` | BOM | Autoconfiguración base |
| `spring-boot-starter-test` + `reactor-test` | BOM | Testing reactivo |

### `infrastructure/build.gradle` (solo capa de infraestructura)

| Dependencia | Uso |
|---|---|
| `spring-boot-starter-webflux` | Servidor HTTP reactivo (Netty) y WebFlux |
| `spring-boot-starter-data-r2dbc` | Acceso reactivo a base de datos |
| `spring-boot-starter-security` | Seguridad y filtros de autenticación |
| `io.r2dbc:r2dbc-pool` | Pool de conexiones reactivas |
| `org.postgresql:postgresql` | Driver JDBC (para inicialización de schema) |
| `org.postgresql:r2dbc-postgresql` | Driver R2DBC reactivo para PostgreSQL |
| `io.jsonwebtoken:jjwt-api/impl/jackson` `0.12.6` | Generación y validación de JWT |

### Java y herramienta de build

| Herramienta | Versión |
|---|---|
| Java | 17 (LTS) |
| Gradle | Wrapper incluido |
| Spring Boot | 3.2.3 |
| PostgreSQL | 15 |

---

## 20. Cómo ejecutar localmente

### Opción A – Con Docker Compose (recomendado)

Solo requiere Docker instalado. Levanta PostgreSQL automáticamente:

```bash
# 1. Levantar la base de datos
docker-compose up -d

# 2. Inicializar el schema (primera vez)
docker exec -i <nombre_contenedor_postgres> psql -U admin -d btg_db < infrastructure/src/main/resources/schema.sql

# 3. Ejecutar la aplicación
./gradlew :infrastructure:bootRun
```

### Opción B – PostgreSQL local

```bash
# 1. Instalar y arrancar PostgreSQL 15
# 2. Crear base de datos y usuario:
psql -U postgres -c "CREATE DATABASE btg_db;"
psql -U postgres -c "CREATE USER admin WITH PASSWORD 'admin';"
psql -U postgres -c "GRANT ALL PRIVILEGES ON DATABASE btg_db TO admin;"

# 3. Ejecutar el schema
psql -U admin -d btg_db -f infrastructure/src/main/resources/schema.sql

# 4. Ejecutar la aplicación
./gradlew :infrastructure:bootRun
```

### Verificación

```bash
curl http://localhost:8080/health
# Respuesta esperada: BTG funcionando!
```

### Ejecutar los tests

```bash
./gradlew test
```

### Construir el JAR

```bash
./gradlew :infrastructure:bootJar
# El JAR queda en: infrastructure/build/libs/infrastructure-*.jar
```
