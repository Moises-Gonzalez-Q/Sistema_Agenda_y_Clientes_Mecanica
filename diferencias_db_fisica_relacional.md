# Diferencias entre la base de datos física y el modelo relacional

**Proyecto:** Sistema de Agenda y Clientes Mecánico  
**Fecha del análisis:** 2026-12-12  
**Alcance:** estructura de la base PostgreSQL y modelo relacional canónico (`BaseDeDatos/DB.dmd` + `BaseDeDatos/DB/`).  
**Modo de acceso a la BD:** **solo lectura**. Se usaron consultas de catálogo (`pg_catalog`, `information_schema`) y `SELECT count(*)`; la transacción se abrió como `READ ONLY` y se cerró con `ROLLBACK`. No se ejecutó DDL ni DML.

> La conexión se leyó desde `Sistema_Mecanico/src/main/resources/db.properties`. En este documento **no se reproducen credenciales**. El rol efectivo de la sesión fue `rol_mecanico`.

---

## 1. Resumen ejecutivo

La base física está **más avanzada** que el modelo relacional. El modelo sigue representando el estado previo a la migración de `tipo_marca`, `marca.id_tipo_marca`, `modelo.id_marca`, `modelo.es_automovil` y las relaciones/constraints asociadas.

| Elemento | Base física | Modelo relacional | Diferencia |
|---|---:|---:|---:|
| Tablas de negocio | **30** | **29** | falta 1 |
| Columnas de negocio | **193** | **186** | faltan 7 |
| PK | **30** | **29** | falta 1 |
| FK | **40** | **37** | faltan 3 |
| UNIQUE (constraints) | **7** | **4** | faltan 3 |
| CHECK | **6** | **0** | faltan 6 |
| Índices únicos parciales | **3** | **0** | no representables en el XML actual |
| Triggers / funciones | **2 / 2** | **0 / 0** | no representables en el XML actual |
| Tablas `backup_*` | **4** | **0** | fuera del modelo (temporales) |
| Índices públicos totales | **60** | **72** | el modelo declara más índices de FK |

**Conclusión:** el modelo no podía regenerar el estado físico actual. Si se generaba DDL desde el modelo, faltaban la tabla `tipo_marca`, las columnas nuevas de `marca`/`modelo`, la FK compuesta de `vehiculo`, tres UNIQUE y seis CHECK. Además, el diagrama y la documentación estaban desactualizados.

> **Nota de estado:** la columna “Modelo relacional” de la tabla anterior refleja el estado **antes** de la corrección. Tras aplicar las fases 1–6, el modelo quedó en 30 tablas, 193 columnas, 40 FK, 30 PK, 7 UNIQUE y 6 CHECK (ver sección 10).

---

## 2. Método y fuentes

1. **Base física:** introspección en vivo de PostgreSQL 17.12:
   - tablas/esquemas/ownership;
   - columnas, tipos, longitud/precisión/escala, nulabilidad, defaults e identidad;
   - PK, UNIQUE, FK, CHECK (definiciones `pg_get_constraintdef`);
   - índices (`pg_get_indexdef`), incluyendo parciales y funcionales;
   - triggers, funciones, secuencias, vistas, enums, dominios y privilegios.
2. **Modelo relacional:** parseo de:
   - `BaseDeDatos/DB/rel/46FCD761-31D6236ADD87/table/seg_0/*.xml`
   - `BaseDeDatos/DB/rel/46FCD761-31D6236ADD87/foreignkey/seg_0/*.xml`
   - `BaseDeDatos/DB/rel/46FCD761-31D6236ADD87/subviews/205FA2BA-310A-8E7D-1C3D-9D5CA03D3772.xml`
   - `BaseDeDatos/DB.dmd` (solo descriptor; el contenido real está en `BaseDeDatos/DB/`).
3. **Normalización:** los nombres del modelo están en mayúsculas y los físicos en minúsculas. Para comparar se normalizó a minúsculas. No se consideró diferencia de nombre por mayúsculas/minúsculas; sí se marcan los nombres con errores tipográficos o dobles guiones bajos.

---

## 3. Inventario físico resumido

Solo tablas de negocio. Se excluyen las cuatro tablas `backup_20261211_*`, que son respaldos temporales de la migración y no forman parte del modelo.

