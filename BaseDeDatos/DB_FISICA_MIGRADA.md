# Base de datos física — estructura completa (estado MIGRADO)

- Motor: PostgreSQL 17.12
- Base: `sistema_agenda_y_clientes_mecanico`
- Conexión: usuario `dsh_agent`
- Origen: migración desde el modelo relacional (`BaseDeDatos/DB.dmd`)
- Extraído: 2026-12-11 16:53 UTC
- Actualizado: 2026-12-12 (catálogos de vehículos, coherencia marca/modelo/tipo y restricciones)

## Resumen

- Tablas: **30**
- Relaciones (FK): **40**
- Filas totales: **159**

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
| 8 | `hora_fin` | TIMESTAMPTZ | SÍ | — | NO |

**PK:** `agenda_pk` (id_agenda)

**FK (hacia):**
- `agenda_estado_fk`: `id_estado` → `estado.id_estado` (ON DELETE NO ACTION)
- `agenda_motivo_fk`: `id_motivo` → `motivo.id_motivo` (ON DELETE NO ACTION)
- `agenda_orden_trabajo_fk`: `id_orden_trabajo` → `orden_trabajo.id_orden_trabajo` (ON DELETE NO ACTION)
- `agenda_vehiculo_fk`: `id_vehiculo` → `vehiculo.id_vehiculo` (ON DELETE NO ACTION)

**Índices:** `agenda_idx`, `agenda_pk`

### categoria_gasto

- Dueño: `dsh_agent` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_categoria_gasto` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre` | VARCHAR(60) | NO | — | NO |
| 3 | `descripcion` | TEXT | SÍ | — | NO |

**PK:** `categoria_gasto_pk` (id_categoria_gasto)

**Índices:** `categoria_gasto_pk`

### cliente

- Dueño: `equipo_dev` · Filas: **2**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_cliente` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre` | VARCHAR(100) | NO | — | NO |
| 3 | `numero_telefono` | INTEGER | NO | — | NO |
| 4 | `correo` | VARCHAR(150) | NO | — | NO |
| 5 | `direccion` | VARCHAR(200) | SÍ | — | NO |
| 6 | `rut` | VARCHAR(15) | SÍ | — | NO |
| 7 | `id_empresa` | BIGINT | NO | — | NO |
| 8 | `activo` | BOOLEAN | NO | true | NO |

**PK:** `cliente_pk` (id_cliente)
**UNIQUE:** `uq_cliente_empresa_rut` (id_empresa, rut)

**FK (hacia):**
- `cliente_empresa_fk`: `id_empresa` → `empresa.id_empresa` (ON DELETE NO ACTION)

**Índices:** `cliente_pk`, `uq_cliente_empresa_rut`

**Datos:**

| id_cliente | nombre | numero_telefono | correo | direccion | rut | id_empresa | activo |
|---|---|---|---|---|---|---|---|
| 3 | benjamindickson | 99165243 | benjaminisraeli@gmail.com | callesiempreviva67 | 164455299 | 9 | True |
| 8 | nicole | 9999999 | hermosisima@gmail.com | halloween | 329871498 | 8 | True |

### empleado

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_empleado` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_mecanico` | VARCHAR(50) | NO | — | NO |
| 3 | `id_empresa` | BIGINT | NO | — | NO |
| 4 | `cargo` | VARCHAR(20) | SÍ | — | NO |
| 5 | `especialidad` | VARCHAR(60) | SÍ | — | NO |
| 6 | `id_turno` | BIGINT | SÍ | — | NO |
| 7 | `telefono` | VARCHAR(20) | SÍ | — | NO |
| 8 | `correo` | VARCHAR(100) | SÍ | — | NO |
| 9 | `estado_personal` | VARCHAR(20) | SÍ | — | NO |
| 10 | `activo` | BOOLEAN | NO | true | NO |
| 11 | `fecha_ingreso` | DATE | SÍ | — | NO |

**PK:** `empleado_pk` (id_empleado)

