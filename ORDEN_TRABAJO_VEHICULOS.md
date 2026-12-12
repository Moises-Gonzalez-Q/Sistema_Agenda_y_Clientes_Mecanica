# Orden de trabajo — Implementación del registro de vehículos (`vehiculo-view`)

**Fecha:** 2026-12-11
**Base del código:** `main` en `96e3fea` (sin cambios de código en esta fase).
**Base de datos:** `sistema_agenda_y_clientes_mecanico` en `159.112.143.28:5432` (rol `rol_mecanico`).
**Estado:** **BD migrada y verificada**. El código Java/FXML aún no se ha modificado; esta orden es para comenzar la implementación.
**Documentos de referencia:** plan revisado (`PLAN_ACCION_VEHICULOS_TIPO_MARCA_REVISADO.md`), análisis (`Auditorias/ANALISIS_PLAN_ACCION_VEHICULOS.md`) y script de migración (`BaseDeDatos/migraciones/20261211_vehiculos_tipo_marca_modelo_estado.sql`).

---

## 1. Resumen ejecutivo

- Se aplicaron en la BD las decisiones **D1–D4** y **C1–C4** aprobadas, con respaldo, transacción, verificación y pruebas de restricciones (8/8 correctas, sin datos de prueba permanentes).
- La relación **vehículo ↔ modelo ↔ marca** quedó coherente y garantizada por la BD: `modelo.id_marca`, `modelo.es_automovil`, FK compuesta vehículo–modelo–marca–tipo y triggers de coherencia marca/tipo.
- Los 103 modelos existentes quedaron mapeados a sus 32 marcas y clasificados como automóvil/moto.
- Falta implementar en Java: modelos, DAOs, controller y pruebas del flujo del pop-up.

---

## 2. Decisiones aprobadas y aplicadas

| Código | Decisión | Estado |
|---|---|---|
| **D1** | Agregar `tipo_marca.codigo` (`AUTOMOVIL`, `MOTO`, `AMBOS`) con `UNIQUE`; el controller resuelve los tipos por `codigo`. | Aplicado |
| **D2** | Migrar `modelo.id_marca` (FK a `marca`, `NOT NULL`, índice). | Aplicado |
| **D3** | `CHECK` de `vehiculo.estado_taller` con el dominio permitido. | Aplicado |
| **D4** | Índice único parcial `vehiculo (lower(patente)) WHERE activo = true`. | Aplicado |
| **C1** | Agregar `modelo.es_automovil BOOLEAN NOT NULL` y filtrar modelos por marca **y** tipo. | Aplicado |
| **C2** | `UNIQUE (id_modelo, id_marca, es_automovil)` + FK compuesta en `vehiculo` para garantizar coherencia marca/modelo/tipo. | Aplicado |
| **C3** | `marca.id_tipo_marca NOT NULL`. | Aplicado |
| **C4** | Triggers de coherencia marca/tipo para `modelo` y `vehiculo`. | Aplicado |
| **Mapeo** | 103 modelos → 32 marcas + tipo (auto/moto) aprobado. | Aplicado |

---

## 3. Cambios aplicados en la BD (verificados)

### 3.1 Esquema

- `tipo_marca.codigo VARCHAR(20) NOT NULL` + `uq_tipo_marca_codigo UNIQUE`; valores:
  - `AUTOMOVIL`, `MOTO`, `AMBOS` (3 filas).
- `marca.id_tipo_marca` ahora `NOT NULL` (32 filas, todas con tipo 1/2/3).
- `modelo`:
  - `id_marca BIGINT NOT NULL` + `modelo_marca_fk` → `marca(id_marca)`.
  - `es_automovil BOOLEAN NOT NULL`.
  - `modelo_marca_idx (id_marca)` y `modelo_marca_tipo_idx (id_marca, es_automovil)`.
  - `uq_modelo_marca_tipo UNIQUE (id_modelo, id_marca, es_automovil)`.
- `vehiculo`:
  - `vehiculo_modelo_marca_tipo_fk` compuesta `(id_modelo, id_marca, es_automovil)` → `modelo(id_modelo, id_marca, es_automovil)`.
  - `vehiculo_estado_taller_ck` con `('en_espera','en_taller','listo','entregado')`.
  - `vehiculo_patente_activa_uq UNIQUE (lower(patente)) WHERE activo = true`.
- Triggers:
  - `modelo_tipo_marca_ck` → función `validar_tipo_marca_modelo()`.
  - `vehiculo_tipo_marca_ck` → función `validar_tipo_marca_vehiculo()`.

### 3.2 Datos

