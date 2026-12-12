# Análisis del plan de acción de vehículos frente al estándar del sistema

**Fecha:** 2026-12-11
**Documento analizado:** `PLAN_ACCION_VEHICULOS_TIPO_MARCA.md` (1307 líneas, rama `configuracionJdbc`).
**Estado actual inspeccionado:** `main` en `96e3fea` (pop-up de registro y BD en la nube ya integrados).
**BD inspeccionada:** `159.112.143.28:5432/sistema_agenda_y_clientes_mecanico` (solo consultas `SELECT`; no se modificó nada).
**Alcance de este documento:** verificar si el plan cumple las 7 reglas del estándar y detallar, punto por punto, cómo debe ajustarse el plan para cumplirlas. **No se modificó código, FXML, pom ni la base de datos.**

> Resultado: el plan es viable y respeta la arquitectura actual, pero **no cumple al 100% el estándar**. Los puntos 1 y 2 requieren ajustes obligatorios, y los puntos 5 y 6 requieren condiciones/procedimiento. Los puntos 3, 4 y 7 se cumplen.

---

## 1. Veredicto por regla

| # | Regla | Veredicto | Motivo principal |
|---|---|---|---|
| 1 | La BD es dueña de todos los datos | **No cumple completamente** | `TipoMarca` hardcodea IDs del catálogo `tipo_marca`; el dominio de `estado_taller` vive en el código. |
| 2 | Los objetos que contienen datos consultados se actualizan en cada CRUD | **Cumple parcialmente** | No hay una regla explícita de recarga tras cada escritura; el combo de clientes no se recarga al crear un cliente hasta reabrir el pop-up. |
| 3 | Los métodos con conexión a BD viven únicamente en el JdbcDAO | **Cumple** | Todo el SQL propuesto está en `MarcaJdbcDAO`, `ModeloJdbcDAO`, `ClienteJdbcDAO` y `VehiculoJdbcDAO`, y usa `ConexionBD`. |
| 4 | No se guardan datos en memoria al hacer CRUD; se prioriza la BD | **Cumple** | El plan guarda vía DAO y luego recarga desde la BD; no inserta en las `ObservableList` a mano. |
| 5 | No hay modificaciones masivas que pongan en riesgo la integridad | **Cumple con condiciones** | El alcance es acotado, pero el cambio de esquema `modelo.id_marca` y los seeds no tienen procedimiento de migración, respaldo ni rollback documentado. |
| 6 | Se respeta el orden/estructura actual de comunicación, datos, consultas y conexión | **Cumple con observaciones** | Mantiene `ConexionBD`, `PreparedStatement`, try-with-resources, DAO por tabla y firmas existentes; pero los fuentes de esquema del repositorio (`BaseDeDatos`) no reflejan la BD real ni el nuevo `modelo.id_marca`. |
| 7 | Los controllers gobiernan la conexión back-front-BD; no hay clases que se salten la lógica | **Cumple** | El controller orquesta DAOs; no se crea capa service ni procesos paralelos; las clases nuevas son modelos/DAO. |

---

## 2. Análisis detallado de los incumplimientos

### 2.1 Regla 1 — La BD es dueña de todos los datos

**Hallazgo 1.1 (crítico): IDs de catálogo hardcodeados.**

- El plan (secciones 4.3, 4.7, 5.1 y 9.1) fija `TipoMarca.AUTOMOVIL = 1`, `MOTO = 2`, `AMBOS = 3` y decide **no** crear `TipoMarcaJdbcDAO`.
- La tabla `tipo_marca` es una tabla de datos (`id_tipo_marca`, `nombre_tipo`, `descripcion`) y hoy está **vacía** en la BD real. Los IDs son datos que pertenecen a la BD, no constantes de negocio.
- Si los seeds cambian de ID, se insertan en otro orden o el equipo decide usar otros valores, los filtros `IN (?, 3)` y las constantes quedan desalineados sin un error claro.
- Esto contradice la regla 1 y también la regla 6 (organización de los datos): el plan declara que la BD es la fuente, pero para el catálogo de tipos usa valores embebidos en el código.

**Cómo debe abordarse en el plan:**

1. Agregar un `TipoMarcaJdbcDAO` (solo lectura), coherente con el patrón DAO del proyecto (`ConexionBD`, `PreparedStatement`, `ResultSet`, `RuntimeException`):
   - `List<TipoMarca> listarTodos()`;
   - `TipoMarca buscarPorNombre(String nombreTipo)` o, preferible, `buscarPorCodigo(String codigo)`.
