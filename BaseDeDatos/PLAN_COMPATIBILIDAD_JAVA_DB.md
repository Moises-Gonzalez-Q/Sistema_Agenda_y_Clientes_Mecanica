# Plan de compatibilidad Java ↔ base de datos

**Proyecto:** Sistema Mecánico  
**Estado:** propuesta para revisión y aprobación. **No ejecutado.**  
**Referencia de estructura:** `BaseDeDatos/CONTEXTO_TABLAS_PARA_JAVA.md`  
**Base de datos verificada:** PostgreSQL 17.12, `sistema_agenda_y_clientes_mecanico`  
**Fecha del análisis:** 2026-12-11

---

## 1. Reglas de ejecución

Estas reglas quedan registradas en este documento y deben respetarse al implementar el plan:

- No modificar la base de datos. Solo se permiten consultas de lectura.
- No modificar archivos Java ni crear clases nuevas antes de aprobar este plan.
- Trabajar únicamente sobre clases y métodos existentes.
- No agregar funcionalidades o módulos que todavía no existen.
- Mantener la estructura, el estilo y la simplicidad actuales del código.
- Validar cada cambio contra la guía de tablas y contra la estructura real de la DB.

---

## 2. Alcance revisado

Se revisaron únicamente las clases y métodos existentes de:

- Login y registro.
- Clientes.
- Vehículos.
- Suscripción.

No se incluyen Agenda, Servicios, Personal, Finanzas ni Historial porque todavía no tienen clases, DAOs ni controllers en el proyecto.

---

## 3. Estado real de la base de datos

### 3.1 Estructura general

La base tiene **29 tablas**. Las relaciones del núcleo revisado son:

- `empresa` → `estado_empresa`
- `usuario` → `empresa`
- `cliente` → `empresa`
- `vehiculo` → `cliente`, `marca`, `modelo`
- `suscripcion` → `empresa`, `plan_suscripcion`, `estado_suscripcion`
- `pago_suscripcion` → `suscripcion`, `metodo_de_pago`

`vehiculo` no tiene `id_empresa`: se filtra por `JOIN` con `cliente`.

### 3.2 Columnas y tipos que afectan al código existente

| Tabla | Columna | Tipo real | Consecuencia |
|---|---|---|---|
| `cliente` | `numero_telefono` | `INTEGER NOT NULL` | No se puede insertar sin teléfono. |
| `cliente` | `correo` | `VARCHAR(150) NOT NULL` | No se puede insertar sin correo. |
| `cliente` | `rut` | `VARCHAR(15) NULL` | La DB lo permite nulo; el modelo actual lo exige. |
| `cliente` | `activo` | `BOOLEAN NOT NULL DEFAULT true` | Debe leerse y filtrarse. |
| `vehiculo` | `es_a_combustion` | `BOOLEAN` | Ya está correctamente tratado en Java. |
| `vehiculo` | `es_manual` | `BOOLEAN` | Ya está correctamente tratado en Java. |
| `vehiculo` | `es_automovil` | `BOOLEAN` | Ya está correctamente tratado en Java. |
| `vehiculo` | `color` | `VARCHAR(30) NULL` | No está mapeado en Java. |
| `vehiculo` | `estado_taller` | `VARCHAR(20) NULL` | No está mapeado en Java. |
| `vehiculo` | `activo` | `BOOLEAN NOT NULL DEFAULT true` | No está mapeado en Java. |
| `vehiculo` | `patente` | `VARCHAR(15) NOT NULL` | No tiene `UNIQUE`; la app debe validar duplicados. |
| `suscripcion` | `renovacion_automatica` | `BOOLEAN NOT NULL` | El DAO la escribe como texto; debe usar `setBoolean`. |
| `plan_suscripcion` | `activo` | `BOOLEAN NOT NULL` | El DAO la lee como texto; debe usar `getBoolean`. |
| `usuario` | `activo` | `BOOLEAN NOT NULL` | El login no lo revisa actualmente. |
| `usuario` | `rol` | `VARCHAR(20) DEFAULT 'operador'` | El registro no asigna `admin` al primer usuario. |
| `empresa` | `estado_empresa` | `BIGINT` | Los estados 1, 2 y 3 ya están alineados con `SesionUsuario`. |

### 3.3 Datos actuales

```text
empresa=8
usuario=8              (todos activos y con rol operador)
cliente=2              (ambos activos)
vehiculo=0
suscripcion=0
plan_suscripcion=0
estado_suscripcion=0
metodo_de_pago=0
marca=0
modelo=0
```

Los catálogos y los datos operativos están vacíos. Esto explica por qué algunos errores de escritura aún no se han manifestado.

---

## 4. Archivos que se deben modificar

### 4.1 `model/mainmodels/Cliente.java`

**Ajustes obligatorios:**