**FK (hacia):**
- `empleado_empresa_fk`: `id_empresa` → `empresa.id_empresa` (ON DELETE NO ACTION)
- `empleado_turno_fk`: `id_turno` → `turno.id_turno` (ON DELETE NO ACTION)

**Índices:** `empleado_empresa_idx`, `empleado_pk`, `empleado_turno_idx`

### empresa

- Dueño: `equipo_dev` · Filas: **8**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_empresa` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_empresa` | VARCHAR(60) | NO | — | NO |
| 3 | `razon_social` | VARCHAR(100) | NO | — | NO |
| 4 | `correo` | VARCHAR(150) | NO | — | NO |
| 5 | `estado_empresa` | BIGINT | NO | — | NO |
| 6 | `fecha_ultimo_pago` | DATE | NO | CURRENT_DATE | NO |
| 7 | `hora_ultimo_pago` | TIMESTAMPTZ | NO | now() | NO |

**PK:** `empresa_pk` (id_empresa)

**FK (hacia):**
- `empresa_estado_empresa_fk`: `estado_empresa` → `estado_empresa.id_estado` (ON DELETE NO ACTION)

**Índices:** `empresa_pk`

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
| 2 | `nombre_estado` | VARCHAR(100) | NO | — | NO |
| 3 | `descripcion` | TEXT | SÍ | — | NO |

**PK:** `estado_empresa_pk` (id_estado)
**UNIQUE:** `uq_nombre_estado` (nombre_estado)

**Índices:** `estado_empresa_pk`, `uq_nombre_estado`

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
- `estado_orden_orden_trabajo_fk`: `id_orden_trabajo` → `orden_trabajo.id_orden_trabajo` (ON DELETE NO ACTION)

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

### evento_historial

- Dueño: `dsh_agent` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_evento_historial` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `id_empresa` | BIGINT | NO | — | NO |
| 3 | `id_usuario` | BIGINT | NO | — | NO |
| 4 | `id_accion` | BIGINT | NO | — | NO |
| 5 | `entidad` | VARCHAR(40) | NO | — | NO |
| 6 | `id_entidad` | BIGINT | NO | — | NO |
| 7 | `detalle` | TEXT | SÍ | — | NO |
| 8 | `fecha_hora` | TIMESTAMPTZ | NO | now() | NO |

**PK:** `evento_historial_pk` (id_evento_historial)

**FK (hacia):**
- `evento_historial_accion_fk`: `id_accion` → `accion.id_accion` (ON DELETE NO ACTION)
- `evento_historial_empresa_fk`: `id_empresa` → `empresa.id_empresa` (ON DELETE NO ACTION)
- `evento_historial_usuario_fk`: `id_usuario` → `usuario.id_usuario` (ON DELETE NO ACTION)

**Índices:** `evento_historial_accion_idx`, `evento_historial_empresa_idx`, `evento_historial_pk`, `evento_historial_usuario_idx`

### gasto

- Dueño: `dsh_agent` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_gasto` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `id_empresa` | BIGINT | NO | — | NO |
| 3 | `id_categoria_gasto` | BIGINT | SÍ | — | NO |
| 4 | `concepto` | VARCHAR(150) | NO | — | NO |
| 5 | `monto` | NUMERIC(12,2) | NO | — | NO |
| 6 | `fecha` | DATE | NO | — | NO |
| 7 | `descripcion` | TEXT | SÍ | — | NO |
| 8 | `creado_en` | TIMESTAMPTZ | NO | now() | NO |

**PK:** `gasto_pk` (id_gasto)

**FK (hacia):**
- `gasto_categoria_fk`: `id_categoria_gasto` → `categoria_gasto.id_categoria_gasto` (ON DELETE NO ACTION)
- `gasto_empresa_fk`: `id_empresa` → `empresa.id_empresa` (ON DELETE NO ACTION)

**Índices:** `gasto_categoria_idx`, `gasto_empresa_idx`, `gasto_pk`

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
- `historial_orden_trabajo_orden_trabajo_fk`: `id_orden_trabajo` → `orden_trabajo.id_orden_trabajo` (ON DELETE NO ACTION)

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

