# Base de datos física — estructura completa (estado inicial, antes de la migración)

- Motor: PostgreSQL 17.12
- Base: `sistema_agenda_y_clientes_mecanico`
- Conexión: usuario `dsh_agent`
- Extraído: 2026-12-11 16:52 UTC

## Resumen

- Tablas: **24**
- Relaciones (FK): **26**
- Filas totales: **21**

> Nota: `usuario.passwd` se muestra enmascarado; los hashes reales no se exponen.

## Tablas

### accion

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_accion` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_accion` | VARCHAR(50) | NO | — | NO |
| 3 | `descripcion` | TEXT | SÍ | — | NO |

**PK:** `accion_pk` (id_accion)

**Índices:** `accion_pk`

### agenda

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_agenda` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `fecha_agenda` | DATE | NO | — | NO |
| 3 | `hora_agenda` | TIMESTAMPTZ | NO | — | NO |
| 4 | `id_vehiculo` | BIGINT | NO | — | NO |
| 5 | `id_estado` | BIGINT | NO | — | NO |
| 6 | `id_motivo` | BIGINT | NO | — | NO |
| 7 | `id_orden_trabajo` | BIGINT | SÍ | — | NO |

**PK:** `agenda_pk` (id_agenda)

**FK (hacia):**
- `agenda_estado_fk`: `id_estado` → `estado.id_estado` (ON DELETE NO ACTION)
- `agenda_motivo_fk`: `id_motivo` → `motivo.id_motivo` (ON DELETE NO ACTION)
- `agenda_orden_trabajo_fk`: `id_orden_trabajo` → `orden_trabajo.id_orden_trabajo` (ON DELETE NO ACTION)
- `agenda_vehiculo_fk`: `id_vehiculo` → `vehiculo.id_vehiculo` (ON DELETE NO ACTION)

**Índices:** `agenda_idx`, `agenda_pk`

### cliente

- Dueño: `equipo_dev` · Filas: **2**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_cliente` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre` | VARCHAR(100) | NO | — | NO |
| 3 | `numero_telefono` | INTEGER | SÍ | — | NO |
| 4 | `correo` | VARCHAR(150) | SÍ | — | NO |
| 5 | `direccion` | VARCHAR(200) | SÍ | — | NO |
| 6 | `rut` | VARCHAR(15) | NO | — | NO |
| 7 | `id_empresa` | BIGINT | NO | — | NO |

**PK:** `cliente_pk` (id_cliente)

**FK (hacia):**
- `cliente_empresa_fk`: `id_empresa` → `empresa.id_empresa` (ON DELETE NO ACTION)

**Índices:** `cliente_pk`

**Datos:**

| id_cliente | nombre | numero_telefono | correo | direccion | rut | id_empresa |
|---|---|---|---|---|---|---|
| 3 | benjamindickson | 99165243 | benjaminisraeli@gmail.com | callesiempreviva67 | 164455299 | 9 |
| 8 | nicole | 9999999 | hermosisima@gmail.com | halloween | 329871498 | 8 |

### empresa

- Dueño: `equipo_dev` · Filas: **8**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_empresa` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_empresa` | VARCHAR(60) | SÍ | — | NO |
| 3 | `razon_social` | VARCHAR(100) | SÍ | — | NO |
| 4 | `correo` | VARCHAR(150) | SÍ | — | NO |
| 5 | `estado_empresa` | BIGINT | SÍ | — | NO |
| 6 | `fecha_ultimo_pago` | DATE | NO | CURRENT_DATE | NO |
| 7 | `hora_ultimo_pago` | TIMESTAMPTZ | NO | now() | NO |

**PK:** `pk_empresa` (id_empresa)

**FK (hacia):**
- `fk_empresa_estado_empresa`: `estado_empresa` → `estado_empresa.id_estado` (ON DELETE NO ACTION)

**Índices:** `pk_empresa`

**Datos:**

| id_empresa | nombre_empresa | razon_social | correo | estado_empresa | fecha_ultimo_pago | hora_ultimo_pago |
|---|---|---|---|---|---|---|
| 1 | test1 | testing | admin@admin.cl | 1 | 2026-12-11 | 2026-12-11 01:49:02.153264+00:00 |
| 3 | test2 | testing | admin@admin.cl | 2 | 2026-12-11 | 2026-12-11 01:49:02.153264+00:00 |
| 5 | empresita del moises | empresita | asdasd@gmail.com | 2 | 2026-12-11 | 2026-12-11 01:49:02.153264+00:00 |
| 6 | Corp Test | corp test s.a. | corp@test.cl | 2 | 2026-12-11 | 2026-12-11 01:49:02.153264+00:00 |
| 7 | gasparroma | lgtbq+ | gaspar@gaspar.cl | 2 | 2026-12-11 | 2026-12-11 01:49:02.153264+00:00 |
| 8 | asd123 | asd123 | asdasd@gmail.com | 1 | 2026-12-10 | 2026-12-11 02:21:10.970988+00:00 |
| 9 | Espigal | alimento | espigal@gmail.com | 1 | 2026-12-10 | 2026-12-11 02:30:53.222356+00:00 |
| 10 | asdasd | asdasd | asd@asd.cl | 2 | 2026-12-10 | 2026-12-11 02:57:02.635850+00:00 |

### estado

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_estado` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_estado` | VARCHAR(50) | NO | — | NO |
| 3 | `descripcion` | TEXT | SÍ | — | NO |

**PK:** `estado_pk` (id_estado)

**Índices:** `estado_pk`

### estado_empresa

- Dueño: `equipo_dev` · Filas: **3**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_estado` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_estado` | VARCHAR(50) | SÍ | — | NO |
| 3 | `descripcion` | VARCHAR(255) | SÍ | — | NO |

**PK:** `pk_estado_empresa` (id_estado)
**UNIQUE:** `uq_nombre_estado` (nombre_estado)

**Índices:** `pk_estado_empresa`, `uq_nombre_estado`

**Datos:**

| id_estado | nombre_estado | descripcion |
|---|---|---|
| 1 | nuevo | Cuenta recién registrada sin suscripción pagada |
| 2 | activo | Suscripción vigente con acceso completo al sistema |
| 3 | impago | Suscripción vencida, requiere pago para reactivar el servicio |

### estado_orden

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_estado_orden` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_estado` | VARCHAR(50) | NO | — | NO |
| 3 | `descripcion` | TEXT | SÍ | — | NO |
| 4 | `id_orden_trabajo` | BIGINT | NO | — | NO |

**PK:** `estado_orden_pk` (id_estado_orden)

**FK (hacia):**
- `estado_orden_ot_fk`: `id_orden_trabajo` → `orden_trabajo.id_orden_trabajo` (ON DELETE NO ACTION)

**Índices:** `estado_orden_pk`

### estado_suscripcion

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_estado` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_estado` | VARCHAR(30) | NO | — | NO |
| 3 | `descripcion` | VARCHAR(255) | SÍ | — | NO |

**PK:** `estado_suscripcion_pk` (id_estado)
**UNIQUE:** `uq_estado_suscripcion_nombre` (nombre_estado)

**Índices:** `estado_suscripcion_pk`, `uq_estado_suscripcion_nombre`

### historial_orden_trabajo

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_historial_ot` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `estado_anterior` | VARCHAR(50) | NO | — | NO |
| 3 | `fecha_cambio` | DATE | NO | — | NO |
| 4 | `observacion` | TEXT | SÍ | — | NO |
| 5 | `id_orden_trabajo` | BIGINT | NO | — | NO |