1. Agregar el campo `boolean activo`.
2. Agregar su getter y setter.
3. En `validar()`:
   - Exigir `numeroTelefono` no nulo.
   - Exigir `correo` no nulo y no vacío.
4. Mantener o revisar la exigencia de RUT:
   - La DB permite `rut NULL`.
   - Si se decide mantener RUT obligatorio, no hay error de escritura; solo es una regla más estricta que la DB.
   - Para este plan se propone mantener la regla actual y dejar constancia de la diferencia.

**Motivo:** la DB no acepta teléfono ni correo nulos y el modelo no puede representar el estado lógico del cliente.

---

### 4.2 `dao/ClienteJdbcDAO.java`

**Ajustes obligatorios:**

1. En `SQL_LISTAR_CLIENTES`:
   - Incluir `c.activo` en el `SELECT`.
   - Agregar `AND c.activo = true` al `WHERE`.
2. En `listarClientes(...)`:
   - Leer `activo` y asignarlo al objeto `Cliente`.
3. En `insertarCliente(...)`:
   - Insertar el teléfono siempre como `int`; no usar `setNull` para ese campo.
   - Asegurar que el correo no sea nulo.
   - La validación de `Cliente.validar()` debe ejecutarse antes del `INSERT`.
4. Revisar el manejo de RUT duplicado:
   - La DB tiene `UNIQUE(id_empresa, rut)`.
   - Si el `INSERT` falla por duplicado, conviene mostrar un mensaje de negocio en lugar de un error genérico.
5. No agregar nuevos métodos ni DAOs; usar los métodos actuales.

**Motivo:** el listado actual mostraría clientes inactivos y el alta puede fallar con teléfono o correo vacíos.

---

### 4.3 `controller/ClienteController.java`

**Ajustes obligatorios:**

1. `configurarColumnas()`:
   - Reemplazar el texto fijo `"Activo"` de `colEstado` por el valor real de `cliente.isActivo()`.
2. `abrirFormularioNuevoCliente()`:
   - Hacer obligatorios teléfono y correo en el formulario.
   - `parsearTelefono(...)` debe rechazar el texto vacío en lugar de devolver `null`.
   - Validar el correo vacío antes de construir el `Cliente`.
3. Mantener el resto de la vista y los métodos actuales.

**Motivo:** la columna de estado hoy miente y el formulario permite datos que la DB rechazará.

---

### 4.4 `model/mainmodels/Automovil.java`

**Ajustes obligatorios:**

1. Agregar:
   - `String color`
   - `String estadoTaller`
   - `boolean activo`
2. Agregar getters y setters.
3. En `validar()`:
   - Validar, si se informa, que `estadoTaller` pertenezca a:
     `en_espera`, `en_taller`, `listo`, `entregado`.
   - Mantener las validaciones actuales de patente, kilometraje y fecha.
4. La DB no impone la lista de estados; la validación debe quedar en Java.

**Motivo:** la tabla ya tiene las columnas, pero el modelo no puede leerlas ni guardarlas.

---

### 4.5 `dao/VehiculoJdbcDAO.java`

**Ajustes obligatorios:**

1. **`SQL_INSERTAR`**
   - Agregar `color`, `estado_taller` y `activo`.
   - Mantener los nueve campos actuales y agregar los nuevos.
2. **`SQL_ACTUALIZAR`**
   - Agregar los mismos campos nuevos.
3. **`SQL_SELECT`**
   - Seleccionar `v.color`, `v.estado_taller` y `v.activo`.
4. **`setDatos(...)`**
   - Escribir color, estado y activo.
5. **`mapear(...)`**
   - Leer color, estado y activo.
6. **`listarPorCliente(...)` y `listarPorEmpresa(...)`**
   - Agregar `AND v.activo = true` a las consultas existentes.
7. **`buscarPorId(...)`**
   - Definir si debe devolver también vehículos inactivos. Para el listado, filtrar activos; para edición histórica, conservar la búsqueda por ID.
8. **`eliminar(...)`**
   - Cambiar el `DELETE` físico por `UPDATE vehiculo SET activo = false WHERE id_vehiculo = ?`.
   - No borrar vehículos con órdenes asociadas.
9. **Validación de patente**
   - La DB no tiene `UNIQUE` para patente.
   - Validar duplicados en los métodos existentes de alta y actualización antes del `INSERT/UPDATE`.

**Motivo:** la vista de vehículos ya tiene columnas para color y estado, y la regla actual exige baja lógica.

---

### 4.6 `controller/VehiculoController.java`

**Ajustes obligatorios:**

1. `configurarColumnas()`:
   - `colColor` debe usar `getColor()`.
   - `colEstado` debe usar `getEstadoTaller()`.