2. Para no depender de textos libres (`nombre_tipo`), se recomienda **agregar una columna estable `codigo`** a `tipo_marca` (`AUTOMOVIL`, `MOTO`, `AMBOS`) con `UNIQUE`, y que el DAO consulte por `codigo`. Así el código no hardcodea ni IDs ni nombres.
3. El controller obtiene los IDs en tiempo de ejecución (`tipoMarcaDAO.buscarPorCodigo("AUTOMOVIL").getIdTipoMarca()`) y los pasa a `MarcaJdbcDAO.listarPorTipo(...)`. Las constantes de `TipoMarca` quedan, como máximo, como contrato de seeds documentado y validado con un preflight, nunca como única fuente.
4. Si se decide no agregar `TipoMarcaJdbcDAO`, el plan debe declarar explícitamente esta excepción y validar el seed en el arranque (el plan ya trae el preflight en 9.6, pero validar no elimina la dependencia de datos hardcodeados).

**Hallazgo 1.2 (secundario): el dominio de `estado_taller` vive en el código.**

- El plan (6.5.D) asigna `estadoTaller = "en_espera"`, y el código actual (`Automovil.validar()` y `VehiculoController.actualizarEstadisticas()`) usa los literales `"en_espera"`, `"en_taller"`, `"listo"`, `"entregado"`.
- La columna `vehiculo.estado_taller` es `VARCHAR(20)` libre: no hay catálogo ni `CHECK`. El dueño del dominio termina siendo el código, no la BD.
- Aunque no impide el registro de vehículos, es una excepción a la regla 1.

**Cómo debe abordarse en el plan:**

1. Mínimo: centralizar los estados en una clase de constantes del modelo (por ejemplo `EstadoTaller`) y usarla en `Automovil`, `VehiculoJdbcDAO` y `VehiculoController`; documentar en el plan que la BD acepta texto libre y que el dominio es responsabilidad de la aplicación.
2. Recomendado para cumplir estrictamente la regla 1: agregar un catálogo `estado_taller` (o un `CHECK` con los valores permitidos) y que el DAO/controller lo consuman, igual que `tipo_marca`.

**Hallazgo 1.3: el año de fabricación se genera en el controller.**

- `cbAnioFabricacion` se llena con una lista de años generada en el código (1950/1900 hasta el año actual). Es un dato de UI, no un dato persistido de negocio; se puede aceptar, pero el plan debe declararlo como "lista de UI" para no confundirlo con datos de la BD.

---

### 2.2 Regla 2 — Actualización de objetos después de cada CRUD

**Hallazgo 2.1: no existe una política explícita de recarga.**

- El plan recarga vehículos después de guardar (`cargarVehiculos()`) y carga clientes/catálogos al abrir el pop-up o al cambiar de tipo/marca.
- No declara como regla que **toda** colección que contiene datos consultados se recarga desde la BD después de **cualquier** escritura.
- Las `ObservableList<Marca>`, `ObservableList<Modelo>`, `ObservableList<Cliente>` y `ObservableList<Automovil>` son vistas de datos; si no se recargan, quedan como una copia desactualizada.

**Hallazgo 2.2: el combo de clientes no se recarga al crear un cliente.**

- Si el usuario registra un cliente nuevo desde el pop-up, el plan cierra el diálogo y limpia el formulario, pero no recarga `clientes` inmediatamente. La lista se actualiza recién al volver a abrir el pop-up (`cargarClientesExistentes()`), y el objeto `Cliente` recién creado no está en la lista hasta entonces.
- En la práctica el combo no queda visible después de guardar (el diálogo se cierra), por lo que el impacto es bajo; pero la regla 2 exige que el objeto que contiene los datos consultados se actualice en el CRUD, no "la próxima vez".

**Cómo debe abordarse en el plan:**

1. Agregar una sección "Regla de refresco" con esta secuencia obligatoria: **escribir en BD → recargar desde BD las colecciones afectadas → recalcular UI/estadísticas**.
2. Tras guardar un vehículo: `cargarVehiculos()` (ya previsto) y recalcular estadísticas **después** de la recarga.
3. Tras crear un cliente (dentro del flujo vehículo): `cargarClientesExistentes()` antes de cerrar o al reabrir; si se cierra el diálogo, dejar documentado que la recarga ocurre al abrir y que no se reutiliza la lista vieja.
4. Si en el futuro se implementan editar/eliminar vehículo: recargar tabla, combo de clientes y ficha tras cada operación.
5. Dejar explícito que las `ObservableList` son **caché de vista**, no fuente de verdad; las validaciones de negocio (cliente activo, marca/modelo) se resuelven contra la BD en el momento del guardado (el plan ya lo hace con `buscarClienteActivo` y `validarMarcaModelo`, lo cual es correcto y debe mantenerse).