| Tabla | Columnas | FK | UNIQUE | CHECK | Índices no-PK | Filas |
|---|---:|---:|---:|---:|---:|---:|
| `accion` | 3 | 0 | 0 | 0 | 0 | 0 |
| `agenda` | 8 | 4 | 0 | 0 | 1 | 0 |
| `categoria_gasto` | 3 | 0 | 0 | 0 | 0 | 0 |
| `cliente` | 8 | 1 | 1 | 0 | 1 | 2 |
| `empleado` | 11 | 2 | 0 | 0 | 2 | 0 |
| `empresa` | 7 | 1 | 0 | 0 | 0 | 8 |
| `estado` | 3 | 0 | 0 | 0 | 0 | 0 |
| `estado_empresa` | 3 | 0 | 1 | 0 | 1 | 3 |
| `estado_orden` | 4 | 1 | 0 | 0 | 0 | 0 |
| `estado_suscripcion` | 3 | 0 | 1 | 0 | 1 | 2 |
| `evento_historial` | 8 | 3 | 0 | 0 | 3 | 0 |
| `gasto` | 8 | 2 | 0 | 0 | 2 | 0 |
| `historial_orden_trabajo` | 5 | 1 | 0 | 0 | 0 | 0 |
| `historial_pagos` | 7 | 2 | 0 | 0 | 0 | 0 |
| `marca` | 4 | 1 | 0 | 0 | 0 | 32 |
| `metodo_de_pago` | 3 | 0 | 0 | 0 | 0 | 1 |
| `modelo` | 5 | 1 | 1 | 0 | 3 | 103 |
| `motivo` | 3 | 0 | 0 | 0 | 0 | 0 |
| `orden_trabajo` | 14 | 4 | 0 | 0 | 2 | 0 |
| `pago` | 8 | 3 | 0 | 0 | 1 | 0 |
| `pago_suscripcion` | 7 | 2 | 0 | 1 | 3 | 5 |
| `plan_suscripcion` | 8 | 0 | 1 | 2 | 1 | 1 |
| `repuestos` | 6 | 1 | 0 | 0 | 0 | 0 |
| `servicio` | 10 | 1 | 0 | 0 | 1 | 0 |
| `servicios_orden` | 6 | 2 | 0 | 0 | 1 | 0 |
| `suscripcion` | 9 | 3 | 0 | 2 | 4 | 5 |
| `tipo_marca` | 4 | 0 | 2 | 0 | 2 | 3 |
| `turno` | 4 | 0 | 0 | 0 | 0 | 0 |
| `usuario` | 8 | 1 | 0 | 0 | 0 | 8 |
| `vehiculo` | 13 | 4 | 0 | 1 | 1 | 0 |

Totales: **30 tablas, 193 columnas, 40 FK, 30 PK, 7 UNIQUE, 6 CHECK, 18 índices no únicos de apoyo, 3 índices únicos parciales y 2 índices únicos simples** (más las 30 PK y los 7 índices de constraint UNIQUE).

### 3.1 Jerarquía funcional de la base física

```
tipo_marca
└── marca
    └── modelo
        └── vehiculo
            ├── agenda
            └── orden_trabajo
                ├── servicios_orden ── servicio ── empresa
                ├── repuestos
                ├── estado_orden
                ├── historial_orden_trabajo
                └── pago ── historial_pagos ── accion
                    └── metodo_de_pago

empresa
├── usuario ── evento_historial ── accion
├── cliente ── vehiculo
├── empleado ── turno
├── servicio
├── gasto ── categoria_gasto
├── pago
└── suscripcion ── plan_suscripcion
    ├── estado_suscripcion
    └── pago_suscripcion ── metodo_de_pago
```

Catálogos de estado: `estado` (agenda), `estado_empresa`, `estado_orden` y `estado_suscripcion`.  
Catálogos de negocio: `tipo_marca`, `marca`, `modelo`, `motivo`, `metodo_de_pago`, `accion`, `categoria_gasto`, `plan_suscripcion`, `turno`.

---

## 4. Diferencias estructurales

### 4.1 Tabla faltante: `tipo_marca`

La base física tiene la tabla `public.tipo_marca`, que no existe en el modelo.

| # | Columna | Tipo | Nulo | Default | Identidad |
|---|---|---|---:|---|---|
| 1 | `id_tipo_marca` | `BIGINT` | NO | — | `GENERATED BY DEFAULT AS IDENTITY` |
| 2 | `nombre_tipo` | `VARCHAR(30)` | NO | — | NO |
| 3 | `descripcion` | `TEXT` | SÍ | — | NO |
| 4 | `codigo` | `VARCHAR(20)` | NO | — | NO |

**Constraints físicos:**
- PK `tipo_marca_pk (id_tipo_marca)`.
- UNIQUE `uq_tipo_marca_nombre (nombre_tipo)`.
- UNIQUE `uq_tipo_marca_codigo (codigo)`.
- Sin CHECK.
- Sin FK salientes.

**Datos actuales:** 3 filas (`AUTOMOVIL`, `MOTO`, `AMBOS`).

**Impacto:** el modelo no puede representar la jerarquía `tipo_marca → marca`; cualquier DDL generado desde el modelo omitiría la tabla y la FK de `marca`.

---

### 4.2 Columnas faltantes en tablas existentes

| Tabla | Columna | Tipo físico | Nulo | Default | Identidad | FK |
|---|---|---|---:|---|---|---|
| `marca` | `id_tipo_marca` | `BIGINT` | NO | — | NO | `marca_tipo_marca_fk → tipo_marca.id_tipo_marca` |
| `modelo` | `id_marca` | `BIGINT` | NO | — | NO | `modelo_marca_fk → marca.id_marca` |
| `modelo` | `es_automovil` | `BOOLEAN` | NO | — | NO | forma parte de `uq_modelo_marca_tipo` y de `vehiculo_modelo_marca_tipo_fk` |

Las tres columnas se agregaron al final de la tabla física; el orden actual es:

- `marca`: `id_marca`, `nombre_marca`, `descripcion`, **`id_tipo_marca`**.
- `modelo`: `id_modelo`, `nombre_modelo`, `descripcion`, **`id_marca`**, **`es_automovil`**.
- El resto de tablas conserva el mismo orden de columnas que el modelo.

Total: **7 columnas faltantes** (4 de `tipo_marca` + 1 de `marca` + 2 de `modelo`).

---

### 4.3 Diferencias de tipo, longitud, precisión y escala

El modelo usa tipos lógicos sin longitud/precisión en varios campos; la base física ya tiene la longitud concreta. Para que el modelo refleje el estado físico, hay que fijar esos valores.

#### 4.3.1 Cambios de clase de tipo

