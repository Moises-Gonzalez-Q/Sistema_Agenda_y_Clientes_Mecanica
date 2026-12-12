# Plan de acción — Módulo de vehículos: tipo_marca, marca, modelo y pop-up de registro

**Fecha:** 2026-12-11
**Rama revisada:** `configuracionJdbc`
**Estado:** propuesta para revisión. **No se ha modificado ningún archivo Java/FXML ni la base de datos.**
**Único entregable de esta fase:** este archivo `.md`.

**Base inspeccionada (solo lectura):** PostgreSQL 17.12, base `sistema_agenda_y_clientes_mecanico`, host `159.112.143.28:5432`, usuario `dsh_agent` (rol efectivo `rol_mecanico`). Todas las consultas se ejecutaron dentro de una transacción `READ ONLY`; no se hizo ningún `INSERT`, `UPDATE`, `DELETE` ni DDL.

**Alcance:** dejar operativo al 100% el flujo de **registro de vehículos** de `vehiculo-view.fxml`: catálogos tipo/marca/modelo, selección encadenada, validación de cliente existente o nuevo, guardado transaccional y refresco de la vista. Los botones de historial técnico, impresión, orden de trabajo, diagnóstico y edición quedan fuera de esta fase (dependen de módulos aún no construidos).

---

## 0. Reglas de trabajo persistentes

Estas reglas quedan registradas en este documento como memoria de trabajo para la fase de implementación:

1. **Prohibido crear, editar o modificar archivos de código del proyecto** (Java, FXML, CSS, `pom.xml`, etc.) durante esta fase. El único entregable es este `.md`.
2. **No realizar cambios ni crear tablas en la base de datos.** La conexión con `dsh_agent` es únicamente para inspección de lectura.
3. Se asume que `tipo_marca`, los registros de `marca` y los registros de `modelo` estarán listos y poblados al momento de implementar. No es un error que hoy estén vacíos.
4. El plan debe mantenerse **simple, ordenado y alineado con la arquitectura actual** (MVC + DAO JDBC, sin framework ni capa service).
5. El plan debe contemplar **todos los flujos de `vehiculo-view.fxml`** necesarios para que el registro de vehículos funcione al 100%.
6. La implementación no debe comenzar hasta que este plan sea revisado y aprobado.

---

## 1. Resumen ejecutivo y decisión bloqueante

### 1.1 Lo que ya existe

- `vehiculo-view.fxml` ya contiene el pop-up de registro dentro de `<fx:define>` con todos los controles visuales: marca, modelo, patente, año, kilometraje, color, tipo, transmisión, combustible, cliente existente/nuevo y botón Guardar deshabilitado.
- `VehiculoController` ya abre el pop-up en un `Dialog`, alterna los paneles de cliente existente/nuevo y cierra con Cancelar.
- `VehiculoJdbcDAO` ya tiene el CRUD básico de `vehiculo`, incluido el `INSERT`, la baja lógica y la validación de patente duplicada en Java.
- `ClienteJdbcDAO` ya tiene el listado de clientes activos por empresa, el alta de cliente y el alta transaccional **cliente + vehículo**.
- La base ya tiene `tipo_marca` y `marca.id_tipo_marca` con su FK.

### 1.2 Lo que falta para que el pop-up funcione

- El controller **no tiene** los `@FXML` de los campos del vehículo, del combo de clientes ni de los campos del cliente nuevo.
- El botón `btnGuardarVehiculo` **no tiene `onAction`** y permanece deshabilitado siempre.
- Los `ComboBox` de marca, modelo, año y cliente **no se cargan** desde la base.
- No existe la selección encadenada **tipo → marca → modelo**.
- No se valida que el cliente seleccionado pertenezca a la empresa de la sesión y esté activo.
- No existe la lógica de habilitar/deshabilitar Guardar según la selección de cliente y los datos del formulario.
- No se resetea el formulario al abrir/cerrar el diálogo.
- No hay DAOs de catálogos (`MarcaJdbcDAO`, `ModeloJdbcDAO`) ni clases `Marca`, `Modelo`, `TipoMarca`.

### 1.3 Decisión bloqueante: `modelo` no tiene `id_marca`

La inspección real confirma que la tabla `modelo` **solo tiene** `id_modelo`, `nombre_modelo` y `descripcion`. **No existe `modelo.id_marca` ni FK de `modelo` a `marca`.**

Sin esa relación no es posible implementar la selección encadenada “marca → modelo”: solo se podría mostrar una lista global de modelos. Para cumplir el requisito se necesita, **antes de programar**, una de estas dos decisiones:

- **Opción recomendada (bloqueante):** agregar `modelo.id_marca` con FK a `marca` y poblarla. El DDL propuesto está en la sección 9.2. No se ejecutó.
- **Opción alternativa:** aceptar que el modelo no se filtre por marca; en ese caso el combo de modelos mostraría todos los modelos y el flujo no cumpliría la selección encadenada solicitada. No se recomienda.

> **Acción requerida:** confirmar si el equipo agregará `modelo.id_marca` (y su FK) junto con la creación de `tipo_marca`. Si la respuesta es sí, el resto del plan queda listo para implementarse tal como está descrito.

---

## 2. Base de datos verificada (solo lectura)

### 2.1 Estructura actual

#### `tipo_marca`

| Columna | Tipo | Nulo | Default | Clave |
|---|---|---|---|---|
| `id_tipo_marca` | `BIGINT` identity (`BY DEFAULT`) | NO | identity | PK `tipo_marca_pk` |
| `nombre_tipo` | `VARCHAR(30)` | NO | — | UNIQUE `uq_tipo_marca_nombre` |
| `descripcion` | `TEXT` | SÍ | — | — |

- Filas actuales: **0**.
- Valores esperados: `1 = automóvil`, `2 = moto`, `3 = automóvil/moto`.
- La tabla ya existe; no hace falta crearla.

#### `marca`

| Columna | Tipo | Nulo | Default | Clave |
|---|---|---|---|---|
| `id_marca` | `BIGINT` identity (`BY DEFAULT`) | NO | identity | PK `marca_pk` |
| `nombre_marca` | `VARCHAR(20)` | NO | — | Sin UNIQUE |
| `descripcion` | `TEXT` | SÍ | — | — |
| `id_tipo_marca` | `BIGINT` | **SÍ** | — | FK `marca_tipo_marca_fk` → `tipo_marca.id_tipo_marca` |

- Filas actuales: **0**.
- La FK existe y es `NO ACTION` en update/delete.
- Al ser `id_tipo_marca` nullable, el código debe excluir marcas sin tipo; los seeds deben completar ese campo.

#### `modelo`

| Columna | Tipo | Nulo | Default | Clave |
|---|---|---|---|---|
| `id_modelo` | `BIGINT` identity (`BY DEFAULT`) | NO | identity | PK `modelo_pk` |
| `nombre_modelo` | `VARCHAR(20)` | NO | — | Sin UNIQUE |
| `descripcion` | `TEXT` | SÍ | — | — |

- Filas actuales: **0**.
- **No tiene `id_marca` ni FK a `marca`.** Es el bloqueo descrito en 1.3.

#### `vehiculo`

| Columna | Tipo | Nulo | Default | Clave |
|---|---|---|---|---|
| `id_vehiculo` | `BIGINT` identity (`BY DEFAULT`) | NO | identity | PK `vehiculo_pk` |
| `id_marca` | `BIGINT` | NO | — | FK `vehiculo_marca_fk` → `marca.id_marca` |
| `id_cliente` | `BIGINT` | NO | — | FK `vehiculo_cliente_fk` → `cliente.id_cliente` |
| `kilometraje` | `INTEGER` | SÍ | — | — |
| `es_a_combustion` | `BOOLEAN` | NO | — | — |
| `es_manual` | `BOOLEAN` | NO | — | — |
| `patente` | `VARCHAR(15)` | NO | — | Sin UNIQUE |
| `anio_fabricacion` | `DATE` | SÍ | — | — |
| `id_modelo` | `BIGINT` | NO | — | FK `vehiculo_modelo_fk` → `modelo.id_modelo` |
| `es_automovil` | `BOOLEAN` | NO | — | — |
| `color` | `VARCHAR(30)` | SÍ | — | — |
| `estado_taller` | `VARCHAR(20)` | SÍ | — | — |
| `activo` | `BOOLEAN` | NO | `true` | — |

- Filas actuales: **0**.
- No existe `vehiculo.id_tipo_marca`; el tipo se guarda en `es_automovil` y el tipo de la marca se obtiene desde `marca.id_tipo_marca`.
- La patente no tiene UNIQUE en la base; la validación de duplicados es responsabilidad de la aplicación.

#### `cliente`