**PK:** `historial_orden_trabajo_pk` (id_historial_ot)

**FK (hacia):**
- `historial_ot_ot_fk`: `id_orden_trabajo` → `orden_trabajo.id_orden_trabajo` (ON DELETE NO ACTION)

**Índices:** `historial_orden_trabajo_pk`

### historial_pagos

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_historial_pago` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `monto_registrado` | NUMERIC(12,2) | NO | — | NO |
| 3 | `estado_pago` | BOOLEAN | NO | — | NO |
| 4 | `fecha_registro` | DATE | NO | — | NO |
| 5 | `motivo_cambio` | TEXT | SÍ | — | NO |
| 6 | `id_accion` | BIGINT | NO | — | NO |
| 7 | `id_pago` | BIGINT | NO | — | NO |

**PK:** `historial_pagos_pk` (id_historial_pago)

**FK (hacia):**
- `historial_pagos_accion_fk`: `id_accion` → `accion.id_accion` (ON DELETE NO ACTION)
- `historial_pagos_pago_fk`: `id_pago` → `pago.id_pago` (ON DELETE NO ACTION)

**Índices:** `historial_pagos_pk`

### marca

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_marca` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_marca` | VARCHAR(20) | SÍ | — | NO |
| 3 | `descripcion` | TEXT | SÍ | — | NO |

**PK:** `marca_pk` (id_marca)

**Índices:** `marca_pk`

### mecanico

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_mecanico` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_mecanico` | VARCHAR(50) | NO | — | NO |

**PK:** `mecanico_pk` (id_mecanico)

**Índices:** `mecanico_pk`

### metodo_de_pago

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_metodo_pago` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_metodo` | VARCHAR(50) | NO | — | NO |
| 3 | `descripcion` | TEXT | SÍ | — | NO |

**PK:** `metodo_de_pago_pk` (id_metodo_pago)

**Índices:** `metodo_de_pago_pk`

### modelo

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_modelo` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_modelo` | VARCHAR(20) | NO | — | NO |
| 3 | `descripcion` | TEXT | SÍ | — | NO |

**PK:** `modelo_pk` (id_modelo)

**Índices:** `modelo_pk`

### motivo

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_motivo` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_motivo` | VARCHAR(100) | NO | — | NO |
| 3 | `descripcion` | TEXT | SÍ | — | NO |

**PK:** `motivo_pk` (id_motivo)

**Índices:** `motivo_pk`

### orden_trabajo

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_orden_trabajo` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `fecha_ingreso` | DATE | NO | — | NO |
| 3 | `fecha_entrega` | DATE | SÍ | — | NO |
| 4 | `diagnostico` | TEXT | SÍ | — | NO |
| 5 | `kilometraje_entrada` | INTEGER | NO | — | NO |
| 6 | `id_vehiculo` | BIGINT | NO | — | NO |
| 7 | `id_agenda` | BIGINT | SÍ | — | NO |
| 8 | `id_mecanico` | BIGINT | NO | — | NO |