- `modelo`: 103 filas, `id_marca` y `es_automovil` completos (0 nulos).
- Distribución: marcas tipo 1 → 39 modelos (todos auto); tipo 2 → 36 (todos moto); tipo 3 → 28 (12 auto + 16 moto).
- `vehiculo`: 0 filas; `cliente`: 2 filas (sin cambios).

### 3.3 Respaldo y verificación

- Tablas de respaldo (se pueden eliminar cuando el equipo valide): `backup_20261211_tipo_marca` (3), `backup_20261211_marca` (32), `backup_20261211_modelo` (103), `backup_20261211_vehiculo` (0).
- Script reproducible con rollback: `BaseDeDatos/migraciones/20261211_vehiculos_tipo_marca_modelo_estado.sql`.
- Pruebas ejecutadas en transacción con rollback (sin datos permanentes):
  - Inserción válida (Toyota/Corolla) → OK.
  - Marca/modelo incoherentes → rechazado (`23503`).
  - Tipo de marca incompatible (Yamaha con auto) → rechazado (`P0001`).
  - Modelo de auto marcado como moto → rechazado (`23503`).
  - `estado_taller` inválido → rechazado (`23514`).
  - Patente duplicada activa (case-insensitive) → rechazado (`23505`).
  - Modelo inconsistente con su marca → rechazado (`P0001`).
  - Modelo válido (Yamaha moto) → OK.

### 3.4 Códigos de error útiles para los DAOs

| Situación | `SQLState` | Manejo esperado |
|---|---|---|
| Marca/modelo/tipo incoherente (FK) | `23503` | `IllegalArgumentException` con mensaje de negocio |
| `estado_taller` inválido (CHECK) | `23514` | Validar antes con `EstadoTaller`; si ocurre, mensaje de negocio |
| Patente activa duplicada (índice único) | `23505` | Mensaje “Ya existe un vehículo activo con la patente X” |
| RUT duplicado por empresa (UNIQUE cliente) | `23505` | Mensaje “Ya existe un cliente con ese RUT en la empresa” |
| Trigger de coherencia marca/tipo | `P0001` | Mensaje de negocio del trigger |

---

## 4. Reglas de implementación (obligatorias)

1. **La BD es la dueña de los datos**: los catálogos se leen de la BD; no se hardcodean IDs ni nombres.
2. **Refresco**: toda escritura → DAO → recargar desde BD (`cargarVehiculos()`, `cargarClientesExistentes()`) → recalcular UI. Nunca `vehiculos.add(...)` ni `clientes.add(...)` con el objeto recién creado.
3. **Solo los DAOs acceden a la BD** (`ConexionBD`, `PreparedStatement`, try-with-resources, `RuntimeException`). El controller no contiene SQL.
4. **Las `ObservableList` son caché de vista**; las validaciones de negocio se hacen contra la BD en el guardado.
5. **No se modifica la estructura del FXML**; el pop-up y sus `fx:id` ya existen.
6. **No se renombra** `Automovil` ni se cambian las firmas actuales de `ClienteJdbcDAO`; los cambios son aditivos.
7. **La aplicación no ejecuta DDL**; la migración ya fue aplicada por el equipo.
8. **Errores**: `IllegalArgumentException` para reglas de negocio; `RuntimeException` para fallos técnicos, con mensaje claro en la UI y `printStackTrace()`.

---

## 5. Tareas de implementación (en orden)

### T1 — Modelos (`model/mainmodels`)

Crear:
- `TipoMarca.java`: `idTipoMarca`, `codigo`, `nombreTipo`, `descripcion`; constantes `CODIGO_AUTOMOVIL = "AUTOMOVIL"`, `CODIGO_MOTO = "MOTO"`, `CODIGO_AMBOS = "AMBOS"`; `toString()` → `nombreTipo`.
- `Marca.java`: `idMarca`, `nombreMarca`, `descripcion`, `idTipoMarca`; `toString()` → `nombreMarca`.
- `Modelo.java`: `idModelo`, `nombreModelo`, `descripcion`, `idMarca`, `esAutomovil`; `toString()` → `nombreModelo`.
- `EstadoTaller.java`: `EN_ESPERA`, `EN_TALLER`, `LISTO`, `ENTREGADO`, `TODOS`, `esValido(String)`.

Modificar:
- `Automovil.java`: `getTipoVehiculo()` devuelve `"Automóvil"`/`"Moto"`; `patenteNormalizada()` (trim, mayúsculas, sin espacios internos); `validar()` usa `EstadoTaller.esValido(...)`.
- `Cliente.java`: `equals()`/`hashCode()` por `idCliente` (para el `ComboBox`).