- Dueño: `equipo_dev` · Filas: **32**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_marca` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_marca` | VARCHAR(20) | NO | — | NO |
| 3 | `descripcion` | TEXT | SÍ | — | NO |
| 4 | `id_tipo_marca` | BIGINT | NO | — | NO |

**PK:** `marca_pk` (id_marca)

**FK (hacia):**
- `marca_tipo_marca_fk`: `id_tipo_marca` → `tipo_marca.id_tipo_marca` (ON DELETE NO ACTION)

**Índices:** `marca_pk`

### modelo

- Dueño: `equipo_dev` · Filas: **103**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_modelo` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_modelo` | VARCHAR(20) | NO | — | NO |
| 3 | `descripcion` | TEXT | SÍ | — | NO |
| 4 | `id_marca` | BIGINT | NO | — | NO |
| 5 | `es_automovil` | BOOLEAN | NO | — | NO |

**PK:** `modelo_pk` (id_modelo)
**UNIQUE:** `uq_modelo_marca_tipo` (id_modelo, id_marca, es_automovil)

**FK (hacia):**
- `modelo_marca_fk`: `id_marca` → `marca.id_marca` (ON DELETE NO ACTION)

**Índices:** `modelo_marca_idx`, `modelo_marca_tipo_idx`, `modelo_pk`, `uq_modelo_marca_tipo`

**Triggers:** `modelo_tipo_marca_ck` (BEFORE INSERT/UPDATE) → `validar_tipo_marca_modelo()`

### metodo_de_pago

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_metodo_pago` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_metodo` | VARCHAR(50) | NO | — | NO |
| 3 | `descripcion` | TEXT | SÍ | — | NO |

**PK:** `metodo_de_pago_pk` (id_metodo_pago)

**Índices:** `metodo_de_pago_pk`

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
| 4 | `diagnostico` | TEXT | NO | — | NO |
| 5 | `kilometraje_entrada` | INTEGER | NO | — | NO |
| 6 | `id_vehiculo` | BIGINT | NO | — | NO |
| 7 | `id_agenda` | BIGINT | SÍ | — | NO |
| 8 | `id_empleado` | BIGINT | NO | — | NO |
| 9 | `id_servicio` | BIGINT | SÍ | — | NO |
| 10 | `estado` | VARCHAR(20) | SÍ | — | NO |
| 11 | `prioridad` | VARCHAR(10) | SÍ | — | NO |
| 12 | `porcentaje_avance` | SMALLINT | SÍ | — | NO |
| 13 | `costo_estimado` | NUMERIC(12,2) | SÍ | — | NO |
| 14 | `fecha_creacion` | TIMESTAMPTZ | NO | now() | NO |

**PK:** `orden_trabajo_pk` (id_orden_trabajo)

**FK (hacia):**
- `orden_trabajo_agenda_fk`: `id_agenda` → `agenda.id_agenda` (ON DELETE NO ACTION)
- `orden_trabajo_empleado_fk`: `id_empleado` → `empleado.id_empleado` (ON DELETE NO ACTION)
- `orden_trabajo_servicio_fk`: `id_servicio` → `servicio.id_servicio` (ON DELETE NO ACTION)
- `orden_trabajo_vehiculo_fk`: `id_vehiculo` → `vehiculo.id_vehiculo` (ON DELETE NO ACTION)

**Índices:** `orden_trabajo_idx`, `orden_trabajo_pk`, `orden_trabajo_servicio_idx`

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
| 7 | `fecha_pago` | DATE | NO | — | NO |
| 8 | `id_empresa` | BIGINT | SÍ | — | NO |

**PK:** `pago_pk` (id_pago)

**FK (hacia):**
- `pago_empresa_fk`: `id_empresa` → `empresa.id_empresa` (ON DELETE NO ACTION)
- `pago_metodo_de_pago_fk`: `id_metodo_pago` → `metodo_de_pago.id_metodo_pago` (ON DELETE NO ACTION)
- `pago_orden_trabajo_fk`: `id_orden_trabajo` → `orden_trabajo.id_orden_trabajo` (ON DELETE NO ACTION)