**PK:** `orden_trabajo_pk` (id_orden_trabajo)

**FK (hacia):**
- `orden_trabajo_agenda_fk`: `id_agenda` → `agenda.id_agenda` (ON DELETE NO ACTION)
- `orden_trabajo_mecanico_fk`: `id_mecanico` → `mecanico.id_mecanico` (ON DELETE NO ACTION)
- `orden_trabajo_vehiculo_fk`: `id_vehiculo` → `vehiculo.id_vehiculo` (ON DELETE NO ACTION)

**Índices:** `orden_trabajo_idx`, `orden_trabajo_pk`

### pago

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_pago` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `codigo_pago` | BIGINT | NO | — | NO |
| 3 | `id_orden_trabajo` | BIGINT | NO | — | NO |
| 4 | `pagado` | BOOLEAN | NO | — | NO |
| 5 | `id_metodo_pago` | BIGINT | NO | — | NO |
| 6 | `monto_a_pagar` | NUMERIC(12,2) | NO | — | NO |
| 7 | `fecha_pago` | DATE | SÍ | — | NO |

**PK:** `pago_pk` (id_pago)

**FK (hacia):**
- `pago_metodo_de_pago_fk`: `id_metodo_pago` → `metodo_de_pago.id_metodo_pago` (ON DELETE NO ACTION)
- `pago_orden_trabajo_fk`: `id_orden_trabajo` → `orden_trabajo.id_orden_trabajo` (ON DELETE NO ACTION)

**Índices:** `pago_pk`

### pago_suscripcion

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_pago_suscripcion` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `id_suscripcion` | BIGINT | NO | — | NO |
| 3 | `id_metodo_pago` | BIGINT | NO | — | NO |
| 4 | `monto` | NUMERIC(12,2) | NO | — | NO |
| 5 | `fecha_pago` | DATE | NO | CURRENT_DATE | NO |
| 6 | `hora_pago` | TIMESTAMPTZ | NO | now() | NO |
| 7 | `referencia` | VARCHAR(100) | SÍ | — | NO |

