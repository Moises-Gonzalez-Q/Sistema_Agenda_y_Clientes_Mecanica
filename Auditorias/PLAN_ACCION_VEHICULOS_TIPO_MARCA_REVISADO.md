# Plan de acción revisado — Vehículos: catálogos, pop-up de registro y cumplimiento del estándar

**Fecha:** 2026-12-11
**Base revisada:** commit `96e3fea` (`main` = `configuracionJdbc` en ese commit).
**Documento que reemplaza a:** `Auditorias/PLAN_ACCION_VEHICULOS_TIPO_MARCA.md`.
**Análisis que se incorpora:** `ANALISIS_PLAN_ACCION_VEHICULOS.md` (ajustes A1–A8).
**Estado:** propuesta para re-análisis. **No se ha modificado código, FXML, `pom.xml` ni la base de datos.**
**Único entregable de esta fase:** este archivo `.md`.

---

## 0. Reglas persistentes de esta fase y del estándar

### 0.1 Reglas de la fase actual

Estas reglas quedan registradas en este documento como memoria persistente:

1. **Prohibido crear, editar o modificar archivos de código del proyecto** (Java, FXML, CSS, `pom.xml`, etc.). El único entregable es este `.md`.
2. **No realizar cambios ni crear tablas en la base de datos.** La conexión con la BD es únicamente de inspección/lectura.
3. Se asume que `tipo_marca`, `marca` y `modelo` estarán creados y poblados al implementar; hoy pueden estar vacíos.
4. El plan debe ser **simple, ordenado y alineado con la arquitectura actual** (MVC + DAO JDBC, sin framework ni capa `service`).
5. El plan debe contemplar **todos los flujos de `vehiculo-view.fxml`** necesarios para que el registro de vehículos funcione al 100%.
6. La implementación no debe comenzar hasta que este plan sea re-analizado y aprobado.

### 0.2 Reglas del estándar del sistema (las 7 reglas del análisis)

1. **La BD es dueña de todos los datos.** El código no debe ser la fuente de IDs, nombres de catálogo ni dominios que ya viven en la BD.
2. **Los objetos que contienen datos consultados se actualizan después de cada CRUD.** Escribir en BD → recargar desde BD → actualizar UI; no confiar en listas viejas.
3. **Los métodos con conexión a BD viven únicamente en los `*JdbcDAO`.** El controller no contiene SQL.
4. **No se guardan datos de CRUD en memoria; se prioriza la BD.** Las `ObservableList` son caché de vista, no fuente de verdad.
5. **No hay modificaciones masivas que pongan en riesgo la integridad.** Cambios acotados, con preflight, respaldo, transacción y rollback.
6. **Se respeta el orden y la estructura actual** de comunicación, datos, consultas y conexión (`ConexionBD`, `PreparedStatement`, try-with-resources, DAO por tabla).
7. **Los controllers gobiernan el flujo front–back–BD.** No hay clases que se salten la lógica ni procesos paralelos; las clases nuevas son modelos y DAOs.

---

## 1. Cómo este plan corrige el análisis (A1–A8)

| Ajuste del análisis | Cómo se resuelve en este plan | Sección |
|---|---|---|
| **A1** — Agregar `TipoMarcaJdbcDAO` y obtener IDs desde la BD; eliminar dependencia exclusiva de constantes 1/2/3. | Se crea `TipoMarcaJdbcDAO` (solo lectura). El controller resuelve los tipos por `codigo` (recomendado) o, en su defecto, por `nombre_tipo` normalizado. **No usa IDs literales 1/2/3.** Se propone agregar `tipo_marca.codigo` con UNIQUE como identificador estable. | 4, 6, 7, 8 |
| **A2** — Centralizar el dominio de `estado_taller` y alinearlo con la BD. | Se crea `EstadoTaller` en `mainmodels`; `Automovil`, `VehiculoJdbcDAO` y `VehiculoController` usan sus constantes. La migración agrega un `CHECK` a `vehiculo.estado_taller` para que la BD también sea dueña del dominio. | 5, 6, 8 |
| **A3** — Regla de refresco después de cada escritura; recargar el combo de clientes al crear un cliente. | Se agrega la sección normativa **“Regla de refresco”**: tras guardar se recargan vehículos y clientes desde la BD antes de cerrar/recalcular la UI. | 3 |
| **A4** — Procedimiento de migración versionado para `modelo.id_marca` + seeds: preflight, respaldo, transacción, rollback y actualización de fuentes del repositorio. | Se define un script de migración en `BaseDeDatos/migraciones/`, con preflight, respaldo, transacción, verificación y rollback. La app nunca ejecuta DDL; lo aplica el equipo/DBA. | 7 |
| **A5** — Declarar las `ObservableList` como caché de vista y no usarlas para validaciones de negocio. | Se declara explícitamente y se mantienen las validaciones contra BD en el guardado (`buscarClienteActivo`, `validarMarcaModelo`, `validarPatenteUnica`). | 3, 8 |
| **A6** — Rebasear sobre el estado actual (`main`, 96e3fea); no duplicar el pop-up ni el diálogo. | El plan es **aditivo**: conserva `vehiculo-view.fxml`, el `Dialog` y el comportamiento actual de `VehiculoController`; solo agrega campos, catálogos, validaciones y guardado. | 2, 8 |
| **A7** — Lista de años es UI; normalización de patente consistente; validar largos de `Marca`/`Modelo` (`VARCHAR(20)`). | Se documenta la lista de años como UI; la patente se normaliza en un único punto y se usa igual en validación, duplicado e inserción; se validan largos de catálogo. | 5, 6, 8 |
| **A8** — Mantener edición/eliminación fuera de alcance; si se agregan, aplicar la regla de refresco. | Se declara fuera de alcance; se deja la regla para una fase posterior. | 9 |

---

## 2. Estado actual y base del plan

### 2.1 Estado del repositorio

- `HEAD` = `main` = `configuracionJdbc` = **`96e3fea`**.
- El pop-up ya existe en `vehiculo-view.fxml` (commit `68ab2cc`).
- La apertura/cierre del diálogo ya existe en `VehiculoController` (commit `96e3fea`).
- La vista ya lista vehículos, busca, muestra estadísticas y ficha.
- No se debe recrear el pop-up ni el diálogo; la implementación es **incremental** sobre lo existente.

### 2.2 Lo que ya existe

- `vehiculo-view.fxml`: pop-up dentro de `<fx:define>` con todos los controles y `btnGuardarVehiculo` deshabilitado.
- `VehiculoController`: abre el `Dialog`, alterna paneles de cliente, cierra con Cancelar, lista/busca vehículos y calcula estadísticas.
- `VehiculoJdbcDAO`: CRUD básico, `INSERT`, baja lógica y validación de patente duplicada.
- `ClienteJdbcDAO`: listado de clientes activos por empresa, alta de cliente y alta transaccional cliente + vehículo.
- Base de datos: `tipo_marca` y `marca.id_tipo_marca` existen; `modelo` **no** tiene `id_marca`.

### 2.3 Lo que falta para que el pop-up funcione

- Campos `@FXML` del vehículo, combos, cliente y cliente nuevo en el controller.
- `onAction` de `btnGuardarVehiculo` y lógica de habilitación.
- DAO del catálogo de tipos y resolución de IDs desde la BD.
- DAOs de marcas y modelos.
- Carga de clientes para el combo.
- Cascada tipo → marca → modelo.
- Validación de cliente existente (activo y de la empresa).
- Guardado con cliente existente o nuevo.
- Refresco posterior a la escritura y reset del formulario.

### 2.4 Hallazgo de esquema que condiciona la cascada

`modelo` no tiene `id_marca` ni FK a `marca`. Sin esa relación no existe una cascada marca → modelo real. El plan mantiene esta decisión como **bloqueante** y la resuelve en el procedimiento de migración de la sección 7.

---

## 3. Regla de refresco (Regla 2 y Regla 4 del estándar)

### 3.1 Regla normativa

Toda operación que escriba en la BD debe seguir este orden:

1. **Escribir** mediante el DAO correspondiente.
2. **Recargar desde la BD** las colecciones afectadas (nunca agregar el objeto a mano a la `ObservableList`).
3. **Recalcular la UI** (tabla, estadísticas, ficha, combos, filtros) con los datos recargados.

Las `ObservableList` son **caché de vista**. No son fuente de verdad y no se usan para validar reglas de negocio en el guardado; esas reglas se consultan contra la BD (`buscarClienteActivo`, `validarMarcaModelo`, `validarPatenteUnica`).