| Columna | Tipo | Nulo | Default | Clave |
|---|---|---|---|---|
| `id_cliente` | `BIGINT` identity (`BY DEFAULT`) | NO | identity | PK `cliente_pk` |
| `nombre` | `VARCHAR(100)` | NO | — | — |
| `numero_telefono` | `INTEGER` | NO | — | — |
| `correo` | `VARCHAR(150)` | NO | — | — |
| `direccion` | `VARCHAR(200)` | SÍ | — | — |
| `rut` | `VARCHAR(15)` | SÍ | — | UNIQUE junto a `id_empresa` |
| `id_empresa` | `BIGINT` | NO | — | FK `cliente_empresa_fk` → `empresa.id_empresa` |
| `activo` | `BOOLEAN` | NO | `true` | — |

- UNIQUE: `uq_cliente_empresa_rut (id_empresa, rut)`.
- Filas actuales: **2** clientes activos (empresas 9 y 8).
- `numero_telefono` es `INTEGER`: no admite ceros iniciales ni formato internacional.

### 2.2 Relaciones y restricciones relevantes

| Constraint | Tabla | Definición |
|---|---|---|
| `tipo_marca_pk` | `tipo_marca` | PRIMARY KEY (`id_tipo_marca`) |
| `uq_tipo_marca_nombre` | `tipo_marca` | UNIQUE (`nombre_tipo`) |
| `marca_pk` | `marca` | PRIMARY KEY (`id_marca`) |
| `marca_tipo_marca_fk` | `marca` | FK `id_tipo_marca` → `tipo_marca.id_tipo_marca` |
| `modelo_pk` | `modelo` | PRIMARY KEY (`id_modelo`) |
| `vehiculo_pk` | `vehiculo` | PRIMARY KEY (`id_vehiculo`) |
| `vehiculo_marca_fk` | `vehiculo` | FK `id_marca` → `marca.id_marca` |
| `vehiculo_modelo_fk` | `vehiculo` | FK `id_modelo` → `modelo.id_modelo` |
| `vehiculo_cliente_fk` | `vehiculo` | FK `id_cliente` → `cliente.id_cliente` |
| `cliente_pk` | `cliente` | PRIMARY KEY (`id_cliente`) |
| `cliente_empresa_fk` | `cliente` | FK `id_empresa` → `empresa.id_empresa` |
| `uq_cliente_empresa_rut` | `cliente` | UNIQUE (`id_empresa`, `rut`) |

**No existen** FKs de `modelo` hacia `marca`, ni UNIQUE de `vehiculo.patente`, `marca.nombre_marca` o `modelo.nombre_modelo`. Los índices actuales son solo los de PK/UNIQUE; no hay índices adicionales sobre las FKs.

### 2.3 Estado de datos

| Tabla | Filas |
|---|---|
| `tipo_marca` | 0 |
| `marca` | 0 |
| `modelo` | 0 |
| `vehiculo` | 0 |
| `cliente` | 2 (activos) |

Los catálogos están vacíos por ahora; se asume que serán poblados antes de probar el flujo.

---

## 3. Revisión del código actual

### 3.1 `model/mainmodels/Automovil.java`

**Ya tiene:** `idVehiculo`, `idMarca`, `nombreMarca`, `idModelo`, `nombreModelo`, `idCliente`, `nombreCliente`, `kilometraje`, `esACombustion`, `esManual`, `patente`, `anioFabricacion`, `esAutomovil`, `color`, `estadoTaller`, `activo`; getters/setters; `validar()` básico.

**Falta/limitación:**

- No existen clases `Marca`, `Modelo` ni `TipoMarca`.
- `getTipoVehiculo()` devuelve `"Otro"` cuando no es automóvil; debería devolver `"Moto"`.
- No hay una noción explícita de tipo de marca; se puede derivar de `esAutomovil`.
- La validación no comprueba que marca/modelo existan ni que pertenezcan al tipo; eso se resuelve en DAO/controller.
- No normaliza la patente (mayúsculas/espacios).

### 3.2 `dao/VehiculoJdbcDAO.java`

**Ya tiene:** `registrarAutomovil`, `listarPorCliente`, `listarPorEmpresa`, `buscarPorId`, `actualizar`, `eliminar`, inserción reutilizable para transacciones, mapeo completo y validación de patente duplicada.

**Falta/limitación:**

- No tiene métodos de catálogos (marcas/modelos).
- No valida que la marca exista, que el modelo pertenezca a la marca ni que la marca acepte el tipo de vehículo.
- No valida que el cliente esté activo (solo `idCliente > 0`).
- No normaliza la patente.
- No asigna un `estado_taller` por defecto al registrar.
- No distingue errores de negocio (patente duplicada) de errores técnicos.
- Las consultas de listado usan `INNER JOIN marca/modelo`; si los catálogos están vacíos, la vista se ve vacía. Es lo esperado hasta poblar.

### 3.3 `dao/ClienteJdbcDAO.java`

**Ya tiene:** alta de cliente, listado de clientes activos por empresa (con sus vehículos), alta transaccional cliente + vehículo, resolución de empresa y rollback.

**Falta/limitación:**

- El listado usado por el pop-up no debería cargar vehículos; conviene un método liviano para el combo.
- No hay método para validar un cliente seleccionado por `id_cliente + id_empresa + activo`.
- El alta puede fallar por RUT duplicado (`uq_cliente_empresa_rut`); hoy no se traduce a un mensaje de negocio.
- `listarClientes(...)` incluye vehículos y es útil para la vista Clientes, pero no es necesario para el pop-up.

### 3.4 `controller/VehiculoController.java`

**Ya tiene:** carga de vehículos por empresa, búsqueda, estadísticas, ficha, apertura del diálogo, alternancia de paneles de cliente y cierre con Cancelar.

**Falta/limitación:**

- Solo declara `popupRegistroVehiculo`, `panelClienteExistente`, `panelClienteNuevo`, `rbClienteExistente`, `rbClienteNuevo`, `btnCancelarRegistroVehiculo` y `btnGuardarVehiculo`.
- **No declara** los campos del vehículo, del combo de clientes ni del formulario de cliente nuevo.
- **No conecta** `btnGuardarVehiculo` a ningún método.
- No carga catálogos ni clientes.
- No implementa la cascada tipo → marca → modelo.
- No valida la selección de cliente ni los campos.
- No resetea el formulario al abrir/cerrar.
- No refresca la tabla/estadísticas después de guardar.
- El diálogo se reutiliza; sin limpieza, conserva datos de la apertura anterior.

### 3.5 `resources/view/vehiculo-view.fxml`

**Ya tiene:** el pop-up completo dentro de `<fx:define>`, con todos los `fx:id` necesarios, el botón Guardar deshabilitado y el panel de cliente nuevo oculto.

**No requiere cambios estructurales** para el flujo de registro. Opcionalmente, en la implementación se podrían agregar asteriscos de campos obligatorios o un botón de cierre “X”, pero no son necesarios para que funcione.

### 3.6 Mapa de `fx:id` del pop-up vs. campos actuales del controller

| Control | `fx:id` en FXML | Campo en controller hoy |
|---|---|---|
| Pop-up raíz | `popupRegistroVehiculo` | Sí |
| Panel cliente existente | `panelClienteExistente` | Sí |
| Panel cliente nuevo | `panelClienteNuevo` | Sí |
| Radio cliente existente | `rbClienteExistente` | Sí |
| Radio cliente nuevo | `rbClienteNuevo` | Sí |
| Botón cancelar | `btnCancelarRegistroVehiculo` | Sí |
| Botón guardar | `btnGuardarVehiculo` | Sí (sin `onAction`) |
| Marca | `cbMarca` | **No** |
| Modelo | `cbModelo` | **No** |
| Patente | `tfPatente` | **No** |
| Año | `cbAnioFabricacion` | **No** |
| Kilometraje | `tfKilometraje` | **No** |
| Color | `tfColor` | **No** |
| Tipo automóvil/moto | `rbAutomovil`, `rbMoto`, `tgTipoVehiculo` | **No** |
| Transmisión | `rbManual`, `rbAutomatico`, `tgTransmision` | **No** |
| Combustible | `rbCombustion`, `rbElectrico`, `tgCombustible` | **No** |
| Combo cliente | `cbClienteExistente` | **No** |
| Cliente nuevo: nombre | `tfClienteNombre` | **No** |
| Cliente nuevo: RUT | `tfClienteRut` | **No** |
| Cliente nuevo: teléfono | `tfClienteTelefono` | **No** |
| Cliente nuevo: correo | `tfClienteCorreo` | **No** |
| Cliente nuevo: dirección | `tfClienteDireccion` | **No** |
| Aviso de cliente | `lblAvisoCliente` | **No** |

### 3.7 Diagnóstico del flujo actual