2. `actualizarEstadisticas()`:
   - Calcular:
     - En Taller: `estado_taller = en_taller`.
     - Listos para Entrega: `estado_taller = listo`.
     - En Espera: `estado_taller = en_espera`.
   - Mantener el total actual.
3. `filtrar(...)`:
   - Opcional: incluir color y estado en la búsqueda. No es obligatorio para la compatibilidad.
4. `mostrarFicha(...)`:
   - No hay columnas de VIN, motor, chasis, seguro ni último servicio; se mantienen los `"—"` actuales.
5. No modificar la estructura del FXML: las columnas ya existen.

**Motivo:** la base ya almacena color y estado, pero la vista los ignora.

---

### 4.7 `dao/SuscripcionJdbcDAO.java`

**Ajuste crítico de tipos:**

1. En `registrarSuscripcion(...)`:
   - Cambiar `setString(7, charBooleano(...))` por `setBoolean(7, suscripcion.isRenovacionAutomatica())`.
2. En `actualizarSuscripcion(...)`:
   - Cambiar `setString(6, charBooleano(...))` por `setBoolean(6, suscripcion.isRenovacionAutomatica())`.
3. En `mapearSuscripcion(...)`:
   - Usar `getBoolean("renovacion_automatica")`.
4. En `mapearPlan(...)`:
   - Usar `getBoolean("activo")`.
5. Eliminar las conversiones de texto `"S"/"N"` y `charBooleano(...)` si quedan sin uso.

**Ajustes de consulta y flujo:**

6. `buscarPorEmpresa(...)`:
   - Debe devolver la suscripción vigente, no solo la última por fecha.
   - Filtrar estado activo y rango:
     - `LOWER(e.nombre_estado) = 'activa'`
     - `CURRENT_DATE >= s.fecha_inicio`
     - `CURRENT_DATE < s.fecha_fin`
   - Si no existe una vigente, devolver `null` y dejar que el controller muestre el estado vacío.
7. `registrarPago(...)`:
   - Mantener el `INSERT` en `pago_suscripcion`.
   - En la misma transacción, actualizar:
     - `empresa.estado_empresa = 2`
     - `empresa.fecha_ultimo_pago`
     - `empresa.hora_ultimo_pago`
   - No crear métodos nuevos; ajustar el método existente.
8. `actualizarSuscripcion(...)`:
   - Evitar reescribir períodos pasados. Si no se usa para el período vigente, dejar claro su uso o no utilizarlo desde los controllers actuales.
9. `listarPlanes()`, `listarEstados()` y `listarMetodosPago()`:
   - Mantenerlos; los tipos ya son correctos.
   - No es obligatorio filtrar planes activos para la compatibilidad, pero puede evaluarse si se muestran al usuario.

**Motivo:** las columnas booleanas ya no son `CHAR`; los `setString` actuales fallarán al insertar o actualizar suscripciones con datos reales.

---

### 4.8 `dao/LoginJdbcDAO.java`

**Ajuste obligatorio:**

1. Agregar `u.activo` al `SELECT`.
2. Rechazar el login si `u.activo` es `false`.
3. Mantener el resto de la consulta y el objeto `SesionUsuario`.
4. No es necesario incorporar `rol` para el flujo actual, porque ninguna clase existente lo usa; si se incorpora, habría que tocar también `SesionUsuario`.

**Motivo:** la DB tiene usuarios inactivos y el login actual no los distingue.

---

### 4.9 `dao/SignUpJdbcDAO.java`

**Ajuste obligatorio:**

1. En `RegistrarEmpresaUsuario(...)`, insertar el primer usuario con `rol = 'admin'`.
2. Mantener la transacción actual.
3. No modificar el modelo `UsuarioSignUp` para este ajuste; el rol puede fijarse en el `INSERT`.

**Motivo:** la guía indica que el creador de la empresa debe quedar como administrador; hoy la DB le asigna el default `operador`.

---

### 4.10 `controller/LoginController.java`

**Regla vigente:**

1. Las empresas con `id_estado = 1`, `2` o `3` pueden ingresar al sistema.
2. El login no debe bloquear por estado de empresa.
3. Mantener el manejo actual de credenciales incorrectas y errores de conexión.
4. `SesionUsuario.tieneAccesoAlSistema()` debe permitir los estados 1, 2 y 3.

**Motivo:** el ingreso depende de las credenciales y del usuario activo, no del estado de la empresa.

---

## 5. Archivos que no requieren cambios para esta compatibilidad