### 3.2 Matriz de refresco

| Evento | Escritura | Recarga obligatoria | UI a recalcular |
|---|---|---|---|
| Guardar vehículo con cliente existente | `INSERT vehiculo` | `cargarVehiculos()` desde `VehiculoJdbcDAO` | Tabla, estadísticas, ficha |
| Guardar vehículo con cliente nuevo | `INSERT cliente` + `INSERT vehiculo` (transacción) | `cargarVehiculos()` **y** `cargarClientesExistentes()` | Tabla, estadísticas, combo de clientes |
| Abrir pop-up | — | `cargarClientesExistentes()`, `cargarTipos()`, `cargarMarcas()` | Combos y estado de Guardar |
| Cambiar tipo de vehículo | — | `cargarMarcas()` | Marcas, limpiar modelo, estado de Guardar |
| Cambiar marca | — | `cargarModelos()` | Modelos, estado de Guardar |
| Cancelar/cerrar pop-up | — | No hay escritura | Limpiar formulario para la próxima apertura |
| Crear cliente desde otra vista | `INSERT cliente` | Al abrir el pop-up se recarga el combo | Combo de clientes |
| Editar/eliminar vehículo (fuera de alcance) | `UPDATE`/baja lógica | `cargarVehiculos()` + `cargarClientesExistentes()` si cambia el dueño | Tabla, estadísticas, ficha, combo |

### 3.3 Detalle del refresco tras guardar

- **Cliente existente + vehículo:** después del `INSERT`, llamar a `cargarVehiculos()`, que hace `vehiculos.setAll(...)` y luego `actualizarEstadisticas()`.
- **Cliente nuevo + vehículo:** después del `COMMIT`, llamar a `cargarVehiculos()` **y** a `cargarClientesExistentes()`, reconstruir el `FilteredList` del combo y limpiar la selección. Esto ocurre antes de cerrar el diálogo, para que no quede una lista vieja.
- **Nunca** hacer `vehiculos.add(...)` ni `clientes.add(...)` con el objeto recién creado; el ID y los datos definitivos deben venir de la BD.
- **Errores:** si la escritura falla, no se recarga ni se modifica la UI; se mantiene el formulario y se muestra el mensaje.

---

## 4. Regla 1: la BD como dueña de los datos

### 4.1 Catálogo `tipo_marca` (A1)

**Problema del plan anterior:** fijaba `AUTOMOVIL = 1`, `MOTO = 2`, `AMBOS = 3` y no creaba `TipoMarcaJdbcDAO`. Si el seed cambiaba, los filtros quedaban desalineados.

**Solución adoptada:**

- Crear `TipoMarcaJdbcDAO` (solo lectura).
- Resolver los tipos en tiempo de ejecución desde la BD.
- **No usar IDs literales 1/2/3** en el controller, en `MarcaJdbcDAO` ni en `VehiculoJdbcDAO`.
- Mantener `TipoMarca` como modelo de datos, con `idTipoMarca`, `codigo`, `nombreTipo`, `descripcion`.
- Los códigos `AUTOMOVIL`, `MOTO`, `AMBOS` son un **contrato de seed** documentado; el controller los usa para consultar la BD, no como IDs numéricos.

**Decisión D1 — identificador estable del catálogo:**

- **Opción recomendada (se adopta como plan principal):** agregar `tipo_marca.codigo VARCHAR(20) NOT NULL UNIQUE` y sembrar `AUTOMOVIL`, `MOTO`, `AMBOS`. `TipoMarcaJdbcDAO.buscarPorCodigo(...)` consulta por `codigo`.
- **Fallback si el equipo rechaza agregar la columna:** `TipoMarcaJdbcDAO.buscarPorNombre(...)` consulta por `lower(trim(nombre_tipo))`; el plan sigue leyendo la BD y **no** usa IDs literales, pero queda una dependencia de textos que debe documentarse como deuda.
- En cualquiera de las dos opciones, si el catálogo está incompleto, el controller muestra “Catálogo tipo_marca incompleto” y **deshabilita Guardar**; no cae a IDs por defecto.

**Consultas del DAO:**

```sql
-- listarTodos()
SELECT id_tipo_marca, codigo, nombre_tipo, descripcion
FROM tipo_marca
ORDER BY id_tipo_marca;

-- buscarPorCodigo(codigo)
SELECT id_tipo_marca, codigo, nombre_tipo, descripcion
FROM tipo_marca
WHERE codigo = ?;

-- Fallback sin columna codigo:
-- SELECT id_tipo_marca, nombre_tipo, descripcion
-- FROM tipo_marca
-- WHERE lower(trim(nombre_tipo)) = lower(trim(?));
```

### 4.2 `marca` y `modelo`

- `marca` se consulta por `id_tipo_marca`; el ID del tipo se obtiene de `TipoMarcaJdbcDAO`, no de una constante.
- `modelo` se consulta por `id_marca`; requiere la columna `modelo.id_marca` (sección 7).
- La BD sigue siendo la fuente de nombres, IDs y relaciones; el código solo muestra lo consultado.

### 4.3 Dominio de `estado_taller` (A2)

**Problema:** `vehiculo.estado_taller` es `VARCHAR(20)` libre y el código usaba literales (`"en_espera"`, `"en_taller"`, `"listo"`, `"entregado"`).

**Solución:**

- Crear `EstadoTaller` en `model.mainmodels` con:
  ```java
  public static final String EN_ESPERA = "en_espera";
  public static final String EN_TALLER = "en_taller";
  public static final String LISTO = "listo";
  public static final String ENTREGADO = "entregado";
  public static final List<String> TODOS = List.of(...);
  public static boolean esValido(String estado) { ... }
  ```
- Usarlo en:
  - `Automovil.validar()`.
  - `VehiculoJdbcDAO` al asignar el estado por defecto.
  - `VehiculoController.actualizarEstadisticas()`.
- **La BD también debe ser dueña del dominio:** la migración agrega
  ```sql
  ALTER TABLE vehiculo
      ADD CONSTRAINT vehiculo_estado_taller_ck
      CHECK (estado_taller IS NULL OR estado_taller IN
             ('en_espera', 'en_taller', 'listo', 'entregado'));
  ```
  antes de aplicar el `CHECK`, el preflight verifica que no existan valores fuera de la lista.
- Si el equipo rechaza el `CHECK`, se documenta la excepción: el dominio queda centralizado en `EstadoTaller` y la BD acepta texto libre; no se considera cumplimiento completo de la Regla 1.

### 4.4 Año de fabricación (A7)

- La lista de años de `cbAnioFabricacion` es **UI**: se genera desde el año actual hasta 1950 (o 1900) para facilitar la selección.
- No es un dato de catálogo persistido; no se consulta a la BD.
- Al guardar se valida el rango y se persiste `LocalDate.of(anio, 1, 1)` en `vehiculo.anio_fabricacion` (`DATE`).
- Se declara explícitamente como “lista de UI” para no confundirla con datos de negocio.

### 4.5 Patente (A7)

- Normalización única: `trim()`, mayúsculas y eliminación de espacios internos.
- El mismo valor normalizado se usa para:
  - `Automovil.validar()`.
  - La comprobación de duplicado (`lower(patente) = lower(?)`).
  - El `INSERT`/`UPDATE`.
- No se normaliza en un lugar y se guarda en otro. Se implementa un helper `Automovil.patenteNormalizada()` y el controller construye el objeto con la patente ya normalizada.
- La base no tiene UNIQUE de patente; la comprobación en Java evita duplicados en el flujo normal. El endurecimiento con índice único parcial queda como opcional en la migración.

### 4.6 Largos de catálogo (A7)

- `marca.nombre_marca` y `modelo.nombre_modelo` son `VARCHAR(20)`.
- Los modelos `Marca` y `Modelo` deben validar el largo si se usan para altas/edición futuras; para lectura no es necesario, pero se deja la validación disponible.
- `tipo_marca.nombre_tipo` es `VARCHAR(30)`; `codigo` propuesto `VARCHAR(20)`.
- `vehiculo.patente` es `VARCHAR(15)`; `color` `VARCHAR(30)`; `estado_taller` `VARCHAR(20)`.

---

## 5. Clases de `mainmodels`

### 5.1 `TipoMarca` (nueva)

**Archivo:** `src/main/java/model/mainmodels/TipoMarca.java`

**Campos:**