| Tabla.Columna | Modelo actual | Físico actual | Acción |
|---|---|---|---|
| `cliente.numero_telefono` | `NUMERIC` sin precisión | `INTEGER` | cambiar a `INTEGER` |
| `orden_trabajo.kilometraje_entrada` | `NUMERIC` sin precisión | `INTEGER` | cambiar a `INTEGER` |
| `pago.codigo_pago` | `NUMERIC` sin precisión | `BIGINT` | cambiar a `BIGINT` |
| `repuestos.cantidad` | `NUMERIC` sin precisión | `INTEGER` | cambiar a `INTEGER` |
| `vehiculo.kilometraje` | `NUMERIC` sin precisión | `INTEGER` | cambiar a `INTEGER` |

#### 4.3.2 Precisión/escala faltante

| Tabla.Columna | Modelo actual | Físico actual |
|---|---|---|
| `historial_pagos.monto_registrado` | `NUMERIC` | `NUMERIC(12,2)` |
| `pago.monto_a_pagar` | `NUMERIC` | `NUMERIC(12,2)` |
| `repuestos.valor_unitario` | `NUMERIC` | `NUMERIC(12,2)` |
| `servicios_orden.valor_servicio` | `NUMERIC` | `NUMERIC(12,2)` |

#### 4.3.3 Longitud `VARCHAR` faltante

| Tabla.Columna | Longitud física |
|---|---:|
| `accion.nombre_accion` | `VARCHAR(50)` |
| `cliente.nombre` | `VARCHAR(100)` |
| `cliente.correo` | `VARCHAR(150)` |
| `cliente.direccion` | `VARCHAR(200)` |
| `cliente.rut` | `VARCHAR(15)` |
| `empleado.nombre_mecanico` | `VARCHAR(50)` |
| `estado.nombre_estado` | `VARCHAR(50)` |
| `estado_orden.nombre_estado` | `VARCHAR(50)` |
| `historial_orden_trabajo.estado_anterior` | `VARCHAR(50)` |
| `marca.nombre_marca` | `VARCHAR(20)` |
| `metodo_de_pago.nombre_metodo` | `VARCHAR(50)` |
| `modelo.nombre_modelo` | `VARCHAR(20)` |
| `motivo.nombre_motivo` | `VARCHAR(100)` |
| `repuestos.nombre_repuesto` | `VARCHAR(100)` |
| `servicios_orden.nombre_servicio` | `VARCHAR(100)` |
| `usuario.nombre_usuario` | `VARCHAR(50)` |
| `usuario.passwd` | `VARCHAR(255)` |
| `usuario.correo` | `VARCHAR(100)` |
| `vehiculo.patente` | `VARCHAR(15)` |

**Observación:** el modelo ya tiene longitudes correctas en `estado_empresa`, `estado_suscripcion`, `gasto`, `plan_suscripcion`, `servicio`, `empresa`, `empleado` (varias), `vehiculo.color`/`estado_taller`, etc. No se listan porque coinciden.

#### 4.3.4 Defaults y flags de identidad

No se encontraron diferencias semánticas:
- Las diferencias de representación (`'CLP'` vs `'CLP'::bpchar`, `'operador'` vs `'operador'::character varying`) son casts de PostgreSQL y no cambios de default.
- Los `dataTypeSize=1` del modelo en columnas `BOOLEAN` son metadatos del tipo lógico, no un `CHAR(1)` físico.
- Todas las PK del modelo son identity y coinciden con las 30 PK físicas (falta solo la de `tipo_marca`).
- La nulabilidad de las columnas existentes coincide; las diferencias de nulabilidad aparecen solo en las 7 columnas nuevas.

---

### 4.4 Claves primarias

| Tabla | Modelo | Físico | Diferencia |
|---|---|---|---|
| `tipo_marca` | — | `tipo_marca_pk (id_tipo_marca)` | falta la tabla/PK |
| Resto | 29 PK | 29 PK | coinciden |

---

### 4.5 Claves foráneas

La base física tiene **40 FK**; el modelo tiene **37**. Las tres faltantes son:

| FK física | Columna(s) locales | Referencia | Borrado |
|---|---|---|---|
| `marca_tipo_marca_fk` | `marca.id_tipo_marca` | `tipo_marca(id_tipo_marca)` | `NO ACTION` |
| `modelo_marca_fk` | `modelo.id_marca` | `marca(id_marca)` | `NO ACTION` |
| `vehiculo_modelo_marca_tipo_fk` | `vehiculo(id_modelo, id_marca, es_automovil)` | `modelo(id_modelo, id_marca, es_automovil)` | `NO ACTION` |

Todas las FK físicas usan `ON UPDATE NO ACTION` y `ON DELETE NO ACTION`; el modelo también declara `NO ACTION` en sus 37 FK. No hay `CASCADE` ni `SET NULL` en la base física.

**Importante:** `vehiculo` conserva **dos** relaciones hacia `modelo`:
1. `vehiculo_modelo_fk (id_modelo) → modelo(id_modelo)` (ya existe en el modelo).
2. `vehiculo_modelo_marca_tipo_fk (id_modelo, id_marca, es_automovil) → modelo(id_modelo, id_marca, es_automovil)` (falta en el modelo).

La segunda es una FK compuesta que garantiza que la marca y el tipo del vehículo coincidan con los del modelo. No reemplaza a la primera; ambas deben coexistir.

La FK `modelo_marca_fk` referencia la PK de `marca`. La FK compuesta referencia el UNIQUE `uq_modelo_marca_tipo`, no la PK de `modelo`.

---

### 4.6 Constraints UNIQUE