**PK:** `pago_suscripcion_pk` (id_pago_suscripcion)

**FK (hacia):**
- `pago_suscripcion_metodo_de_pago_fk`: `id_metodo_pago` → `metodo_de_pago.id_metodo_pago` (ON DELETE NO ACTION)
- `pago_suscripcion_suscripcion_fk`: `id_suscripcion` → `suscripcion.id_suscripcion` (ON DELETE NO ACTION)

**Índices:** `pago_suscripcion_metodo_idx`, `pago_suscripcion_pk`, `pago_suscripcion_suscripcion_idx`, `uq_pago_suscripcion_referencia`

### plan_suscripcion

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_plan` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_plan` | VARCHAR(60) | NO | — | NO |
| 3 | `descripcion` | TEXT | SÍ | — | NO |
| 4 | `precio` | NUMERIC(12,2) | NO | — | NO |
| 5 | `moneda` | CHAR(3) | NO | 'CLP'::bpchar | NO |
| 6 | `duracion_dias` | INTEGER | NO | — | NO |
| 7 | `activo` | CHAR(1) | NO | 'S'::bpchar | NO |
| 8 | `creado_en` | TIMESTAMPTZ | NO | now() | NO |

**PK:** `plan_suscripcion_pk` (id_plan)
**UNIQUE:** `uq_plan_suscripcion_nombre` (nombre_plan)

**Índices:** `plan_suscripcion_pk`, `uq_plan_suscripcion_nombre`

### repuestos

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_repuesto` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_repuesto` | VARCHAR(100) | NO | — | NO |
| 3 | `descripcion` | TEXT | SÍ | — | NO |
| 4 | `id_orden_trabajo` | BIGINT | NO | — | NO |
| 5 | `cantidad` | INTEGER | NO | — | NO |
| 6 | `valor_unitario` | NUMERIC(12,2) | NO | — | NO |

**PK:** `repuestos_pk` (id_repuesto)

**FK (hacia):**
- `repuestos_orden_trabajo_fk`: `id_orden_trabajo` → `orden_trabajo.id_orden_trabajo` (ON DELETE NO ACTION)

**Índices:** `repuestos_pk`

### servicios_orden

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_detalle` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_servicio` | VARCHAR(100) | NO | — | NO |
| 3 | `valor_servicio` | NUMERIC(12,2) | NO | — | NO |
| 4 | `descripcion` | TEXT | SÍ | — | NO |
| 5 | `id_orden_trabajo` | BIGINT | NO | — | NO |

**PK:** `servicios_orden_pk` (id_detalle)

**FK (hacia):**
- `servicios_orden_ot_fk`: `id_orden_trabajo` → `orden_trabajo.id_orden_trabajo` (ON DELETE NO ACTION)

**Índices:** `servicios_orden_pk`