| Campo | Tipo | Notas |
|---|---|---|
| `idTipoMarca` | `long` | PK de `tipo_marca` |
| `codigo` | `String` | `AUTOMOVIL`, `MOTO`, `AMBOS` (si se aprueba la columna) |
| `nombreTipo` | `String` | `automóvil`, `moto`, `automóvil/moto` |
| `descripcion` | `String` | Texto libre |

- Constructor vacío y completo; getters/setters; `toString()` → `nombreTipo`.
- **No** se definen constantes numéricas de ID. Solo, como contrato de seed:
  ```java
  public static final String CODIGO_AUTOMOVIL = "AUTOMOVIL";
  public static final String CODIGO_MOTO = "MOTO";
  public static final String CODIGO_AMBOS = "AMBOS";
  ```
- El controller obtiene los IDs desde `TipoMarcaJdbcDAO`; los códigos solo identifican filas del catálogo.

### 5.2 `Marca` (nueva)

**Archivo:** `src/main/java/model/mainmodels/Marca.java`

| Campo | Tipo | Notas |
|---|---|---|
| `idMarca` | `long` | PK |
| `nombreMarca` | `String` | `VARCHAR(20)` |
| `descripcion` | `String` | Texto libre |
| `idTipoMarca` | `long` | FK a `tipo_marca` |

- `toString()` → `nombreMarca`.
- Validar largo máximo 20 si se usa para altas/edición.

### 5.3 `Modelo` (nueva)

**Archivo:** `src/main/java/model/mainmodels/Modelo.java`

| Campo | Tipo | Notas |
|---|---|---|
| `idModelo` | `long` | PK |
| `nombreModelo` | `String` | `VARCHAR(20)` |
| `descripcion` | `String` | Texto libre |
| `idMarca` | `long` | FK a `marca` (requiere migración) |

- `toString()` → `nombreModelo`.
- Validar largo máximo 20 si se usa para altas/edición.

### 5.4 `EstadoTaller` (nueva)

**Archivo:** `src/main/java/model/mainmodels/EstadoTaller.java`

- Constantes y helpers descritos en 4.3.
- Centraliza los literales que hoy están dispersos en `Automovil`, `VehiculoJdbcDAO` y `VehiculoController`.

### 5.5 `Automovil` (adaptación)

**Archivo:** `src/main/java/model/mainmodels/Automovil.java`

- Mantener todos los campos actuales; no agregar columnas a `vehiculo`.
- `getTipoVehiculo()`: `"Automóvil"` o `"Moto"` según `esAutomovil`.
- `patenteNormalizada()`: helper de normalización (sección 4.5).
- `validar()`: usar `EstadoTaller.esValido(...)` en lugar de literales; mantener las demás validaciones.
- Sin cambios en constructores, getters ni setters existentes.

### 5.6 `Cliente` (adaptación menor)

**Archivo:** `src/main/java/model/mainmodels/Cliente.java`

- Mantener campos y `validar()` actuales.
- Agregar `equals()`/`hashCode()` basados en `idCliente` para el `ComboBox`.
- `toString()` ya devuelve `nombre - rut`.
- Dirección opcional (la BD la permite nula y `validar()` no la exige); si el negocio la exige, se agrega una regla explícita.

### 5.7 Sobre una clase `Vehiculo`

No se crea una clase `Vehiculo` nueva. `Automovil` es el modelo actual de la tabla `vehiculo` y está integrado en `Cliente`, `ClienteJdbcDAO`, `VehiculoJdbcDAO`, `ClienteController` y `VehiculoController`. Renombrarlo implicaría un refactor no solicitado y contrario a la Regla 6 (respetar la estructura actual).

---

## 6. Capa JDBC

### 6.1 Orden de implementación

1. `TipoMarcaJdbcDAO` (catálogo de tipos, solo lectura).
2. `MarcaJdbcDAO` (marcas por tipo).
3. `ModeloJdbcDAO` (modelos por marca; requiere migración).
4. `ClienteJdbcDAO` (listado liviano, cliente activo, RUT duplicado).
5. `VehiculoJdbcDAO` (validaciones de consistencia, patente, estado por defecto).
6. `VehiculoController` (orquestación del pop-up).
7. Pruebas y verificación de datos.

Todos los DAOs usan `ConexionBD.obtenerConexion()`, `PreparedStatement`, `ResultSet`, try-with-resources y `RuntimeException`, igual que el código actual. Ningún DAO se salta la capa; no hay SQL en controllers ni modelos.

### 6.2 `TipoMarcaJdbcDAO` (nuevo)

**Archivo:** `src/main/java/dao/TipoMarcaJdbcDAO.java`

**Responsabilidad:** leer `tipo_marca`; no escribe.

**Métodos:**

```java
public List<TipoMarca> listarTodos()
public TipoMarca buscarPorCodigo(String codigo)   // plan principal
public TipoMarca buscarPorNombre(String nombre)   // fallback si no se agrega codigo
```

- `listarTodos()`: `SELECT id_tipo_marca, codigo, nombre_tipo, descripcion FROM tipo_marca ORDER BY id_tipo_marca;`
- `buscarPorCodigo(...)`: `WHERE codigo = ?;`
- `buscarPorNombre(...)`: `WHERE lower(trim(nombre_tipo)) = lower(trim(?));`
- **Si no se aprueba `codigo`**, `listarTodos()` y `buscarPorNombre()` usan la variante sin esa columna:
  ```sql
  SELECT id_tipo_marca, nombre_tipo, descripcion
  FROM tipo_marca
  ORDER BY id_tipo_marca;
  ```
  `TipoMarca.codigo` queda nulo en ese modo.
- Mapear a `TipoMarca`; envolver `SQLException` en `RuntimeException("Error al consultar el catálogo de tipos de marca", e)`.
- No crear tipos desde la app; el catálogo lo administra la BD/seed.

### 6.3 `MarcaJdbcDAO` (nuevo)

**Archivo:** `src/main/java/dao/MarcaJdbcDAO.java`

**Consulta:**

```sql
SELECT id_marca, nombre_marca, descripcion, id_tipo_marca
FROM marca
WHERE id_tipo_marca IN (?, ?)
ORDER BY nombre_marca;
```

- Parámetros: `idTipoSeleccionado` e `idTipoAmbos`, ambos resueltos por `TipoMarcaJdbcDAO` en el controller.
- **No** se pasa el literal `3`; el ID de “ambos” viene de la BD.
- Las marcas con `id_tipo_marca NULL` no se listan; el seed debe completar ese campo.
- `Marca` se mapea con `idMarca`, `nombreMarca`, `descripcion`, `idTipoMarca`.
- Método:
  ```java
  public List<Marca> listarPorTipo(long idTipoSeleccionado, long idTipoAmbos)
  ```
- Validar que los IDs sean > 0; no validar contra valores fijos.

### 6.4 `ModeloJdbcDAO` (nuevo)

**Archivo:** `src/main/java/dao/ModeloJdbcDAO.java`

**Consulta (requiere `modelo.id_marca`):**

```sql
SELECT id_modelo, nombre_modelo, descripcion, id_marca
FROM modelo
WHERE id_marca = ?
ORDER BY nombre_modelo;
```

- Método:
  ```java
  public List<Modelo> listarPorMarca(long idMarca)
  ```
- Validar `idMarca > 0`.
- Si `modelo.id_marca` no se agrega, este DAO no se puede implementar; el plan queda bloqueado en la cascada (sección 7).

### 6.5 `ClienteJdbcDAO` (adaptaciones)

**Archivo:** `src/main/java/dao/ClienteJdbcDAO.java`

**A. Listado liviano para el combo**

```java
public List<Cliente> listarClientesActivos(long idEmpresa)
```

```sql
SELECT id_cliente, id_empresa, nombre, numero_telefono, correo,
       direccion, rut, activo
FROM cliente
WHERE id_empresa = ? AND activo = true
ORDER BY nombre;
```

- **No reemplaza** `listarClientes(...)` de la vista Clientes; es una versión liviana sin cargar vehículos.
- Compartir un helper privado `mapearCliente(ResultSet)` para no duplicar lógica; `listarClientes(...)` puede seguir cargando los vehículos después de mapear.
- El combo del pop-up usa este método.

**B. Validación del cliente seleccionado**

```java
public Cliente buscarClienteActivo(long idCliente, long idEmpresa)
```