| UNIQUE física | Columnas | ¿En el modelo? |
|---|---|---|
| `uq_cliente_empresa_rut` | `(id_empresa, rut)` | Sí |
| `uq_nombre_estado` | `(nombre_estado)` en `estado_empresa` | Sí |
| `uq_estado_suscripcion_nombre` | `(nombre_estado)` en `estado_suscripcion` | Sí |
| `uq_plan_suscripcion_nombre` | `(nombre_plan)` | Sí |
| `uq_modelo_marca_tipo` | `(id_modelo, id_marca, es_automovil)` | **No** |
| `uq_tipo_marca_codigo` | `(codigo)` | **No** |
| `uq_tipo_marca_nombre` | `(nombre_tipo)` | **No** |

Faltan **3 UNIQUE**. `uq_modelo_marca_tipo` es redundante respecto de la PK de `modelo`, pero es necesaria como destino de la FK compuesta de `vehiculo`.

---

### 4.7 Constraints CHECK

La base física tiene **6 CHECK**; el modelo no representa ninguno.

| CHECK física | Tabla | Expresión física |
|---|---|---|
| `ck_pago_suscripcion_monto` | `pago_suscripcion` | `monto > 0` |
| `ck_plan_suscripcion_duracion` | `plan_suscripcion` | `duracion_dias > 0` |
| `ck_plan_suscripcion_precio` | `plan_suscripcion` | `precio >= 0` |
| `ck_suscripcion_fechas` | `suscripcion` | `fecha_fin > fecha_inicio` |
| `ck_suscripcion_monto` | `suscripcion` | `monto_pactado >= 0` |
| `vehiculo_estado_taller_ck` | `vehiculo` | `estado_taller IS NULL OR estado_taller IN ('en_espera','en_taller','listo','entregado')` |

**Impacto:** el modelo no documenta las reglas de negocio que la BD ya valida. Si se genera DDL desde el modelo, se pierden.

---

### 4.8 Índices únicos parciales

La base física tiene **3 índices únicos parciales** que no existen en el modelo:

| Índice | Definición física | Condición |
|---|---|---|
| `vehiculo_patente_activa_uq` | `UNIQUE (lower(patente)) WHERE activo = true` | solo vehículos activos |
| `uq_pago_suscripcion_referencia` | `UNIQUE (referencia) WHERE referencia IS NOT NULL` | solo referencias no nulas |
| `uq_suscripcion_activa` | `UNIQUE (id_empresa) WHERE id_estado = 2` | una suscripción activa por empresa |

**Limitación del modelo:** el XML de Data Modeler 3.5 que usa el proyecto no tiene un campo de predicado `WHERE` para índices. `Index` solo admite `indexExpression` (índice funcional), no una cláusula parcial. Por eso estos tres índices **no se pueden representar fielmente** en `DB.dmd` con el esquema actual. No se deben convertir en UNIQUE simples: cambiaría la semántica (por ejemplo, impediría patentes repetidas en vehículos inactivos o más de una suscripción histórica por empresa).

**Decisión propuesta:** mantenerlos documentados como artefactos físicos en `DB_FISICA_MIGRADA.md` y en este documento; no falsearlos en el modelo. Si se requiere que el modelo los contenga, habría que migrar a una versión/herramienta que soporte índices parciales o aceptar una extensión no estándar del XML, lo cual no es recomendable sin probar la apertura y generación.

---

### 4.9 Índices de apoyo y nombres

La base física tiene **18 índices no únicos de apoyo** (además de PK, UNIQUE y parciales). La mayoría tiene un equivalente semántico en el modelo como índice de FK, pero con otro nombre. Ejemplos:

| Físico | Modelo equivalente | Observación |
|---|---|---|
| `empleado_empresa_idx` | `EMPLEADO_EMPRESA_FK` | mismas columnas; distinto nombre |
| `empleado_turno_idx` | `EMPLEADO_TURNO_FK` | mismas columnas; distinto nombre |
| `evento_historial_empresa_idx` | `EVENTO_HISTORIAL_EMPRESA_FK` | mismas columnas; distinto nombre |
| `gasto_empresa_idx` | `GASTO_EMPRESA_FK` | mismas columnas; distinto nombre |
| `pago_empresa_idx` | `PAGO_EMPRESA_FK` | mismas columnas; distinto nombre |
| `servicio_empresa_idx` | `SERVICIO_EMPRESA_FK` | mismas columnas; distinto nombre |
| `suscripcion_empresa_idx` | `SUSCRIPCION_EMPRESA_FK` | mismas columnas; distinto nombre |
| `orden_trabajo_servicio_idx` | `ORDEN_TRABAJO_SERVICIO_FK` | mismas columnas; distinto nombre |
| `servicios_orden_servicio_idx` | `SERVICIOS_ORDEN_SERVICIO_FK` | mismas columnas; distinto nombre |
| `pago_suscripcion_metodo_idx` | `PAGO_SUSCRIPCION_METODO_DE_PAGO_FK` | mismas columnas; distinto nombre |
| `pago_suscripcion_suscripcion_idx` | `PAGO_SUSCRIPCION_SUSCRIPCION_FK` | mismas columnas; distinto nombre |
| `suscripcion_estado_idx` | `SUSCRIPCION_ESTADO_FK` | mismas columnas; distinto nombre |
| `suscripcion_plan_idx` | `SUSCRIPCION_PLAN_FK` | mismas columnas; distinto nombre |
| `modelo_marca_idx` | **no existe** | falta en el modelo |
| `modelo_marca_tipo_idx` | **no existe** | falta en el modelo |
| `agenda_idx` | `AGENDA__IDX` | el modelo tiene doble guion bajo |
| `orden_trabajo_idx` | `ORDEN_TRABAJO__IDX` | el modelo tiene doble guion bajo |
| `gasto_categoria_idx` | `GASTO_CATEGORIA_FK` | mismas columnas; distinto nombre |