### T2 — DAOs (`dao`)

Crear:
- `TipoMarcaJdbcDAO`: `listarTodos()` y `buscarPorCodigo(String)` (solo lectura).
- `MarcaJdbcDAO`: `listarPorTipo(long idTipoMarca, long idTipoAmbos)` → `WHERE id_tipo_marca IN (?, ?)`.
- `ModeloJdbcDAO`: `listarPorMarca(long idMarca, boolean esAutomovil)` → `WHERE id_marca = ? AND es_automovil = ?`.

Modificar:
- `ClienteJdbcDAO`:
  - `listarClientesActivos(long idEmpresa)` (sin cargar vehículos; `activo = true`).
  - `buscarClienteActivo(long idCliente, long idEmpresa)` → `null` si no existe/está inactivo/es de otra empresa.
  - Manejo de `SQLState 23505` al insertar cliente → `IllegalArgumentException("Ya existe un cliente con ese RUT en la empresa.")`.
- `VehiculoJdbcDAO`:
  - `validarMarcaModelo(long idMarca, long idModelo, boolean esAutomovil, long idTipoVehiculo, long idTipoAmbos)`:
    ```sql
    SELECT 1 FROM marca m
    INNER JOIN modelo mo ON mo.id_marca = m.id_marca
    WHERE m.id_marca = ? AND mo.id_modelo = ? AND mo.es_automovil = ?
      AND m.id_tipo_marca IN (?, ?)
    ```
  - Normalización de patente en un único punto; usarla en validación, duplicado e inserción.
  - `estadoTaller` por defecto `EstadoTaller.EN_ESPERA` si viene nulo.
  - Manejo de `SQLState 23505` (patente duplicada) y `23503`/`P0001` (coherencia) con mensajes de negocio.
  - Mantener `registrarAutomovil`, `listarPorEmpresa`, `buscarPorId`, `actualizar`, `eliminar` (baja lógica) y el `insertar(Connection, ...)` para la transacción de `ClienteJdbcDAO`.

### T3 — `VehiculoController`

Agregar campos `@FXML` (los `fx:id` ya existen en el FXML):
`cbMarca`, `cbModelo`, `tfPatente`, `cbAnioFabricacion`, `tfKilometraje`, `tfColor`, `tgTipoVehiculo`/`rbAutomovil`/`rbMoto`, `tgTransmision`/`rbManual`/`rbAutomatico`, `tgCombustible`/`rbCombustion`/`rbElectrico`, `cbClienteExistente`, `tfClienteNombre`, `tfClienteRut`, `tfClienteTelefono`, `tfClienteCorreo`, `tfClienteDireccion`, `lblAvisoCliente`.

Implementar:
- Instancias de `TipoMarcaJdbcDAO`, `MarcaJdbcDAO`, `ModeloJdbcDAO`, `ClienteJdbcDAO`, `VehiculoJdbcDAO`.
- `initialize()`: configuración actual + `configurarPopupRegistroVehiculo()` + `cargarVehiculos()`.
- Resolución de tipos desde BD (`buscarPorCodigo`) y control de catálogo incompleto (Guardar deshabilitado).
- Al abrir el pop-up: limpiar formulario, cargar años (UI), clientes activos, marcas del tipo Automóvil; `cbModelo` deshabilitado.
- Cascada: tipo → marcas (`listarPorTipo`); marca → modelos (`listarPorMarca` + tipo); limpiar selecciones; avisos.
- Cliente existente/nuevo: paneles, combo con `FilteredList` + `StringConverter`, filtro por nombre/RUT; validación del cliente contra BD al guardar.
- Habilitación de `btnGuardarVehiculo` solo con datos completos y cliente válido.
- Guardado:
  - Cliente existente: validar cliente activo/empresa → `validarMarcaModelo` → `registrarAutomovil`.
  - Cliente nuevo: validar formulario → `validarMarcaModelo` → `registrarClienteConAutomovil`.
  - Éxito: recargar vehículos y clientes, cerrar diálogo, limpiar, mostrar confirmación.
  - Error de negocio: mensaje y mantener el diálogo abierto.
- Mensajes de error según la tabla del plan revisado.

### T4 — FXML

- **Sin cambios estructurales**: `vehiculo-view.fxml` ya contiene el pop-up y todos los `fx:id`.
- Verificar que los `fx:id` usados en el controller coinciden con el FXML (lista en el plan revisado §3.6/§8.1).
- No cambiar tamaños, estilos ni el `Dialog` existente.

### T5 — Sincronización de fuentes de esquema (`BaseDeDatos`)