```sql
SELECT id_cliente, id_empresa, nombre, numero_telefono, correo,
       direccion, rut, activo
FROM cliente
WHERE id_cliente = ? AND id_empresa = ? AND activo = true;
```

- Devolver `null` si no existe, está inactivo o es de otra empresa.
- El controller exige un resultado no nulo antes de guardar.
- La validación se hace contra la BD, no contra la lista en memoria (Regla 4).

**C. RUT duplicado**

- La BD tiene `UNIQUE (id_empresa, rut)`.
- Si el alta lanza `SQLException` con SQLState `23505`, traducir a:
  ```java
  throw new IllegalArgumentException("Ya existe un cliente con ese RUT en la empresa.");
  ```
- Tener en cuenta que el UNIQUE incluye clientes inactivos; el mensaje debe explicar el conflicto. Reactivar clientes queda fuera de alcance.

**D. Firmas existentes**

- Mantener `registrarCliente`, `listarClientes`, `registrarClienteConAutomovil`, `resolverIdEmpresa` y el DTO `RegistroClienteAutomovil` sin cambios de firma.

### 6.6 `VehiculoJdbcDAO` (adaptaciones)

**Archivo:** `src/main/java/dao/VehiculoJdbcDAO.java`

**A. Validación marca/modelo/tipo (sin IDs hardcodeados)**

```sql
SELECT 1
FROM marca m
INNER JOIN modelo mo ON mo.id_marca = m.id_marca
WHERE m.id_marca = ?
  AND mo.id_modelo = ?
  AND m.id_tipo_marca IN (?, ?);
```

- Parámetros: `idMarca`, `idModelo`, `idTipoVehiculo` (resuelto por `TipoMarcaJdbcDAO` según el radio) y `idTipoAmbos` (resuelto por `TipoMarcaJdbcDAO`).
- Si no hay fila:
  ```java
  throw new IllegalArgumentException(
      "La marca y el modelo seleccionados no corresponden al tipo de vehículo.");
  ```
- Depende de `modelo.id_marca`.

**B. Validación de cliente activo**

```sql
SELECT 1 FROM cliente WHERE id_cliente = ? AND activo = true;
```

- Ejecutar en la misma conexión de la inserción.
- La pertenencia a la empresa se valida en el controller con `ClienteJdbcDAO.buscarClienteActivo(...)`; el DAO verifica que esté activo.
- Si no hay fila:
  ```java
  throw new IllegalArgumentException("El cliente seleccionado no está activo.");
  ```

**C. Patente**

- Normalizar antes de validar/insertar (sección 4.5).
- Mantener la consulta de duplicado activo:
  ```sql
  SELECT 1 FROM vehiculo
  WHERE lower(patente) = lower(?) AND activo = true
  LIMIT 1;
  ```
- El mismo valor normalizado se usa en `INSERT`/`UPDATE`.

**D. Estado por defecto**

- Asignar `EstadoTaller.EN_ESPERA` cuando `estadoTaller` venga nulo.
- No usar el literal `"en_espera"` directamente en el DAO.

**E. Inserción**

```sql
INSERT INTO vehiculo(id_marca, id_cliente, kilometraje, es_a_combustion,
                     es_manual, patente, anio_fabricacion, id_modelo,
                     es_automovil, color, estado_taller, activo)
VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);
```

- Mantener `RETURN_GENERATED_KEYS` y el mapeo de `id_vehiculo`.
- Mantener el método package-private `insertar(Connection, Automovil, long idCliente)` para la transacción de `ClienteJdbcDAO`.

**F. Lectura**

- Mantener `SQL_SELECT` con los `INNER JOIN` actuales a `marca`, `modelo` y `cliente`.
- No es necesario unir `tipo_marca` para el listado; el tipo del vehículo está en `es_automovil`.
- Si se desea mostrar el tipo de la marca en la ficha, se puede agregar `m.id_tipo_marca`; no es requisito.

**G. Errores**

- Validaciones de negocio → `IllegalArgumentException` con mensaje claro.
- Errores técnicos → `RuntimeException` como hoy.
- No exponer SQL ni credenciales en los mensajes.

### 6.7 Transacciones

| Flujo | Método | Transacción |
|---|---|---|
| Cliente existente + vehículo | `VehiculoJdbcDAO.registrarAutomovil(...)` | Una inserción; validaciones en la misma conexión. |
| Cliente nuevo + vehículo | `ClienteJdbcDAO.registrarClienteConAutomovil(...)` | Transacción existente; rollback si falla cualquiera. |
| Catálogos | `TipoMarcaJdbcDAO`, `MarcaJdbcDAO`, `ModeloJdbcDAO` | Solo lectura. |
| Clientes del combo | `ClienteJdbcDAO.listarClientesActivos(...)` | Solo lectura. |

### 6.8 Orden de consultas al guardar

**Cliente existente:**

1. `ClienteJdbcDAO.buscarClienteActivo(idCliente, idEmpresa)`.
2. `VehiculoJdbcDAO.validarMarcaModelo(idMarca, idModelo, idTipoVehiculo, idTipoAmbos)`.
3. `VehiculoJdbcDAO.validarPatenteUnica(patenteNormalizada)`.
4. `VehiculoJdbcDAO.registrarAutomovil(...)`.
5. `cargarVehiculos()` desde la BD.

**Cliente nuevo:**

1. `Cliente.validar()` y validación de campos del controller.
2. `VehiculoJdbcDAO.validarMarcaModelo(...)`.
3. `VehiculoJdbcDAO.validarPatenteUnica(...)`.
4. `ClienteJdbcDAO.registrarClienteConAutomovil(...)` → transacción.
5. `cargarVehiculos()` y `cargarClientesExistentes()` desde la BD.

---

## 7. Migración y sincronización del esquema (Regla 5 y Regla 6)

> **Importante:** la aplicación **no ejecuta DDL**. Este procedimiento lo aplica el equipo/DBA con respaldo previo y ventana acordada. En esta fase no se ejecuta nada; solo se documenta.

### 7.1 Objetivo de la migración

Dejar el esquema listo para la cascada y para el dominio de `estado_taller`:

1. `tipo_marca.codigo` (recomendado, A1).
2. `modelo.id_marca` + FK + índice (bloqueante para la cascada).
3. `CHECK` de `vehiculo.estado_taller` (recomendado, A2).
4. Seeds de `tipo_marca`, `marca` y `modelo`.
5. Verificación final.

### 7.2 Script versionado

**Archivo propuesto:** `BaseDeDatos/migraciones/20261211_vehiculos_tipo_marca_modelo_estado.sql`

**Estructura del script:**

```text
1. Cabecera, fecha, autor, alcance y advertencia de respaldo.
2. Preflight (solo lectura):
   - tipo_marca existe y tiene 0 o 3 filas esperadas.
   - marca.id_tipo_marca sin nulos.
   - modelo: si existe id_marca, verificar; si no, se agregará.
   - vehiculo.estado_taller sin valores inválidos.
3. Respaldo:
   - pg_dump --schema-only (documentado, fuera del script) o
   - CREATE TABLE backup_* AS SELECT * FROM ... (según política del equipo).
4. BEGIN;
   - ALTER TABLE tipo_marca ADD COLUMN codigo ... (nullable).
   - Backfill de codigo por nombre_tipo; abortar si queda nulo.
   - INSERT de seeds de tipo_marca (idempotente) si faltan.
   - ALTER ... SET NOT NULL; ADD UNIQUE(codigo).
   - ALTER TABLE modelo ADD COLUMN id_marca BIGINT.
   - Backfill de modelo.id_marca desde el mapeo aprobado; abortar si queda nulo.
   - ALTER ... SET NOT NULL; ADD FK; CREATE INDEX; UNIQUE opcional.
   - Validar estado_taller; ADD CHECK.
   - Seeds de marca/modelo idempotentes.
   - Verificaciones finales.
5. COMMIT;
6. Rollback documentado (fuera de la transacción o script separado).
```

**Reglas del script:**

- `SET LOCAL lock_timeout = '10s';` para no bloquear indefinidamente.
- Todo el cambio estructural dentro de una transacción.
- Los seeds deben ser idempotentes (`WHERE NOT EXISTS`, `ON CONFLICT` cuando exista una restricción única aplicable).
- Si un preflight falla, `RAISE EXCEPTION` y `ROLLBACK`; no dejar cambios parciales.
- El mapeo `modelo → marca` debe venir de los datos maestros aprobados; el script no debe inventarlo.

### 7.3 Respaldo y rollback

**Antes de aplicar:**