1. Se abre la vista y se listan los vehículos de la empresa.
2. El botón “+ Registrar Vehículo” abre el diálogo con el pop-up.
3. El pop-up muestra los paneles de cliente; al abrir se selecciona “Cliente existente”.
4. **El combo de clientes está vacío**, los combos de marca/modelo están vacíos y el botón Guardar está deshabilitado.
5. No hay forma de completar el registro; el flujo muere en el paso 4.

---

## 4. Decisiones de diseño propuestas

1. **Mantener `Automovil`** como modelo de la tabla `vehiculo`. No se renombra a `Vehiculo` para no romper `Cliente`, `ClienteJdbcDAO`, `VehiculoJdbcDAO`, `ClienteController` ni la vista. Si más adelante se quiere el nombre `Vehiculo`, se hace un refactor separado.
2. **Crear `TipoMarca`, `Marca` y `Modelo`** en `model.mainmodels`.
3. **Usar constantes** `TipoMarca.AUTOMOVIL = 1`, `MOTO = 2`, `AMBOS = 3`; no depender de los textos de `nombre_tipo` para filtrar.
4. **Filtrar marcas** con `id_tipo_marca IN (?, 3)`; el parámetro será 1 o 2 según el radio seleccionado. Así una marca “automóvil/moto” aparece en ambos casos.
5. **Filtrar modelos** por `id_marca` una vez agregada la columna.
6. **Separar DAOs de catálogo** (`MarcaJdbcDAO`, `ModeloJdbcDAO`) de `VehiculoJdbcDAO`; el controller los orquesta. No se crea una capa `service` para no romper la arquitectura actual.
7. **No crear `TipoMarcaJdbcDAO`**: los tres tipos son fijos; se usan constantes y se valida el seed con una consulta de preflight.
8. **Reutilizar** `ClienteJdbcDAO.registrarClienteConAutomovil(...)` para cliente nuevo + vehículo y `VehiculoJdbcDAO.registrarAutomovil(...)` para cliente existente + vehículo.
9. **Validar en dos capas:** el controller valida el formulario y el cliente seleccionado; los DAOs validan reglas de negocio y consistencia (marca/modelo/tipo, patente, cliente activo).
10. **No modificar el FXML** estructuralmente; el pop-up ya tiene todos los controles. Solo se conectarán los `fx:id` existentes en el controller.
11. **Agregar `modelo.id_marca`** como prerrequisito de base de datos (sección 9.2), sin ejecutarlo en esta fase.

---

## 5. Clases de `mainmodels`

### 5.1 `TipoMarca` (nueva)

**Archivo:** `src/main/java/model/mainmodels/TipoMarca.java`

**Campos:**

| Campo | Tipo | Uso |
|---|---|---|
| `idTipoMarca` | `long` | PK de `tipo_marca` |
| `nombreTipo` | `String` | `automóvil`, `moto`, `automóvil/moto` |
| `descripcion` | `String` | Texto libre |

**Constantes y helpers:**

```java
public static final long AUTOMOVIL = 1L;
public static final long MOTO = 2L;
public static final long AMBOS = 3L;

public static long paraVehiculo(boolean esAutomovil) {
    return esAutomovil ? AUTOMOVIL : MOTO;
}

public boolean acepta(boolean esAutomovil) {
    return idTipoMarca == AMBOS
        || (esAutomovil && idTipoMarca == AUTOMOVIL)
        || (!esAutomovil && idTipoMarca == MOTO);
}
```

- Constructor vacío y constructor completo.
- Getters/setters.
- `toString()` → `nombreTipo`.

### 5.2 `Marca` (nueva)

**Archivo:** `src/main/java/model/mainmodels/Marca.java`

**Campos:**

| Campo | Tipo | Uso |
|---|---|---|
| `idMarca` | `long` | PK de `marca` |
| `nombreMarca` | `String` | Nombre visible en el combo |
| `descripcion` | `String` | Texto libre |
| `idTipoMarca` | `long` | Tipo de la marca |

- Constructor vacío y constructor completo.
- Getters/setters.
- `toString()` → `nombreMarca` (para el `ComboBox`).
- No se valida en la app la unicidad de `nombre_marca`; la base no la impone.

### 5.3 `Modelo` (nueva)

**Archivo:** `src/main/java/model/mainmodels/Modelo.java`

**Campos:**

| Campo | Tipo | Uso |
|---|---|---|
| `idModelo` | `long` | PK de `modelo` |
| `nombreModelo` | `String` | Nombre visible en el combo |
| `descripcion` | `String` | Texto libre |
| `idMarca` | `long` | Marca a la que pertenece |

- Constructor vacío y constructor completo.
- Getters/setters.
- `toString()` → `nombreModelo`.
- **Depende de `modelo.id_marca`.**

### 5.4 `Automovil` (adaptación)

**Archivo:** `src/main/java/model/mainmodels/Automovil.java`

**Cambios propuestos:**

- Mantener todos los campos actuales; **no** agregar columnas nuevas a `vehiculo`.
- `getTipoVehiculo()`: devolver `"Automóvil"` si `esAutomovil` es `true`; `"Moto"` si es `false`.
- Agregar un helper de normalización de patente, por ejemplo:
  ```java
  public String patenteNormalizada() {
      return patente == null ? null : patente.trim().toUpperCase();
  }
  ```
- Mantener `validar()` con las reglas actuales (marca/modelo > 0, patente obligatoria y máximo 15, kilometraje no negativo, año no futuro, color máximo 30, estado de taller válido).
- Opcional: agregar validación de patente con caracteres permitidos; no es imprescindible para esta fase.
- El controller se encargará de exigir los campos que la base permite nulos (`kilometraje`, `anio_fabricacion`, `color`) para el formulario de alta.

### 5.5 `Cliente` (adaptación menor)

**Archivo:** `src/main/java/model/mainmodels/Cliente.java`

- Mantener los campos y `validar()` actuales.
- Agregar `equals()`/`hashCode()` basados en `idCliente` para que el `ComboBox` y los filtros se comporten correctamente. Si `idCliente == 0`, comparar por identidad.
- `toString()` ya devuelve `nombre - rut`, útil para el combo.
- No se exige validación de RUT con módulo 11 en esta fase; la base solo impone UNIQUE `(id_empresa, rut)`. Se puede agregar después.
- La dirección se mantiene opcional (la base la permite nula y `validar()` no la exige). Si el negocio decide exigirla, se agrega una regla explícita.

### 5.6 Sobre una clase `Vehiculo`

No se propone crear una clase `Vehiculo` nueva. La clase que representa la tabla `vehiculo` es `Automovil` y ya está integrada en el resto del código. Crear otra clase obligaría a duplicar mapeos o a refactorizar `Cliente`, `ClienteJdbcDAO`, `VehiculoJdbcDAO`, `ClienteController` y `VehiculoController`. El plan mantiene `Automovil` y documenta que es el modelo de `vehiculo`.

---

## 6. Capa JDBC

### 6.1 Orden de implementación

1. `MarcaJdbcDAO` (catálogo de marcas filtrado por tipo).
2. `ModeloJdbcDAO` (catálogo de modelos filtrado por marca).
3. `ClienteJdbcDAO` (listado liviano para combo + validación de cliente activo/empresa + error de RUT duplicado).
4. `VehiculoJdbcDAO` (validaciones de consistencia marca/modelo/tipo, cliente activo, patente normalizada y estado por defecto).
5. `VehiculoController` (orquestación del pop-up).
6. Pruebas manuales y verificación de datos.

### 6.2 `MarcaJdbcDAO` (nuevo)

**Archivo:** `src/main/java/dao/MarcaJdbcDAO.java`

**Responsabilidad:** leer marcas por tipo, sin escritura.

**Consulta principal:**

```sql
SELECT id_marca, nombre_marca, descripcion, id_tipo_marca
FROM marca
WHERE id_tipo_marca IN (?, ?)
ORDER BY nombre_marca;
```

- Parámetros: `idTipoMarcaSeleccionado` y `TipoMarca.AMBOS` (3).
- Si el usuario elige Automóvil (1): `IN (1, 3)`.
- Si el usuario elige Moto (2): `IN (2, 3)`.
- Las marcas con `id_tipo_marca NULL` no se listan; los seeds deben completar el campo.
- No se filtra por `activo` porque `marca` no tiene esa columna.

**Métodos sugeridos:**

```java
public List<Marca> listarPorTipo(long idTipoMarca)
public Marca buscarPorId(long idMarca) // opcional, para validaciones puntuales
```

- Usar `ConexionBD.obtenerConexion()`, `PreparedStatement` y `ResultSet`.
- Mapear a `Marca` con `idMarca`, `nombreMarca`, `descripcion`, `idTipoMarca`.
- Validar `idTipoMarca` en `{AUTOMOVIL, MOTO, AMBOS}`; si no, `IllegalArgumentException`.
- Envolver `SQLException` en `RuntimeException("Error al listar las marcas", e)`.

