# Modelo relacional — estructura completa

- Archivo: `BaseDeDatos/DB.dmd`
- Tablas: **30** · Relaciones (FK): **40**
- Extraído: 2026-12-11 16:52 UTC · Actualizado: 2026-12-12 (catálogos de vehículos y coherencia marca/modelo/tipo)

> **Sincronización:** esta estructura y `BaseDeDatos/migraciones/20261211_vehiculos_tipo_marca_modelo_estado.sql` son la fuente vigente. El diseño de Oracle Data Modeler (`BaseDeDatos/DB`) debe regenerarse/importarse desde ellos cuando se abra la herramienta.

## Equivalencia de tipos lógicos → PostgreSQL

| Tipo lógico | Código | PostgreSQL |
|---|---|---|
| BIGINT | LOGDT027 | BIGINT |
| BOOLEAN | LOGDT006 | BOOLEAN |
| VARCHAR | LOGDT024 | VARCHAR(n) |
| TEXT | LOGDT040 | TEXT |
| DATE | LOGDT007 | DATE |
| TIMESTAMPTZ | LOGDT046 | TIMESTAMPTZ |
| TIME | LOGDT014 | TIME |
| NUMERIC | LOGDT019 | NUMERIC(p,s) |
| INTEGER | LOGDT011 | INTEGER |
| SMALLINT | LOGDT018 | SMALLINT |
| CHAR | LOGDT025 | CHAR(n) |

## Tablas

### TIPO_MARCA

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_tipo_marca` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `nombre_tipo` | VARCHAR | VARCHAR(30) | NO | — | NO |
| 3 | `descripcion` | TEXT | TEXT | SÍ | — | NO |
| 4 | `codigo` | VARCHAR | VARCHAR(20) | NO | — | NO |

**PK:** `TIPO_MARCA_PK` (id_tipo_marca)
**UNIQUE:** `UQ_TIPO_MARCA_NOMBRE` (nombre_tipo), `UQ_TIPO_MARCA_CODIGO` (codigo)

### MODELO

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_modelo` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `nombre_modelo` | VARCHAR | VARCHAR(20) | NO | — | NO |
| 3 | `descripcion` | TEXT | TEXT | SÍ | — | NO |
| 4 | `id_marca` | BIGINT | BIGINT | NO | — | NO |
| 5 | `es_automovil` | BOOLEAN | BOOLEAN | NO | — | NO |

**PK:** `MODELO_PK` (id_modelo)
**UNIQUE:** `UQ_MODELO_MARCA_TIPO` (id_modelo, id_marca, es_automovil)

**FK (hacia):**
- `MODELO_MARCA_FK`: `id_marca` → `MARCA.id_marca` (obligatoria)

### MOTIVO

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_motivo` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `nombre_motivo` | VARCHAR | VARCHAR(n) | NO | — | NO |
| 3 | `descripcion` | TEXT | TEXT | SÍ | — | NO |

**PK:** `MOTIVO_PK` (id_motivo)

### ESTADO_EMPRESA

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_estado` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `nombre_estado` | VARCHAR | VARCHAR(100) | NO | — | NO |
| 3 | `descripcion` | TEXT | TEXT | SÍ | — | NO |

**PK:** `ESTADO_EMPRESA_PK` (id_estado)
**UNIQUE:** `UQ_NOMBRE_ESTADO` (nombre_estado)

