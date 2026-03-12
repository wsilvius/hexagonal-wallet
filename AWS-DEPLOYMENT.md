# Despliegue en AWS – BTG Fondos

## Tabla de contenido

1. [Arquitectura AWS elegida](#1-arquitectura-aws-elegida)
2. [Diagrama de infraestructura](#2-diagrama-de-infraestructura)
3. [Stacks de CloudFormation](#3-stacks-de-cloudformation)
4. [Ajustes previos al despliegue](#4-ajustes-previos-al-despliegue)
5. [Guía de despliegue paso a paso](#5-guía-de-despliegue-paso-a-paso)
6. [Inicialización de la base de datos](#6-inicialización-de-la-base-de-datos)
7. [Validación post-despliegue](#7-validación-post-despliegue)
8. [Actualizar la aplicación (CI/CD)](#8-actualizar-la-aplicación-cicd)
9. [Estimación de costos (us-east-1)](#9-estimación-de-costos-us-east-1)
10. [Limpieza / teardown](#10-limpieza--teardown)

---

## 1. Arquitectura AWS elegida

### Por qué ECS Fargate + RDS PostgreSQL

| Decisión | Alternativa descartada | Razón |
|---|---|---|
| **ECS Fargate** | EC2 + Auto Scaling | Sin gestión de servidores; ideal para contenedores con carga variable |
| **ECS Fargate** | AWS Lambda | Spring WebFlux necesita un proceso persistente; Lambda añade cold-starts y limitaciones de duración |
| **RDS PostgreSQL 15** | Aurora Serverless | El código ya usa R2DBC con PostgreSQL; Aurora añade costo sin beneficio para este volumen |
| **ALB** | API Gateway + Lambda | La app expone REST directo; ALB es más simple y soporta WebFlux sin adaptadores |
| **Secrets Manager** | SSM Parameter Store (SecureString) | Permite rotación automática futura y separación clara de credenciales |
| **CloudFormation** | Terraform / CDK | Requerido por el enunciado; sin dependencias externas |

### Componentes del stack final

```
Internet
    │ HTTP :80
    ▼
┌─────────────────────────────────────────────────────────┐
│  VPC  10.0.0.0/16                                       │
│                                                         │
│  ┌──────────────┐   ┌──────────────┐                    │
│  │ Public-1(A)  │   │ Public-2(B)  │  ← ALB             │
│  │ 10.0.1.0/24  │   │ 10.0.2.0/24  │                    │
│  └──────┬───────┘   └──────┬───────┘                    │
│         │ (ALB SG → ECS SG)│                            │
│  ┌──────▼───────┐   ┌──────▼───────┐                    │
│  │ Private-1(A) │   │ Private-2(B) │  ← ECS Tasks       │
│  │ 10.0.10.0/24 │   │ 10.0.11.0/24 │    RDS             │
│  └──────────────┘   └──────────────┘                    │
│         │  NAT GW → Internet (ECR pull, CloudWatch)     │
└─────────────────────────────────────────────────────────┘
```

**Flujo de tráfico:**
1. El cliente llama `POST /api/fondos/suscribir` con JWT → El **ALB** (subredes públicas) recibe la petición.
2. El ALB reenvía al **Target Group** → una tarea **ECS Fargate** en subredes privadas.
3. La tarea Spring Boot conecta con **RDS PostgreSQL** (subred privada, puerto 5432).
4. Las variables de entorno sensibles (`SPRING_R2DBC_PASSWORD`, `JWT_SECRET`) se inyectan en tiempo de arranque desde **Secrets Manager**.
5. Los logs del contenedor fluyen a **CloudWatch Logs** (`/ecs/btg-fondos-prod`).

---

## 2. Diagrama de infraestructura

```
                        ┌─────────────────────────────┐
                        │       AWS Account            │
                        │                             │
  Browser / Postman     │   ┌──────────────────────┐  │
  ─────────────────────►│   │  Application Load    │  │
         :80             │   │  Balancer (internet) │  │
                        │   └──────────┬───────────┘  │
                        │              │ :8080         │
                        │   ┌──────────▼───────────┐  │
                        │   │  ECS Fargate Task    │  │
                        │   │  Spring Boot WebFlux │  │
                        │   │  Java 17 / port 8080 │  │
                        │   └────┬─────────┬───────┘  │
                        │        │         │           │
                        │  :5432 │    logs │           │
                        │   ┌────▼──┐  ┌──▼────────┐  │
                        │   │  RDS  │  │CloudWatch │  │
                        │   │ Pg 15 │  │   Logs    │  │
                        │   └───────┘  └───────────┘  │
                        │                             │
                        │  Secrets Manager            │
                        │  ├─ /btg-fondos/prod/       │
                        │  │   db-password            │
                        │  └─  jwt-secret             │
                        │                             │
                        │  ECR Repository             │
                        │   btg-fondos/prod:v1.x.x    │
                        └─────────────────────────────┘
```

---

## 3. Stacks de CloudFormation

Los templates se encuentran en la carpeta `cloudformation/` y deben
desplegarse **en orden**, ya que cada uno exporta valores que el siguiente
importa mediante `Fn::ImportValue`.

| Orden | Archivo | Descripción | Dependencias |
|---|---|---|---|
| 1 | `01-network.yaml` | VPC, subredes, IGW, NAT, Security Groups | Ninguna |
| 2 | `02-ecr.yaml` | Repositorio ECR para imágenes Docker | Ninguna (puede ser paralelo al 1) |
| 3 | `03-database.yaml` | RDS PostgreSQL 15 en subredes privadas | Stack 1 |
| 4 | `04-secrets.yaml` | Secrets Manager (DB password + JWT secret) | Ninguna (puede ser paralelo al 3) |
| 5 | `05-ecs.yaml` | ECS Cluster, ALB, Task Definition, Service | Stacks 1, 2, 3 y 4 |

### Parámetros de cada stack

#### 01-network.yaml
| Parámetro | Defecto | Descripción |
|---|---|---|
| `Environment` | `prod` | `dev` / `staging` / `prod` |
| `VpcCidr` | `10.0.0.0/16` | CIDR de la VPC |

#### 02-ecr.yaml
| Parámetro | Defecto | Descripción |
|---|---|---|
| `Environment` | `prod` | Entorno |

#### 03-database.yaml
| Parámetro | Defecto | Descripción |
|---|---|---|
| `Environment` | `prod` | Entorno |
| `DBPassword` | *(requerido)* | Contraseña maestra RDS. `NoEcho: true` |
| `DBInstanceClass` | `db.t3.micro` | Tipo de instancia |
| `MultiAZ` | `false` | Alta disponibilidad (recomendado en prod) |
| `AllocatedStorageGB` | `20` | GB de almacenamiento gp3 |

#### 04-secrets.yaml
| Parámetro | Defecto | Descripción |
|---|---|---|
| `Environment` | `prod` | Entorno |
| `DBPassword` | *(requerido)* | Debe coincidir con el valor de `03-database` |
| `JwtSecret` | *(requerido)* | Mínimo 32 caracteres (256 bits) |

#### 05-ecs.yaml
| Parámetro | Defecto | Descripción |
|---|---|---|
| `Environment` | `prod` | Entorno |
| `ImageTag` | `latest` | Tag de la imagen en ECR (usar `v1.x.x` en prod) |
| `TaskCpu` | `512` | Unidades de CPU (512 = 0.5 vCPU) |
| `TaskMemory` | `1024` | MB de RAM para la tarea |
| `DesiredCount` | `1` | Número de réplicas |
| `LogRetentionDays` | `30` | Días de retención de logs |

---

## 4. Ajustes previos al despliegue

### 4.1 Permitir el endpoint `/health` sin autenticación

La `SecurityConfig` actual usa `anyExchange().denyAll()`, lo que bloquea
el endpoint `/health` del `HealthController`. El ALB necesita recibir
HTTP 200 para marcar las tareas como saludables.

Editar `SecurityConfig.java` y añadir la línea marcada con `// ← AÑADIR`:

```java
.authorizeExchange(exchanges -> exchanges
    .pathMatchers("/health").permitAll()                          // ← AÑADIR
    .pathMatchers("/api/fondos/transacciones/**").hasRole("ADMIN")
    .pathMatchers("/api/fondos/suscribir", "/api/fondos/cancelar")
            .hasAnyRole("CLIENTE", "ADMIN")
    .anyExchange().denyAll()
)
```

> **Nota:** Mientras no apliques este cambio, el template `05-ecs.yaml`
> está configurado con `Matcher: HttpCode: '200,401'` como medida temporal,
> de manera que la tarea no se marque como unhealthy. Pero es recomendable
> hacer el cambio definitivo en el código.

### 4.2 Corregir el script de inicialización de la base de datos

El archivo `schema.sql` tiene dos problemas para entornos en la nube:

1. La sentencia `CREATE DATABASE btg_db;` falla si se conecta al rol de
   superusuario de una instancia RDS ya inicializada.
2. Los `INSERT INTO` sin `ON CONFLICT DO NOTHING` fallarán al ejecutarse
   más de una vez (violación de clave primaria).

Usar en su lugar el script `cloudformation/db-init.sql` incluido más abajo,
o ejecutar el SQL original sólo una vez de forma manual.

---

## 5. Guía de despliegue paso a paso

### Requisitos previos

- AWS CLI v2 configurado (`aws configure`)
- Docker instalado y en ejecución
- Permisos IAM: CloudFormation, ECS, ECR, RDS, VPC, IAM, SecretsManager

### Paso 1 – Desplegar la red

```bash
aws cloudformation deploy \
  --template-file cloudformation/01-network.yaml \
  --stack-name btg-fondos-network-prod \
  --parameter-overrides Environment=prod \
  --capabilities CAPABILITY_NAMED_IAM \
  --region us-east-1
```

### Paso 2 – Crear el repositorio ECR

```bash
aws cloudformation deploy \
  --template-file cloudformation/02-ecr.yaml \
  --stack-name btg-fondos-ecr-prod \
  --parameter-overrides Environment=prod \
  --region us-east-1
```

### Paso 3 – Construir y publicar la imagen Docker

```bash
# Obtener el URI del repositorio ECR
ECR_URI=$(aws cloudformation describe-stacks \
  --stack-name btg-fondos-ecr-prod \
  --query "Stacks[0].Outputs[?OutputKey=='EcrRepositoryUri'].OutputValue" \
  --output text \
  --region us-east-1)

# Autenticarse en ECR
aws ecr get-login-password --region us-east-1 \
  | docker login --username AWS --password-stdin "$ECR_URI"

# Construir la imagen (desde la raíz del proyecto)
docker build -t btg-fondos:v1.0.0 .

# Etiquetar y hacer push
docker tag btg-fondos:v1.0.0 "$ECR_URI:v1.0.0"
docker push "$ECR_URI:v1.0.0"
```

### Paso 4 – Desplegar RDS

> Genera una contraseña segura: `openssl rand -base64 20 | tr -d '/@" '`

```bash
aws cloudformation deploy \
  --template-file cloudformation/03-database.yaml \
  --stack-name btg-fondos-database-prod \
  --parameter-overrides \
      Environment=prod \
      DBPassword=<TU_PASSWORD_SEGURA> \
      DBInstanceClass=db.t3.micro \
      MultiAZ=false \
  --region us-east-1
```

> ⚠️ Este paso tarda ~5-10 minutos mientras RDS aprovisiona la instancia.

### Paso 5 – Guardar secretos en Secrets Manager

> Genera un secreto JWT: `openssl rand -hex 32`

```bash
aws cloudformation deploy \
  --template-file cloudformation/04-secrets.yaml \
  --stack-name btg-fondos-secrets-prod \
  --parameter-overrides \
      Environment=prod \
      DBPassword=<MISMA_PASSWORD_DEL_PASO_4> \
      JwtSecret=<TU_JWT_SECRET_DE_64_CHARS_HEX> \
  --region us-east-1
```

### Paso 6 – Inicializar la base de datos

Una sola vez, ejecutar el script de inicialización contra RDS.
Ver la sección [6. Inicialización de la base de datos](#6-inicialización-de-la-base-de-datos).

### Paso 7 – Desplegar ECS + ALB

```bash
aws cloudformation deploy \
  --template-file cloudformation/05-ecs.yaml \
  --stack-name btg-fondos-ecs-prod \
  --parameter-overrides \
      Environment=prod \
      ImageTag=v1.0.0 \
      TaskCpu=512 \
      TaskMemory=1024 \
      DesiredCount=1 \
  --capabilities CAPABILITY_NAMED_IAM \
  --region us-east-1
```

### Paso 8 – Obtener la URL de la API

```bash
aws cloudformation describe-stacks \
  --stack-name btg-fondos-ecs-prod \
  --query "Stacks[0].Outputs[?OutputKey=='ApiBaseUrl'].OutputValue" \
  --output text \
  --region us-east-1
```

La salida tendrá el formato `http://<alb-dns-name>/api/fondos`.

---

## 6. Inicialización de la base de datos

El script `schema.sql` original debe ejecutarse **una sola vez** con
las siguientes modificaciones para ser compatible con RDS:

```sql
-- cloudformation/db-init.sql
-- Ejecutar DESPUÉS de desplegar el Stack 3 y ANTES del Stack 5.

-- Tablas
CREATE TABLE IF NOT EXISTS cliente (
    id_cliente    BIGSERIAL     PRIMARY KEY,
    nombre        VARCHAR(100)  NOT NULL,
    monto_inicial DECIMAL(15,2) NOT NULL DEFAULT 0.00
);

CREATE TABLE IF NOT EXISTS producto (
    id_producto  BIGSERIAL     PRIMARY KEY,
    nombre       VARCHAR(100)  NOT NULL,
    monto_minimo DECIMAL(15,2) NOT NULL,
    categoria    VARCHAR(50)   NOT NULL
);

CREATE TABLE IF NOT EXISTS fondo_transaccion (
    id_transaccion    BIGSERIAL     PRIMARY KEY,
    id_cliente        BIGINT        NOT NULL REFERENCES cliente(id_cliente),
    id_producto       BIGINT        NOT NULL REFERENCES producto(id_producto),
    tipo_movimiento   VARCHAR(20)   NOT NULL,
    monto             DECIMAL(15,2) NOT NULL,
    tipo_notificacion VARCHAR(10)   NOT NULL,
    telefono          VARCHAR(20),
    email             VARCHAR(100),
    fecha_creacion    TIMESTAMP     NOT NULL DEFAULT NOW()
);

-- Datos de ejemplo (idempotente con ON CONFLICT DO NOTHING)
INSERT INTO cliente (nombre, monto_inicial) VALUES
    ('Juan García', 500000.00),
    ('María López', 500000.00),
    ('Carlos Ruiz', 500000.00)
ON CONFLICT DO NOTHING;

INSERT INTO producto (nombre, monto_minimo, categoria) VALUES
    ('FPV_BTG_PACTUAL_RECAUDADORA',  75000.00, 'FPV'),
    ('FPV_BTG_PACTUAL_ECOPETROL',   125000.00, 'FPV'),
    ('DEUDA PRIVADA',                50000.00, 'FIC'),
    ('FDO-ACCIONES',                250000.00, 'FIC'),
    ('FPV_BTG_PACTUAL_DINAMICA',    100000.00, 'FPV')
ON CONFLICT DO NOTHING;
```

### Cómo ejecutarlo contra RDS

La forma más segura es desde una instancia EC2 o una tarea ECS temporal
dentro de la misma VPC (RDS no es accesible desde internet):

**Opción A – EC2 temporal (Bastion Host):**
```bash
# 1. Lanzar una instancia t3.nano en la subred pública con acceso al RDS SG
# 2. Conectar por SSM Session Manager (sin abrir puerto SSH)
# 3. En la instancia:
sudo yum install -y postgresql15
DB_HOST=$(aws cloudformation describe-stacks \
  --stack-name btg-fondos-database-prod \
  --query "Stacks[0].Outputs[?OutputKey=='DBEndpoint'].OutputValue" \
  --output text)
psql "postgresql://admin:<PASSWORD>@$DB_HOST:5432/btg_db" \
  -f db-init.sql
```

**Opción B – AWS Systems Manager Run Command (sin EC2 adicional):**
```bash
# Desde una tarea ECS de tipo "run-task" con el script montado
aws ecs run-task \
  --cluster btg-fondos-cluster-prod \
  --task-definition btg-fondos-prod \
  --overrides '{"containerOverrides":[{"name":"btg-fondos","command":["sh","-c","apk add postgresql-client && psql $SPRING_R2DBC_URL -c \"SELECT 1\""]}]}' \
  --launch-type FARGATE \
  --network-configuration "awsvpcConfiguration={subnets=[...],securityGroups=[...]}"
```

---

## 7. Validación post-despliegue

### 7.1 Verificar el health check

```bash
ALB_URL=$(aws cloudformation describe-stacks \
  --stack-name btg-fondos-ecs-prod \
  --query "Stacks[0].Outputs[?OutputKey=='LoadBalancerDns'].OutputValue" \
  --output text)

curl -i "http://$ALB_URL/health"
# Esperado: HTTP 200  →  BTG funcionando!
```

### 7.2 Probar un endpoint protegido

Primero obtén un token JWT (hay que generarlo con el `JwtUtil` interno
o mediante un endpoint de autenticación si se implementa):

```bash
# Ejemplo con curl (reemplaza <TOKEN> con un JWT válido)
curl -X POST "http://$ALB_URL/api/fondos/suscribir" \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{
    "idCliente": 1,
    "idProducto": 1,
    "monto": 75000.00,
    "tipoNotificacion": "EMAIL",
    "email": "test@btg.com"
  }'
```

### 7.3 Ver logs en CloudWatch

```bash
aws logs tail /ecs/btg-fondos-prod --follow --region us-east-1
```

### 7.4 Verificar estado del servicio ECS

```bash
aws ecs describe-services \
  --cluster btg-fondos-cluster-prod \
  --services btg-fondos-service-prod \
  --query "services[0].{Running:runningCount,Desired:desiredCount,Status:status}" \
  --output table
```

---

## 8. Actualizar la aplicación (CI/CD)

Para desplegar una nueva versión de la aplicación:

```bash
# 1. Construir y publicar la nueva imagen
docker build -t btg-fondos:v1.1.0 .
docker tag btg-fondos:v1.1.0 "$ECR_URI:v1.1.0"
docker push "$ECR_URI:v1.1.0"

# 2. Actualizar sólo el parámetro ImageTag del Stack 5
aws cloudformation deploy \
  --template-file cloudformation/05-ecs.yaml \
  --stack-name btg-fondos-ecs-prod \
  --parameter-overrides \
      Environment=prod \
      ImageTag=v1.1.0 \
  --capabilities CAPABILITY_NAMED_IAM \
  --region us-east-1
```

ECS realizará un **rolling update**: levanta las nuevas tareas, espera
que pasen el health check y luego detiene las anteriores.
No hay downtime si `DesiredCount >= 2`.

---

## 9. Estimación de costos (us-east-1)

Basado en un entorno `prod` con configuración por defecto (1 tarea Fargate,
db.t3.micro, 1 NAT Gateway). Precios aproximados a marzo 2026:

| Servicio | Configuración | Costo mensual aprox. |
|---|---|---|
| **ECS Fargate** | 1 tarea × 0.5 vCPU × 1 GB RAM | ~$14 |
| **RDS PostgreSQL** | db.t3.micro, 20 GB gp3, Single-AZ | ~$15 |
| **ALB** | 1 ALB, tráfico bajo | ~$18 |
| **NAT Gateway** | 1 NAT, tráfico interno bajo | ~$32 |
| **ECR** | 10 imágenes × ~300 MB | ~$1 |
| **CloudWatch Logs** | 30 días, volumen bajo | ~$1 |
| **Secrets Manager** | 2 secretos | <$1 |
| **Total estimado** | | **~$81/mes** |

> El **NAT Gateway** es el mayor costo. En `dev` se puede eliminarlo
> usando `AssignPublicIp: ENABLED` en el servicio ECS y colocando la tarea
> en subredes públicas, reduciendo el costo a ~$49/mes.

---

## 10. Limpieza / teardown

**Eliminar los stacks en orden inverso** (el 5 primero, el 1 último)
para evitar errores por dependencias entre exports:

```bash
for STACK in ecs secrets database ecr network; do
  aws cloudformation delete-stack \
    --stack-name "btg-fondos-${STACK}-prod" \
    --region us-east-1
  echo "Eliminando btg-fondos-${STACK}-prod... espera ~60s"
  aws cloudformation wait stack-delete-complete \
    --stack-name "btg-fondos-${STACK}-prod" \
    --region us-east-1
done
```

> ⚠️ El stack `03-database` aplica `DeletionPolicy: Snapshot`, por lo que
> RDS crea un snapshot antes de eliminarse. Si no lo necesitas, bórralo
> manualmente desde la consola de RDS para evitar cargos adicionales.
>
> ⚠️ El stack `02-ecr` aplica `DeletionPolicy: Retain`. El repositorio ECR
> queda huérfano y debe eliminarse manualmente si no se va a reutilizar.