| Archivo | Motivo |
|---|---|
| `model/mainmodels/Suscripcion.java` | Los tipos `BigDecimal`, `LocalDate`, `OffsetDateTime` y `boolean` coinciden con la DB. |
| `model/mainmodels/PlanSuscripcion.java` | `precio`, `moneda`, `duracionDias` y `activo` coinciden. |
| `model/mainmodels/EstadoSuscripcion.java` | `idEstado`, `nombreEstado` y `descripcion` coinciden. |
| `model/mainmodels/PagoSuscripcion.java` | Monto, fecha, hora y método coinciden. |
| `model/mainmodels/MetodoPago.java` | Id, nombre y descripción coinciden. |
| `model/login/SesionUsuario.java` | Las constantes 1, 2 y 3 coinciden con `estado_empresa`. |
| `config/ConexionBD.java` | Solo gestiona la conexión. |
| `security/PasswordHasher.java` | No depende del esquema. |
| `controller/AuthController.java` y `controller/Navegacion.java` | No consultan la DB directamente. |
| `controller/MainStageController.java` | No requiere cambios; el login permite los estados 1, 2 y 3. |
| `resources/view/cliente-view.fxml` | No cambia la estructura; los campos necesarios ya están en el controller. |
| `resources/view/vehiculo-view.fxml` | Ya tiene columnas Color y Estado en Taller. |
| `controller/SuscripcionController.java` | Usa `buscarPorEmpresa`; con el ajuste del DAO mostrará la suscripción vigente. No tiene incompatibilidad de tipos. Las tarjetas de planes estáticas quedan fuera de alcance. |
| `resources/view/Suscripcion.fxml` | La maqueta de planes puede quedar estática; no es necesaria para la compatibilidad de tipos. |

---

## 6. Orden de ejecución propuesto

### Fase 1 — Modelos

1. `Cliente`: agregar `activo` y endurecer `validar()` para teléfono y correo.
2. `Automovil`: agregar `color`, `estadoTaller` y `activo`.

### Fase 2 — DAOs y consultas

3. `ClienteJdbcDAO`: filtro `activo`, mapeo de estado y alta con teléfono/correo obligatorios.
4. `VehiculoJdbcDAO`: columnas nuevas, filtros activos, mapeo y baja lógica.
5. `SuscripcionJdbcDAO`: booleanos, suscripción vigente y transacción del pago.
6. `LoginJdbcDAO`: validación de `usuario.activo`.
7. `SignUpJdbcDAO`: rol `admin` para el primer usuario.

### Fase 3 — Controllers

8. `ClienteController`: estado real y formulario con campos obligatorios.
9. `VehiculoController`: color, estado y estadísticas.
10. `LoginController`: no bloquear empresas en estados 1, 2 o 3; mantener validación de credenciales.

### Fase 4 — Verificación

11. Compilar todo el proyecto.
12. Probar login con usuarios y empresas actuales.
13. Probar listado de clientes con los dos clientes existentes.
14. Probar la vista de vehículos vacía.
15. Probar la vista de suscripción vacía.
16. Verificar que no se ejecutó ningún cambio en la DB.

---

## 7. Prerrequisitos de datos (no forman parte de la implementación)

Sin modificar la base en esta fase, hay que considerar:

- `marca` y `modelo` están vacíos: no se podrá crear un vehículo real.
- `plan_suscripcion`, `estado_suscripcion` y `metodo_de_pago` están vacíos: no habrá planes ni pagos que mostrar.
- `vehiculo`, `suscripcion` y `pago_suscripcion` están vacíos: las vistas se verán vacías.
- Los 8 usuarios actuales son `operador`; no hay administradores.
- Hay empresas en estado `1` y `2`; los estados `1`, `2` y `3` pueden ingresar al sistema.

Estos puntos explican el estado vacío de la aplicación y no requieren cambios de código dentro de este plan.

---

## 8. Fuera de alcance

No se incluye en este plan:

- Crear nuevas clases, DAOs o controllers.
- Implementar Agenda, Servicios, Personal, Finanzas o Historial.
- Crear formularios nuevos para vehículos o suscripciones.
- Poblar catálogos o datos de prueba.
- Implementar auditoría en `evento_historial`, porque no existe una clase existente para ello.
- Mostrar un historial multiperíodo de suscripciones, porque no existe un método existente que lo consulte.

---

## 9. Criterios de aceptación

El plan se considerará implementado correctamente cuando:

- El proyecto compile sin errores.
- El login rechace usuarios inactivos, pero permita empresas en estados 1, 2 y 3.
- El listado de clientes solo muestre activos y el alta exija teléfono y correo.
- Los vehículos lean y escriban color, estado de taller y activo, y la baja sea lógica.
- Las estadísticas de vehículos usen `estado_taller`.
- Las suscripciones usen booleanos reales y la consulta devuelva la suscripción vigente.
- El registro cree al primer usuario como `admin`.
- No se haya ejecutado ningún `INSERT`, `UPDATE` ni `DELETE` durante la verificación.

---

## 10. Aprobación

Este documento es solo el plan. **No se ha modificado ningún archivo Java ni la base de datos.**  
La implementación debe comenzar únicamente después de la aprobación de este archivo.