### MARCA

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_marca` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `nombre_marca` | VARCHAR | VARCHAR(20) | NO | — | NO |
| 3 | `descripcion` | TEXT | TEXT | SÍ | — | NO |
| 4 | `id_tipo_marca` | BIGINT | BIGINT | NO | — | NO |

**PK:** `MARCA_PK` (id_marca)

**FK (hacia):**
- `MARCA_TIPO_MARCA_FK`: `id_tipo_marca` → `TIPO_MARCA.id_tipo_marca` (obligatoria)

### ORDEN_TRABAJO

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_orden_trabajo` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `fecha_ingreso` | DATE | DATE | NO | — | NO |
| 3 | `fecha_entrega` | DATE | DATE | SÍ | — | NO |
| 4 | `diagnostico` | TEXT | TEXT | NO | — | NO |
| 5 | `kilometraje_entrada` | NUMERIC | NUMERIC(p,s) | NO | — | NO |
| 6 | `id_vehiculo` | BIGINT | BIGINT | NO | — | NO |
| 7 | `id_agenda` | BIGINT | BIGINT | SÍ | — | NO |
| 8 | `id_empleado` | BIGINT | BIGINT | NO | — | NO |
| 9 | `id_servicio` | BIGINT | BIGINT | SÍ | — | NO |
| 10 | `estado` | VARCHAR | VARCHAR(20) | SÍ | — | NO |
| 11 | `prioridad` | VARCHAR | VARCHAR(10) | SÍ | — | NO |
| 12 | `porcentaje_avance` | SMALLINT | SMALLINT | SÍ | — | NO |
| 13 | `costo_estimado` | NUMERIC | NUMERIC(12,2) | SÍ | — | NO |
| 14 | `fecha_creacion` | TIMESTAMPTZ | TIMESTAMPTZ | NO | now() | NO |

**PK:** `ORDEN_TRABAJO_PK` (id_orden_trabajo)

**FK (hacia):**
- `ORDEN_TRABAJO_VEHICULO_FK`: `id_vehiculo` → `VEHICULO.id_vehiculo` (obligatoria)
- `ORDEN_TRABAJO_AGENDA_FK`: `id_agenda` → `AGENDA.id_agenda` (opcional)
- `ORDEN_TRABAJO_SERVICIO_FK`: `id_servicio` → `SERVICIO.id_servicio` (opcional)
- `ORDEN_TRABAJO_EMPLEADO_FK`: `id_empleado` → `EMPLEADO.id_empleado` (obligatoria)

### GASTO

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_gasto` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `id_empresa` | BIGINT | BIGINT | NO | — | NO |
| 3 | `id_categoria_gasto` | BIGINT | BIGINT | SÍ | — | NO |
| 4 | `concepto` | VARCHAR | VARCHAR(150) | NO | — | NO |
| 5 | `monto` | NUMERIC | NUMERIC(12,2) | NO | — | NO |
| 6 | `fecha` | DATE | DATE | NO | — | NO |
| 7 | `descripcion` | TEXT | TEXT | SÍ | — | NO |
| 8 | `creado_en` | TIMESTAMPTZ | TIMESTAMPTZ | NO | now() | NO |

**PK:** `GASTO_PK` (id_gasto)

**FK (hacia):**
- `GASTO_CATEGORIA_FK`: `id_categoria_gasto` → `CATEGORIA_GASTO.id_categoria_gasto` (opcional)
- `GASTO_EMPRESA_FK`: `id_empresa` → `EMPRESA.id_empresa` (obligatoria)

### ESTADO_SUSCRIPCION

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_estado` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `nombre_estado` | VARCHAR | VARCHAR(30) | NO | — | NO |
| 3 | `descripcion` | VARCHAR | VARCHAR(255) | SÍ | — | NO |

**PK:** `ESTADO_SUSCRIPCION_PK` (id_estado)
**UNIQUE:** `UQ_ESTADO_SUSCRIPCION_NOMBRE` (nombre_estado)

### ACCION

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_accion` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `nombre_accion` | VARCHAR | VARCHAR(n) | NO | — | NO |
| 3 | `descripcion` | TEXT | TEXT | SÍ | — | NO |

**PK:** `ACCION_PK` (id_accion)

### CATEGORIA_GASTO

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_categoria_gasto` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `nombre` | VARCHAR | VARCHAR(60) | NO | — | NO |
| 3 | `descripcion` | TEXT | TEXT | SÍ | — | NO |

**PK:** `CATEGORIA_GASTO_PK` (id_categoria_gasto)