### 6.3 `ModeloJdbcDAO` (nuevo)

**Archivo:** `src/main/java/dao/ModeloJdbcDAO.java`

**Responsabilidad:** leer modelos por marca, sin escritura.

**Consulta principal (requiere `modelo.id_marca`):**

```sql
SELECT id_modelo, nombre_modelo, descripcion, id_marca
FROM modelo
WHERE id_marca = ?
ORDER BY nombre_modelo;
```

**Métodos sugeridos:**

```java
public List<Modelo> listarPorMarca(long idMarca)
public Modelo buscarPorId(long idModelo) // opcional
```

- Validar `idMarca > 0`.
- Mapear a `Modelo` con `idModelo`, `nombreModelo`, `descripcion`, `idMarca`.
- Envolver `SQLException` en `RuntimeException("Error al listar los modelos", e)`.
- **Si `modelo.id_marca` no se agrega, este DAO no puede implementarse tal como está descrito.**

### 6.4 `ClienteJdbcDAO` (adaptaciones)

**Archivo:** `src/main/java/dao/ClienteJdbcDAO.java`

**A. Listado liviano para el combo del pop-up**

Agregar un método que no cargue vehículos:

```java
public List<Cliente> listarClientesActivos(long idEmpresa)
```

Consulta:

```sql
SELECT id_cliente, id_empresa, nombre, numero_telefono, correo,
       direccion, rut, activo
FROM cliente
WHERE id_empresa = ? AND activo = true
ORDER BY nombre;
```

- Reutilizar un helper privado `mapearCliente(ResultSet)` para no duplicar el mapeo entre `listarClientes(...)` y `listarClientesActivos(...)`.
- `listarClientes(...)` puede seguir existiendo para la vista Clientes; solo se refactoriza el mapeo si se desea. No es obligatorio cambiar su comportamiento.
- El pop-up usará este método para llenar `cbClienteExistente`.

**B. Validación del cliente seleccionado**

Agregar:

```java
public Cliente buscarClienteActivo(long idCliente, long idEmpresa)
```

Consulta:

```sql
SELECT id_cliente, id_empresa, nombre, numero_telefono, correo,
       direccion, rut, activo
FROM cliente
WHERE id_cliente = ? AND id_empresa = ? AND activo = true;
```

- Devolver `null` si no existe, está inactivo o pertenece a otra empresa.
- El controller exigirá un resultado no nulo antes de guardar.
- Esto protege contra selecciones obsoletas y contra datos de otra empresa.

**C. RUT duplicado**

- La base tiene `UNIQUE (id_empresa, rut)`.
- Al registrar un cliente, si `SQLException` tiene SQLState `23505`, lanzar una excepción de negocio:
  ```java
  throw new IllegalArgumentException(
      "Ya existe un cliente con ese RUT en la empresa.");
  ```
- Tener en cuenta que el UNIQUE incluye clientes inactivos; si el RUT existe en un cliente inactivo, el alta fallará igual. Para esta fase se informa el conflicto; reactivar clientes queda fuera de alcance.
- El método `insertarCliente(...)` actual sigue siendo privado y reutilizado por la transacción cliente + vehículo.

**D. No cambiar las firmas existentes**

- `registrarCliente`, `listarClientes`, `registrarClienteConAutomovil`, `resolverIdEmpresa` se mantienen para no romper `ClienteController` ni otras llamadas.

### 6.5 `VehiculoJdbcDAO` (adaptaciones)

**Archivo:** `src/main/java/dao/VehiculoJdbcDAO.java`

**A. Validación marca/modelo/tipo**

Agregar un método privado que se ejecute antes del `INSERT` (y opcionalmente antes del `UPDATE`):

```sql
SELECT 1
FROM marca m
INNER JOIN modelo mo ON mo.id_marca = m.id_marca
WHERE m.id_marca = ?
  AND mo.id_modelo = ?
  AND m.id_tipo_marca IN (?, ?);
```

- Parámetros: `idMarca`, `idModelo`, `tipoVehiculo` (1 o 2) y `TipoMarca.AMBOS` (3).
- Si no devuelve fila, lanzar `IllegalArgumentException("La marca y el modelo seleccionados no corresponden al tipo de vehículo.")`.
- Este método depende de `modelo.id_marca`.

**B. Validación de cliente activo**

Agregar una consulta:

```sql
SELECT 1 FROM cliente WHERE id_cliente = ? AND activo = true;
```

- Ejecutarla en la misma conexión de la inserción, tanto para el alta simple como para la transacción cliente + vehículo.
- Si no hay fila, lanzar `IllegalArgumentException("El cliente seleccionado no está activo.")`.
- La validación de que el cliente pertenece a la empresa de la sesión se hace en el controller con `ClienteJdbcDAO.buscarClienteActivo(...)`.

**C. Normalización de patente**

- Antes de validar/insertar, normalizar: `trim()`, mayúsculas y eliminar espacios internos.
- Mantener la validación existente de duplicado activo con `lower(patente) = lower(?)`.
- La base no tiene UNIQUE de patente; la comprobación en Java evita duplicados en el flujo normal. Si se quiere blindar contra concurrencia, se propone un índice UNIQUE parcial en la sección 9.4 (opcional, no ejecutado).

**D. Estado por defecto**

- Al registrar un vehículo nuevo, asignar `estadoTaller = "en_espera"` si viene nulo.
- La columna `estado_taller` es nullable, pero la vista de estadísticas cuenta `en_espera`; un valor nulo no aparecería en “En Espera”.

**E. Inserción**

- Mantener el `SQL_INSERTAR` actual:
  ```sql
  INSERT INTO vehiculo(id_marca, id_cliente, kilometraje, es_a_combustion,
                       es_manual, patente, anio_fabricacion, id_modelo,
                       es_automovil, color, estado_taller, activo)
  VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);
  ```
- Mantener `RETURN_GENERATED_KEYS` y el mapeo de `id_vehiculo`.
- Mantener el método package-private `insertar(Connection, Automovil, long idCliente)` para que `ClienteJdbcDAO` lo use en la transacción.

**F. Lectura**

- Mantener `SQL_SELECT` con los `INNER JOIN` actuales a `marca`, `modelo` y `cliente`.
- No es necesario unir `tipo_marca` para el listado; el tipo del vehículo está en `es_automovil`.
- Opcional: agregar `m.id_tipo_marca` al `SELECT` si se quiere mostrar el tipo de la marca en la ficha; no es requisito.

**G. Errores**

- Las validaciones de negocio (`patente duplicada`, `marca/modelo inconsistentes`, `cliente inactivo`) se lanzan como `IllegalArgumentException` para que el controller muestre un mensaje claro.
- Los `SQLException` se envuelven en `RuntimeException` como hoy.

### 6.6 Transacciones

| Flujo | Método | Transacción |
|---|---|---|
| Cliente existente + vehículo nuevo | `VehiculoJdbcDAO.registrarAutomovil(automovil, idCliente)` | Una sola inserción; no requiere transacción explícita, pero se valida en la misma conexión. |
| Cliente nuevo + vehículo nuevo | `ClienteJdbcDAO.registrarClienteConAutomovil(cliente, automovil, sesion)` | Transacción existente: inserta cliente y vehículo; rollback si falla cualquiera. |
| Catálogos | `MarcaJdbcDAO`, `ModeloJdbcDAO` | Solo lectura; sin transacción explícita. |
| Clientes del combo | `ClienteJdbcDAO.listarClientesActivos(idEmpresa)` | Solo lectura. |

### 6.7 Orden de consultas en el flujo de guardado

**Cliente existente:**

1. `ClienteJdbcDAO.buscarClienteActivo(idCliente, idEmpresa)` → valida cliente.
2. `VehiculoJdbcDAO.validarMarcaModelo(idMarca, idModelo, tipoVehiculo)` → valida catálogo.
3. `VehiculoJdbcDAO.validarPatenteUnica(patente)` → valida duplicado.
4. `VehiculoJdbcDAO.registrarAutomovil(...)` → `INSERT` y retorno de `id_vehiculo`.

**Cliente nuevo:**

1. `Cliente.validar()` en memoria y validación de campos del controller.
2. `VehiculoJdbcDAO.validarMarcaModelo(...)`.
3. `VehiculoJdbcDAO.validarPatenteUnica(...)`.
4. `ClienteJdbcDAO.registrarClienteConAutomovil(...)` → transacción:
   - `INSERT cliente`.
   - `INSERT vehiculo` (con el `id_cliente` generado).
   - `COMMIT` o `ROLLBACK`.

---

## 7. `VehiculoController`

### 7.1 Campos `@FXML` que se deben agregar

Además de los actuales, declarar:

```java
// Vehículo
@FXML private ComboBox<Marca> cbMarca;
@FXML private ComboBox<Modelo> cbModelo;
@FXML private TextField tfPatente;
@FXML private ComboBox<Integer> cbAnioFabricacion;
@FXML private TextField tfKilometraje;
@FXML private TextField tfColor;
@FXML private ToggleGroup tgTipoVehiculo;
@FXML private RadioButton rbAutomovil;
@FXML private RadioButton rbMoto;
@FXML private ToggleGroup tgTransmision;
@FXML private RadioButton rbManual;
@FXML private RadioButton rbAutomatico;
@FXML private ToggleGroup tgCombustible;
@FXML private RadioButton rbCombustion;
@FXML private RadioButton rbElectrico;

// Cliente
@FXML private ComboBox<Cliente> cbClienteExistente;
@FXML private TextField tfClienteNombre;
@FXML private TextField tfClienteRut;
@FXML private TextField tfClienteTelefono;
@FXML private TextField tfClienteCorreo;
@FXML private TextField tfClienteDireccion;
@FXML private Label lblAvisoCliente;
```

Mantener los campos actuales: `popupRegistroVehiculo`, `panelClienteExistente`, `panelClienteNuevo`, `rbClienteExistente`, `rbClienteNuevo`, `btnCancelarRegistroVehiculo`, `btnGuardarVehiculo`.

**Nota:** `cbAnioFabricacion` puede inyectarse como `ComboBox<Integer>` aunque el FXML no declare genéricos; el borrado de tipos de Java lo permite. Si se prefiere, usar `ComboBox<String>` y parsear; se recomienda `Integer`.

### 7.2 DAOs e instancias del controller

```java
private final VehiculoJdbcDAO vehiculoDAO = new VehiculoJdbcDAO();
private final ClienteJdbcDAO clienteDAO = new ClienteJdbcDAO();
private final MarcaJdbcDAO marcaDAO = new MarcaJdbcDAO();
private final ModeloJdbcDAO modeloDAO = new ModeloJdbcDAO();

private final ObservableList<Marca> marcas = FXCollections.observableArrayList();
private final ObservableList<Modelo> modelos = FXCollections.observableArrayList();
private final ObservableList<Cliente> clientes = FXCollections.observableArrayList();
private FilteredList<Cliente> clientesFiltradosCombo;
```

### 7.3 `initialize()`

Orden propuesto:

1. `configurarColumnas()`
2. `configurarTabla()`
3. `configurarAcciones()`
4. `configurarPopupRegistroVehiculo()`
5. `cargarVehiculos()`

Dentro de `configurarPopupRegistroVehiculo()`:

- Configurar `btnGuardarVehiculo.setOnAction(event -> guardarVehiculo())`.
- Configurar `btnCancelarRegistroVehiculo` y `btnCerrarPopupVehiculo` (si se agrega) para cerrar.
- Configurar listeners de radios de tipo, transmisión y combustible.
- Configurar listeners de selección de `cbMarca` y `cbModelo`.
- Configurar listeners de texto de todos los campos para actualizar el estado de Guardar.
- Configurar el combo de clientes con `FilteredList` y `StringConverter`.
- Configurar `cbAnioFabricacion` con la lista de años.
- Llamar a `limpiarFormulario()` para dejar el estado inicial.

### 7.4 Carga de catálogos

**Años (`cbAnioFabricacion`):**

- Poblar con años desde el año actual hasta 1950 (o 1900).
- `setEditable(true)` ya está en el FXML.
- `StringConverter<Integer>` para mostrar el año como texto.
- Al guardar, leer `getValue()`; si es nulo, intentar parsear el editor; validar rango.

**Clientes (`cbClienteExistente`):**

- Al abrir el pop-up (no solo en `initialize`), llamar a `cargarClientesExistentes()`:
  ```java
  SesionUsuario sesion = GestorSesion.obtenerSesion();
  clientes.setAll(clienteDAO.listarClientesActivos(sesion.getIdEmpresa()));
  ```
- Crear `clientesFiltradosCombo = new FilteredList<>(clientes, c -> true)`.
- `cbClienteExistente.setItems(clientesFiltradosCombo)`.
- `StringConverter<Cliente>` que muestre `cliente.getNombre() + " - " + cliente.getRut()`.
- Listener en `cbClienteExistente.getEditor().textProperty()`:
  - Si el texto coincide con el `StringConverter.toString(getValue())`, no filtrar (es una selección).
  - Si no, limpiar `cbClienteExistente.setValue(null)` y aplicar el predicado por nombre/RUT.
- Listener en `valueProperty()`:
  - Actualizar `lblAvisoCliente` con el cliente seleccionado.
  - Llamar a `actualizarEstadoBotonGuardar()`.
- Al abrir, limpiar texto, valor y predicado.

**Marcas (`cbMarca`):**

- Al abrir el pop-up y cada vez que cambie el tipo:
  ```java
  long tipo = rbMoto.isSelected() ? TipoMarca.MOTO : TipoMarca.AUTOMOVIL;
  marcas.setAll(marcaDAO.listarPorTipo(tipo));
  cbMarca.setItems(marcas);
  cbMarca.getSelectionModel().clearSelection();
  modelos.clear();
  cbModelo.getSelectionModel().clearSelection();
  cbModelo.setDisable(true);
  ```
- Si `marcas` está vacío, mostrar en `lblAvisoCliente` o en un label auxiliar “No hay marcas para este tipo”; deshabilitar Guardar.

**Modelos (`cbModelo`):**

- Listener en `cbMarca.valueProperty()`:
  ```java
  Marca marca = cbMarca.getValue();
  if (marca == null) {
      modelos.clear();
      cbModelo.setDisable(true);
  } else {
      modelos.setAll(modeloDAO.listarPorMarca(marca.getIdMarca()));
      cbModelo.setDisable(false);
  }
  cbModelo.getSelectionModel().clearSelection();
  actualizarEstadoBotonGuardar();
  ```
- Si no hay modelos, mostrando aviso y deshabilitando Guardar.

### 7.5 Cascada tipo → marca → modelo

| Acción | Efecto |
|---|---|
| Cambia `rbAutomovil` / `rbMoto` | Recargar marcas con `TipoMarca.AUTOMOVIL` o `MOTO`; limpiar marca y modelo; deshabilitar modelo hasta elegir marca. |
| Cambia `cbMarca` | Recargar modelos de esa marca; limpiar modelo; habilitar `cbModelo` si hay modelos. |
| Cambia `cbModelo` | Solo actualiza el estado de Guardar. |
| Se abre el pop-up | Seleccionar Automóvil por defecto; cargar marcas `IN (1,3)`; limpiar marca/modelo. |

- La marca tipo 3 aparece tanto para Automóvil como para Moto.
- La marca tipo 1 no aparece para Moto; la tipo 2 no aparece para Automóvil.
- El modelo debe pertenecer a la marca elegida.

### 7.6 Alternancia cliente existente / cliente nuevo

`actualizarSeleccionCliente()` ya existe; se amplía:

- `rbClienteNuevo` seleccionado:
  - Mostrar `panelClienteNuevo` y ocultar `panelClienteExistente`.
  - Limpiar selección del combo de clientes y predicado.
  - Actualizar aviso: “Completa los datos del nuevo cliente.”
- `rbClienteExistente` seleccionado:
  - Mostrar `panelClienteExistente` y ocultar `panelClienteNuevo`.
  - Limpiar campos del cliente nuevo (o conservarlos si se desea; se recomienda limpiar para evitar datos residuales).
  - Actualizar aviso: “Selecciona un cliente de la lista.”
- En ambos casos llamar a `actualizarEstadoBotonGuardar()`.

### 7.7 Habilitación del botón Guardar

`actualizarEstadoBotonGuardar()` debe dejar `btnGuardarVehiculo` habilitado **solo si**:

- Hay un tipo de vehículo seleccionado (siempre hay uno por defecto).
- `cbMarca.getValue() != null`.
- `cbModelo.getValue() != null`.
- `tfPatente` no vacío.
- `cbAnioFabricacion` tiene un año válido (valor o editor parseable).
- `tfKilometraje` es un entero >= 0.
- `tfColor` no vacío.
- Hay una modalidad de cliente seleccionada (`rbClienteExistente` o `rbClienteNuevo`).
- Si es cliente existente: `cbClienteExistente.getValue() != null`.
- Si es cliente nuevo: nombre, RUT, teléfono y correo no vacíos; teléfono parseable; correo con formato básico; dirección opcional.
- No hay errores de catálogo (marcas/modelos cargados).

El label `lblAvisoCliente` debe indicar qué falta cuando el botón está deshabilitado (por ejemplo, “Selecciona una marca”, “Selecciona un modelo”, “Selecciona un cliente”, “Completa los datos del cliente nuevo”).

> **Regla clave del requisito:** el botón **no debe habilitarse** hasta que exista una asociación de cliente válida: cliente existente seleccionado o datos completos de cliente nuevo.