---

### 2.3 Regla 5 — Integridad ante modificaciones

**Hallazgo 5.1: falta procedimiento de migración del esquema.**

- El plan propone (9.2) `ALTER TABLE modelo ADD COLUMN id_marca`, poblarla, `SET NOT NULL`, FK e índice. Es un cambio estructural sobre la BD compartida en la nube.
- El plan lo marca como no ejecutado y bloqueante (correcto), pero no incluye: respaldo previo, aplicación en transacción, rollback, ni actualización de los fuentes de esquema del repositorio.
- Los `CHECK`/`NOT NULL`/índices únicos opcionales (9.5) pueden fallar si los datos no están limpios; deben aplicarse después del preflight, no "por si acaso".

**Cómo debe abordarse en el plan:**

1. Crear un script de migración versionado en `BaseDeDatos/` (por ejemplo `migracion_modelo_id_marca.sql`) con: preflight, `BEGIN/COMMIT`, backfill, `SET NOT NULL`, FK, índice y verificación final.
2. Aplicarlo el equipo/DBA con respaldo previo y ventana acordada; la aplicación no ejecuta DDL (el usuario de la app no debe tener permisos de DDL).
3. Documentar el rollback (quitar FK/índice, volver a nullable, eliminar columna si se aborta).
4. Incluir en el mismo script los seeds de `tipo_marca`, `marca` y `modelo` (con `id_tipo_marca`/`id_marca`), y validar con el preflight de la sección 9.6 antes de dar por cerrada la migración.

---

### 2.4 Regla 6 — Respeto de la estructura y organización actual

**Hallazgo 6.1 (importante): los fuentes de esquema del repositorio no coinciden con la BD real.**

- La BD real ya tiene `tipo_marca`, `marca.id_tipo_marca`, `cliente.activo`, `vehiculo.color`, `vehiculo.estado_taller` y `vehiculo.activo`.
- En el repositorio, el modelado (`BaseDeDatos/DB`) y los scripts (`BaseDeDatos/query_create.txt`, `BaseDeDatos/query_alter.txt`) **no incluyen** `tipo_marca` ni estas columnas; siguen en una versión anterior.
- El plan agrega `modelo.id_marca` pero no contempla sincronizar el modelado ni los scripts. Si no se actualizan, el repositorio deja de ser una fuente reproducible del esquema y se rompe la organización de datos que la regla 6 pide respetar.

**Cómo debe abordarse en el plan:**

1. Agregar una tarea explícita en la fase de implementación: actualizar `BaseDeDatos/DB` (modelado) y `query_create.txt`/`query_alter.txt` (o crear migraciones nuevas) para reflejar el esquema real + `modelo.id_marca`.
2. Registrar la regla en `BaseDeDatos/REGLAS_SINCRONIZACION.md` (mismo formato que las reglas existentes): "todo cambio de esquema debe quedar en el modelado y en los scripts del repositorio".
3. Verificar que el plan se apoya en el `main` actual, no en la rama `configuracionJdbc` original. En el estado actual ya existen el pop-up (`vehiculo-view.fxml`, commit `68ab2cc`) y la apertura/cierre del diálogo (`VehiculoController`, commit `96e3fea`); el plan debe indicar que la implementación se rebasa sobre `main`, sin recrear lo que ya está.

**Hallazgo 6.2: duplicación menor ya existente.**

- `ClienteJdbcDAO.listarClientes(...)` actual ya filtra `activo = true` y mapea `activo`; el plan propone `listarClientesActivos(...)` "porque el listado del pop-up no debería cargar vehículos".
- No es un incumplimiento, pero el plan debe aclarar que el método nuevo es una versión **liviana** (sin cargar vehículos), no un reemplazo del listado de la vista Clientes, y que ambos comparten el mapeo para no duplicar lógica (el plan ya lo sugiere).

**Hallazgo 6.3: métodos y conexión.**