- Respaldo de `tipo_marca`, `marca`, `modelo` y `vehiculo` (esquema y datos).
- Preferentemente `pg_dump --schema-only` y un dump de datos de las tablas afectadas.
- Ventana acordada; el equipo/DBA ejecuta con un rol con permisos de DDL, no con el usuario de la aplicación.

**Rollback documentado:**

```sql
-- Deshacer CHECK de estado_taller
ALTER TABLE vehiculo DROP CONSTRAINT IF EXISTS vehiculo_estado_taller_ck;

-- Deshacer modelo.id_marca
DROP INDEX IF EXISTS modelo_marca_idx;
ALTER TABLE modelo DROP CONSTRAINT IF EXISTS modelo_marca_fk;
ALTER TABLE modelo DROP CONSTRAINT IF EXISTS uq_modelo_marca_nombre;
ALTER TABLE modelo DROP COLUMN IF EXISTS id_marca;

-- Deshacer codigo de tipo_marca
ALTER TABLE tipo_marca DROP CONSTRAINT IF EXISTS uq_tipo_marca_codigo;
ALTER TABLE tipo_marca DROP COLUMN IF EXISTS codigo;
```

- Restaurar los backups si el rollback estructural no alcanza.
- Los seeds insertados deben eliminarse solo si no tienen dependencias; el rollback debe revisar FKs.

### 7.4 Seeds

**`tipo_marca`:**

```sql
-- Ejemplo referencial; el script real debe ser idempotente.
INSERT INTO tipo_marca (codigo, nombre_tipo, descripcion) VALUES
 ('AUTOMOVIL', 'automóvil', 'Vehículos automóviles'),
 ('MOTO', 'moto', 'Motocicletas'),
 ('AMBOS', 'automóvil/moto', 'Aplica a automóviles y motos')
ON CONFLICT (codigo) DO UPDATE
SET nombre_tipo = EXCLUDED.nombre_tipo,
    descripcion = EXCLUDED.descripcion;
```

**`marca`:** cada fila con `id_tipo_marca` resuelto por `codigo` (no por ID literal):

```sql
INSERT INTO marca (nombre_marca, descripcion, id_tipo_marca)
SELECT 'Toyota', 'Automóviles', id_tipo_marca
FROM tipo_marca WHERE codigo = 'AUTOMOVIL'
  AND NOT EXISTS (SELECT 1 FROM marca WHERE nombre_marca = 'Toyota');
```

**`modelo`:** cada fila con `id_marca` resuelto por nombre de marca:

```sql
INSERT INTO modelo (nombre_modelo, descripcion, id_marca)
SELECT 'Corolla', 'Sedán', id_marca
FROM marca WHERE nombre_marca = 'Toyota'
  AND NOT EXISTS (
      SELECT 1 FROM modelo
      WHERE nombre_modelo = 'Corolla'
        AND id_marca = marca.id_marca
  );
```

- Los ejemplos son ilustrativos; el equipo debe cargar el catálogo real.
- Los seeds no se ejecutan en esta fase.

### 7.5 Sincronización de fuentes del repositorio (A4/A6)

Después de aplicar la migración, actualizar en el repositorio:

1. `BaseDeDatos/DB` (modelado lógico/relacional/físico en Data Modeler).
2. `BaseDeDatos/query_create.txt` y `BaseDeDatos/query_alter.txt`, o crear las migraciones nuevas que reflejen el esquema real.
3. `BaseDeDatos/DB_FISICA_MIGRADA.md` y `BaseDeDatos/MODELO_RELACIONAL.md`.
4. `BaseDeDatos/CONTEXTO_TABLAS_PARA_JAVA.md` si cambian columnas/tipos.
5. Crear `BaseDeDatos/REGLAS_SINCRONIZACION.md` con la regla:
   > Todo cambio de esquema debe quedar reflejado en el modelado y en los scripts del repositorio; la BD y los fuentes deben ser reproducibles.

- Esta actualización es parte de la fase de implementación, no de este `.md`.
- Sin esta sincronización, la Regla 6 queda parcialmente incumplida aunque la app funcione.

### 7.6 Decisión sobre `tipo_marca.codigo`

- **Plan principal:** agregar `codigo` y usarlo en `TipoMarcaJdbcDAO.buscarPorCodigo`.
- **Si el equipo decide mantener exactamente las 3 columnas originales:** usar `buscarPorNombre` y documentar la deuda. El plan no usará IDs literales; el catálogo se sigue leyendo de la BD.
- La decisión debe quedar registrada antes de implementar, porque cambia el script de migración y el DAO.

---

## 8. `VehiculoController`

### 8.1 Campos `@FXML` a agregar (sin recrear lo existente)

Además de los actuales (`popupRegistroVehiculo`, paneles, radios de cliente, botones), declarar:

```java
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

@FXML private ComboBox<Cliente> cbClienteExistente;
@FXML private TextField tfClienteNombre;
@FXML private TextField tfClienteRut;
@FXML private TextField tfClienteTelefono;
@FXML private TextField tfClienteCorreo;
@FXML private TextField tfClienteDireccion;
@FXML private Label lblAvisoCliente;
```

- Conservar `btnGuardarVehiculo`, `btnCancelarRegistroVehiculo`, `panelClienteExistente`, `panelClienteNuevo`, `rbClienteExistente`, `rbClienteNuevo`, `popupRegistroVehiculo`.
- No renombrar `fx:id` existentes; el FXML no se modifica estructuralmente.

### 8.2 DAOs e instancias

```java
private final VehiculoJdbcDAO vehiculoDAO = new VehiculoJdbcDAO();
private final ClienteJdbcDAO clienteDAO = new ClienteJdbcDAO();
private final TipoMarcaJdbcDAO tipoMarcaDAO = new TipoMarcaJdbcDAO();
private final MarcaJdbcDAO marcaDAO = new MarcaJdbcDAO();
private final ModeloJdbcDAO modeloDAO = new ModeloJdbcDAO();

private TipoMarca tipoAutomovil;
private TipoMarca tipoMoto;
private TipoMarca tipoAmbos;

private final ObservableList<Marca> marcas = FXCollections.observableArrayList();
private final ObservableList<Modelo> modelos = FXCollections.observableArrayList();
private final ObservableList<Cliente> clientes = FXCollections.observableArrayList();
private FilteredList<Cliente> clientesFiltradosCombo;
```

### 8.3 Resolución de tipos desde la BD

Al abrir el pop-up (o en `initialize` si la sesión ya está disponible):

```java
tipoAutomovil = tipoMarcaDAO.buscarPorCodigo(TipoMarca.CODIGO_AUTOMOVIL);
tipoMoto = tipoMarcaDAO.buscarPorCodigo(TipoMarca.CODIGO_MOTO);
tipoAmbos = tipoMarcaDAO.buscarPorCodigo(TipoMarca.CODIGO_AMBOS);

if (tipoAutomovil == null || tipoMoto == null || tipoAmbos == null) {
    mostrarAlerta("Catálogo incompleto",
        "No están definidos los tipos de marca AUTOMOVIL, MOTO y AMBOS.");
    btnGuardarVehiculo.setDisable(true);
    return;
}
```

- **No** hay `if (id == 1)` ni `IN (?, 3)` con literales.
- Si se usa el fallback sin `codigo`, reemplazar por `buscarPorNombre("automóvil")`, etc., con el mismo control de nulos.
- Guardar `tipoAmbos.getIdTipoMarca()` para `MarcaJdbcDAO.listarPorTipo(...)` y `VehiculoJdbcDAO.validarMarcaModelo(...)`.

### 8.4 `initialize()`

1. `configurarColumnas()`
2. `configurarTabla()`
3. `configurarAcciones()`
4. `configurarPopupRegistroVehiculo()`
5. `cargarVehiculos()`

Dentro de `configurarPopupRegistroVehiculo()`:

- `btnGuardarVehiculo.setOnAction(...)`.
- `btnCancelarRegistroVehiculo` cierra el diálogo.
- Listeners de radios de tipo/transmisión/combustible.
- Listeners de `cbMarca`/`cbModelo`.
- Listeners de texto para actualizar Guardar.
- Configurar `cbAnioFabricacion` (años UI).
- Configurar `cbClienteExistente` (FilteredList + StringConverter).
- `limpiarFormulario()` inicial.

### 8.5 Carga de catálogos

**Tipos:** `cargarTipos()` con `TipoMarcaJdbcDAO`; guardar los tres IDs; si falta alguno, error y Guardar deshabilitado.