### AGENDA

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_agenda` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `fecha_agenda` | DATE | DATE | NO | — | NO |
| 3 | `hora_agenda` | TIMESTAMPTZ | TIMESTAMPTZ | NO | — | NO |
| 4 | `id_vehiculo` | BIGINT | BIGINT | NO | — | NO |
| 5 | `id_estado` | BIGINT | BIGINT | NO | — | NO |
| 6 | `id_motivo` | BIGINT | BIGINT | NO | — | NO |
| 7 | `id_orden_trabajo` | BIGINT | BIGINT | SÍ | — | NO |
| 8 | `hora_fin` | TIMESTAMPTZ | TIMESTAMPTZ | SÍ | — | NO |

**PK:** `AGENDA_PK` (id_agenda)

**FK (hacia):**
- `AGENDA_MOTIVO_FK`: `id_motivo` → `MOTIVO.id_motivo` (obligatoria)
- `AGENDA_ORDEN_TRABAJO_FK`: `id_orden_trabajo` → `ORDEN_TRABAJO.id_orden_trabajo` (opcional)
- `AGENDA_ESTADO_FK`: `id_estado` → `ESTADO.id_estado` (obligatoria)
- `AGENDA_VEHICULO_FK`: `id_vehiculo` → `VEHICULO.id_vehiculo` (obligatoria)

### SERVICIOS_ORDEN

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_servicios_orden` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `nombre_servicio` | VARCHAR | VARCHAR(n) | NO | — | NO |
| 3 | `valor_servicio` | NUMERIC | NUMERIC(p,s) | NO | — | NO |
| 4 | `descripcion` | TEXT | TEXT | SÍ | — | NO |
| 5 | `id_orden_trabajo` | BIGINT | BIGINT | NO | — | NO |
| 6 | `id_servicio` | BIGINT | BIGINT | SÍ | — | NO |

**PK:** `SERVICIOS_ORDEN_PK` (id_servicios_orden)

**FK (hacia):**
- `SERVICIOS_ORDEN_ORDEN_TRABAJO_FK`: `id_orden_trabajo` → `ORDEN_TRABAJO.id_orden_trabajo` (obligatoria)
- `SERVICIOS_ORDEN_SERVICIO_FK`: `id_servicio` → `SERVICIO.id_servicio` (opcional)

### CLIENTE

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_cliente` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `nombre` | VARCHAR | VARCHAR(n) | NO | — | NO |
| 3 | `numero_telefono` | NUMERIC | NUMERIC(p,s) | NO | — | NO |
| 4 | `correo` | VARCHAR | VARCHAR(n) | NO | — | NO |
| 5 | `direccion` | VARCHAR | VARCHAR(n) | SÍ | — | NO |
| 6 | `rut` | VARCHAR | VARCHAR(n) | SÍ | — | NO |
| 7 | `id_empresa` | BIGINT | BIGINT | NO | — | NO |
| 8 | `activo` | BOOLEAN | BOOLEAN | NO | true | NO |

**PK:** `CLIENTE_PK` (id_cliente)
**UNIQUE:** `UQ_CLIENTE_EMPRESA_RUT` (id_empresa, rut)

**FK (hacia):**
- `CLIENTE_EMPRESA_FK`: `id_empresa` → `EMPRESA.id_empresa` (obligatoria)

### HISTORIAL_ORDEN_TRABAJO

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_historial_ot` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `estado_anterior` | VARCHAR | VARCHAR(n) | NO | — | NO |
| 3 | `fecha_cambio` | DATE | DATE | NO | — | NO |
| 4 | `observacion` | TEXT | TEXT | SÍ | — | NO |
| 5 | `id_orden_trabajo` | BIGINT | BIGINT | NO | — | NO |

**PK:** `HISTORIAL_ORDEN_TRABAJO_PK` (id_historial_ot)