**Índices:** `pago_empresa_idx`, `pago_pk`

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
| 7 | `activo` | BOOLEAN | NO | true | NO |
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

### servicio

- Dueño: `dsh_agent` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_servicio` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `id_empresa` | BIGINT | NO | — | NO |
| 3 | `nombre` | VARCHAR(100) | NO | — | NO |
| 4 | `descripcion` | TEXT | SÍ | — | NO |
| 5 | `tipo_mantenimiento` | VARCHAR(20) | SÍ | — | NO |
| 6 | `duracion_estimada_min` | INTEGER | SÍ | — | NO |
| 7 | `precio_mano_obra` | NUMERIC(12,2) | NO | — | NO |
| 8 | `incluye_repuestos` | BOOLEAN | NO | false | NO |
| 9 | `activo` | BOOLEAN | NO | true | NO |
| 10 | `creado_en` | TIMESTAMPTZ | NO | now() | NO |

**PK:** `servicio_pk` (id_servicio)

**FK (hacia):**
- `servicio_empresa_fk`: `id_empresa` → `empresa.id_empresa` (ON DELETE NO ACTION)

**Índices:** `servicio_empresa_idx`, `servicio_pk`

### servicios_orden

- Dueño: `equipo_dev` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_servicios_orden` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_servicio` | VARCHAR(100) | NO | — | NO |
| 3 | `valor_servicio` | NUMERIC(12,2) | NO | — | NO |
| 4 | `descripcion` | TEXT | SÍ | — | NO |
| 5 | `id_orden_trabajo` | BIGINT | NO | — | NO |
| 6 | `id_servicio` | BIGINT | SÍ | — | NO |

**PK:** `servicios_orden_pk` (id_servicios_orden)

**FK (hacia):**
- `servicios_orden_orden_trabajo_fk`: `id_orden_trabajo` → `orden_trabajo.id_orden_trabajo` (ON DELETE NO ACTION)
- `servicios_orden_servicio_fk`: `id_servicio` → `servicio.id_servicio` (ON DELETE NO ACTION)

**Índices:** `servicios_orden_pk`, `servicios_orden_servicio_idx`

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
| 8 | `renovacion_automatica` | BOOLEAN | NO | false | NO |
| 9 | `creado_en` | TIMESTAMPTZ | NO | now() | NO |

**PK:** `suscripcion_pk` (id_suscripcion)

**FK (hacia):**
- `suscripcion_empresa_fk`: `id_empresa` → `empresa.id_empresa` (ON DELETE NO ACTION)
- `suscripcion_estado_fk`: `id_estado` → `estado_suscripcion.id_estado` (ON DELETE NO ACTION)
- `suscripcion_plan_fk`: `id_plan` → `plan_suscripcion.id_plan` (ON DELETE NO ACTION)

**Índices:** `suscripcion_empresa_idx`, `suscripcion_estado_idx`, `suscripcion_pk`, `suscripcion_plan_idx`, `uq_suscripcion_activa`

### tipo_marca

- Dueño: `dsh_agent` · Filas: **3**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_tipo_marca` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_tipo` | VARCHAR(30) | NO | — | NO |
| 3 | `descripcion` | TEXT | SÍ | — | NO |
| 4 | `codigo` | VARCHAR(20) | NO | — | NO |

**PK:** `tipo_marca_pk` (id_tipo_marca)
**UNIQUE:** `uq_tipo_marca_nombre` (nombre_tipo), `uq_tipo_marca_codigo` (codigo)

**Índices:** `tipo_marca_pk`, `uq_tipo_marca_codigo`, `uq_tipo_marca_nombre`

**Datos:**

| id_tipo_marca | codigo | nombre_tipo |
|---|---|---|
| 1 | AUTOMOVIL | automovil |
| 2 | MOTO | moto |
| 3 | AMBOS | automovil/moto |

### turno

- Dueño: `dsh_agent` · Filas: **0**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_turno` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_turno` | VARCHAR(50) | NO | — | NO |
| 3 | `hora_inicio` | TIME | NO | — | NO |
| 4 | `hora_fin` | TIME | NO | — | NO |

**PK:** `turno_pk` (id_turno)

**Índices:** `turno_pk`

### usuario

- Dueño: `equipo_dev` · Filas: **8**

| # | Columna | Tipo | Nulo | Default | Identity |
|---|---|---|---|---|---|
| 1 | `id_usuario` | BIGINT | NO | — | SÍ (BY DEFAULT) |
| 2 | `nombre_usuario` | VARCHAR(50) | NO | — | NO |
| 3 | `passwd` | VARCHAR(255) | NO | — | NO |
| 4 | `correo` | VARCHAR(100) | NO | — | NO |
| 5 | `id_empresa` | BIGINT | NO | — | NO |
| 6 | `rol` | VARCHAR(20) | NO | 'operador'::character varying | NO |
| 7 | `activo` | BOOLEAN | NO | true | NO |
| 8 | `creado_en` | TIMESTAMPTZ | NO | now() | NO |

**PK:** `usuario_pk` (id_usuario)

**FK (hacia):**
- `usuario_empresa_fk`: `id_empresa` → `empresa.id_empresa` (ON DELETE NO ACTION)

**Índices:** `usuario_pk`

**Datos:**

| id_usuario | nombre_usuario | passwd | correo | id_empresa | rol | activo | creado_en |
|---|---|---|---|---|---|---|---|
| 1 | Admin | <bcrypt-hash> | admin@admin.cl | 1 | operador | True | 2026-12-11 16:53:06.702769+00:00 |
| 2 | Admin23 | <bcrypt-hash> | admin@admin.cl | 3 | operador | True | 2026-12-11 16:53:06.702769+00:00 |
| 4 | moisesAdmin | <bcrypt-hash> | asdasd@gmail.com | 5 | operador | True | 2026-12-11 16:53:06.702769+00:00 |
| 5 | adminCorp | <bcrypt-hash> | corp@test.cl | 6 | operador | True | 2026-12-11 16:53:06.702769+00:00 |
| 6 | benjita1 | <bcrypt-hash> | benjitaelmas@loquito.cl | 7 | operador | True | 2026-12-11 16:53:06.702769+00:00 |
| 7 | moises | <bcrypt-hash> | asdasd@gmail.com | 8 | operador | True | 2026-12-11 16:53:06.702769+00:00 |
| 8 | jose | <bcrypt-hash> | josemartinez@gmail.com | 9 | operador | True | 2026-12-11 16:53:06.702769+00:00 |
| 9 | asd | <bcrypt-hash> | asd@asdasd.cl | 10 | operador | True | 2026-12-11 16:53:06.702769+00:00 |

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
| 11 | `color` | VARCHAR(30) | SÍ | — | NO |
| 12 | `estado_taller` | VARCHAR(20) | SÍ | — | NO |
| 13 | `activo` | BOOLEAN | NO | true | NO |

**PK:** `vehiculo_pk` (id_vehiculo)
**CHECK:** `vehiculo_estado_taller_ck` (`estado_taller IS NULL OR estado_taller IN ('en_espera','en_taller','listo','entregado')`)
**UNIQUE parcial:** `vehiculo_patente_activa_uq` (`lower(patente)` WHERE `activo = true`)

**FK (hacia):**
- `vehiculo_cliente_fk`: `id_cliente` → `cliente.id_cliente` (ON DELETE NO ACTION)
- `vehiculo_marca_fk`: `id_marca` → `marca.id_marca` (ON DELETE NO ACTION)
- `vehiculo_modelo_fk`: `id_modelo` → `modelo.id_modelo` (ON DELETE NO ACTION)
- `vehiculo_modelo_marca_tipo_fk`: (`id_modelo`, `id_marca`, `es_automovil`) → `modelo` (`id_modelo`, `id_marca`, `es_automovil`) (ON DELETE NO ACTION)

**Índices:** `vehiculo_patente_activa_uq`, `vehiculo_pk`

**Triggers:** `vehiculo_tipo_marca_ck` (BEFORE INSERT/UPDATE) → `validar_tipo_marca_vehiculo()`