**Clientes:**

```java
clientes.setAll(clienteDAO.listarClientesActivos(sesion.getIdEmpresa()));
clientesFiltradosCombo = new FilteredList<>(clientes, c -> true);
cbClienteExistente.setItems(clientesFiltradosCombo);
```

- `StringConverter<Cliente>`: `nombre + " - " + rut`.
- Filtrar por nombre/RUT al escribir; limpiar `value` cuando el texto no corresponda a una selección.
- Recargar en cada apertura y después de crear un cliente.

**Años (UI):** desde el año actual hasta 1950; `StringConverter<Integer>`; validar al guardar.

**Marcas:**

```java
long idTipoSeleccionado = rbMoto.isSelected()
        ? tipoMoto.getIdTipoMarca()
        : tipoAutomovil.getIdTipoMarca();
marcas.setAll(marcaDAO.listarPorTipo(idTipoSeleccionado, tipoAmbos.getIdTipoMarca()));
cbMarca.setItems(marcas);
cbMarca.getSelectionModel().clearSelection();
modelos.clear();
cbModelo.getSelectionModel().clearSelection();
cbModelo.setDisable(true);
```

**Modelos:**

```java
Marca marca = cbMarca.getValue();
if (marca == null) {
    modelos.clear();
    cbModelo.setDisable(true);
} else {
    modelos.setAll(modeloDAO.listarPorMarca(marca.getIdMarca()));
    cbModelo.setDisable(modelos.isEmpty());
}
cbModelo.getSelectionModel().clearSelection();
actualizarEstadoBotonGuardar();
```

### 8.6 Cascada tipo → marca → modelo

| Acción | Efecto |
|---|---|
| Cambia `rbAutomovil`/`rbMoto` | Resolver el ID del tipo desde `TipoMarcaJdbcDAO`; recargar marcas; limpiar marca/modelo. |
| Cambia `cbMarca` | Recargar modelos de la marca; limpiar modelo. |
| Cambia `cbModelo` | Actualizar estado de Guardar. |
| Abre el pop-up | Tipo Automóvil por defecto; cargar marcas del tipo; sin modelo. |

- La marca con `codigo = 'AMBOS'` aparece para ambos tipos porque su ID se pasa como segundo parámetro.
- No se usan IDs 1/2/3 en el controller.
- Si no hay marcas/modelos, se muestra aviso y Guardar se deshabilita.

### 8.7 Cliente existente / nuevo

`actualizarSeleccionCliente()`:

- Cliente nuevo: mostrar panel nuevo, ocultar existente, limpiar combo, aviso “Completa los datos del cliente”.
- Cliente existente: mostrar combo, ocultar panel nuevo, limpiar campos del cliente nuevo, aviso “Selecciona un cliente”.
- En ambos casos actualizar Guardar.

El combo de clientes:

- Se carga desde `ClienteJdbcDAO.listarClientesActivos(...)`.
- Se filtra por nombre/RUT.
- Al seleccionar, se guarda el `Cliente`; si se borra el texto, se limpia la selección.
- No se valida contra la lista en memoria al guardar; se vuelve a consultar con `buscarClienteActivo`.

### 8.8 Habilitación de Guardar

`actualizarEstadoBotonGuardar()` habilita solo si:

- Los tres tipos se resolvieron desde la BD.
- Hay marca y modelo seleccionados.
- Patente, año, kilometraje y color son válidos.
- Hay modalidad de cliente seleccionada.
- Cliente existente: hay selección.
- Cliente nuevo: nombre, RUT, teléfono y correo completos; teléfono parseable; correo con formato básico; dirección opcional.
- No hay catálogos vacíos.

`lblAvisoCliente` indica qué falta. La regla clave: **no se habilita hasta que haya un cliente válido** (existente seleccionado o cliente nuevo completo).

### 8.9 Guardado

`guardarVehiculo()`:

1. Obtener sesión; si es nula, alerta y salir.
2. Validar formulario.
3. Construir `Automovil`:
   - IDs de marca/modelo desde los objetos seleccionados.
   - Patente normalizada.
   - Kilometraje parseado.
   - Año → `LocalDate.of(anio, 1, 1)`.
   - Color.
   - `esAutomovil = rbAutomovil.isSelected()`.
   - `esManual = rbManual.isSelected()`.
   - `esACombustion = rbCombustion.isSelected()`.
   - `estadoTaller = EstadoTaller.EN_ESPERA`.
   - `activo = true`.
4. Cliente nuevo:
   - Construir `Cliente`.
   - `clienteDAO.registrarClienteConAutomovil(cliente, automovil, sesion)`.
5. Cliente existente:
   - Validar `clienteDAO.buscarClienteActivo(idCliente, sesion.getIdEmpresa())`.
   - `vehiculoDAO.registrarAutomovil(automovil, idCliente)`.
6. Éxito:
   - `cargarVehiculos()` (recarga desde BD + estadísticas).
   - Si fue cliente nuevo, `cargarClientesExistentes()` (recarga del combo).
   - Cerrar diálogo.
   - Confirmación.
   - `limpiarFormulario()` para la próxima apertura.
7. Error de negocio: alerta y mantener el diálogo.
8. Error técnico: alerta genérica y `printStackTrace()` como el proyecto.

### 8.10 Limpieza

`limpiarFormulario()`:

- Limpiar patente, kilometraje, color y año.
- Limpiar marca/modelo; deshabilitar modelo.
- Seleccionar Automóvil, Manual, Combustión.
- Seleccionar Cliente existente.
- Limpiar combo de clientes (texto, valor, predicado).
- Limpiar campos del cliente nuevo.
- Mostrar/ocultar paneles.
- Actualizar `lblAvisoCliente`.
- Deshabilitar Guardar.
- Cargar marcas de Automóvil (usando IDs resueltos de la BD).

Se llama al abrir y después de guardar; opcionalmente en `setOnHidden`.

### 8.11 Manejo de errores

| Situación | Mensaje |
|---|---|
| Sin sesión | “No hay una sesión activa. Inicia sesión nuevamente.” |
| Catálogo de tipos incompleto | “El catálogo de tipos de marca está incompleto.” |
| Sin marcas/modelos | “No hay marcas/modelos disponibles para este tipo.” |
| Marca/modelo no seleccionados | “Selecciona marca y modelo.” |
| Patente vacía/duplicada | “La patente es obligatoria.” / “Ya existe un vehículo activo con la patente X.” |
| Año inválido | “El año de fabricación debe estar entre 1900 y el año actual.” |
| Kilometraje inválido | “El kilometraje debe ser un número mayor o igual a 0.” |
| Color vacío | “El color es obligatorio.” |
| Cliente no seleccionado | “Selecciona un cliente de la lista.” |
| Cliente inactivo/otra empresa | “El cliente seleccionado no está activo o no pertenece a tu empresa.” |
| Cliente nuevo incompleto | “Completa nombre, RUT, teléfono y correo.” |
| RUT duplicado | “Ya existe un cliente con ese RUT en la empresa.” |
| Error de conexión | “No se pudo conectar con la base de datos.” |

---

## 9. Flujos de `vehiculo-view.fxml`

### Flujo A — Carga de la vista

1. `initialize()` configura tabla, búsqueda, estadísticas y ficha.
2. `cargarVehiculos()` consulta la BD y llena `vehiculos` con `setAll`.
3. Se recalculan estadísticas después de la recarga.
4. **Resultado:** la tabla y la ficha reflejan la BD; no hay datos manuales.

### Flujo B — Abrir el pop-up

1. Se pulsa “+ Registrar Vehículo”.
2. Se limpia el formulario.
3. Se cargan tipos desde `TipoMarcaJdbcDAO`; si faltan, error y Guardar deshabilitado.
4. Se cargan clientes activos de la empresa.
5. Se cargan años (UI) y marcas del tipo Automóvil.
6. Se seleccionan Automóvil, Manual, Combustión, Cliente existente.
7. **Resultado:** pop-up limpio, catálogos desde la BD, Guardar deshabilitado.

### Flujo C — Datos del vehículo

1. El usuario completa patente, año, kilometraje y color.
2. Selecciona tipo, transmisión y combustible.
3. **Resultado:** Guardar sigue deshabilitado hasta completar catálogos y cliente.

### Flujo D — Cascada tipo → marca → modelo