- Actualizar `BaseDeDatos/DB` (modelado) con `tipo_marca.codigo`, `marca.id_tipo_marca NOT NULL`, `modelo.id_marca`/`es_automovil`, `vehiculo` constraints/triggers.
- Actualizar `DB_FISICA_MIGRADA.md`, `MODELO_RELACIONAL.md`, `CONTEXTO_TABLAS_PARA_JAVA.md` y `query_create.txt`/`query_alter.txt` (o dejar el script de migración como fuente y documentarlo).
- Agregar en `REGLAS_SINCRONIZACION.md` la regla: “todo cambio de esquema debe quedar en el modelado y en los scripts del repositorio”.
- El script aplicado está en `BaseDeDatos/migraciones/20261211_vehiculos_tipo_marca_modelo_estado.sql`.

### T6 — Pruebas y cierre

- Compilar con JDK 27 (sin dependencias nuevas).
- Probar los flujos del plan revisado (catálogo, cascada, cliente existente/nuevo, duplicados, errores, refresco, cancelar).
- Verificar datos con las consultas de la sección 9.
- Verificar que la app no ejecuta DDL y que el usuario de la app no tiene permisos de DDL.

---

## 6. Archivos

### Nuevos

| Archivo | Propósito |
|---|---|
| `src/main/java/model/mainmodels/TipoMarca.java` | Modelo del catálogo de tipos (con `codigo`). |
| `src/main/java/model/mainmodels/Marca.java` | Modelo de `marca`. |
| `src/main/java/model/mainmodels/Modelo.java` | Modelo de `modelo` (`idMarca`, `esAutomovil`). |
| `src/main/java/model/mainmodels/EstadoTaller.java` | Constantes del dominio `estado_taller`. |
| `src/main/java/dao/TipoMarcaJdbcDAO.java` | Lectura de `tipo_marca`. |
| `src/main/java/dao/MarcaJdbcDAO.java` | Marcas por tipo. |
| `src/main/java/dao/ModeloJdbcDAO.java` | Modelos por marca y tipo. |

### Modificados

| Archivo | Cambio |
|---|---|
| `src/main/java/model/mainmodels/Automovil.java` | `getTipoVehiculo`, `patenteNormalizada`, `validar` con `EstadoTaller`. |
| `src/main/java/model/mainmodels/Cliente.java` | `equals`/`hashCode` por `idCliente`. |
| `src/main/java/dao/ClienteJdbcDAO.java` | Listado liviano, cliente activo, RUT duplicado. |
| `src/main/java/dao/VehiculoJdbcDAO.java` | Validación marca/modelo/tipo, patente normalizada, estado por defecto, manejo de errores. |
| `src/main/java/controller/VehiculoController.java` | Campos, catálogos, cascada, cliente, guardado, refresco, reset. |
| `BaseDeDatos/...` | Sincronización de modelado, scripts y documentación. |

### Sin cambios

- `vehiculo-view.fxml`, `pom.xml`, `ConexionBD.java`, `ClienteController.java`, `LoginController`, `MainStageController`, `SesionUsuario`/`GestorSesion`.

---

## 7. Criterios de aceptación

- [ ] El pop-up se abre y se cierra; Cancelar no escribe nada.
- [ ] `tipo_marca` se resuelve por `codigo` desde la BD; no hay IDs 1/2/3 hardcodeados.
- [ ] Al elegir Automóvil/Moto se listan las marcas correctas (incluye tipo 3).
- [ ] Al elegir marca se listan solo sus modelos y del tipo correcto (marcas tipo 3 filtran auto/moto).
- [ ] El combo de clientes solo muestra clientes activos de la empresa y filtra por nombre/RUT.
- [ ] Guardar se habilita solo con cliente válido y datos completos.
- [ ] Se registra vehículo con cliente existente y con cliente nuevo (transacción).
- [ ] Duplicados de patente y RUT muestran mensaje de negocio.
- [ ] `estado_taller` inválido y combinaciones marca/modelo/tipo incoherentes son rechazados.
- [ ] Tras guardar, tabla, estadísticas, ficha y combo de clientes se recargan desde la BD.
- [ ] No se modificó la estructura del FXML ni se agregaron dependencias.
- [ ] La app compila y no ejecuta DDL.

---

## 8. Pruebas de datos (después de implementar)

```sql
SELECT id_tipo_marca, codigo, nombre_tipo FROM tipo_marca ORDER BY 1;
SELECT id_marca, nombre_marca, id_tipo_marca FROM marca ORDER BY 1;
SELECT id_modelo, nombre_modelo, id_marca, es_automovil FROM modelo ORDER BY 1;
SELECT id_vehiculo, patente, id_marca, id_modelo, es_automovil, estado_taller, activo
FROM vehiculo ORDER BY id_vehiculo DESC LIMIT 5;
```