- El plan mantiene `ConexionBD.obtenerConexion()`, `PreparedStatement`, try-with-resources, `RuntimeException` y DAO por tabla; conserva `Automovil` y las firmas de `ClienteJdbcDAO`. Esto es correcto y debe quedar así.
- Los DAOs nuevos (`MarcaJdbcDAO`, `ModeloJdbcDAO`) siguen el patrón existente; no hay desviación.

---

## 3. Puntos que sí se cumplen

- **Regla 3:** todo el acceso a BD propuesto está en DAOs y usa `ConexionBD`; el controller solo orquesta. No hay SQL en el controller ni en los modelos.
- **Regla 4:** el flujo guarda primero en la BD y luego recarga; no se persiste el CRUD en memoria. Solo se usan listas de vista, que deben refrescarse (ver Regla 2).
- **Regla 7:** el controller sigue gobernando el flujo (front ↔ back ↔ BD); no se crea capa service ni clases que salten la lógica; las clases nuevas son modelos y DAOs, coherentes con la arquitectura actual.

---

## 4. Ajustes concretos que debe incorporar el plan antes de aprobarse

| # | Ajuste | Regla que resuelve |
|---|---|---|
| A1 | Agregar `TipoMarcaJdbcDAO` (lectura del catálogo) y obtener los IDs desde la BD; opcionalmente agregar `tipo_marca.codigo` estable. Eliminar la dependencia exclusiva de constantes 1/2/3. | 1, 6 |
| A2 | Centralizar el dominio de `estado_taller` (constantes del modelo y/o catálogo/`CHECK` en BD) y usarlo en modelo, DAO y controller. | 1 |
| A3 | Agregar la "Regla de refresco": tras cada escritura, recargar desde BD las colecciones afectadas antes de recalcular la UI; recargar el combo de clientes tras crear un cliente. | 2 |
| A4 | Incluir un procedimiento de migración versionado para `modelo.id_marca` + seeds: preflight, respaldo, transacción, rollback, y actualización del modelado/scripts en `BaseDeDatos`. | 5, 6 |
| A5 | Declarar explícitamente que las `ObservableList` son caché de vista y que la fuente de verdad es la BD; no usarlas para validaciones de negocio. | 2, 4 |
| A6 | Rebasear el plan sobre el `main` actual (pop-up y diálogo ya existen) y mantener `Automovil`/`Cliente`, las firmas de los DAOs y el patrón `ConexionBD`. | 3, 6, 7 |
| A7 | Documentar que la lista de años es UI y que la patente se normaliza de forma consistente en validación e inserción; agregar validación de largo para `Marca.nombreMarca`/`Modelo.nombreModelo` (`VARCHAR(20)`) si se desea evitar errores de BD. | 1, 6 |
| A8 | Mantener fuera de alcance la edición/eliminación de vehículos; si se agregan, aplicar la misma regla de refresco. | 2, 5 |

---

## 5. Checklist para aprobar el plan

- [ ] El plan incorpora `TipoMarcaJdbcDAO` (o justifica formalmente por qué el catálogo se hardcodea, con validación de seed en arranque).
- [ ] El plan define dónde vive el dominio de `estado_taller` y cómo se mantiene alineado con la BD.
- [ ] El plan deja escrita la regla "escribir → recargar desde BD → actualizar UI" para todo CRUD.
- [ ] El plan incluye la migración de `modelo.id_marca` con respaldo, transacción, rollback y actualización de `BaseDeDatos`.
- [ ] El plan confirma que los fuentes de esquema del repositorio quedarán sincronizados con la BD real.
- [ ] El plan se apoya en `main` actual y no duplica el pop-up ya implementado.
- [ ] Se mantienen las firmas actuales de `ClienteJdbcDAO`, el modelo `Automovil`, el patrón DAO y `ConexionBD`.
- [ ] Se confirma que la app no ejecutará DDL ni cambios masivos; la migración la aplica el equipo/DBA.

---

## 6. Conclusión

El plan está bien encaminado y es compatible con la arquitectura actual (MVC + DAO, sin service, con `ConexionBD`), y su alcance es acotado. Para cumplir las 7 reglas del estándar no hace falta rehacerlo: basta con incorporar los ajustes A1–A4 (catálogo de tipos leído desde la BD, dominio de `estado_taller`, regla de refresco y procedimiento de migración/sincronización del esquema). Sin esos ajustes, los puntos 1, 2, 5 y 6 quedan parcialmente incumplidos; con ellos, el plan cumple el estándar y puede aprobarse para implementación.

*Fin del análisis. No se modificó código, FXML, pom ni la base de datos.*