**FK (hacia):**
- `HISTORIAL_ORDEN_TRABAJO_ORDEN_TRABAJO_FK`: `id_orden_trabajo` → `ORDEN_TRABAJO.id_orden_trabajo` (obligatoria)

### ESTADO_ORDEN

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_estado_orden` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `nombre_estado` | VARCHAR | VARCHAR(n) | NO | — | NO |
| 3 | `descripcion` | TEXT | TEXT | SÍ | — | NO |
| 4 | `id_orden_trabajo` | BIGINT | BIGINT | NO | — | NO |

**PK:** `ESTADO_ORDEN_PK` (id_estado_orden)

**FK (hacia):**
- `ESTAD0_ORDEN_ORDEN_TRABAJO_FK`: `id_orden_trabajo` → `ORDEN_TRABAJO.id_orden_trabajo` (obligatoria)

### USUARIO

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_usuario` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `nombre_usuario` | VARCHAR | VARCHAR(n) | NO | — | NO |
| 3 | `passwd` | VARCHAR | VARCHAR(n) | NO | — | NO |
| 4 | `correo` | VARCHAR | VARCHAR(n) | NO | — | NO |
| 5 | `id_empresa` | BIGINT | BIGINT | NO | — | NO |
| 6 | `rol` | VARCHAR | VARCHAR(20) | NO | 'operador' | NO |
| 7 | `activo` | BOOLEAN | BOOLEAN | NO | true | NO |
| 8 | `creado_en` | TIMESTAMPTZ | TIMESTAMPTZ | NO | now() | NO |

**PK:** `USUARIO_PK` (id_usuario)

**FK (hacia):**
- `USUARIO_EMPRESA_FK`: `id_empresa` → `EMPRESA.id_empresa` (obligatoria)

### PLAN_SUSCRIPCION

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_plan` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `nombre_plan` | VARCHAR | VARCHAR(60) | NO | — | NO |
| 3 | `descripcion` | TEXT | TEXT | SÍ | — | NO |
| 4 | `precio` | NUMERIC | NUMERIC(12,2) | NO | — | NO |
| 5 | `moneda` | CHAR | CHAR(3) | NO | 'CLP' | NO |
| 6 | `duracion_dias` | INTEGER | INTEGER | NO | — | NO |
| 7 | `activo` | BOOLEAN | BOOLEAN | NO | true | NO |
| 8 | `creado_en` | TIMESTAMPTZ | TIMESTAMPTZ | NO | now() | NO |

**PK:** `PLAN_SUSCRIPCION_PK` (id_plan)
**UNIQUE:** `UQ_PLAN_SUSCRIPCION_NOMBRE` (nombre_plan)

### ESTADO

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_estado` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `nombre_estado` | VARCHAR | VARCHAR(n) | NO | — | NO |
| 3 | `descripcion` | TEXT | TEXT | SÍ | — | NO |

**PK:** `ESTADO_PK` (id_estado)

### HISTORIAL_PAGOS

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_historial_pago` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `monto_registrado` | NUMERIC | NUMERIC(p,s) | NO | — | NO |
| 3 | `estado_pago` | BOOLEAN | BOOLEAN | NO | — | NO |
| 4 | `fecha_registro` | DATE | DATE | NO | — | NO |
| 5 | `motivo_cambio` | TEXT | TEXT | SÍ | — | NO |
| 6 | `id_accion` | BIGINT | BIGINT | NO | — | NO |
| 7 | `id_pago` | BIGINT | BIGINT | NO | — | NO |

**PK:** `HISTORIAL_PAGOS_PK` (id_historial_pago)

**FK (hacia):**
- `HISTORIAL_PAGOS_PAGO_FK`: `id_pago` → `PAGO.id_pago` (obligatoria)
- `HISTORIAL_PAGOS_ACCION_FK`: `id_accion` → `ACCION.id_accion` (obligatoria)

### SERVICIO

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_servicio` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `id_empresa` | BIGINT | BIGINT | NO | — | NO |
| 3 | `nombre` | VARCHAR | VARCHAR(100) | NO | — | NO |
| 4 | `descripcion` | TEXT | TEXT | SÍ | — | NO |
| 5 | `tipo_mantenimiento` | VARCHAR | VARCHAR(20) | SÍ | — | NO |
| 6 | `duracion_estimada_min` | INTEGER | INTEGER | SÍ | — | NO |
| 7 | `precio_mano_obra` | NUMERIC | NUMERIC(12,2) | NO | — | NO |
| 8 | `incluye_repuestos` | BOOLEAN | BOOLEAN | NO | false | NO |
| 9 | `activo` | BOOLEAN | BOOLEAN | NO | true | NO |
| 10 | `creado_en` | TIMESTAMPTZ | TIMESTAMPTZ | NO | now() | NO |