Además, el modelo declara índices de FK que **no tienen índice físico dedicado** (por ejemplo, `AGENDA_MOTIVO_FK`, `AGENDA_VEHICULO_FK`, `ORDEN_TRABAJO_VEHICULO_FK`, `REPUESTOS_ORDEN_TRABAJO_FK`, etc.). PostgreSQL no exige índice para una FK; son índices de diseño del modelo, no del estado físico. No se consideran un defecto de integridad, pero impiden una paridad índice-por-índice.

**Nombres con defecto en el modelo:**
- `ESTAD0_ORDEN_ORDEN_TRABAJO_FK` (con cero) vs físico `estado_orden_orden_trabajo_fk`.
- `AGENDA__IDX` y `ORDEN_TRABAJO__IDX` (doble guion bajo) vs `agenda_idx` y `orden_trabajo_idx`.
- La entidad lógica `ESTAD0_ORDEN` tiene el mismo typo; la tabla relacional `ESTADO_ORDEN` es correcta.

---

### 4.10 Triggers y funciones

La base física tiene dos triggers y dos funciones PL/pgSQL:

| Trigger | Tabla | Evento | Función |
|---|---|---|---|
| `modelo_tipo_marca_ck` | `modelo` | `BEFORE INSERT OR UPDATE` por fila | `validar_tipo_marca_modelo()` |
| `vehiculo_tipo_marca_ck` | `vehiculo` | `BEFORE INSERT OR UPDATE` por fila | `validar_tipo_marca_vehiculo()` |

Ambas funciones:
- leen `marca.id_tipo_marca` para la marca del registro;
- lanzan excepción `P0001` si la marca no tiene tipo;
- exigen `es_automovil = true` para tipo 1 (automóvil) y `false` para tipo 2 (moto).

El modelo relacional no tiene triggers ni funciones. Data Modeler 3.5 con el sitio RDBMS configurado no ofrece un tipo PostgreSQL de trigger en este modelo; los `Trigger*` disponibles son Oracle/DB2/SQL Server/UDB. Por eso **no se pueden reflejar fielmente** en `DB.dmd`.

**Impacto:** el modelo no documenta la coherencia `marca.tipo_marca ↔ modelo/vehiculo.es_automovil`. La app debe seguir mapeando `P0001` a mensaje de negocio.

---

### 4.11 Ownership, privilegios y artefactos

- Todas las tablas de `public` pertenecen a `rol_mecanico` (no a `equipo_dev` ni `dsh_agent`, como dicen documentos antiguos).
- El rol efectivo de la conexión es `rol_mecanico`; no se exponen credenciales.
- Existen 4 tablas `backup_20261211_*` con datos (marca 32, modelo 103, tipo_marca 3, vehiculo 0). Son respaldos temporales de la migración; no forman parte del modelo y no deben usarse como fuente.
- No hay vistas, materialized views, enums ni dominios de usuario.
- Hay 30 secuencias de identidad (una por PK de negocio).

---

## 5. Diferencias documentales (deuda de sincronización)

No son diferencias del modelo XML, pero afectan la reproducibilidad y deben corregirse en el mismo cambio:

1. **`BaseDeDatos/DB_FISICA_MIGRADA.md`**
   - Dice 29 tablas / 37 FK; hoy son 30 / 40.
   - No incluye `tipo_marca`.
   - Atribuye tablas a `equipo_dev`/`dsh_agent`; el owner real es `rol_mecanico`.
   - No lista `marca.id_tipo_marca`, `modelo.id_marca` ni `modelo.es_automovil`.
   - No incluye los CHECK, los índices parciales ni los triggers.
2. **`BaseDeDatos/MODELO_RELACIONAL.md`**
   - Tiene el literal `{len(tabs)}` sin interpolar en el encabezado.
   - Refleja 29 tablas / 37 FK y el estado anterior del modelo.
   - No incluye `tipo_marca` ni las columnas nuevas.
3. **`BaseDeDatos/query_create.txt` y `query_alter.txt`**
   - Son el DDL inicial pre-migración: usan `mecanico`, `id_mecanico`, `id_detalle`, `CHAR(1)`, `VARCHAR` sin longitudes, etc.
   - No representan el esquema actual y no deben usarse para recrear la BD.
4. **`BaseDeDatos/CONTEXTO_TABLAS_PARA_JAVA.md`**
   - Dice 29 tablas y “sin triggers”; hoy hay 30 tablas y 2 triggers.
   - No menciona `tipo_marca`.
5. **`BaseDeDatos/DB.dmd`**
   - Es solo el descriptor del diseño (398 bytes). El modelo real está en `BaseDeDatos/DB/`. Actualizar solo `DB.dmd` no cambia el modelo.

---

## 6. Plan para actualizar el modelo relacional

> **Estado:** fases 1–6 **aplicadas** el 2026-12-12 tras aprobación explícita. Se modificó `BaseDeDatos/DB/` (capa relacional y diagrama), **no** la base de datos ni la capa lógica/mapeo. Validación final en la sección 10.

### Fase 0 — Respaldo y preparación

1. Copiar `BaseDeDatos/DB.dmd` y `BaseDeDatos/DB/` a un directorio de respaldo fuera del modelo canónico (o usar el estado de Git; no se hará commit ni reset).
2. Verificar que no haya cambios ajenos en `BaseDeDatos/` antes de editar.
3. Trabajar con GUID nuevos y estables; **no regenerar** el modelo ni renombrar IDs existentes.
4. No tocar la base de datos: este cambio es solo de archivos del modelo.