### 7.8 Flujo de guardado

`guardarVehiculo()`:

1. Obtener la sesión con `GestorSesion.obtenerSesion()`; si es nula, mostrar alerta y cerrar.
2. Validar el formulario completo (`validarFormulario()`); si falla, mostrar alerta y no cerrar.
3. Construir `Automovil`:
   - `idMarca = cbMarca.getValue().getIdMarca()`.
   - `idModelo = cbModelo.getValue().getIdModelo()`.
   - `patente = tfPatente.getText().trim().toUpperCase()`.
   - `kilometraje = Integer.parseInt(tfKilometraje.getText().trim())`.
   - `anioFabricacion = LocalDate.of(anio, 1, 1)`.
   - `color = tfColor.getText().trim()`.
   - `esAutomovil = rbAutomovil.isSelected()`.
   - `esManual = rbManual.isSelected()`.
   - `esACombustion = rbCombustion.isSelected()`.
   - `estadoTaller = "en_espera"`.
   - `activo = true`.
4. Si `rbClienteNuevo.isSelected()`:
   - Construir `Cliente` con nombre, RUT, teléfono, correo, dirección.
   - Llamar a `clienteDAO.registrarClienteConAutomovil(cliente, automovil, sesion)`.
5. Si `rbClienteExistente.isSelected()`:
   - Obtener el `Cliente` seleccionado.
   - Validar con `clienteDAO.buscarClienteActivo(idCliente, sesion.getIdEmpresa())`.
   - Llamar a `vehiculoDAO.registrarAutomovil(automovil, idCliente)`.
6. En éxito:
   - Cerrar el diálogo.
   - `cargarVehiculos()` para refrescar tabla y estadísticas.
   - Mostrar alerta de confirmación con la patente y el cliente.
   - `limpiarFormulario()` para la próxima apertura.
7. En error de negocio (`IllegalArgumentException`):
   - Mostrar alerta con el mensaje.
   - Mantener el diálogo abierto con los datos.
8. En error técnico (`RuntimeException`):
   - Mostrar alerta genérica “No se pudo registrar el vehículo”.
   - Registrar `printStackTrace()` como hace el proyecto actualmente.

### 7.9 Limpieza y cierre

`limpiarFormulario()`:

- Limpiar `tfPatente`, `tfKilometraje`, `tfColor`.
- `cbMarca` y `cbModelo`: limpiar selección e ítems; deshabilitar modelo.
- `cbAnioFabricacion`: limpiar valor/editor.
- Seleccionar `rbAutomovil`, `rbManual`, `rbCombustion`.
- Seleccionar `rbClienteExistente`.
- Limpiar `cbClienteExistente` (texto, valor, predicado).
- Limpiar todos los `tfCliente*`.
- Mostrar/ocultar paneles según `rbClienteExistente`.
- Actualizar `lblAvisoCliente` y `btnGuardarVehiculo` (deshabilitado).
- Recargar las marcas de Automóvil y limpiar modelos.

Se llama:

- Al abrir el pop-up (`abrirFormularioRegistroVehiculo`).
- Después de guardar con éxito.
- Opcionalmente en `dialogoRegistroVehiculo.setOnHidden(...)`.

`cerrarFormularioRegistroVehiculo()` ya existe y cierra el diálogo; se reutiliza para Cancelar y para el cierre después de guardar.

### 7.10 Manejo de errores y mensajes

| Situación | Mensaje sugerido |
|---|---|
| Sin sesión | “No hay una sesión activa. Inicia sesión nuevamente.” |
| Marca no seleccionada | “Selecciona una marca.” |
| Modelo no seleccionado | “Selecciona un modelo.” |
| Patente vacía | “La patente es obligatoria.” |
| Patente duplicada | “Ya existe un vehículo activo con la patente X.” |
| Año inválido | “El año de fabricación debe estar entre 1900 y el año actual.” |
| Kilometraje inválido | “El kilometraje debe ser un número mayor o igual a 0.” |
| Color vacío | “El color es obligatorio.” |
| Cliente existente no seleccionado | “Selecciona un cliente de la lista.” |
| Cliente inactivo o de otra empresa | “El cliente seleccionado no está activo o no pertenece a tu empresa.” |
| Cliente nuevo incompleto | “Completa nombre, RUT, teléfono y correo del cliente.” |
| RUT duplicado | “Ya existe un cliente con ese RUT en la empresa.” |
| Error de conexión | “No se pudo conectar con la base de datos.” |

---

## 8. Flujos completos de `vehiculo-view.fxml`

### Flujo A — Carga de la vista

1. `initialize()` configura tabla, búsqueda, estadísticas y ficha.
2. `cargarVehiculos()` obtiene los vehículos activos de la empresa de la sesión.
3. La tabla muestra patente, marca, modelo, año, color, propietario, kilometraje y estado.
4. Las tarjetas calculan total, en taller, listos y en espera.
5. **Resultado:** la vista carga aunque no haya vehículos; el placeholder se muestra.

### Flujo B — Abrir el pop-up

1. El usuario pulsa “+ Registrar Vehículo”.
2. `abrirFormularioRegistroVehiculo()`:
   - Crea/reutiliza el `Dialog`.
   - Limpia el formulario.
   - Carga años y clientes de la empresa.
   - Selecciona Automóvil, Manual, Combustión y Cliente existente.
   - Carga marcas `IN (1,3)`.
   - Deja `cbModelo` deshabilitado hasta elegir marca.
   - Deja Guardar deshabilitado.
3. **Resultado:** el pop-up se abre con datos limpios y catálogos listos.

### Flujo C — Completar datos del vehículo

1. El usuario elige tipo (Automóvil/Moto).
2. Ingresa patente, año, kilometraje y color.
3. Selecciona transmisión y combustible.
4. **Resultado:** los valores se reflejan en el formulario; Guardar sigue deshabilitado hasta completar cliente y catálogos.

### Flujo D — Cascada tipo → marca → modelo

1. Al cambiar el tipo, se recargan las marcas correspondientes.
2. Se limpian marca y modelo.
3. Al elegir marca, se cargan sus modelos.
4. Se limpia el modelo.
5. Al elegir modelo, se valida la combinación.
6. **Resultado:** solo se pueden elegir marcas/modelos compatibles.

**Casos de borde:**

- Marca tipo 1 (automóvil): aparece solo con Automóvil.
- Marca tipo 2 (moto): aparece solo con Moto.
- Marca tipo 3 (ambos): aparece con ambos.
- Marca sin modelos: se muestra aviso y se deshabilita Guardar.
- Tipo sin marcas: se muestra aviso y se deshabilita Guardar.

### Flujo E — Cliente existente

1. Se muestra el panel de búsqueda.
2. El combo contiene los clientes activos de la empresa.
3. Al escribir, la lista se filtra por nombre o RUT.
4. Al seleccionar un cliente, se muestra su nombre/RUT y se actualiza Guardar.
5. Si se borra el texto/selección, Guardar se deshabilita.
6. **Resultado:** solo se puede guardar con un cliente existente válido.

### Flujo F — Cliente nuevo

1. Se selecciona “Registrar cliente nuevo”.
2. Se muestra el panel con nombre, RUT, teléfono, correo y dirección.
3. Se completan los datos.
4. Guardar se habilita cuando los campos obligatorios están completos.
5. **Resultado:** el vehículo se guardará junto con el cliente en una transacción.

### Flujo G — Guardar con cliente existente

1. Se valida el formulario.
2. Se valida que el cliente siga activo y sea de la empresa.
3. Se valida marca/modelo/tipo.
4. Se valida patente duplicada.
5. Se inserta el vehículo con `id_cliente`.
6. Se cierra el diálogo, se refresca la tabla y se muestra confirmación.
7. **Resultado:** el vehículo aparece en la tabla y en las estadísticas.

### Flujo H — Guardar con cliente nuevo

1. Se valida el formulario.
2. Se valida marca/modelo/tipo y patente duplicada.
3. Se ejecuta la transacción `cliente + vehículo`.
4. Si el cliente falla (por ejemplo, RUT duplicado), se hace rollback y no se crea el vehículo.
5. Si todo funciona, se cierra, se refresca y se confirma.
6. **Resultado:** cliente y vehículo quedan asociados y visibles.

### Flujo I — Cancelar / cerrar

1. “Cancelar” o la X del diálogo cierran sin escribir.
2. En la próxima apertura, el formulario se limpia.
3. **Resultado:** no se crean registros parciales.

### Flujo J — Errores y catálogos vacíos

1. Si no hay marcas/modelos/clientes, se muestra un mensaje y Guardar permanece deshabilitado.
2. Si la base falla, se muestra “No se pudo conectar con la base de datos”.
3. Si la patente o el RUT están duplicados, se muestra el mensaje de negocio.
4. **Resultado:** el usuario entiende qué corregir; no se cierran datos por error.