- Verificar `modelo.id_marca = vehiculo.id_marca` y `modelo.es_automovil = vehiculo.es_automovil`.
- Verificar que el `id_cliente` pertenezca a la empresa de la sesión.
- Verificar que `estado_taller` esté en el dominio permitido.

---

## 9. Riesgos y notas

| Tema | Nota |
|---|---|
| Tablas de respaldo | `backup_20261211_*` quedan en la BD; eliminarlas cuando el equipo valide la migración. |
| DDL | La app no ejecuta DDL; la migración ya fue aplicada. |
| Triggers | `modelo_tipo_marca_ck` y `vehiculo_tipo_marca_ck` rechazan combinaciones incoherentes (`P0001`); el DAO debe mostrar mensaje claro. |
| Patente | El índice único parcial rechaza duplicados activos (`23505`), incluso por concurrencia. |
| RUT | El UNIQUE `(id_empresa, rut)` incluye clientes inactivos; se informa el conflicto. |
| Teléfono | `INTEGER`: sin ceros iniciales ni formato internacional. |
| Año | Se guarda `LocalDate.of(anio, 1, 1)` en `DATE`; validar rango 1900–actual. |
| Marcas tipo 3 | El modelo ya tiene `es_automovil`; el filtro por tipo es obligatorio para no mezclar autos y motos. |
| Edición/eliminación | Fuera de alcance; si se agrega, aplicar la misma regla de refresco. |
| Fuentes de esquema | Deben actualizarse en `BaseDeDatos` para que el repositorio siga siendo reproducible. |

---

## Anexo A — Mapeo aplicado (103 modelos → 32 marcas)

**Marcas tipo 1 (automóvil):**
Toyota (Corolla, Hilux, RAV4) · Hyundai (Tucson, Elantra, Santa Fe) · Kia (Rio, Sportage, Morning) · Chevrolet (Sail, Spark, Silverado) · Ford (Ranger, F-150, Mustang) · Nissan (Versa, Qashqai, Navara) · Volkswagen (Golf, Polo, Amarok) · Mazda (Mazda 3, CX-5, BT-50) · Subaru (Impreza, Forester, Outback) · Mercedes-Benz (Clase A, Clase C, Sprinter) · Audi (A3, A4, Q5) · Jeep (Wrangler, Compass, Grand Cherokee) · Volvo (XC40, XC60, S60).

**Marcas tipo 2 (moto):**
Yamaha (MT-03, R3, FZ-S) · Kawasaki (Ninja 400, Z400, Versys 650) · Ducati (Monster, Panigale V4, Multistrada V4) · Harley-Davidson (Iron 883, Fat Boy, Sportster S) · KTM (Duke 390, RC 390, Adventure 390) · Triumph (Bonneville T120, Street Triple, Tiger 900) · Royal Enfield (Meteor 350, Himalayan 450, Classic 350) · Aprilia (RS 660, Tuono 660, SR GT 200) · Bajaj (Pulsar NS200, Dominar 400, Boxer 150) · CFMoto (300NK, 450SR, 800MT) · Benelli (TNT 150i, TRK 502X, Leoncino 500) · Husqvarna (Svartpilen 401, Vitpilen 401, Norden 901).

**Marcas tipo 3 (auto + moto):**
Honda: Civic, CR-V (auto) / CB190R, Africa Twin (moto) · Suzuki: Swift, Jimny (auto) / Gixxer 250, V-Strom 650 (moto) · BMW: Serie 3, X5 (auto) / G 310 R, R 1250 GS (moto) · Peugeot: 208, 3008 (auto) / Django 150, XP400 (moto) · Lifan: X60 (auto) / Myway, KPR 200, KPT 200 (moto) · Piaggio: Porter NP6 (auto) / Ape 50, Liberty 150, MP3 300 (moto) · Mahindra: Pik Up, XUV500 (auto) / Mojo 300, Centuro (moto).

---

## Anexo B — Migración y rollback

- Script aplicado: `BaseDeDatos/migraciones/20261211_vehiculos_tipo_marca_modelo_estado.sql`.
- Contiene: respaldo, DDL, mapeo, verificaciones, `COMMIT` y sección de rollback.
- Las tablas de respaldo permiten restaurar los datos previos si fuera necesario.

*Fin de la orden de trabajo. No se modificó código Java/FXML; la BD ya está migrada y verificada.*