### Fase 1 — Capa relacional: tabla `TIPO_MARCA`

Crear `BaseDeDatos/DB/rel/46FCD761-31D6236ADD87/table/seg_0/<GUID>.xml` con:

- `name="TIPO_MARCA"`, `id=<GUID nuevo>`.
- Columnas en el orden físico:
  1. `id_tipo_marca` `BIGINT`, `identityColumn=true`, `autoIncrementColumn=true`.
  2. `nombre_tipo` `VARCHAR(30)`, `NOT NULL`.
  3. `descripcion` `TEXT`, nullable.
  4. `codigo` `VARCHAR(20)`, `NOT NULL`.
- Índice PK `TIPO_MARCA_PK` sobre `id_tipo_marca`.
- UNIQUE `UQ_TIPO_MARCA_NOMBRE` sobre `nombre_tipo`.
- UNIQUE `UQ_TIPO_MARCA_CODIGO` sobre `codigo`.

### Fase 2 — Columnas nuevas y claves

**`MARCA`** (`table/seg_0/3189EB0B-874B-7307-0659-FF9E0F038873.xml`):
- Agregar `id_tipo_marca` `BIGINT NOT NULL` al final.
- Agregar índice de FK `MARCA_TIPO_MARCA_FK` sobre `id_tipo_marca` (necesario como `localFKIndex` del modelo; la BD física no tiene índice dedicado).
- Agregar `<colAssociation>` de `id_tipo_marca` hacia `TIPO_MARCA.id_tipo_marca`.

**`MODELO`** (`table/seg_0/0EC439AC-394E-6C53-EE2B-54CBED80D800.xml`):
- Agregar `id_marca` `BIGINT NOT NULL` y `es_automovil` `BOOLEAN NOT NULL` al final.
- Agregar UNIQUE `UQ_MODELO_MARCA_TIPO` sobre `(id_modelo, id_marca, es_automovil)`.
- Agregar índice de FK `MODELO_MARCA_IDX` sobre `id_marca` (nombre físico; sirve como `localFKIndex`).
- Agregar índice no único `MODELO_MARCA_TIPO_IDX` sobre `(id_marca, es_automovil)`.
- Agregar `<colAssociation>` de `id_marca` hacia `MARCA.id_marca`.

**`VEHICULO`** (`table/seg_0/A50C016C-9C5D-3138-5655-0E9418C38AD5.xml`):
- Agregar índice de FK compuesto `VEHICULO_MODELO_MARCA_TIPO_FK` sobre `(id_modelo, id_marca, es_automovil)`.
- Agregar `<colAssociation>` en `id_modelo`, `id_marca` y `es_automovil` hacia las columnas correspondientes de `MODELO`.
- Mantener la FK existente `VEHICULO_MODELO_FK`; no eliminarla.

### Fase 3 — Archivos de FK

Crear tres archivos en `foreignkey/seg_0/`:

1. `marca_tipo_marca_fk`:
   - `containerWithKeyObject` = ID de `MARCA`.
   - `referredTableLongName` = `TIPO_MARCA`.
   - `referredTableID` = ID de `TIPO_MARCA`.
   - `keyObject`/`referredKeyID` = ID de `TIPO_MARCA_PK`.
   - `refColNames` = `id_tipo_marca`.
   - `mandatory=true`, `deleteRule=NO ACTION`.
2. `modelo_marca_fk`:
   - `containerWithKeyObject` = ID de `MODELO`.
   - `referredTableID` = ID de `MARCA`.
   - `keyObject` = ID de `MARCA_PK`.
   - `refColNames` = `id_marca`.
   - `mandatory=true`, `deleteRule=NO ACTION`.
3. `vehiculo_modelo_marca_tipo_fk`:
   - `containerWithKeyObject` = ID de `VEHICULO`.
   - `referredTableID` = ID de `MODELO`.
   - `keyObject`/`referredKeyID` = ID de `UQ_MODELO_MARCA_TIPO`.
   - `refColNames` = `id_modelo,id_marca,es_automovil`.
   - `mandatory=true`, `deleteRule=NO ACTION`.

Cada archivo debe tener su propio `id` y coincidir con el `fkAssociation` de las asociaciones de columnas.

### Fase 4 — CHECK

Agregar `<tableCheckConstraints>` a las tablas `PAGO_SUSCRIPCION`, `PLAN_SUSCRIPCION`, `SUSCRIPCION` y `VEHICULO`, con las seis reglas del punto 4.7. El formato está soportado por Data Modeler (`Table.xml` define `tableCheckConstraints`; hay ejemplos en otros modelos del equipo):

```xml
<tableCheckConstraints itemClass="oracle.dbtools.crest.model.design.constraint.TableLevelConstraint">
  <tableCheckConstraint name="CK_..." directorySegmentName="seg_0" id="<GUID>">
    <createdBy>moises</createdBy>
    <createdTime>...</createdTime>
    <ownerDesignName>DB</ownerDesignName>
    <rule><![CDATA[ ... ]]></rule>
  </tableCheckConstraint>
</tableCheckConstraints>
```

### Fase 5 — UNIQUE y nombres