### Flujo K — Refresco de la vista

1. Después de guardar, `cargarVehiculos()` recarga la lista desde la base.
2. Las tarjetas y la ficha se actualizan.
3. El buscador sigue funcionando.
4. **Resultado:** el nuevo vehículo aparece sin reiniciar la aplicación.

### Flujo L — Aislamiento por empresa

1. El combo de clientes solo lista clientes de `sesion.getIdEmpresa()`.
2. La validación del cliente vuelve a comprobar `id_empresa` y `activo`.
3. El listado de vehículos filtra por `c.id_empresa`.
4. **Resultado:** no se pueden asociar clientes de otra empresa.

### Flujos fuera de alcance de esta fase

Los siguientes botones siguen como placeholders y no bloquean el registro de vehículos:

- **Historial Técnico:** requiere `OrdenTrabajoJdbcDAO` y la tabla `orden_trabajo`.
- **Imprimir Ficha:** requiere definir el formato/impresión; no es necesario para registrar.
- **Ver Orden de Trabajo:** requiere el módulo de órdenes.
- **Registrar Diagnóstico:** requiere el módulo de órdenes/servicios.
- **Editar Datos:** el DAO tiene `actualizar`, pero el flujo de edición no está solicitado en esta fase; se puede reutilizar el pop-up en una fase posterior.
- **Columna Acciones:** muestra “—” y no tiene edición/eliminación en la UI.

> El plan deja 100% operativo el **registro de vehículos** y el listado/estadísticas. Los placeholders dependen de módulos que no forman parte de este alcance; si se quieren incluir, se debe aprobar una fase adicional.

---

## 9. Prerrequisitos de base de datos (propuesta, no ejecutada)

> **No se ejecutó ningún cambio en la base durante esta fase.** Los siguientes puntos son para que el equipo los aplique/confirme antes de programar.

### 9.1 Seeds de `tipo_marca`

Verificar que existan exactamente:

```sql
SELECT id_tipo_marca, nombre_tipo FROM tipo_marca ORDER BY id_tipo_marca;
-- Esperado:
-- 1 | automóvil
-- 2 | moto
-- 3 | automóvil/moto
```

- Si los IDs no coinciden con 1/2/3, ajustar las constantes de `TipoMarca` o insertar con IDs explícitos.
- `tipo_marca.nombre_tipo` tiene UNIQUE; no duplicar.

### 9.2 `modelo.id_marca` (bloqueante para la cascada)

DDL propuesto **solo como referencia**, a aplicar por el equipo si se aprueba:

```sql
-- 1. Agregar la columna (permitir nulos mientras se puebla)
ALTER TABLE modelo ADD COLUMN id_marca BIGINT;

-- 2. Poblar id_marca desde la fuente de datos maestros
-- UPDATE modelo SET id_marca = ... WHERE ...;

-- 3. Exigir NOT NULL una vez poblada
ALTER TABLE modelo ALTER COLUMN id_marca SET NOT NULL;

-- 4. FK a marca
ALTER TABLE modelo
    ADD CONSTRAINT modelo_marca_fk
    FOREIGN KEY (id_marca) REFERENCES marca(id_marca);

-- 5. Índice para el filtro por marca
CREATE INDEX modelo_marca_idx ON modelo (id_marca);

-- 6. Opcional: evitar modelos duplicados dentro de una marca
-- ALTER TABLE modelo
--     ADD CONSTRAINT uq_modelo_marca_nombre UNIQUE (id_marca, nombre_modelo);
```

**Sin este cambio, `ModeloJdbcDAO.listarPorMarca(...)` y la cascada no se pueden implementar.**

### 9.3 Seeds de `marca`

- Cada marca debe tener `id_tipo_marca` en `{1, 2, 3}`.
- No dejar `id_tipo_marca` nulo: si queda nulo, la marca no se listará.
- `marca.nombre_marca` es `VARCHAR(20)`; respetar el largo.

Ejemplo referencial (no ejecutar en esta fase):

```sql
INSERT INTO marca (nombre_marca, descripcion, id_tipo_marca) VALUES
 ('Toyota', 'Automóviles', 1),
 ('Yamaha', 'Motos', 2),
 ('Honda', 'Automóviles y motos', 3);
```

### 9.4 Seeds de `modelo`

- Cada modelo debe tener `id_marca` (una vez agregada la columna) y corresponder a una marca existente.
- `modelo.nombre_modelo` es `VARCHAR(20)`.

Ejemplo referencial:

```sql
INSERT INTO modelo (nombre_modelo, descripcion, id_marca) VALUES
 ('Corolla', 'Sedán', 1),
 ('Yaris', 'Hatchback', 1),
 ('FZ', 'Moto', 2),
 ('CB500', 'Moto', 2);
```

### 9.5 Endurecimiento opcional (no imprescindible)

- `ALTER TABLE marca ALTER COLUMN id_tipo_marca SET NOT NULL;` después de poblar.
- `CREATE UNIQUE INDEX ... ON vehiculo (lower(patente)) WHERE activo = true;` para blindar duplicados de patente. La app ya valida; el índice evita carreras.
- Índices de apoyo en `vehiculo(id_marca)`, `vehiculo(id_modelo)`, `vehiculo(id_cliente)`; la base actual no los tiene, pero el volumen es bajo.
- UNIQUE `(id_marca, nombre_modelo)` para modelos.

### 9.6 Preflight antes de implementar

```sql
SELECT id_tipo_marca, nombre_tipo FROM tipo_marca ORDER BY 1;
SELECT id_marca, nombre_marca, id_tipo_marca FROM marca ORDER BY 1;
SELECT id_modelo, nombre_modelo, id_marca FROM modelo ORDER BY 1;
SELECT count(*) FROM vehiculo;
```

Verificar que:

- `tipo_marca` tiene los 3 valores.
- `marca` tiene marcas con tipo 1, 2 y 3.
- `modelo` tiene `id_marca` y modelos para cada marca.
- No hay marcas/modelos con FK inválida.

---

## 10. Archivos a crear/modificar en la fase de implementación

> Esta sección es informativa. **En esta fase no se creó ni modificó ninguno de estos archivos.**

### 10.1 Nuevos

| Archivo | Propósito |
|---|---|
| `src/main/java/model/mainmodels/TipoMarca.java` | Constantes y modelo del catálogo de tipos. |
| `src/main/java/model/mainmodels/Marca.java` | Modelo de `marca`. |
| `src/main/java/model/mainmodels/Modelo.java` | Modelo de `modelo` (con `idMarca`). |
| `src/main/java/dao/MarcaJdbcDAO.java` | Consulta de marcas por tipo. |
| `src/main/java/dao/ModeloJdbcDAO.java` | Consulta de modelos por marca. |

### 10.2 Modificados

| Archivo | Cambio |
|---|---|
| `src/main/java/model/mainmodels/Automovil.java` | `getTipoVehiculo()` y normalización de patente; sin cambios de columnas. |
| `src/main/java/model/mainmodels/Cliente.java` | `equals`/`hashCode` por `idCliente`; sin cambios estructurales. |
| `src/main/java/dao/ClienteJdbcDAO.java` | Listado liviano para combo, validación de cliente activo y manejo de RUT duplicado. |
| `src/main/java/dao/VehiculoJdbcDAO.java` | Validación marca/modelo/tipo, cliente activo, patente normalizada y estado por defecto. |
| `src/main/java/controller/VehiculoController.java` | Campos `@FXML`, carga de catálogos, cascada, cliente, validaciones, guardado y reset. |
| `src/main/resources/view/vehiculo-view.fxml` | **Sin cambios estructurales obligatorios**; opcional: asteriscos de obligatorios o botón de cierre. |

### 10.3 Sin cambios

- `pom.xml`: no requiere dependencias nuevas; JavaFX y PostgreSQL ya están.
- `ConexionBD.java`: se mantiene el patrón actual.
- `ClienteController.java`: no requiere cambios; el nuevo cliente aparecerá al recargar.
- `LoginController`, `MainStageController`: no se tocan.
- Base de datos: no se modifica en esta fase.

---

## 11. Plan de pruebas

### 11.1 Compilación

- Compilar con el JDK que usa el proyecto (27) y Maven disponible en el entorno.
- No se agregan dependencias; el código debe compilar sin warnings nuevos relevantes.

### 11.2 Pruebas manuales del flujo