1. Cambia el tipo → recarga marcas usando el ID resuelto de la BD.
2. Cambia la marca → recarga modelos por `id_marca`.
3. Se limpian las selecciones dependientes.
4. **Resultado:** solo combinaciones válidas; tipo “AMBOS” aparece en ambos.

### Flujo E — Cliente existente

1. Se muestra el combo.
2. Se filtra por nombre/RUT al escribir.
3. Se selecciona un cliente.
4. Guardar se habilita si el resto está completo.
5. Al guardar se vuelve a validar contra la BD.
6. **Resultado:** solo clientes activos de la empresa.

### Flujo F — Cliente nuevo

1. Se selecciona “Registrar cliente nuevo”.
2. Se completa nombre, RUT, teléfono, correo y dirección.
3. Guardar se habilita cuando los campos obligatorios están completos.
4. **Resultado:** cliente + vehículo se guardan en una transacción.

### Flujo G — Guardar con cliente existente

1. Validar formulario.
2. `buscarClienteActivo`.
3. `validarMarcaModelo` con IDs de la BD.
4. `validarPatenteUnica`.
5. Insertar vehículo.
6. Recargar vehículos y estadísticas; cerrar; confirmar.
7. **Resultado:** vehículo en la tabla y en la BD.

### Flujo H — Guardar con cliente nuevo

1. Validar formulario.
2. Validar catálogo y patente.
3. Transacción cliente + vehículo.
4. Recargar vehículos **y** clientes; cerrar; confirmar.
5. **Resultado:** ambos registros en la BD y el combo actualizado.

### Flujo I — Cancelar / cerrar

1. Cancelar o X cierra sin escribir.
2. Al reabrir, `limpiarFormulario()` deja el estado inicial.
3. **Resultado:** no hay registros parciales ni listas viejas.

### Flujo J — Catálogos vacíos / errores

1. Sin `tipo_marca`: error de catálogo y Guardar deshabilitado.
2. Sin marcas/modelos: aviso y Guardar deshabilitado.
3. Sin clientes: combo vacío; se puede crear cliente nuevo.
4. Error de BD: mensaje claro; no se modifica la UI.
5. Patente/RUT duplicados: mensaje de negocio; no se guarda.
6. **Resultado:** el usuario entiende qué falta; no se rompe la vista.

### Flujo K — Refresco posterior

1. Toda escritura recarga desde la BD.
2. La tabla, las estadísticas, la ficha y el combo de clientes se actualizan.
3. No se agregan objetos a mano a las listas.
4. **Resultado:** la UI coincide con la BD.

### Flujo L — Aislamiento por empresa

1. El combo lista solo clientes de `sesion.getIdEmpresa()`.
2. `buscarClienteActivo` vuelve a comprobar empresa y estado.
3. El listado de vehículos filtra por `c.id_empresa`.
4. **Resultado:** no se cruzan datos entre empresas.

### Flujos fuera de alcance

- Historial técnico, imprimir ficha, ver orden de trabajo, registrar diagnóstico y editar datos siguen como placeholders.
- Editar/eliminar vehículo se deja para una fase posterior; si se implementa, debe aplicar la regla de refresco (tabla, estadísticas, ficha y combo de clientes si cambia el dueño).
- La columna “Acciones” sigue sin edición/eliminación; no es parte de este alcance.

---

## 10. Archivos a crear/modificar en la fase de implementación

> **En esta fase no se creó ni modificó ninguno de estos archivos.** Es el alcance previsto para después de la aprobación.

### 10.1 Nuevos

| Archivo | Propósito |
|---|---|
| `model/mainmodels/TipoMarca.java` | Modelo del catálogo de tipos. |
| `model/mainmodels/Marca.java` | Modelo de `marca`. |
| `model/mainmodels/Modelo.java` | Modelo de `modelo` (con `idMarca`). |
| `model/mainmodels/EstadoTaller.java` | Dominio centralizado de estados. |
| `dao/TipoMarcaJdbcDAO.java` | Lectura de `tipo_marca`. |
| `dao/MarcaJdbcDAO.java` | Marcas por tipo. |
| `dao/ModeloJdbcDAO.java` | Modelos por marca. |
| `BaseDeDatos/migraciones/20261211_vehiculos_tipo_marca_modelo_estado.sql` | Migración versionada + seeds + rollback documentado. |
| `BaseDeDatos/REGLAS_SINCRONIZACION.md` | Regla de sincronización esquema/repositorio. |

### 10.2 Modificados

| Archivo | Cambio |
|---|---|
| `model/mainmodels/Automovil.java` | `EstadoTaller`, patente normalizada, `getTipoVehiculo()`. |
| `model/mainmodels/Cliente.java` | `equals`/`hashCode` por `idCliente`. |
| `dao/ClienteJdbcDAO.java` | Listado liviano, cliente activo, RUT duplicado; sin cambiar firmas existentes. |
| `dao/VehiculoJdbcDAO.java` | Validación marca/modelo/tipo con IDs de BD, cliente activo, patente, estado por defecto. |
| `controller/VehiculoController.java` | Campos, tipos desde BD, catálogos, cascada, cliente, Guardar, refresco y reset. |
| `resources/view/vehiculo-view.fxml` | **Sin cambios estructurales obligatorios**; opcional: asteriscos de obligatorios o cierre “X”. |

### 10.3 Sin cambios

- `pom.xml` (no se requieren dependencias nuevas).
- `ConexionBD.java` (se mantiene el patrón).
- `ClienteController.java` (el nuevo cliente se verá al recargar).
- `LoginController`, `MainStageController` (fuera de alcance).
- Base de datos en esta fase (solo inspección; la migración la aplica el equipo/DBA en implementación).

### 10.4 Fuentes de esquema a sincronizar (implementación)

- `BaseDeDatos/DB` (modelado).
- `BaseDeDatos/query_create.txt` / `BaseDeDatos/query_alter.txt` o migraciones nuevas.
- `BaseDeDatos/DB_FISICA_MIGRADA.md`.
- `BaseDeDatos/MODELO_RELACIONAL.md`.
- `BaseDeDatos/CONTEXTO_TABLAS_PARA_JAVA.md` si cambian columnas/tipos.
- `BaseDeDatos/REGLAS_SINCRONIZACION.md` (nuevo).

---

## 11. Plan de pruebas

### 11.1 Compilación

- Compilar con el JDK del proyecto (27) y Maven.
- No se agregan dependencias.
- Verificar que no queden literales `1/2/3` para tipos de marca ni `"en_espera"` dispersos.

### 11.2 Pruebas de catálogo y cascada

| # | Caso | Resultado esperado |
|---|---|---|
| 1 | `tipo_marca` con IDs cambiados (entorno de prueba) | El controller sigue resolviendo por `codigo`/nombre; no se rompe por IDs. |
| 2 | Falta un tipo | Error “catálogo incompleto”; Guardar deshabilitado. |
| 3 | Tipo Automóvil | Marcas `AUTOMOVIL` + `AMBOS`. |
| 4 | Tipo Moto | Marcas `MOTO` + `AMBOS`. |
| 5 | Cambio de marca | Modelos de esa marca; se limpia el modelo anterior. |
| 6 | Marca sin modelos | Aviso; Guardar deshabilitado. |

### 11.3 Pruebas de registro y refresco

| # | Caso | Resultado esperado |
|---|---|---|
| 7 | Cliente existente | Vehículo creado; tabla/estadísticas recargadas desde BD. |
| 8 | Cliente nuevo | Cliente + vehículo creados; combo de clientes recargado. |
| 9 | Patente duplicada | Mensaje de negocio; no se guarda. |
| 10 | RUT duplicado | Mensaje de negocio; rollback de cliente + vehículo. |
| 11 | Cliente de otra empresa | No se lista; validación lo rechaza. |
| 12 | Cancelar | Sin escritura; formulario limpio al reabrir. |
| 13 | Catálogos vacíos | Avisos; Guardar deshabilitado. |
| 14 | Error de conexión | Mensaje claro; no se altera la UI. |
| 15 | Año/kilometraje/color inválidos | Mensajes específicos; no se guarda. |

### 11.4 Pruebas de migración (staging, no en esta fase)

- Ejecutar el script en una copia/staging con respaldo.
- Verificar preflight, transacción, seeds y verificación final.
- Simular fallo de backfill y confirmar rollback.
- Ejecutar el rollback documentado y verificar que el esquema vuelve al estado previo.
- Verificar que la app no ejecuta DDL y que el usuario de la app no tiene permisos de DDL.