- Agregar `UQ_MODELO_MARCA_TIPO`, `UQ_TIPO_MARCA_NOMBRE`, `UQ_TIPO_MARCA_CODIGO`.
- Corregir `ESTAD0_ORDEN_ORDEN_TRABAJO_FK` → `ESTADO_ORDEN_ORDEN_TRABAJO_FK`.
- Corregir `AGENDA__IDX` → `AGENDA_IDX` y `ORDEN_TRABAJO__IDX` → `ORDEN_TRABAJO_IDX`.
- Opcional: renombrar los índices de FK del modelo a los nombres físicos `_idx` donde ya existe un índice físico equivalente. Esto es cosmético y no cambia la integridad; si se hace, debe ser consistente en todo el modelo.

### Fase 6 — Diagrama

El diagrama es manual (`autoRoute=false`). Cambios propuestos y verificados geométricamente:

- **Nueva tarjeta `TIPO_MARCA`:** `bounds x=565 y=250 width=184 height=121`.
  - No se superpone con ninguna tarjeta existente.
  - Está entre `GASTO` (termina en x=560), `CATEGORIA_GASTO` (termina en y=221), `MARCA` (empieza en y=390) y `VEHICULO` (empieza en x=820).
- **`MARCA`:** alto de 92 → **121** para la columna nueva; misma `x=530`, `y=390`, `width=184`.
- **`MODELO`:** alto de 89 → **141** para las dos columnas nuevas; mismo `x=990`, `y=110`, `width=193`.
- **Conector `TIPO_MARCA → MARCA`:** `(650,371) → (650,390)`.
- **Conector `MARCA → MODELO`:** `(714,420) → (755,420) → (755,240) → (950,240) → (950,180) → (990,180)`.
- **Conector `MODELO → VEHICULO` (FK compuesta):** `(1183,230) → (1200,230) → (1200,280) → (1068,280)`.
- **Actualizar `VEHICULO_MODELO_FK`:** el extremo superior pasa de `(1029,199)` a `(1029,251)` porque `MODELO` crece.
- **Corregir un cruce preexistente:** el conector `59F8ACAC-4669-F4DA-99E7-6020D606BB13` (`ORDEN_TRABAJO → ESTADO_ORDEN`) actualmente entra dentro de la tarjeta `ORDEN_TRABAJO` (`(1474,1074) → (1474,1047) → …`). Reemplazar por `(1510,1047) → (1737,1047) → (1737,1090)`, que sale por el borde derecho y no cruza la tarjeta.

**Verificación geométrica realizada:** todos los tramos nuevos son horizontales/verticales; ninguno cae dentro de una tarjeta; no comparten tramo con conectores existentes; la tarjeta nueva no se superpone. El único cruce detectado con un conector existente se eliminó con la ruta anterior (se probó y se corrigió).

### Fase 7 — Capa lógica y mapeo

El modelo lógico actual es **parcial**: tiene 18 entidades y 18 relaciones, mientras la capa relacional tiene 29 tablas y 37 FK. Muchas tablas físicas (`empresa`, `estado_empresa`, `pago`, `suscripcion`, etc.) ya son solo relacionales y no tienen entidad lógica. Por eso:

- **Opción recomendada (mínima y segura):** actualizar solo la capa relacional y el diagrama; agregar `TIPO_MARCA` como tabla relacional no mapeada, igual que las otras 11 tablas que ya están en esa situación. No tocar `mapping/` ni el modelo lógico en este cambio. Documentar la deuda.
- **Opción completa (fase separada):** agregar entidad lógica `TIPO_MARCA`, atributos `id_tipo_marca` a `MARCA`, `id_marca`/`es_automovil` a `MODELO`, relaciones lógicas y entradas de `ExtendedMap`. Es un cambio de mayor riesgo porque el mapeo lógico-relacional ya está incompleto; no se recomienda mezclarlo con la corrección del modelo relacional.

### Fase 8 — Documentación y scripts

- Actualizar `BaseDeDatos/DB_FISICA_MIGRADA.md` a 30 tablas/193 columnas/40 FK, incluyendo `tipo_marca`, CHECK, índices parciales, triggers y owner `rol_mecanico`.
- Regenerar/actualizar `BaseDeDatos/MODELO_RELACIONAL.md` desde el modelo corregido; corregir `{len(tabs)}`.
- Reemplazar `query_create.txt`/`query_alter.txt` por un DDL vigente o marcarlos explícitamente como obsoletos. El DDL vigente debe incluir `tipo_marca`, las columnas nuevas, UNIQUE, CHECK y las FK.
- Actualizar `BaseDeDatos/CONTEXTO_TABLAS_PARA_JAVA.md` (30 tablas, triggers, `tipo_marca`).
- No crear una migración nueva: los cambios ya existen en la BD física. Si se decidiera agregar el índice faltante de `marca.id_tipo_marca` o los índices parciales, eso sí requeriría migración versionada; no es el caso.

### Fase 9 — Validación

1. Parsear todos los XML afectados; verificar que sean XML válido.
2. Verificar que no se repitan `id`/`vid`/`oid` y que las referencias (`referredTableID`, `keyObject`, `columnID`, `fkAssociation`) existan.
3. Verificar conteos: 30 tablas, 193 columnas, 40 FK, 30 PK, 7 UNIQUE, 6 CHECK.
4. Comparar el inventario del modelo contra la base física (tabla/columna/tipo/null/default/identity/constraint).
5. Verificar el diagrama: todos los segmentos ortogonales, sin cruzar tarjetas, sin tramos compartidos.
6. Abrir el modelo en Data Modeler si está disponible; si no, validar por XML y por el script de verificación.
7. Confirmar que no se ejecutó DDL/DML en la BD.
8. Revisar `git status`/diff y no incluir `db.properties`, backups ni archivos temporales.

### Fase 10 — Rollback