### suscripcion

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_suscripcion` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `id_empresa` | BIGINT | NO | — | NO |
| 3 | `id_plan` | BIGINT | NO | — | NO |
| 4 | `id_estado` | BIGINT | NO | — | NO |
| 5 | `fecha_inicio` | DATE | NO | — | NO |
| 6 | `fecha_fin` | DATE | NO | — | NO |
| 7 | `monto_pactado` | NUMERIC(12,2) | NO | — | NO |
| 8 | `renovacion_automatica` | CHAR(1) | NO | 'N'::bpchar | NO |
| 9 | `creado_en` | TIMESTAMPTZ | NO | now() | NO |

**PK:** `suscripcion_pk` (id_suscripcion)

**FK (hacia):**
- `suscripcion_empresa_fk`: `id_empresa` → `empresa.id_empresa` (ON DELETE NO ACTION)
- `suscripcion_estado_fk`: `id_estado` → `estado_suscripcion.id_estado` (ON DELETE NO ACTION)
- `suscripcion_plan_fk`: `id_plan` → `plan_suscripcion.id_plan` (ON DELETE NO ACTION)

**Índices:** `suscripcion_empresa_idx`, `suscripcion_estado_idx`, `suscripcion_pk`, `suscripcion_plan_idx`, `uq_suscripcion_activa`

### usuario

- Dueño: `equipo_dev` · Filas: **8**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_usuario` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_usuario` | VARCHAR(50) | NO | — | NO |
| 3 | `passwd` | VARCHAR(255) | NO | — | NO |
| 4 | `correo` | VARCHAR(100) | NO | — | NO |
| 5 | `id_empresa` | BIGINT | SÍ | — | NO |

**PK:** `usuario_pk` (id_usuario)

**FK (hacia):**
- `fk_usuario_empresa`: `id_empresa` → `empresa.id_empresa` (ON DELETE NO ACTION)

**Índices:** `usuario_pk`

**Datos:**

| id_usuario | nombre_usuario | passwd | correo | id_empresa |
|---|---|---|---|---|
| 1 | Admin | <bcrypt-hash> | admin@admin.cl | 1 |
| 2 | Admin23 | <bcrypt-hash> | admin@admin.cl | 3 |
| 4 | moisesAdmin | <bcrypt-hash> | asdasd@gmail.com | 5 |
| 5 | adminCorp | <bcrypt-hash> | corp@test.cl | 6 |
| 6 | benjita1 | <bcrypt-hash> | benjitaelmas@loquito.cl | 7 |
| 7 | moises | <bcrypt-hash> | asdasd@gmail.com | 8 |
| 8 | jose | <bcrypt-hash> | josemartinez@gmail.com | 9 |
| 9 | asd | <bcrypt-hash> | asd@asdasd.cl | 10 |

### vehiculo

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_vehiculo` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `id_marca` | BIGINT | NO | — | NO |
| 3 | `id_cliente` | BIGINT | NO | — | NO |
| 4 | `kilometraje` | INTEGER | SÍ | — | NO |
| 5 | `es_a_combustion` | BOOLEAN | NO | — | NO |
| 6 | `es_manual` | BOOLEAN | NO | — | NO |
| 7 | `patente` | VARCHAR(15) | NO | — | NO |
| 8 | `anio_fabricacion` | DATE | SÍ | — | NO |
| 9 | `id_modelo` | BIGINT | NO | — | NO |
| 10 | `es_automovil` | BOOLEAN | NO | — | NO |

**PK:** `vehiculo_pk` (id_vehiculo)

**FK (hacia):**
- `vehiculo_cliente_fk`: `id_cliente` → `cliente.id_cliente` (ON DELETE NO ACTION)
- `vehiculo_marca_fk`: `id_marca` → `marca.id_marca` (ON DELETE NO ACTION)
- `vehiculo_modelo_fk`: `id_modelo` → `modelo.id_modelo` (ON DELETE NO ACTION)

**Índices:** `vehiculo_pk`