**PK:** `SERVICIO_PK` (id_servicio)

**FK (hacia):**
- `SERVICIO_EMPRESA_FK`: `id_empresa` → `EMPRESA.id_empresa` (obligatoria)

### SUSCRIPCION

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_suscripcion` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `id_empresa` | BIGINT | BIGINT | NO | — | NO |
| 3 | `id_plan` | BIGINT | BIGINT | NO | — | NO |
| 4 | `id_estado` | BIGINT | BIGINT | NO | — | NO |
| 5 | `fecha_inicio` | DATE | DATE | NO | — | NO |
| 6 | `fecha_fin` | DATE | DATE | NO | — | NO |
| 7 | `monto_pactado` | NUMERIC | NUMERIC(12,2) | NO | — | NO |
| 8 | `renovacion_automatica` | BOOLEAN | BOOLEAN | NO | false | NO |
| 9 | `creado_en` | TIMESTAMPTZ | TIMESTAMPTZ | NO | now() | NO |

**PK:** `SUSCRIPCION_PK` (id_suscripcion)

**FK (hacia):**
- `SUSCRIPCION_EMPRESA_FK`: `id_empresa` → `EMPRESA.id_empresa` (obligatoria)
- `SUSCRIPCION_ESTADO_FK`: `id_estado` → `ESTADO_SUSCRIPCION.id_estado` (obligatoria)
- `SUSCRIPCION_PLAN_FK`: `id_plan` → `PLAN_SUSCRIPCION.id_plan` (obligatoria)

### VEHICULO

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_vehiculo` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `id_marca` | BIGINT | BIGINT | NO | — | NO |
| 3 | `id_cliente` | BIGINT | BIGINT | NO | — | NO |
| 4 | `kilometraje` | INTEGER | INTEGER | SÍ | — | NO |
| 5 | `es_a_combustion` | BOOLEAN | BOOLEAN | NO | — | NO |
| 6 | `es_manual` | BOOLEAN | BOOLEAN | NO | — | NO |
| 7 | `patente` | VARCHAR | VARCHAR(n) | NO | — | NO |
| 8 | `anio_fabricacion` | DATE | DATE | SÍ | — | NO |
| 9 | `id_modelo` | BIGINT | BIGINT | NO | — | NO |
| 10 | `es_automovil` | BOOLEAN | BOOLEAN | NO | — | NO |
| 11 | `color` | VARCHAR | VARCHAR(30) | SÍ | — | NO |
| 12 | `estado_taller` | VARCHAR | VARCHAR(20) | SÍ | — | NO |
| 13 | `activo` | BOOLEAN | BOOLEAN | NO | true | NO |

**PK:** `VEHICULO_PK` (id_vehiculo)
**CHECK:** `VEHICULO_ESTADO_TALLER_CK` (`estado_taller IS NULL OR estado_taller IN ('en_espera','en_taller','listo','entregado')`)
**UNIQUE parcial:** `VEHICULO_PATENTE_ACTIVA_UQ` (`lower(patente)` WHERE `activo = true`)