### 11.5 Verificación de datos

```sql
SELECT id_tipo_marca, codigo, nombre_tipo FROM tipo_marca ORDER BY 1;
SELECT id_marca, nombre_marca, id_tipo_marca FROM marca ORDER BY 1;
SELECT id_modelo, nombre_modelo, id_marca FROM modelo ORDER BY 1;
SELECT id_vehiculo, patente, id_marca, id_modelo, id_cliente, estado_taller
FROM vehiculo ORDER BY id_vehiculo DESC LIMIT 5;
```

- Verificar `modelo.id_marca = vehiculo.id_marca`.
- Verificar que el `id_cliente` pertenezca a la empresa de la sesión.
- Verificar que `estado_taller` esté en el dominio permitido.

---

## 12. Riesgos y decisiones pendientes

| Riesgo / decisión | Impacto | Mitigación |
|---|---|---|
| `modelo` sin `id_marca` | Bloquea la cascada. | Migración con `id_marca` + FK (sección 7). |
| `tipo_marca` sin `codigo` | Dependencia de nombres si no se aprueba. | Plan principal con `codigo`; fallback por nombre documentado. |
| IDs de tipo cambiantes | Filtros desalineados. | IDs resueltos desde `TipoMarcaJdbcDAO`; sin literales 1/2/3. |
| `estado_taller` libre | Dominio en el código. | `EstadoTaller` + `CHECK` en la BD. |
| Catálogos vacíos | Combos vacíos. | Seeds y avisos; Guardar deshabilitado. |
| Patente sin UNIQUE | Duplicados por concurrencia. | Validación en app; índice único parcial opcional. |
| RUT UNIQUE incluye inactivos | No se reutiliza RUT de inactivo. | Mensaje de negocio; reactivación fuera de alcance. |
| Teléfono `INTEGER` | Sin ceros/país. | Parsear entero; documentar. |
| Año como `DATE` | Fecha completa. | Guardar 1 de enero; validar rango. |
| Migración en BD compartida | Riesgo de integridad. | Preflight, respaldo, transacción, rollback, ventana, DBA. |
| Fuentes de esquema desactualizados | Repositorio no reproducible. | Sincronizar `BaseDeDatos` y `REGLAS_SINCRONIZACION.md`. |
| Listas en memoria | Datos viejos. | Regla de refresco; validar contra BD. |
| Edición/eliminación | Fuera de alcance. | Fase posterior con la misma regla de refresco. |

---

## 13. Checklist de aprobación (basado en el análisis)

- [ ] El plan incorpora `TipoMarcaJdbcDAO` y obtiene los IDs desde la BD; no usa 1/2/3 como fuente.
- [ ] Se decidió `tipo_marca.codigo` (recomendado) o se documentó formalmente el fallback por `nombre_tipo`.
- [ ] El dominio de `estado_taller` está centralizado en `EstadoTaller` y, si se aprueba, respaldado por un `CHECK` en la BD.
- [ ] La regla “escribir → recargar desde BD → actualizar UI” está escrita y se aplica a vehículos y clientes.
- [ ] El combo de clientes se recarga después de crear un cliente.
- [ ] Las `ObservableList` se declaran caché de vista; las validaciones de negocio van contra la BD.
- [ ] La migración de `modelo.id_marca` incluye preflight, respaldo, transacción, seeds, verificación y rollback.
- [ ] La app no ejecuta DDL; la migración la aplica el equipo/DBA.
- [ ] Se actualizarán `BaseDeDatos/DB`, scripts y documentación; se crea `REGLAS_SINCRONIZACION.md`.
- [ ] El plan se apoya en `96e3fea` y no recrea el pop-up/diálogo ya existentes.
- [ ] Se mantienen `Automovil`, `Cliente`, las firmas de los DAOs y `ConexionBD`.
- [ ] La lista de años es UI; la patente se normaliza de forma consistente; se validan largos de catálogo.
- [ ] Editar/eliminar vehículo queda fuera de alcance; si se agrega, aplica la regla de refresco.

---

## 14. Orden de ejecución posterior a la aprobación

1. Aprobar decisiones: `tipo_marca.codigo`, migración `modelo.id_marca`, `CHECK` de `estado_taller`.
2. Aplicar la migración en staging con respaldo y rollback probado.
3. Crear `TipoMarca`, `Marca`, `Modelo` y `EstadoTaller`.
4. Crear `TipoMarcaJdbcDAO`, `MarcaJdbcDAO` y `ModeloJdbcDAO`.
5. Adaptar `Automovil`, `Cliente`, `ClienteJdbcDAO` y `VehiculoJdbcDAO`.
6. Completar `VehiculoController` sobre el código actual.
7. Sincronizar fuentes de esquema en `BaseDeDatos`.
8. Compilar y ejecutar las pruebas de la sección 11.
9. Verificar datos y cerrar la fase.

---

## Anexo A — Consultas de referencia de los DAOs

```sql
-- TipoMarcaJdbcDAO.listarTodos() (si existe codigo)
SELECT id_tipo_marca, codigo, nombre_tipo, descripcion
FROM tipo_marca
ORDER BY id_tipo_marca;

-- TipoMarcaJdbcDAO.buscarPorCodigo(?)
SELECT id_tipo_marca, codigo, nombre_tipo, descripcion
FROM tipo_marca
WHERE codigo = ?;

-- Fallback sin codigo:
-- SELECT id_tipo_marca, nombre_tipo, descripcion
-- FROM tipo_marca ORDER BY id_tipo_marca;
-- SELECT id_tipo_marca, nombre_tipo, descripcion
-- FROM tipo_marca
-- WHERE lower(trim(nombre_tipo)) = lower(trim(?));

-- MarcaJdbcDAO.listarPorTipo(?, ?)
SELECT id_marca, nombre_marca, descripcion, id_tipo_marca
FROM marca
WHERE id_tipo_marca IN (?, ?)
ORDER BY nombre_marca;

-- ModeloJdbcDAO.listarPorMarca(?)
SELECT id_modelo, nombre_modelo, descripcion, id_marca
FROM modelo
WHERE id_marca = ?
ORDER BY nombre_modelo;

-- ClienteJdbcDAO.listarClientesActivos(?)
SELECT id_cliente, id_empresa, nombre, numero_telefono, correo,
       direccion, rut, activo
FROM cliente
WHERE id_empresa = ? AND activo = true
ORDER BY nombre;

-- ClienteJdbcDAO.buscarClienteActivo(?, ?)
SELECT id_cliente, id_empresa, nombre, numero_telefono, correo,
       direccion, rut, activo
FROM cliente
WHERE id_cliente = ? AND id_empresa = ? AND activo = true;

-- VehiculoJdbcDAO.validarMarcaModelo(?, ?, ?, ?)
SELECT 1
FROM marca m
INNER JOIN modelo mo ON mo.id_marca = m.id_marca
WHERE m.id_marca = ?
  AND mo.id_modelo = ?
  AND m.id_tipo_marca IN (?, ?);
```

---

## Anexo B — Resumen de cambios respecto del plan anterior

| Tema | Plan anterior | Plan revisado |
|---|---|---|
| Tipos de marca | Constantes 1/2/3, sin DAO | `TipoMarcaJdbcDAO`; IDs desde BD; `codigo` recomendado. |
| `estado_taller` | Literales en el código | `EstadoTaller` + `CHECK` en BD. |
| Refresco | Implícito | Regla normativa + recarga de clientes tras crear cliente. |
| Migración | DDL suelto | Script versionado con preflight, respaldo, transacción, seeds, verificación y rollback. |
| Fuentes de esquema | No contempladas | Sincronización de `BaseDeDatos` + `REGLAS_SINCRONIZACION.md`. |
| Base del plan | Rama `configuracionJdbc` | `96e3fea` (`main` = `configuracionJdbc`), sin recrear el pop-up. |
| Validaciones | Contra listas de vista | Contra BD en el guardado; listas solo caché. |
| Años | Lista de negocio implícita | Lista de UI explícita. |
| Patente | Normalización no centralizada | Helper único, mismo valor en validación/duplicado/insert. |
| Edición/eliminación | Fuera de alcance | Se mantiene fuera; regla de refresco para una fase posterior. |

---

*Fin del plan revisado. Cualquier cambio de esquema (`tipo_marca.codigo`, `modelo.id_marca`, `CHECK` de `estado_taller`) debe aprobarse y aplicarse con el procedimiento de la sección 7 antes de iniciar la programación.*