- Restaurar la copia de `BaseDeDatos/DB/` y `DB.dmd`.
- Si se usó Git, revertir **solo** los archivos del modelo tocados; no usar `git reset --hard` ni `checkout --` sobre trabajo ajeno.

---

## 7. Verificación de que las acciones propuestas pueden reflejar los cambios

| Cambio | ¿Representable? | Evidencia / decisión |
|---|---|---|
| Tabla `TIPO_MARCA` | Sí | El XML de tablas existente sigue el mismo patrón (`Table`, `Column`, `indexes`). |
| Columnas nuevas y tipos | Sí | `Column` admite `logicalDatatype`, `dataTypeSize`, `dataTypePrecision`, `dataTypeScale`, `nullsAllowed`, `identityColumn`. |
| PK / UNIQUE / FK | Sí | Los 29 PK, 4 UNIQUE y 37 FK actuales usan exactamente esos elementos. |
| CHECK | Sí | `Table.xml` define `tableCheckConstraints`; hay ejemplos reales en otros modelos del equipo. |
| Índices parciales | **No fielmente** | `Index` no tiene campo de predicado `WHERE`; solo `indexExpression`. No se falsearán como UNIQUE simples. |
| Triggers/funciones | **No** | El modelo no tiene triggers PostgreSQL; se documentan como artefactos físicos. |
| Diagrama | Sí | Se verificó geometría con la nueva tarjeta y las rutas propuestas: sin superposición, sin cruces de tarjeta y sin tramos compartidos. |
| Mapeo lógico | Parcial | El modelo lógico ya está incompleto; se propone no ampliarlo en este cambio. |
| DDL generado | Parcial | Data Modeler no tiene un exporter PostgreSQL nativo en esta instalación; el DDL del proyecto es manual (`query_*.txt`). |

### Conclusión de la verificación

Las acciones de las fases 1–6 **sí pueden plasmar** el estado físico en el modelo relacional para tablas, columnas, tipos, nulabilidad, defaults, identidad, PK, UNIQUE, FK y CHECK. **No pueden plasmar fielmente** los índices parciales ni los triggers/funciones con el esquema XML actual; esos elementos quedarán documentados como limitación explícita, no simulados.

---

## 8. Orden de ejecución recomendado

1. Respaldo y verificación de estado limpio.
2. `TIPO_MARCA` + columnas + PK/UNIQUE.
3. FK e índices de FK.
4. CHECK.
5. Corrección de nombres.
6. Diagrama (tarjeta, bounds, conectores y corrección del cruce existente).
7. Validación XML/geométrica/conteos.
8. Documentación.
9. Revisión final de `git diff`.

**No se debe ejecutar DDL en la base de datos** para este trabajo: la base física ya es la fuente y el cambio es del modelo. Cualquier diferencia adicional (por ejemplo, agregar el índice faltante de `marca.id_tipo_marca`) requiere una migración versionada y autorización aparte.

---

## 9. Decisiones tomadas y pendientes

1. **Modelo relacional + diagrama:** aplicado (fases 1–6). Se agregó `TIPO_MARCA`, las columnas y FK nuevas, UNIQUE, CHECK, correcciones de nombres y la actualización del diagrama.
2. **Índices parciales y triggers:** se acepta la limitación del XML actual y quedan documentados como artefactos físicos; no se falsearon como UNIQUE simples ni como triggers Oracle.
3. **Capa lógica/mapeo:** no se tocó. Sigue siendo deuda separada porque el modelo lógico ya estaba incompleto (18 entidades para 29 tablas antes del cambio).
4. **Nombres:** se corrigieron `ESTAD0_ORDEN_ORDEN_TRABAJO_FK`, `AGENDA__IDX` y `ORDEN_TRABAJO__IDX`.
5. **Documentación:** `DB_FISICA_MIGRADA.md`, `MODELO_RELACIONAL.md`, `query_create.txt`, `query_alter.txt` y `CONTEXTO_TABLAS_PARA_JAVA.md` siguen pendientes; no se tocaron en esta aprobación.

---

## 10. Resultado de la aplicación

**Validación ejecutada el 2026-12-12 (sin conexión de escritura a la BD):**

| Verificación | Resultado |
|---|---|
| XML del modelo | 121 archivos, 0 errores de parseo |
| Tablas | 30 |
| Columnas | 193 |
| FK | 40 |
| PK | 30 |
| UNIQUE (constraints) | 7 |
| CHECK | 6 |
| Comparación tabla/columna/tipo/null/default/identity/FK/UNIQUE/CHECK contra la BD física | 0 diferencias |
| Registro en `Objects.local` | 30 tablas y 40 FK registradas |
| Diagrama: ortogonalidad | 0 diagonales |
| Diagrama: cruces de tarjetas | 0 |
| Diagrama: tramos compartidos | 0 |
| Diagrama: tarjetas superpuestas | 0 |
| Base de datos | solo lectura; no se ejecutó DDL/DML |

**Limitaciones que permanecen (documentadas):**
- 3 índices únicos parciales (`vehiculo_patente_activa_uq`, `uq_pago_suscripcion_referencia`, `uq_suscripcion_activa`) no representables con el XML actual.
- 2 triggers y 2 funciones PL/pgSQL (`modelo_tipo_marca_ck`, `vehiculo_tipo_marca_ck`) no representables en este modelo.
- Capa lógica/mapeo y documentación siguen desactualizadas.

El modelo relacional ahora refleja el estado físico en tablas, columnas, tipos, nulabilidad, defaults, identidad, PK, UNIQUE, FK y CHECK. Las limitaciones anteriores quedan explícitas para que no se confundan con omisiones.