**FK (hacia):**
- `VEHICULO_MARCA_FK`: `id_marca` → `MARCA.id_marca` (obligatoria)
- `VEHICULO_CLIENTE_FK`: `id_cliente` → `CLIENTE.id_cliente` (obligatoria)
- `VEHICULO_MODELO_FK`: `id_modelo` → `MODELO.id_modelo` (obligatoria)
- `VEHICULO_MODELO_MARCA_TIPO_FK`: (`id_modelo`, `id_marca`, `es_automovil`) → `MODELO` (`id_modelo`, `id_marca`, `es_automovil`) (obligatoria)

### EVENTO_HISTORIAL

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_evento_historial` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `id_empresa` | BIGINT | BIGINT | NO | — | NO |
| 3 | `id_usuario` | BIGINT | BIGINT | NO | — | NO |
| 4 | `id_accion` | BIGINT | BIGINT | NO | — | NO |
| 5 | `entidad` | VARCHAR | VARCHAR(40) | NO | — | NO |
| 6 | `id_entidad` | BIGINT | BIGINT | NO | — | NO |
| 7 | `detalle` | TEXT | TEXT | SÍ | — | NO |
| 8 | `fecha_hora` | TIMESTAMPTZ | TIMESTAMPTZ | NO | now() | NO |

**PK:** `EVENTO_HISTORIAL_PK` (id_evento_historial)

**FK (hacia):**
- `EVENTO_HISTORIAL_USUARIO_FK`: `id_usuario` → `USUARIO.id_usuario` (obligatoria)
- `EVENTO_HISTORIAL_ACCION_FK`: `id_accion` → `ACCION.id_accion` (obligatoria)
- `EVENTO_HISTORIAL_EMPRESA_FK`: `id_empresa` → `EMPRESA.id_empresa` (obligatoria)

### REPUESTOS

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_repuesto` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `nombre_repuesto` | VARCHAR | VARCHAR(n) | NO | — | NO |
| 3 | `descripcion` | TEXT | TEXT | SÍ | — | NO |
| 4 | `id_orden_trabajo` | BIGINT | BIGINT | NO | — | NO |
| 5 | `cantidad` | NUMERIC | NUMERIC(p,s) | NO | — | NO |
| 6 | `valor_unitario` | NUMERIC | NUMERIC(p,s) | NO | — | NO |

**PK:** `REPUESTOS_PK` (id_repuesto)

**FK (hacia):**
- `REPUESTOS_ORDEN_TRABAJO_FK`: `id_orden_trabajo` → `ORDEN_TRABAJO.id_orden_trabajo` (obligatoria)

### PAGO

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_pago` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `codigo_pago` | NUMERIC | NUMERIC(p,s) | NO | — | NO |
| 3 | `id_orden_trabajo` | BIGINT | BIGINT | NO | — | NO |
| 4 | `pagado` | BOOLEAN | BOOLEAN | NO | — | NO |
| 5 | `id_metodo_pago` | BIGINT | BIGINT | NO | — | NO |
| 6 | `monto_a_pagar` | NUMERIC | NUMERIC(p,s) | NO | — | NO |
| 7 | `fecha_pago` | DATE | DATE | NO | — | NO |
| 8 | `id_empresa` | BIGINT | BIGINT | SÍ | — | NO |

**PK:** `PAGO_PK` (id_pago)

**FK (hacia):**
- `PAGO_ORDEN_TRABAJO_FK`: `id_orden_trabajo` → `ORDEN_TRABAJO.id_orden_trabajo` (obligatoria)
- `PAGO_METODO_DE_PAGO_FK`: `id_metodo_pago` → `METODO_DE_PAGO.id_metodo_pago` (obligatoria)
- `PAGO_EMPRESA_FK`: `id_empresa` → `EMPRESA.id_empresa` (opcional)

### METODO_DE_PAGO

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_metodo_pago` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `nombre_metodo` | VARCHAR | VARCHAR(n) | NO | — | NO |
| 3 | `descripcion` | TEXT | TEXT | SÍ | — | NO |