| # | Caso | Resultado esperado |
|---|---|---|
| 1 | Abrir el pop-up sin catálogos | Se abre, muestra avisos, Guardar deshabilitado. |
| 2 | Tipo Automóvil | Marcas con tipo 1 y 3; no aparecen las de tipo 2. |
| 3 | Tipo Moto | Marcas con tipo 2 y 3; no aparecen las de tipo 1. |
| 4 | Marca tipo 3 | Aparece en ambos tipos. |
| 5 | Cambiar marca | Se recargan los modelos y se limpia la selección anterior. |
| 6 | Cliente existente: escribir nombre | La lista se filtra por nombre. |
| 7 | Cliente existente: escribir RUT | La lista se filtra por RUT. |
| 8 | Cliente existente: seleccionar | Guardar se habilita cuando el resto está completo. |
| 9 | Cliente nuevo: completar campos | Guardar se habilita. |
| 10 | Guardar con cliente existente | Se crea el vehículo, aparece en la tabla y en las estadísticas. |
| 11 | Guardar con cliente nuevo | Se crean cliente y vehículo en una transacción; aparecen ambos. |
| 12 | Patente duplicada | Mensaje de negocio; no se guarda. |
| 13 | RUT duplicado | Mensaje de negocio; no se crea cliente ni vehículo. |
| 14 | Marca/modelo de tipo incorrecto | No se permite la combinación; mensaje. |
| 15 | Cliente de otra empresa | No se lista y la validación lo rechaza. |
| 16 | Cancelar | No se guarda nada; al reabrir, formulario limpio. |
| 17 | Refrescar lista | El nuevo vehículo aparece sin reiniciar. |
| 18 | Empresa sin clientes | Combo vacío; se puede crear cliente nuevo. |

### 11.3 Pruebas de datos (solo después de implementar)

- Insertar un vehículo y verificar con SQL:
  ```sql
  SELECT v.id_vehiculo, v.patente, v.id_marca, v.id_modelo, v.id_cliente,
         v.es_automovil, v.es_manual, v.es_a_combustion, v.activo
  FROM vehiculo v
  ORDER BY v.id_vehiculo DESC LIMIT 1;
  ```
- Verificar que el `id_cliente` corresponda a la empresa de la sesión.
- Verificar que `modelo.id_marca` coincida con `vehiculo.id_marca`.
- Verificar que no se hayan creado clientes duplicados por RUT.

### 11.4 Casos de error de base

- Simular caída de conexión: la UI debe mostrar un error claro, no una excepción sin manejar.
- Simular catálogos vacíos: la UI no debe romperse; debe guiar al usuario.

---

## 12. Riesgos y decisiones pendientes

| Riesgo / decisión | Impacto | Mitigación |
|---|---|---|
| `modelo` no tiene `id_marca` | Bloquea la cascada marca → modelo. | Agregar la columna/FK antes de implementar (sección 9.2). |
| `tipo_marca` vacía | No se pueden filtrar marcas. | Seeds 1/2/3 antes de probar. |
| `marca`/`modelo` vacías | Combos vacíos; no se puede guardar. | Seeds con `id_tipo_marca`/`id_marca`. |
| `marca.id_tipo_marca` nullable | Marcas sin tipo no aparecen. | Poblar todas; opcional `NOT NULL`. |
| ID de tipos distinto de 1/2/3 | Filtros incorrectos. | Verificar seed; usar constantes o lookup. |
| Patente sin UNIQUE en DB | Duplicados por concurrencia. | Validación en app; opcional índice único parcial. |
| RUT UNIQUE incluye inactivos | No se puede reutilizar un RUT de cliente inactivo. | Informar el conflicto; reactivación fuera de alcance. |
| Teléfono `INTEGER` | Sin ceros iniciales ni formato internacional. | Parsear entero; documentar limitación. |
| Año como `DATE` | Se guarda una fecha completa. | Guardar 1 de enero del año; validar rango. |
| `Automovil` vs. `Vehiculo` | Nombre del modelo no coincide con la tabla. | Mantener `Automovil`; refactor posterior si se desea. |
| Diálogo reutilizado | Datos residuales entre aperturas. | `limpiarFormulario()` al abrir/después de guardar. |
| Botones placeholder | Historial/orden/diagnóstico no funcionan. | Fuera de alcance; fase adicional. |
| Sin tests automatizados | Regresiones silenciosas. | Pruebas manuales y, opcionalmente, JUnit posterior. |

---

## 13. Criterios de aceptación

- [ ] El pop-up se abre desde “+ Registrar Vehículo” y se cierra con Cancelar.
- [ ] Los combos de marca y modelo se llenan desde la base.
- [ ] Al cambiar el tipo, las marcas se filtran por `id_tipo_marca` (incluyendo tipo 3).
- [ ] Al cambiar la marca, los modelos se filtran por `id_marca`.
- [ ] El combo de clientes solo muestra clientes activos de la empresa de la sesión.
- [ ] El combo de clientes permite filtrar por nombre/RUT mientras se escribe.
- [ ] Se puede seleccionar un cliente existente y guardar el vehículo.
- [ ] Se puede registrar un cliente nuevo junto con el vehículo en una transacción.
- [ ] El botón Guardar permanece deshabilitado hasta que haya un cliente válido y los datos estén completos.
- [ ] Se validan patente duplicada, RUT duplicado, año, kilometraje y campos obligatorios.
- [ ] Al guardar, la tabla, las estadísticas y la ficha se refrescan.
- [ ] Al cancelar o cerrar, no se crea nada y el formulario se limpia en la próxima apertura.
- [ ] No se modificó la estructura/dimensiones de `vehiculo-view.fxml`.
- [ ] No se modificó la base de datos en esta fase.
- [ ] El código compila con la configuración actual del proyecto.

---

## 14. Orden de ejecución propuesto (post-aprobación)

1. Confirmar/aprobar `modelo.id_marca` y los seeds de `tipo_marca`, `marca`, `modelo`.
2. Crear `TipoMarca`, `Marca`, `Modelo`.
3. Adaptar `Automovil` y `Cliente`.
4. Crear `MarcaJdbcDAO` y `ModeloJdbcDAO`.
5. Adaptar `ClienteJdbcDAO` y `VehiculoJdbcDAO`.
6. Completar `VehiculoController`.
7. Compilar y probar los flujos de la sección 8.
8. Verificar los datos insertados con las consultas de la sección 11.3.

---

## Anexo A — Consultas exactas de la inspección (resumen)

La inspección se ejecutó en una transacción `READ ONLY` con `dsh_agent` (rol efectivo `rol_mecanico`). Las consultas principales fueron:

```sql
-- Estructura
SELECT table_name
FROM information_schema.tables
WHERE table_schema = 'public'
  AND table_name IN ('tipo_marca','marca','modelo','vehiculo','cliente');

SELECT table_name, ordinal_position, column_name, data_type, udt_name,
       character_maximum_length, is_nullable, column_default,
       is_identity, identity_generation
FROM information_schema.columns
WHERE table_schema = 'public'
  AND table_name IN ('tipo_marca','marca','modelo','vehiculo','cliente')
ORDER BY table_name, ordinal_position;

-- PK/FK/UNIQUE/CHECK
SELECT rel.relname, con.conname, con.contype,
       pg_get_constraintdef(con.oid)
FROM pg_constraint con
JOIN pg_class rel ON rel.oid = con.conrelid
JOIN pg_namespace n ON n.oid = rel.relnamespace
WHERE n.nspname = 'public'
  AND rel.relname IN ('tipo_marca','marca','modelo','vehiculo','cliente');

-- Índices
SELECT tablename, indexname, indexdef
FROM pg_indexes
WHERE schemaname = 'public'
  AND tablename IN ('tipo_marca','marca','modelo','vehiculo','cliente');

-- Conteos
SELECT 'marca', count(*) FROM marca
UNION ALL SELECT 'modelo', count(*) FROM modelo
UNION ALL SELECT 'vehiculo', count(*) FROM vehiculo
UNION ALL SELECT 'cliente', count(*) FROM cliente;
```

**Resultado clave:** `tipo_marca` existe y está vacía; `marca.id_tipo_marca` existe con FK; `modelo` **no** tiene `id_marca`; `vehiculo` tiene FKs a marca/modelo/cliente; `cliente` tiene UNIQUE `(id_empresa, rut)`; solo hay 2 clientes y ningún vehículo.

---

## Anexo B — Resumen de decisiones para revisión

| Decisión | Propuesta |
|---|---|
| ¿Se mantiene `Automovil` como modelo de `vehiculo`? | Sí. |
| ¿Se crean `Marca`, `Modelo`, `TipoMarca`? | Sí. |
| ¿Se crea `TipoMarcaJdbcDAO`? | No; constantes fijas. |
| ¿Se agrega `modelo.id_marca`? | **Sí, bloqueante para la cascada.** |
| ¿Se crea capa service? | No; controller + DAOs como hoy. |
| ¿Se modifican las dimensiones del FXML? | No. |
| ¿Se toca la base en esta fase? | No; solo inspección read-only. |

---

*Fin del plan. Cualquier cambio en el modelo de datos (`modelo.id_marca`) debe aprobarse antes de iniciar la programación.*