**PK:** `METODO_DE_PAGO_PK` (id_metodo_pago)

### EMPRESA

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_empresa` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `nombre_empresa` | VARCHAR | VARCHAR(60) | NO | — | NO |
| 3 | `razon_social` | VARCHAR | VARCHAR(100) | NO | — | NO |
| 4 | `correo` | VARCHAR | VARCHAR(150) | NO | — | NO |
| 5 | `estado_empresa` | BIGINT | BIGINT | NO | — | NO |
| 6 | `fecha_ultimo_pago` | DATE | DATE | NO | CURRENT_DATE | NO |
| 7 | `hora_ultimo_pago` | TIMESTAMPTZ | TIMESTAMPTZ | NO | now() | NO |

**PK:** `EMPRESA_PK` (id_empresa)

**FK (hacia):**
- `EMPRESA_ESTADO_EMPRESA_FK`: `estado_empresa` → `ESTADO_EMPRESA.id_estado` (obligatoria)

### PAGO_SUSCRIPCION

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_pago_suscripcion` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `id_suscripcion` | BIGINT | BIGINT | NO | — | NO |
| 3 | `id_metodo_pago` | BIGINT | BIGINT | NO | — | NO |
| 4 | `monto` | NUMERIC | NUMERIC(12,2) | NO | — | NO |
| 5 | `fecha_pago` | DATE | DATE | NO | CURRENT_DATE | NO |
| 6 | `hora_pago` | TIMESTAMPTZ | TIMESTAMPTZ | NO | now() | NO |
| 7 | `referencia` | VARCHAR | VARCHAR(100) | SÍ | — | NO |

**PK:** `PAGO_SUSCRIPCION_PK` (id_pago_suscripcion)

**FK (hacia):**
- `PAGO_SUSCRIPCION_METODO_DE_PAGO_FK`: `id_metodo_pago` → `METODO_DE_PAGO.id_metodo_pago` (obligatoria)
- `PAGO_SUSCRIPCION_SUSCRIPCION_FK`: `id_suscripcion` → `SUSCRIPCION.id_suscripcion` (obligatoria)

### EMPLEADO

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_empleado` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `nombre_mecanico` | VARCHAR | VARCHAR(n) | NO | — | NO |
| 3 | `id_empresa` | BIGINT | BIGINT | NO | — | NO |
| 4 | `cargo` | VARCHAR | VARCHAR(20) | SÍ | — | NO |
| 5 | `especialidad` | VARCHAR | VARCHAR(60) | SÍ | — | NO |
| 6 | `id_turno` | BIGINT | BIGINT | SÍ | — | NO |
| 7 | `telefono` | VARCHAR | VARCHAR(20) | SÍ | — | NO |
| 8 | `correo` | VARCHAR | VARCHAR(100) | SÍ | — | NO |
| 9 | `estado_personal` | VARCHAR | VARCHAR(20) | SÍ | — | NO |
| 10 | `activo` | BOOLEAN | BOOLEAN | NO | true | NO |
| 11 | `fecha_ingreso` | DATE | DATE | SÍ | — | NO |

**PK:** `EMPLEADO_PK` (id_empleado)

**FK (hacia):**
- `EMPLEADO_TURNO_FK`: `id_turno` → `TURNO.id_turno` (opcional)
- `EMPLEADO_EMPRESA_FK`: `id_empresa` → `EMPRESA.id_empresa` (obligatoria)

### TURNO

| # | Columna | Tipo lógico | PostgreSQL | Nulo | Default | Identity |
|---|---|---|---|---|---|---|
| 1 | `id_turno` | BIGINT | BIGINT | NO | — | SÍ |
| 2 | `nombre_turno` | VARCHAR | VARCHAR(50) | NO | — | NO |
| 3 | `hora_inicio` | TIME | TIME | NO | — | NO |
| 4 | `hora_fin` | TIME | TIME | NO | — | NO |

**PK:** `TURNO_PK` (id_turno)
