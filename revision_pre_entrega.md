# Revisión pre-entrega — Sistema de Agenda y Clientes Mecánico

| Campo | Valor |
|---|---|
| **Fecha** | 2026-12-13 |
| **Proyecto** | `Sistema_Agenda_y_Clientes_Mecanica` (JavaFX + PostgreSQL) |
| **Alcance** | 70 archivos Java, 14 FXML, 13 CSS, `pom.xml`, documentación de `BaseDeDatos/`, esquema real y datos de la BD |
| **Modo** | **Solo lectura**: no se modificó código, configuración ni base de datos; no se ejecutó la aplicación; en PostgreSQL solo se usaron `SELECT` y consultas de catálogo |
| **BD analizada** | PostgreSQL 17.12, base `sistema_agenda_y_clientes_mecanico` (host remoto), 34 tablas (30 de negocio + 4 `backup_*`), 216 columnas, 83 constraints, 60 índices, 2 triggers, 2 funciones |
| **Árbol de trabajo** | 45 cambios sin commitear (21 modificados + 24 nuevos) — se analizó el contenido real del disco, no `HEAD` |
| **Artefacto generado** | Únicamente este informe. **No se creó, corrigió ni eliminó nada más** |

> **Nota de confidencialidad:** este documento **no** reproduce contraseñas, hashes ni la cadena de conexión completa. Donde se mencionan credenciales se indica **ubicación y tipo de riesgo**, nunca el valor.

---

## Índice

1. [Veredicto rápido](#1-veredicto-rápido)
2. [Contexto y arquitectura observada](#2-contexto-y-arquitectura-observada)
3. [¿Se cumple la separación de responsabilidades MVC?](#3-se-cumple-la-separación-de-responsabilidades-mvc)
4. [¿Los controladores funcionan correctamente?](#4-los-controladores-funcionan-correctamente)
5. [¿Los datos importantes se guardan, consultan, editan y eliminan correctamente?](#5-los-datos-importantes-se-guardan-consultan-editan-y-eliminan-correctamente)
6. [¿La conexión JDBC/JdbcDAO está bien configurada?](#6-la-conexión-jdbcjdbcdao-está-bien-configurada)
7. [¿Las clases del modelo son consistentes con la BD y con el sistema?](#7-las-clases-del-modelo-son-consistentes-con-la-bd-y-con-el-sistema)
8. [¿La capa de seguridad está bien configurada?](#8-la-capa-de-seguridad-está-bien-configurada)
9. [¿Las vistas funcionan correctamente?](#9-las-vistas-funcionan-correctamente)
10. [Hallazgos priorizados (P0/P1/P2)](#10-hallazgos-priorizados-p0p1p2)
11. [Fortalezas reales del proyecto](#11-fortalezas-reales-del-proyecto)
12. [Checklist sugerido pre-entrega](#12-checklist-sugerido-pre-entrega)
13. [Limitaciones del análisis](#13-limitaciones-del-análisis)
14. [Conclusión final](#14-conclusión-final)
- [Anexo A — Evidencia de base de datos](#anexo-a--evidencia-de-base-de-datos)
- [Anexo B — Inventario por capa](#anexo-b--inventario-por-capa)

---

## 1. Veredicto rápido

| # | Pregunta | Veredicto | Severidad del hallazgo principal |
|---|---|---|---|
| 1 | ¿Se cumple la separación de responsabilidades del modelo MVC? | **Sí en la estructura; no en el reparto fino** | Media |
| 2 | ¿Los controladores funcionan correctamente? | **Compilan y están cableados; varios módulos son parciales o maqueta** | Alta |
| 3 | ¿Los datos importantes se consultan/guardan/editan/eliminan correctamente? | **Lecturas sí (verificadas), CRUD incompleto y con borrados físicos peligrosos** | **Crítica** |
| 4 | ¿La capa de conexión JdbcDAO está bien configurada? | **Funciona, pero sin pool, sin timeouts, sin TLS y con usuario superusuario** | **Crítica** |
| 5 | ¿Las clases del modelo son consistentes con la BD y lo que necesita el sistema? | **Parcialmente**: tipos correctos, faltan 8 tablas y sobran campos | Alta |
| 6 | ¿La capa de seguridad está bien configurada? | **No**: credenciales, superusuario, sin TLS, sin roles, sin RLS, password en texto plano | **Crítica** |
| 7 | ¿Las vistas funcionan correctamente? | **Cargan, pero hay datos falsos, botones muertos y bugs de UX** | Alta |

**Conclusión express:** el proyecto **compila limpio y la arquitectura MVC está bien encaminada**, con DAOs parametrizados, transacciones y refresco desde BD. Sin embargo, **no está listo para entrega/uso real** por tres bloques: (a) **seguridad y configuración de BD** (superusuario, sin TLS, credencial versionada, password en texto plano), (b) **integridad de datos** (borrado físico de pagos/gastos, datos de suscripción incoherentes, tablas de detalle sin usar), y (c) **funcionalidad incompleta/maqueta** (Admin sin acciones, Clientes/Vehículos sin editar ni eliminar, dashboard y planes ficticios).

---

## 2. Contexto y arquitectura observada

- **Entrada real:** `org.example.AuthMain` (definida en `pom.xml`). `Main`, `SignUpMain` y `MainStageMain` son lanzadores de desarrollo.
- **Capas:** `model/` (POJO/DTO), `dao/*JdbcDAO` (SQL), `controller/*` (JavaFX), `config/ConexionBD` (conexión), `security/PasswordHasher` (BCrypt).
- **Controladores:** 14 controladores de vista + `Navegacion` (utilidad de navegación). Las 10 entradas del menú del panel cargan una vista existente y están cableadas.
- **DAOs:** 16 clases `*JdbcDAO` con ~99 métodos públicos y 118 constantes `SQL_*`.
- **Modelos:** 33 clases (27 en `mainmodels/`, 4 en `login/`, 2 en `signup/`).
- **Vistas:** 14 FXML y 13 hojas CSS. 297 `fx:id`.
- **BD:** 30 tablas de negocio + 4 `backup_20261211_*`; catálogos reales (`estado`, `motivo`, `metodo_de_pago`, `plan_suscripcion`, `estado_empresa`, `estado_suscripcion`, `tipo_marca`, `categoria_gasto`, `accion`, `turno`), tablas operativas y `evento_historial`.

### Verificaciones ejecutadas (todas en solo lectura)

| Verificación | Resultado |
|---|---|
| Compilación completa con JDK 27 + JavaFX 23.0.2 + pgJDBC 42.7.5 + BCrypt 0.10.2 (`javac -Xlint:all`, salida a `/tmp`) | **0 errores, 0 warnings** |
| Parseo XML de los 14 FXML | **14/14 válidos**, 0 ids duplicados, 0 recursos faltantes |
| Cruce `fx:controller` ↔ clase, `onAction` ↔ método, `fx:id` ↔ campo `@FXML` | 14/14 controllers existen; 0 handlers rotos; ~12 `fx:id` de layout sin campo (inocuos) |
| Probes de lectura de los DAO contra la BD viva (35 métodos de consulta con datos reales) | **35/35 OK** |
| SQL estático (118 constantes) contra `information_schema`/`pg_constraint`/`pg_indexes` | 0 tablas/columnas inexistentes; nº de `?` = nº de columnas en todos los `INSERT` |
| SQL/JDBC fuera de `dao/` y `config/` | **0** |
| JavaFX dentro de `dao/`, `model/`, `config/`, `security/` | **0** |
| `style="..."`, `<style>`, `<fx:script>` en FXML | **0** |
| DDL (`CREATE/ALTER/DROP/TRUNCATE/GRANT`) en Java | **0** |
| Ejecución de la aplicación | **No ejecutada** (login/panel escriben en BD) |
| DML/DDL en la BD | **No ejecutado** (solo `SELECT`/catálogo) |

---

## 3. ¿Se cumple la separación de responsabilidades MVC?

### Respuesta corta

**Sí en lo estructural, no en el reparto de responsabilidades.** La regla “solo los DAO acceden a la BD” se cumple al 100 %, pero los controladores hacen lógica de negocio pesada y las vistas/modelos asumen responsabilidades que no les corresponden.

### Lo que sí se cumple

| Regla | Evidencia |
|---|---|
| Solo los DAO ejecutan SQL y abren conexiones | 0 imports `java.sql`, 0 `ConexionBD`, 0 SQL en `controller/`, `model/`, `security/` ni FXML. Todo el SQL vive en `dao/*JdbcDAO` y la conexión en `config/ConexionBD`. |
| Ningún DAO/modelo usa JavaFX | 0 imports `javafx.*` en `dao/`, `model/`, `config/`, `security/`. |
| Un controller por vista y `fx:controller` correcto | 14/14 controllers coinciden con su FXML y con el nombre de la vista. |
| Modelos sin SQL/conexiones | Verificado por grep y por compilación. |
| FXML como esqueleto (vanilla) | 0 estilos inline, 0 bloques `<style>`, 0 `<fx:script>`, 0 lógica inline. |
| La empresa sale de la sesión, no de la UI | Todos los `idEmpresa` de los controllers provienen de `GestorSesion.obtenerSesion().getIdEmpresa()`. |
| DAO con `PreparedStatement` y try-with-resources | 100 % de las conexiones/statements en try-with-resources; 0 concatenación de valores. |

### Violaciones y desviaciones

| # | Desviación | Evidencia | Impacto |
|---|---|---|---|
| MVC-1 | **Lógica de negocio en controllers**: KPIs, variaciones, gráficos, cálculo de dinero, solapes de citas, reglas de especialidad, formateos. | `FinanzasController.java` (~1.354 líneas), `AgendaController.java` (1.423), `ServiciosController.java` (1.661), `PersonalInternoController.java` (1.280) | Controllers difíciles de mantener/probar; §3.1 pide “solo orquesta”. |
| MVC-2 | **Modelos con lógica y campos de vista**: `validar()`, cálculos y campos de JOIN/UI dentro de entidades. | `Suscripcion.java`, `Agenda.java`, `Automovil.java`, `Cliente.java`, `EventoHistorial.java` | Mezcla persistencia + proyección de pantalla; los POJO dejan de ser POJO. |
| MVC-3 | **DAO escribe catálogos** globales (plan, estado_suscripcion, metodo_de_pago, accion). | `SuscripcionJdbcDAO.java:830-898`, `AuditoriaJdbcDAO.java:149-173` | La BD deja de ser la dueña de los catálogos (§2.1); escritura no administrativa de datos maestros. |
| MVC-4 | **La vista escribe al abrirse**: cargar Suscripción ejecuta dos `UPDATE` de sincronización. | `SuscripcionController.java:163-172` → `SuscripcionJdbcDAO.sincronizarEstadoEmpresa` | Una acción de lectura muta estado de la empresa sin confirmación. |
| MVC-5 | **IO de archivos en el controller** (export CSV). | `HistorialSucesosController.java:493-545` | Responsabilidad que no corresponde al controller. |
| MVC-6 | **Estado global estático de sesión en `model/`** consumido por DAOs y controllers. | `model/login/GestorSesion.java` (14 archivos lo usan) | Acopla la capa de datos a una variable global; DAOs no testeables sin UI. |
| MVC-7 | **Catálogos hardcodeados en controllers/modelos/DAO** pese a existir catálogos en BD. | `ServiciosController.java:91-104`, `PersonalInternoController.java:59-70`, `AgendaController.java:78-80`, `SesionUsuario.java:9-11`, `SuscripcionJdbcDAO.java:91-94` | Viola §2.1 (“no hardcodear IDs ni nombres”). |
| MVC-8 | **Sin capa de autorización**: el rol no llega a la sesión y no se aplica en el flujo. | `LoginJdbcDAO.java:36-42`, `SesionUsuario.java:13-21`, `MainStageController.java:94` | No es MVC strictamente, pero rompe el modelo de responsabilidades: el menú Admin se muestra a todos. |

**Conclusión MVC:** la separación **física** de capas es correcta y consistente (no hay SQL fuera de los DAO, no hay JavaFX fuera de las vistas/controllers). La separación **de responsabilidades** es mejorable: controllers demasiado grandes con lógica de negocio, modelos sobrecargados y catálogos escritos desde la app.

---

## 4. ¿Los controladores funcionan correctamente?

### Respuesta corta

**Compilan, están cableados y varios flujos funcionan de punta a punta**, pero **no todos los módulos están completos**: Admin es solo lectura con acciones “pendiente”, Clientes y Vehículos no permiten editar/eliminar desde la UI, Suscripción y Vista General muestran datos ficticios, y hay bugs funcionales concretos (Cancelar del registro cierra la app, pagos duplicados, órdenes bloqueadas por especialidad).

### Inventario y estado por controller

| Controller | Vista | Estado real | Problemas principales |
|---|---|---|---|
| `AdminController` | `admin-view.fxml` | **Parcial (solo lectura)** | Alta/editar/resetear/baja muestran “Acción pendiente”; `AdminJdbcDAO` ya tiene el CRUD completo sin usar; sin control de rol; sin selección de fila. |
| `AgendaController` | `agenda-view.fxml` | **Funcional/parcial** | Alta, reprogramación, cambio de estado y cancelación con refresco; **sin baja**; muta la cita en memoria antes de escribir; solape validado solo en el controller; horas/estados hardcodeados. |
| `AuthController` | `auth-stage.fxml` | **Funcional** | Carga login/registro y animación; silencia `IOException` sin avisar si falla un FXML. |
| `ClienteController` | `cliente-view.fxml` | **Parcial** | Alta conjunta cliente+vehículo, listado, filtro y detalle OK; editar/eliminar/exportar/historial pendientes; “última visita” y “fecha de registro” siempre “—”. |
| `FinanzasController` | `finanzas-view.fxml` | **Funcional/parcial** | CRUD de pagos/gastos completo con refresco; **borra físicamente** pagos y gastos; KPIs/gráficos/cálculos en el controller; permite pagos duplicados para la misma orden. |
| `HistorialSucesosController` | `historial_sucesos_view.fxml` | **Funcional (lectura)** | Filtros y export CSV reales; sin paginación/límite; export hace IO en el controller; doble carga al inicializar. |
| `LoginController` | `ui-login.fxml` | **Funcional** | No valida campos vacíos; usa `setStyle("-fx-text-fill: red;")` inline; no aplica estado de suscripción ni rol. |
| `MainStageController` | `main-stage.fxml` | **Funcional (navegación)** | Carga las 10 vistas; **no carga vista inicial** (panel vacío al entrar); Admin visible para todos; sin barra/refresco de suscripción. |
| `Navegacion` | — | **Funcional** | Tamaños de stage hardcodeados (permitido); no comprueba `null` del recurso antes de cargar. |
| `PersonalInternoController` | `personal_interno-view.fxml` | **Funcional/parcial** | Alta/edición/turno/historial con refresco; **sin baja** (solo checkbox “Activo” al editar); turnos globales entre empresas; cargos/estados hardcodeados. |
| `ServiciosController` | `servicios-view.fxml` | **Funcional/parcial** | Servicios CRUD lógico completo; órdenes de trabajo solo alta (sin editar/eliminar/avanzar estado); categoría de servicio no obligatoria; técnicos filtrados por especialidad exacta (puede dejar el combo vacío); “Administrar categorías” pendiente. |
| `SignUpController` | `ui-signup.fxml` | **Funcional** | Alta de empresa+usuario; **“Cancelar” cierra la ventana/aplicación** en el flujo embebido; no valida usuario duplicado; toggle de contraseña manipula controles. |
| `SuscripcionController` | `Suscripcion.fxml` | **Parcial/placeholder** | Pago ficticio y facturas funcionan; actualizar plan / cambiar método / descargar facturas pendientes; tarjetas de planes estáticas y ficticias; estado “Pagado” y “Descargar PDF” hardcodeados. |
| `VehiculoController` | `vehiculo-view.fxml` | **Parcial** | Alta, listado, filtros, estadísticas y ficha básica; editar/eliminar/historial/imprimir/orden/diagnóstico pendientes; ficha con VIN/motor/chasis/seguro inexistentes en BD; paginación muerta. |
| `VistaGeneralController` | `vista_general-view.fxml` | **Placeholder** | KPIs fijos 142/28/12/$15.420 y tres citas inventadas visibles como reales; tabla y gráfico vacíos; notificaciones pendientes. |

### Fallos funcionales concretos (verificados en código)

1. **“Cancelar” en el registro cierra la aplicación.** `SignUpController.cancelar()` hace `stage.close()` sobre la ventana de la escena; como `ui-signup.fxml` se embebe en `auth-stage`, cierra la ventana principal (`SignUpController.java:127-130`, `AuthController.java:95-104`).
2. **Pagos duplicados por orden.** El diálogo de pago ofrece todas las órdenes de la empresa, incluidas las ya pagadas, y el DAO no valida unicidad por orden (`FinanzasController.java:636-652`, `FinanzasJdbcDAO.java:164-207`). En BD, los pagos `id_pago=2` y `4` apuntan a la misma orden `8`.
3. **Órdenes bloqueadas si la especialidad del técnico no coincide.** El filtro compara etiquetas de texto libre (`ServiciosController.java:1368-1394`); el único empleado tiene “Mantenimiento” y el servicio “electricidad” ⇒ combo vacío e imposibilidad de guardar la orden.
4. **Servicios sin categoría se aceptan y persisten.** La validación no exige `tipo_mantenimiento` (`ServiciosController.java:1609-1637`); en BD el servicio `id_servicio=5` tiene `tipo_mantenimiento = NULL`.
5. **El panel principal arranca vacío.** `MainStageController.initialize()` solo cablea botones; `spContenido` queda sin vista hasta que el usuario pulsa algo (`main-stage.fxml:99`).
6. **Abrir Suscripción escribe en BD** y puede degradar la empresa a `impago` sin que el usuario haga nada (`SuscripcionController.java:142,163-172`; `SuscripcionJdbcDAO.java:186-281`).
7. **Toda la BD se consulta en el hilo JavaFX.** No hay `Task`, `Service`, `CompletableFuture` ni hilos; las conexiones son nuevas por operación y sin pool (`ConexionBD.java:37-39`). Con el host remoto, la UI se congela en cada carga.
8. **Login sin validación de campos vacíos** y con estilo inline (`LoginController.java:46-53,58,67`).
9. **Sin control por rol**: el login no lee `usuario.rol`; Admin se muestra a todos (`LoginJdbcDAO.java:36-42`, `MainStageController.java:94`).

### Lo que sí funciona de verdad

Login/SignUp (con la salvedad del Cancelar), sesión y navegación, catálogo de Servicios (C/R/U/D lógico con refresco), Agenda (alta/reprogramar/estado/cancelar), Finanzas (CRUD de pagos/gastos y KPIs), Personal (alta/edición/turno/historial), Historial (consulta/filtros/export) y Vehículos (alta/listado/estadísticas/ficha básica). Los flujos que escriben **recargan desde BD** después de guardar (regla §5), salvo mutaciones puntuales en memoria de Agenda y Personal.

---

## 5. ¿Los datos importantes se guardan, consultan, editan y eliminan correctamente?

### Respuesta corta

**Consultar: sí (verificado contra la BD viva). Guardar: sí en los flujos existentes, con validación estática del SQL. Editar: incompleto (Clientes/Vehículos/OT/Admin). Eliminar: parcialmente incorrecto (borrado físico de pagos/gastos y de catálogos con historial).** Además hay datos importantes que **no se están guardando en absoluto** (detalle de servicios/repuestos, historiales de OT y pagos, color de vehículo).

### 5.1 Consultas: verificadas en ejecución

Se ejecutaron **35 métodos de lectura** de los 16 DAO contra la BD real (empresa 8), todos con resultado correcto: clientes, vehículos, agenda, servicios, órdenes, empleados, pagos, gastos, categorías, métodos de pago, historial, usuarios, suscripciones, planes, estados, marcas, modelos, tipos de marca y turnos. **0 fallos de SQL y 0 columnas inexistentes.**

### 5.2 Matriz CRUD por tabla

C = crear, R = leer, U = actualizar, D = borrar (L = lógico, F = físico).

| Tabla | C | R | U | D | DAO(s) | Observación |
|---|---|---|---|---|---|---|
| `empresa` | SignUp | Login/Signup/Suscripción | Suscripción | — | 3 DAO | Sin entidad/DAO propio; estado y último pago se tocan desde suscripción. |
| `usuario` | SignUp/Admin | Login/Admin/Historial | Admin (muerto) | Admin lógico (muerto) | Login/SignUp/Admin | CRUD completo en DAO, **sin UI**; sin control de rol. |
| `cliente` | ✓ | ✓ | **✗** | **✗** | Cliente | No existe `actualizar`/`eliminar`; botones placeholder. |
| `vehiculo` | ✓ | ✓ | DAO sí / UI no | DAO lógico / UI no | Vehículo/Cliente | `actualizar`, `eliminar`, `buscarPorId` sin usar y **sin filtro de empresa**. |
| `agenda` | ✓ | ✓ | ✓ | Físico (muerto) | Agenda | Sin baja en UI; si se usara, borra físicamente. |
| `orden_trabajo` | ✓ | ✓ | DAO sí / UI no | Físico (muerto) | Servicios | Solo alta en UI; sin historial de estados. |
| `servicio` | ✓ | ✓ | ✓ | Lógico | Servicios | Correcto; no exige categoría. |
| `empleado` | ✓ | ✓ | ✓ | Lógico (muerto) | Empleado | Sin baja en UI; turnos globales. |
| `turno` | ✓ | ✓ | Muerto | Físico (muerto) | Turno | Catálogo **global** alterable por cualquier empresa. |
| `pago` | ✓ | ✓ | ✓ | **FÍSICO VIVO** | Finanzas | **Crítico**: la UI permite borrar facturas/pagos. |
| `gasto` | ✓ | ✓ | ✓ | **FÍSICO VIVO** | Finanzas | Borrado físico de gasto desde la UI. |
| `pago_suscripcion` | ✓ | ✓ | — | — | Suscripción | Solo alta y lectura; sin anulación. |
| `suscripcion` | ✓ | ✓ | ✓ (sin empresa) | — | Suscripción | `actualizarEstado`/`actualizarSuscripcion` sin filtro de tenant. |
| `evento_historial` | ✓ | ✓ | — | — | Auditoría/Historial | Solo login auditado en la práctica (4 eventos). |
| `estado`, `motivo`, `marca`, `modelo`, `tipo_marca`, `metodo_de_pago`, `categoria_gasto`, `plan_suscripcion`, `estado_suscripcion`, `estado_empresa` | auto-inserciones | ✓ | Upsert (catálogos) | — | varios | Catálogos leídos, pero algunos **escritos desde la app**. |
| `repuestos` | **✗** | **✗** | **✗** | **✗** | — | Tabla vacía; sin DAO ni UI. |
| `servicios_orden` | **✗** | **✗** | **✗** | **✗** | — | Tabla vacía; el detalle de la orden no se guarda. |
| `historial_orden_trabajo` | **✗** | **✗** | **✗** | **✗** | — | Sin trazabilidad de cambios de estado de OT. |
| `historial_pagos` | **✗** | **✗** | **✗** | **✗** | — | Sin historial de pagos; por eso el borrado físico no encuentra FK que lo frene. |
| `estado_orden` | **✗** | **✗** | **✗** | **✗** | — | Tabla vacía y con diseño que no permite usarla como catálogo. |
| `backup_20261211_*` | — | — | — | — | — | 4 tablas temporales de migración que siguen en el esquema. |

### 5.3 Problemas críticos de persistencia

**A. Borrado físico de pagos y gastos desde la UI (Crítico).**
`FinanzasController` ofrece “Eliminar” en el menú contextual y ejecuta `FinanzasJdbcDAO.eliminarPago(...)` / `eliminarGasto(...)`, que hacen `DELETE` (`FinanzasJdbcDAO.java:92,130,348,524`). La FK de `historial_pagos` no protege porque **ningún DAO escribe en esa tabla** (0 filas). Resultado: se destruyen facturas/pagos sin rollback ni traza; el evento de auditoría queda apuntando a un id inexistente. Viola la regla de no borrar físicamente registros con historial o pagos.

**B. Datos que no se guardan aunque la BD los tiene.**
- `servicios_orden` y `repuestos`: sin DAO; la orden guarda un único `id_servicio` y no permite detallar líneas ni repuestos.
- `historial_orden_trabajo` y `historial_pagos`: sin DAO; los cambios de estado/pago no dejan historial propio.
- `vehiculo.color`: columna existente, pero no está en `Automovil`, ni en el `INSERT/UPDATE/SELECT` de `VehiculoJdbcDAO`, ni en la vista.
- `cliente`/`empresa`/`vehiculo` no tienen fecha de creación; la UI muestra “—”.
- `usuario` no guarda último acceso ni permisos; `evento_historial` no guarda nivel, IP ni User-Agent.
- `suscripcion.renovacion_automatica` se guarda pero no se usa; `plan_suscripcion.activo` no se filtra.

**C. Borrados físicos en otras tablas (latentes).**
`AgendaJdbcDAO.eliminarCita`, `ServiciosJdbcDAO.eliminarOrdenTrabajo`, `TurnoJdbcDAO.eliminarTurno` usan `DELETE`; hoy están sin caller, pero son API pública y las tablas no tienen `activo` para baja lógica.

**D. Escrituras de catálogos desde la aplicación (viola §2.1).**
`SuscripcionJdbcDAO.pagarSuscripcionPrueba` crea/actualiza con `INSERT ... ON CONFLICT DO UPDATE` el plan de prueba (pisa descripción/precio/duración), los estados de suscripción y el método “Pago Ficticio”; `AuditoriaJdbcDAO` crea acciones al vuelo. Si el catálogo cambia de ids/nombres, la lógica se rompe.

**E. Lógica de suscripción incoherente con la BD (Crítico funcional).**
La vigencia se calcula con `creado_en + 30 minutos` hardcodeados (`Suscripcion.java:11-12,68-86`; `SuscripcionJdbcDAO.java:72-85`), ignorando `suscripcion.fecha_fin` y `plan_suscripcion.duracion_dias` (que vale 1 día). En la BD hay suscripciones en estado `vencida` con `fecha_fin` futura. Además, **cada pago crea una fila nueva de `suscripcion`** en lugar de renovar/extender la existente: la empresa 8 acumula 5 suscripciones (tres con el mismo periodo).

**F. Datos operativos incoherentes (demo).**
Pagos anteriores a la orden; dos pagos para la misma orden (50.000 + 40.000 = 90.000 frente a `costo_estimado=50.000`); orden pagada por 300.000 con servicio de 50.000; patente `ASDASDSAD`; RUT sin DV/guion; teléfonos de 7 dígitos; 5 de 8 empresas en estado `activo` sin ninguna suscripción.

**G. Falta de unicidad que la app asume.**
No hay `UNIQUE` en `empresa.nombre_empresa` ni en `usuario(id_empresa, nombre_usuario)`, que son la clave real del login; no hay único en `pago(id_empresa, codigo_pago)` (el código se genera con `MAX+1`) ni por `id_orden_trabajo`; `accion.nombre_accion` tampoco es único. Hay correos duplicados en los datos actuales.

**H. Secuencias identity desfasadas (riesgo de PK duplicada).**
`estado.id_estado` tiene `last_value=3` con `max=5`, y `estado_empresa` `last_value=2` con `max=3`: un `INSERT` sin id explícito chocaría con la PK. Las tablas afectadas son catálogos (hoy no se insertan desde la app), pero es una bomba de tiempo si se siembran nuevos estados.

**I. Auditoría insuficiente.**
Solo hay 4 eventos en `evento_historial`, todos de login, pese a que el mismo día se crearon cliente, vehículo, dos órdenes, tres pagos, tres servicios, un gasto y un empleado. Las tablas de historial dedicadas están vacías.

### 5.4 Datos importantes que hoy **no** se consultan aunque la BD los tiene

- Los catálogos de planes/estados/métodos de suscripción existen, pero la UI no los usa (tarjetas de plan estáticas).
- El estado real de empresa/suscripción no se consulta al login ni al navegar; solo al abrir Suscripción (y esa consulta escribe).
- `vehiculo.color`, `suscripcion.fecha_fin`, `plan.duracion_dias`, `renovacion_automatica`, `plan.activo` no se usan.
- El dashboard General no consulta BD.

---

## 6. ¿La conexión JDBC/JdbcDAO está bien configurada?

### Respuesta corta

**Funciona y es correcta en lo básico, pero no está endurecida ni es segura para producción**: `DriverManager` sin pool, sin timeouts, sin TLS, conexión por operación, credenciales estáticas en el artefacto y un usuario de BD **superusuario**.

### Cómo está implementada

`config/ConexionBD` carga `db.properties` desde `resources` en un bloque estático y expone `DriverManager.getConnection(url,user,password)` (`ConexionBD.java:17-39`). El archivo está correctamente **ignorado por git** (`Sistema_Mecanico/.gitignore:40`, verificado con `git check-ignore`), pero se copia al classpath en el build (`target/classes/db.properties`).

### Cumplimiento del estándar del proyecto (§3.2)

| Regla | Cumplimiento | Evidencia |
|---|---|---|
| Todo el SQL en `*JdbcDAO` | **Sí** | 0 SQL/JDBC fuera de `dao/`+`config/` |
| `PreparedStatement` con `?` | **Sí** | 0 concatenación de valores; `Historial` usa `StringBuilder` solo con `?` |
| `try-with-resources` | **Sí** | 100 % de Connection/PreparedStatement/ResultSet |
| Transacciones `setAutoCommit(false)`/`commit`/`rollback` y restaurar autocommit | **Casi siempre** | `SignUpJdbcDAO` es la excepción: fija `setAutoCommit(false)` sin guardar/restaurar el original |
| `getGeneratedKeys` | **Sí** | Usado en todos los INSERT con identidad |
| Mapeo `SQLState` a mensajes de negocio | **Parcial** | 8 DAO lo hacen; **no** `Login`, `SignUp`, `Suscripcion`, `Historial`, catálogos ni `Marca/Modelo/TipoMarca` |
| `RuntimeException` técnico / `IllegalArgumentException` de negocio | **Parcial** | Correcto en la mayoría; `LoginJdbcDAO` y `SignUpJdbcDAO` usan `catch (Exception)` genérico |
| Sin DDL | **Sí** | 0 `CREATE/ALTER/DROP/TRUNCATE/GRANT` en Java |
| Código muerto/duplicado | **No cumple** | ~38 métodos públicos sin caller, `obtenerIdGenerado`×9, `rollback`×10, `restaurarAutoCommit`×8, `validarIdEmpresa`×8 |

### Problemas de configuración y uso

| # | Problema | Evidencia | Impacto |
|---|---|---|---|
| CON-1 | **Usuario de BD superusuario** `moises` (`rolsuper`, `rolcreatedb`, `rolreplication`, `rolbypassrls`) | `db.properties` + `pg_roles` | Cualquier fallo/inyección puede destruir/administrar toda la BD; incumple “rol de app solo DML”. |
| CON-2 | **Sin TLS**: `show ssl = off`, `listen_addresses = *`, URL sin `sslmode` | `pg_settings`, `db.properties` | Credenciales y PII de clientes viajan en claro por Internet; riesgo de MITM. |
| CON-3 | **Sin pool ni timeouts**: una conexión física por operación; sin `connectTimeout`/`socketTimeout` | `ConexionBD.java:37-39` | Latencia, UI congelada y esperas indefinidas si la BD no responde. |
| CON-4 | **`TimeZone.setDefault("America/Santiago")` global** en un bloque estático | `ConexionBD.java:19` | Efecto colateral en todo el proceso; desfases si se integran otras zonas. |
| CON-5 | **Fallo de arranque si falta `db.properties`**: `ExceptionInInitializerError` en el primer acceso | `ConexionBD.java:22-26` | Un clon limpio no arranca (reproducibilidad); no hay validación temprana ni mensaje amigable. |
| CON-6 | **Credenciales en el artefacto**: `db.properties` se copia a `target/classes` y viaja en el build | `target/classes/db.properties` | Cualquiera con el jar/classes puede extraerlas. |
| CON-7 | **Conexiones anidadas**: algunos métodos abren una `Connection` y dentro abren otra | `ClienteJdbcDAO.listarClientes`, `SuscripcionJdbcDAO.buscarUno` | Consumo doble de conexiones remotas y riesgo de bloqueo. |
| CON-8 | **Sin protección de concurrencia**: códigos de factura `MAX+1`, acciones de auditoría get-or-create, validaciones TOCTOU en signup | `FinanzasJdbcDAO.java:677-689`, `AuditoriaJdbcDAO.java:149-173`, `SignUpJdbcDAO.java:23-47` | Duplicados bajo concurrencia. |

**Conclusión JDBC:** la capa DAO es **funcional y ordenada** (parametrizada, transaccional, con recursos cerrados), y todas las lecturas se ejecutan correctamente. Pero la **configuración de conexión no es apta para producción**: falta pool/timeouts/TLS, la credencial se distribuye con el cliente y el usuario de BD tiene privilegios de superusuario.

---

## 7. ¿Las clases del modelo son consistentes con la BD y con el sistema?

### Respuesta corta

**Parcialmente.** Los tipos y nombres de columnas están bien alineados en la mayoría de entidades y no hay SQL ni JavaFX en `model/`, pero **faltan 8 tablas por modelar**, **sobran campos sin columna**, hay **catálogos hardcodeados** y la semántica de suscripción/estados contradice a la BD.

### Inventario

- 33 clases: 22 entidades mapean 1:1 con una tabla; 8 tablas **no tienen clase**; 11 clases **no son entidad** (dominios/DTO/sesión).
- Tipos base correctos: `BIGINT→long/Long`, `DATE→LocalDate`, `TIMESTAMPTZ→OffsetDateTime`, `NUMERIC→BigDecimal`, `BOOLEAN→boolean`, `TIME→LocalTime`.
- Sin dependencias de persistencia ni UI en `model/`.

### Tablas sin modelo

`empresa`, `accion`, `estado_empresa`, `estado_orden`, `historial_orden_trabajo`, `historial_pagos`, `repuestos`, `servicios_orden`.

### Clases sin tabla (correctas o no)

`EstadoOrden`, `EstadoTaller`, `PrioridadOrden`, `RolUsuario`, `NivelEvento`, `GestorSesion`, `UsuarioLogin`, `SesionUsuario`, `EstadoEmpresaSesion`, `EmpresaSignUp`, `UsuarioSignUp`. Varias son legítimas como DTO/dominio, pero **los estados/roles/prioridades no existen como catálogo en la BD** y se inventan en código.

### Problemas principales

| # | Problema | Evidencia | Impacto |
|---|---|---|---|
| MOD-1 | **`vehiculo.color` no está modelado ni persistido** | `Automovil.java`, `VehiculoJdbcDAO` (sin `color`), FXML sin columna | Columna huérfana; el plan de compatibilidad la exigía. |
| MOD-2 | **Campos fantasma sin columna**: `EventoHistorial.ipTerminal/userAgent/metadatos`, `Usuario.ultimoAcceso` | `EventoHistorial.java:33-36`, `Usuario.java:27` | Datos que la UI/modelo prometen y nunca existen. |
| MOD-3 | **Entidades sobrecargadas con campos de JOIN/UI**: nombres de marca/cliente/turno/categoría dentro del POJO | `Automovil`, `Agenda`, `OrdenTrabajo`, `Pago`, `Gasto`, `Usuario`, `Empleado` | Mezcla persistencia + proyección; dificulta testeo y consistencia. |
| MOD-4 | **Catálogos/estados hardcodeados**: `estado_empresa=1/2/3`, `estado_suscripcion=2/3`, plan/precio 9990, estados de OT, prioridades, roles, niveles, cargos | `SesionUsuario.java:9-11`, `SignUpJdbcDAO.java:16`, `SuscripcionJdbcDAO.java:91-94`, `EstadoOrden.java`, `PrioridadOrden.java`, `RolUsuario.java`, `NivelEvento.java` | Violación de §2.1; si la BD cambia ids/nombres, el sistema falla silenciosamente. |
| MOD-5 | **Semántica de suscripción inconsistente**: `fecha_fin`/`duracion_dias` ignorados; vigencia a 30 min desde `creado_en`; lógica de negocio en el POJO | `Suscripcion.java:11-12,68-86` | La UI y la BD dicen cosas distintas; planes futuros vencerían en 30 min. |
| MOD-6 | **Poco `equals/hashCode`**: solo `Cliente` y `Empleado` lo implementan, aunque hay modelos en `ComboBox`/`TableView` | 31 de 33 clases | Selecciones por valor frágiles tras refrescar listas. |
| MOD-7 | **Duplicación de identidad de usuario/tenant**: `Usuario`, `UsuarioLogin`, `UsuarioSignUp`, `SesionUsuario` repiten campos sin validación compartida; `Usuario.estadoEmpresa` es `String` y `SesionUsuario.estadoEmpresa` es `long` | `model/login/*`, `model/signup/*` | Contrato confuso y segunda fuente de tenant (`ClienteJdbcDAO` resuelve empresa por nombre). |
| MOD-8 | **Nulabilidad/tipos semánticos**: teléfono `INTEGER` (pierde formato/prefijo), `anio_fabricacion DATE`, `rut` nullable en BD pero obligatorio en el modelo, `pago.id_empresa` nullable, `pago.codigo_pago` primitivo con centinela 0 | `Cliente.java:11`, `vehiculo`/`pago` en BD | Pérdida de información y validaciones inconsistentes. |
| MOD-9 | **Modelos incompletos para lo que el sistema necesita**: sin `Empresa`, sin `Accion`, sin detalle de orden, sin historiales, sin DTO de reportes (se usan `record` privados en controllers) | `FinanzasController.java:1337-1350`, tablas vacías | El dominio no puede representar el detalle operativo. |

---

## 8. ¿La capa de seguridad está bien configurada?

### Respuesta corta

**No. El nivel de riesgo global es CRÍTICO.** La criptografía de contraseñas y el SQL parametrizado están bien, pero el **modelo de confianza está roto**: la app se conecta como superusuario de la BD, la conexión no usa TLS, hay una **contraseña de BD versionada en git** (presente también en `origin/main`), hay una **contraseña en texto plano** en la tabla `usuario`, **no existe autorización por rol ni aislamiento multiempresa en servidor** y no hay bloqueo de intentos ni caducidad de sesión.

### Hallazgos críticos

| # | Hallazgo | Evidencia | Impacto |
|---|---|---|---|
| SEC-1 | **La app usa un superusuario de PostgreSQL** (`moises`) y su contraseña está en `db.properties`, que se empaqueta en el classpath. | `db.properties` (no se reproduce), `pg_roles` (`rolsuper=true`), `target/classes/db.properties` | Quien tenga la app puede conectarse directo a la BD y leer/modificar/borrar **todas las empresas**, saltarse login y roles. |
| SEC-2 | **Conexión sin TLS**: `show ssl = off`, `listen_addresses = *`, URL sin `sslmode`. | `pg_settings`, `db.properties` | Credenciales y datos personales viajan en claro por Internet; MITM. |
| SEC-3 | **Credencial de BD versionada en git**: `.tmp-pg/q.js` (y `counts.js`, `ddl_tipo_marca.js`) contiene usuario/contraseña de un rol miembro de `rol_mecanico`, **propietario de la base y de las 34 tablas**; el archivo está rastreado y **presente en `origin/main`**. | `git ls-files .tmp-pg`, `git cat-file -e origin/main:.tmp-pg/q.js` | Cualquiera con el repo puede conectarse, hacer `SET ROLE` y leer/escribir/truncar/alterar todo. Riesgo de escalada si se crean triggers maliciosos. |
| SEC-4 | **Contraseña en texto plano** en `usuario`: 1 fila de 8 caracteres que no empieza por `$2` (id_usuario 1, “Admin”). | consulta de metadatos sobre `usuario.passwd` (sin revelar valor) | Credencial expuesta y cuenta que **no puede iniciar sesión** (verify exige `$2`); incumple BCrypt obligatorio. |
| SEC-5 | **Sin RBAC**: el login no lee `usuario.rol`; `SesionUsuario` no tiene rol; Admin/Finanzas visibles para todos; `AdminJdbcDAO` crea usuarios con rol libre y resetea contraseñas sin comprobar quién lo hace. | `LoginJdbcDAO.java:36-42`, `SesionUsuario.java:13-21`, `MainStageController.java:94`, `AdminJdbcDAO.java:79-377` | Account takeover interno cuando se habiliten los botones; hoy ya se listan usuarios/correos sin ser admin. |
| SEC-6 | **Sin aislamiento multiempresa en servidor**: 0 RLS, 0 políticas, un único usuario de BD compartido. El filtro por `id_empresa` solo existe en el código del cliente. | `pg_class.relrowsecurity=false`, `pg_policies` vacío | Un bug de DAO sin filtro (p. ej., vehículos) pasa de defecto a fuga real; no hay segunda barrera. |

### Hallazgos altos/medios

| # | Hallazgo | Evidencia | Impacto |
|---|---|---|---|
| SEC-7 | **Privilegios excesivos**: `rol_mecanico` es dueño de las tablas y tiene `SELECT/INSERT/UPDATE/DELETE/TRUNCATE/REFERENCES/TRIGGER` en las 34 tablas, `CREATE` en `public` y en la base. | `information_schema.role_table_grants`, `pg_class.relowner`, `pg_database.datdba` | Un compromiso permite DDL/TRUNCATE; AGENTS exige solo DML. |
| SEC-8 | **Pagos ficticios autoservicio**: cualquier usuario autenticado puede “pagar” y activar la empresa sin pasarela. | `SuscripcionJdbcDAO.pagarSuscripcionPrueba`, `SuscripcionController.java:248-266` | Fraude/bypass de suscripción si se publica así. |
| SEC-9 | **Login sin bloqueo/rate-limit; sesión sin caducidad ni inactividad**; `tieneAccesoAlSistema()` no se usa; no se revalida `activo`/rol/estado. | `GestorSesion.java:6`, `LoginJdbcDAO`, `SesionUsuario.java:55-58` | Fuerza bruta y cuentas desactivadas con acceso hasta cerrar la app. |
| SEC-10 | **Falta de UNIQUE en la clave de login** (`empresa.nombre_empresa`, `usuario(id_empresa,nombre_usuario)`) y carrera en el registro. | `pg_indexes`/`pg_constraint`, `SignUpJdbcDAO.java:23-47` | Login ambiguo y confusión de tenant con homónimos. |
| SEC-11 | **Secretos/configuración versionados**: `.idea/dataSources.xml`, `.idea/dataSources.local.xml` y `.idea/dataSources/data_sources_history.xml` están en git y exponen host interno, base y usuario `moises`; `.tmp-pg/` y `.tmp-dmod*/` suman ~11.300 archivos versionados. | `git ls-files`, `git grep` | Superficie de exposición y ruido de repo. |
| SEC-12 | **Documentación con PII**: `BaseDeDatos/DB_FISICA_MIGRADA.md` y `DB_FISICA_ANTES_MIGRACION.md` contienen nombres/correos/RUT de clientes de prueba. | grep de nombres/RUT en `BaseDeDatos/*.md` | Mala práctica de manejo de datos; no debe distribuirse así. |
| SEC-13 | **Auditoría débil**: catálogo `accion` se crea desde la app sin UNIQUE; solo 4 eventos (login); sin IP/User-Agent; un fallo de auditoría puede tumbar el login. | `AuditoriaJdbcDAO.java:149-173`, `evento_historial` | Trazabilidad insuficiente ante incidentes. |
| SEC-14 | **Gestión de errores**: 55 `printStackTrace()` en el código; algunos `catch` genéricos y trazas técnicas en consola. | grep | Fuga de detalles internos y falta de logging estructurado. |

### Lo que sí está bien en seguridad

- **BCrypt coste 12** en altas y reseteos (`PasswordHasher`), con limpieza de `char[]`; 7 de 8 hashes en BD tienen prefijo `$2a$` y longitud 60.
- **SQL 100 % parametrizado**; sin concatenación de valores, sin `Runtime.exec`, sin deserialización, sin `WebView`.
- **Mensaje de login genérico** (“Usuario o contraseña incorrectos”), sin enumeración directa por mensaje.
- **Logout limpia la sesión** y navega al auth.
- **Transacciones con commit/rollback** en altas multi-tabla; auditoría en la misma transacción.
- **`db.properties` correctamente ignorado por git** y nunca versionado (el problema es que se empaqueta y que el usuario es superusuario).

**Conclusión seguridad:** **no apta para entrega** en su estado actual. Los fundamentos criptográficos están bien, pero el modelo de confianza (cliente con credencial de superusuario, sin TLS, sin RBAC, sin RLS, secreto en git, password en texto plano) invalida cualquier control de acceso de la aplicación.

---

## 9. ¿Las vistas funcionan correctamente?

### Respuesta corta

**Cargan (no hay defecto estático que rompa el `FXMLLoader`) y cumplen las reglas de FXML vanilla y paleta en los módulos nuevos, pero no todas funcionan bien**: hay datos de maqueta visibles como reales, paginación y botones muertos, un bug que cierra la aplicación, desborde horizontal en Clientes, columnas que siempre muestran “—” y ausencia de control por rol.

### Verificación estática

- 14/14 FXML parsean; 14/14 `fx:controller` existen; 0 handlers rotos; 0 ids duplicados; 0 recursos faltantes; 14/14 vistas alcanzables desde el menú (0 huérfanas).
- 0 `style="..."`, 0 `<fx:script>`, 0 bloques `<style>`, 0 lógica inline.
- Las 10 hojas CSS de módulos nuevos usan **exactamente la paleta de 4 colores**; la deuda de color se concentra en `styles/login/` (16 tonos ajenos y `setStyle` en Java).
- Compilación completa OK (JDK 27).

> No se abrió la aplicación (login/panel/suscripción escriben en BD), por lo que **no hubo prueba visual ni de ejecución JavaFX real**. El dictamen de carga es estático + compilación.

### Estado por vista

| Vista | Estado | Observaciones |
|---|---|---|
| `auth-stage` / `ui-login` / `ui-signup` | **Funcional con deuda** | Login/registro operativos; `setStyle` inline en Login; **Cancelar cierra la app** en el flujo embebido; toggle de contraseña manipula controles. |
| `main-stage` | **Parcial** | Menú completo y cableado; **sin vista inicial cargada**; sin barra de suscripción; Admin visible para todos. |
| `vista_general-view` | **Esqueleto/maqueta** | KPIs fijos (142/28/12/$15.420) y citas “Admin - Juan Pérez” visibles como reales; tabla/gráfico vacíos; notificaciones pendientes. |
| `cliente-view` | **Parcial** | Alta/listado/filtro/detalle reales; editar/eliminar/exportar/historial pendientes; paginación decorativa; **scroll horizontal** por columnas que suman ~845 px en ~674 px útiles; “Última visita”/“Fecha registro” siempre “—”. |
| `vehiculo-view` | **Parcial** | Alta/listado/estadísticas/ficha básica; editar/eliminar/historial/imprimir/orden/diagnóstico pendientes; paginación y “Total registros” decorativos; ficha con VIN/motor/chasis/seguro inexistentes en BD; 2 `fx:id` sin campo (`bpVehiculos`, `tgCliente`). |
| `Suscripcion` | **Parcial/placeholder** | Estado/facturas reales; **tarjetas de planes $19.90/$49.90/$99.90 estáticas y ficticias** (BD solo tiene “Plan Prueba 30 minutos”); “Pagado” y “Descargar PDF” hardcodeados; botones de plan/método/descarga pendientes. |
| `admin-view` | **Parcial (solo lectura)** | Tabla de usuarios real; alta/editar/resetear/baja “pendiente”; sin selección de fila; sin rol. |
| `agenda-view` | **Funcional** | Calendario/listado reales; FXML contiene grilla/leyenda de maqueta que el controller reconstruye; leyenda “confirmado” sin color en CSS; sin baja. |
| `servicios-view` | **Funcional/parcial** | Catálogo de servicios y órdenes reales; muchas acciones de orden pendientes; categorías/estados hardcodeados; texto de placeholder obsoleto (“al conectar la vista con la base de datos”). |
| `personal_interno-view` | **Funcional** | Alta/edición/turno/historial reales; sin baja explícita; cargos/estados hardcodeados; detalle duplica contador. |
| `finanzas-view` | **Funcional** | Pagos/gastos/KPIs/gráficos reales; **borrado físico**; dos botones “Registrar” que abren el mismo diálogo; filtro de fecha solo se aplica con “Capturar filtros”. |
| `historial_sucesos_view` | **Funcional** | Consulta/filtros/export reales; sin paginación; doble carga al inicializar; IO en controller. |

### Problemas de UI/CSS relevantes

| # | Problema | Evidencia |
|---|---|---|
| UI-1 | Datos ficticios visibles como reales (dashboard y planes de suscripción). | `vista_general-view.fxml:61,83,105,127,168-194`; `Suscripcion.fxml:71-121` |
| UI-2 | Paginación decorativa sin `fx:id` ni `onAction`. | `cliente-view.fxml:66-76`; `vehiculo-view.fxml:258-264` |
| UI-3 | “Cancelar” del registro cierra la aplicación. | `SignUpController.java:127-130` |
| UI-4 | `setStyle("-fx-text-fill: red;")` en Login (CSS inline y fuera de paleta). | `LoginController.java:58,67` |
| UI-5 | Panel principal arranca sin vista ni resaltado de menú. | `MainStageController.java:73-97` |
| UI-6 | Tabla de Clientes desborda (scroll horizontal permanente). | `cliente-view.fxml:46-53`; `comun/vistas-formularios.css:144-146,216-223` |
| UI-7 | ~12 `fx:id` de layout sin campo `@FXML` (inocuos pero incumplen contrato inverso). | `bpClientes`, `bpVehiculos`, `bpSuscripcion`, `tpAdmin`, `logoBlock`, `detalleEmpleado`, `vbAgendaCard`, `hbAgendaBody`, `spLateralAgenda`, `vbDetalleCita`, `hbDetalleCuerpo`, `tgCliente` |
| UI-8 | Duplicación de CSS (99 bloques idénticos entre hojas) y ~24 clases CSS muertas; hojas de login fuera de paleta. | `styles/*` |
| UI-9 | Accesibilidad escasa: 0 `labelFor`, 1 `accessibleText`, sin atajos. | 14 FXML |
| UI-10 | Namespace FXML `javafx/26` con runtime declarado 23.0.2 (solo warning, pero desalineado). | 14 FXML vs `pom.xml` |

**Conclusión vistas:** **las 14 vistas cargarían** según el análisis estático y la compilación; el problema no es de carga sino de **contenido y completitud**: datos falsos, acciones que no existen, botones que no hacen nada y un bug que cierra la aplicación.

---

## 10. Hallazgos priorizados (P0/P1/P2)

> Prioridad sugerida para decidir qué corregir antes de la entrega. **No se implementó ninguna corrección**: este informe es solo diagnóstico.

### P0 — Bloqueantes (seguridad / integridad / entrega)

| ID | Hallazgo | Evidencia |
|---|---|---|
| P0-1 | Rol de app **superusuario** + credencial empaquetada en el cliente; migrar a rol solo-DML y sacar la credencial del artefacto. | `db.properties`, `ConexionBD`, `pg_roles` |
| P0-2 | **Sin TLS** contra BD remota pública; habilitar `sslmode=verify-full` y cerrar `listen_addresses`. | `pg_settings` |
| P0-3 | **Credencial de BD versionada** en `.tmp-pg/q.js` y presentes en `origin/main`; rotar y purgar del historial. | `git ls-files`, `origin/main` |
| P0-4 | **Borrado físico de pagos/gastos** desde la UI; desactivarlo o migrar a baja lógica. | `FinanzasJdbcDAO.java:92,130,348,524`, `FinanzasController.java:842-890` |
| P0-5 | **Password en texto plano** en `usuario`; resetear y añadir `CHECK` de formato. | datos de `usuario.passwd` |
| P0-6 | **Suscripción incoherente**: vigencia a 30 min, `fecha_fin` ignorada, filas duplicadas por pago; unificar regla y corregir datos. | `Suscripcion.java`, `SuscripcionJdbcDAO.java` |
| P0-7 | **Sin RBAC**: rol no viaja en sesión y Admin está expuesto a todos. | `LoginJdbcDAO`, `SesionUsuario`, `MainStageController` |
| P0-8 | **Cancelar del registro cierra la aplicación** en el flujo embebido. | `SignUpController.java:127-130` |
| P0-9 | **BD no reproducible** desde el repositorio (7 tablas sin CREATE versionado; `query_create.txt` obsoleto). | `BaseDeDatos/` |
| P0-10 | **Datos ficticios** en dashboard y planes de suscripción presentados como reales. | `vista_general-view.fxml`, `Suscripcion.fxml` |

### P1 — Importantes (funcionalidad / calidad)

| ID | Hallazgo |
|---|---|
| P1-1 | CRUD incompleto: Clientes (U/D), Vehículos (U/D en UI), OT (U/D), Admin (C/U/D), Personal (baja), Agenda (baja). |
| P1-2 | Tablas sin DAO: `repuestos`, `servicios_orden`, `historial_orden_trabajo`, `historial_pagos`, `estado_orden`; detalle de orden y trazabilidad ausentes. |
| P1-3 | Catálogos escritos desde la app y IDs/nombres hardcodeados (estados, plan, precios, roles). |
| P1-4 | Abrir Suscripción escribe en BD y puede degradar la empresa; no hay job de sincronización ni barra de suscripción. |
| P1-5 | Sin UNIQUE de login (`empresa.nombre_empresa`, `usuario(id_empresa,nombre_usuario)`), de `codigo_pago` ni de pago por OT; validaciones TOCTOU. |
| P1-6 | Consultas JDBC bloqueantes en el hilo JavaFX; sin pool ni timeouts; UI se congela. |
| P1-7 | `vehiculo.color` sin modelar/persistir; `Automovil` no cubre datos que la ficha promete (VIN, motor, chasis, seguro). |
| P1-8 | Borrados físicos latentes en agenda/OT/turno; sin `activo` en esas tablas. |
| P1-9 | Paginación, columnas y botones muertos; dashboard y admin en maqueta. |
| P1-10 | Auditoría insuficiente: solo eventos de login; historiales dedicados vacíos; catálogo `accion` creado al vuelo. |
| P1-11 | Repositorio con ~11.300 archivos de scratch/IDE versionados (`.tmp-dmod*`, `.tmp-pg`, `.idea`). |
| P1-12 | Documentación desactualizada (AGENTS §12, `DB_FISICA_MIGRADA`, `CONTEXTO_TABLAS_PARA_JAVA`) y con PII. |
| P1-13 | Pagos duplicados por orden permitidos en UI/BD. |
| P1-14 | Servicios sin categoría aceptados; técnicos filtrados por texto de especialidad (bloquea órdenes). |

### P2 — Mejoras (deuda técnica / UX)

| ID | Hallazgo |
|---|---|
| P2-1 | Modelos sobrecargados (JOIN/UI dentro de entidades), campos fantasma, falta de `equals/hashCode`. |
| P2-2 | Duplicación de CSS y de mapeos/constantes entre controllers; ~38 métodos DAO sin uso. |
| P2-3 | `setStyle` inline en Login; hojas `login/*.css` fuera de paleta. |
| P2-4 | Accesibilidad (labelFor, atajos, tab order); namespace FXML 26 vs runtime 23. |
| P2-5 | Secuencias identity desfasadas en `estado`/`estado_empresa`; retrocesos de id por rollbacks. |
| P2-6 | Tipos semánticos: teléfono `INTEGER`, año de fabricación `DATE`, RUT/patente sin validación de formato. |
| P2-7 | `TimeZone.setDefault` global; `ExceptionInInitializerError` si falta `db.properties`. |
| P2-8 | Lanzadores sueltos (`Main`, `SignUpMain`) con estilos rotos; texto de placeholder obsoleto. |

---

## 11. Fortalezas reales del proyecto

Para no perder de vista lo que está bien y no romperlo al corregir:

1. **Capa DAO disciplinada:** todo el SQL vive en `dao/`, con `PreparedStatement`, try-with-resources, transacciones y mapeo a modelos; 0 DDL y 0 concatenación de valores.
2. **Las 35 consultas de lectura probadas funcionan** contra la BD real; no se detectó SQL roto ni columnas inexistentes.
3. **MVC físico correcto:** 0 SQL en controllers/modelos, 0 JavaFX en DAOs/modelos, `fx:controller` y handlers correctos, FXML vanilla (0 estilos inline).
4. **BD relacionalmente sana:** 3FN razonable, PK `BIGINT IDENTITY` con nombres `id_<tabla>`, 40 FK, booleanos reales, catálogos separados, triggers de coherencia marca/modelo/tipo y 0 huérfanos en las comprobaciones.
5. **Refresco tras escritura:** los flujos que guardan recargan desde BD (no mutan listas a mano), cumpliendo la regla de refresco en la mayoría de módulos.
6. **BCrypt coste 12** en los flujos de alta/reseteo y verificación centralizada.
7. **Aislamiento por empresa en la mayoría de listados** (por JOIN a `cliente`/`empresa`), con la empresa tomada de la sesión.
8. **Compilación limpia** con JDK 27 y las dependencias declaradas; los 14 FXML son válidos.
9. **Módulos genuinamente funcionales:** Login/SignUp, Servicios (catálogo), Agenda, Finanzas, Personal, Historial y Vehículos (alta/consulta) con datos reales.
10. **Migraciones recientes de vehículos/marcas bien hechas** (trigger, FK compuesta, índice parcial de patente) y consistencia con el código.

---

## 12. Checklist sugerido pre-entrega

> Acciones recomendadas, **no ejecutadas**. Cada una debe planificarse con su propia autorización (varias tocan esquema o seguridad).

**Seguridad y BD**

- [ ] Crear un rol de login **solo DML** (`SELECT/INSERT/UPDATE/DELETE`) sobre las tablas necesarias, sin ownership ni `CREATE/TRUNCATE/REFERENCES/TRIGGER`.
- [ ] Cambiar `db.user` de la app al rol nuevo y **sacar la credencial del artefacto** (variable de entorno/secret manager, no `resources`).
- [ ] Habilitar TLS en PostgreSQL y usar `sslmode=verify-full`; restringir `listen_addresses`/firewall.
- [ ] Rotar `moises`/`admin` y la credencial filtrada de `dsh_agent`; **purgar `.tmp-pg/` del índice y del historial**; añadir `.tmp-*/` a `.gitignore`.
- [ ] Rotar/resetear la cuenta con contraseña en texto plano y añadir `CHECK (passwd LIKE '$2%')`.
- [ ] Implementar RBAC: cargar `rol` en la sesión, autorizar en DAO/servidor y ocultar módulos por rol.
- [ ] Evaluar RLS por `id_empresa` como segunda barrera de aislamiento.
- [ ] Bloqueo temporal de login por intentos y caducidad/expiración de sesión.

**Integridad de datos**

- [ ] Desactivar el borrado físico de pagos/gastos (baja lógica o anulación con motivo).
- [ ] Unificar la regla de suscripción con `fecha_fin`/`duracion_dias` y corregir suscripciones/datos duplicados.
- [ ] Añadir UNIQUE de login, `(id_empresa, codigo_pago)` y, si aplica, pago único por orden.
- [ ] Corregir secuencias identity desfasadas (`estado`, `estado_empresa`).
- [ ] Completar DAOs/modelos/Vistas para detalle de orden, repuestos, historiales y `vehiculo.color`.
- [ ] Sembrar catálogos por migración y dejar de escribir catálogos desde la app.

**Funcionalidad**

- [ ] Completar o retirar explícitamente Admin (C/U/D), Clientes (U/D), Vehículos (U/D), OT (U/D), Personal (baja), Agenda (baja).
- [ ] Quitar datos de maqueta del dashboard y de los planes de suscripción, o conectarlos a BD.
- [ ] Corregir “Cancelar” del registro (volver al login, no cerrar la app).
- [ ] Revisar duplicidad de pagos por orden y validación de categoría de servicio.
- [ ] Mover consultas JDBC fuera del hilo JavaFX (`Task`/`CompletableFuture` + `Platform.runLater`) y añadir pool/timeouts.
- [ ] Quitar paginación/botones decorativos y columnas “—”.

**Calidad y documentación**

- [ ] Regenerar DDL completo y versionado que reproduzca la BD real; actualizar `DB_FISICA_MIGRADA`, `CONTEXTO_TABLAS_PARA_JAVA` y `query_create/alter`.
- [ ] Quitar PII de la documentación versionada.
- [ ] Limpiar `.tmp-*` y `.idea/dataSources*` del repositorio.
- [ ] Eliminar código muerto (~38 métodos DAO) y duplicación de mapeos.
- [ ] Añadir pruebas mínimas (no existe `src/test` ni README).
- [ ] Completar accesibilidad y migrar el `setStyle` de Login a CSS.

---

## 13. Limitaciones del análisis

- **No se ejecutó la aplicación.** El login, el panel y la suscripción escriben en BD; abrirla durante una revisión habría violado el modo solo lectura. Por tanto no hubo prueba funcional en runtime ni validación visual.
- **No se ejecutó DML/DDL.** La validación de escrituras es **estática** (esquema, constraints, defaults, binding de parámetros) y se apoya en los datos existentes; no se forzaron errores de FK/CHECK/trigger en ejecución.
- **La lectura de la BD se hizo con una sesión de auditoría distinta de la de la app.** Los privilegios del usuario de la app se determinaron desde `db.properties`/`pg_roles`, no ejecutando la app.
- **No se pudo leer `pg_hba.conf`** (requiere superusuario); el método exacto de autenticación y el estado TLS se infieren de `SHOW ssl = off` y de la conexión remota observada.
- **No se verificó la fortaleza de las contraseñas** (solo formato/coste de hash, sin extraer hashes completos).
- **El análisis de “métodos muertos”** se hizo por grep de invocaciones; podría existir uso por reflexión (no se encontró).
- **La BD es una foto** al 2026-12-13; los conteos y estados pueden cambiar.

---

## 14. Conclusión final

El sistema está **bien encaminado en arquitectura y capa de datos**, y demuestra un avance real: MVC respetado en lo físico, DAOs parametrizados y transaccionales, lecturas funcionando contra la BD real, vistas FXML válidas y compilación limpia. **No está listo para una entrega de producción** por tres razones verificables:

1. **Seguridad/configuración:** la aplicación se conecta como superusuario sin TLS, con credenciales en el artefacto y una credencial de BD versionada (también en `origin/main`); no hay RBAC, RLS, bloqueo de intentos ni caducidad de sesión; hay una password en texto plano.
2. **Integridad:** se pueden borrar físicamente pagos/gastos, la lógica de suscripción contradice a la BD, faltan UNIQUE y no se guardan el detalle de orden ni los historiales.
3. **Completitud:** Admin, dashboard y Suscripción son maqueta o parciales; Clientes/Vehículos/OT no tienen edición/baja; hay datos ficticios visibles y botones muertos.

**Recomendación:** tratar los P0 como bloqueantes de entrega (seguridad de BD + borrado físico + suscripción + RBAC + datos ficticios + reproducibilidad del esquema), los P1 como alcance mínimo funcional y los P2 como deuda a documentar. Con esos ajustes, la base técnica existente es aprovechable sin rehacer la arquitectura.

---

## Anexo A — Evidencia de base de datos

**Estructura:** 34 tablas (30 negocio + 4 `backup_*`), 216 columnas, 30 PK, 40 FK, 7 UNIQUE, 6 CHECK, 60 índices, 2 triggers (`modelo_tipo_marca_ck`, `vehiculo_tipo_marca_ck`), 2 funciones de validación de marca/tipo, 30 secuencias, 0 vistas, 0 enums, 0 RLS, 0 políticas.

**Volumen:** 221 filas de negocio + 138 de backups = 359.

**Catálogos reales:**

| Catálogo | Contenido |
|---|---|
| `estado_empresa` | 1 `nuevo`, 2 `activo`, 3 `impago` |
| `estado` | 1 `agendado`, 2 `confirmado`, 3 `en_proceso`, 4 `atendido`, 5 `cancelado` |
| `estado_suscripcion` | 2 `activa`, 3 `vencida` (no existe id 1) |
| `plan_suscripcion` | 1 plan: `Plan Prueba 30 minutos`, 9990.00 CLP, 1 día |
| `metodo_de_pago` | `Pago Ficticio`, `efectivo`, `debito`, `credito`, `transferencia` |
| `tipo_marca` | `AUTOMOVIL`, `MOTO`, `AMBOS` |
| `motivo` | `mantencion`, `reparacion`, `diagnostico`, `garantia` |
| `accion` | `editar`, `eliminar`, `pago`, `asignar`, `crear`, `login`, `login fallido` (ids con huecos 1–25) |
| `estado_orden`, `repuestos`, `servicios_orden`, `historial_*` | **vacías (0 filas)** |
| `turno` | `mañana 08:00–03:00` (turno de 19 h, dato anómalo), `tarde 12:00–20:00` |

**Inconsistencias de datos observadas:** 5 empresas `activo` sin ninguna suscripción; 6 de 8 sin suscripción; suscripciones vencidas con `fecha_fin` futura; 3 suscripciones duplicadas del mismo periodo para la empresa 8; 2 pagos para la orden 8; pagos anteriores a la orden; patente `ASDASDSAD`; RUT sin DV/guion; teléfonos de 7 dígitos; correos duplicados.

**Documentación vs realidad:** `DB_FISICA_MIGRADA.md` acierta en estructura pero desactualiza dueños (dice `equipo_dev`; real `rol_mecanico`), usuario de conexión (dice `dsh_agent`; app usa `moises`), conteos de filas y contiene PII. `query_create.txt`/`query_alter.txt` son DDL pre-migración (usan `mecanico`, `CHAR(1)`, ids `VARCHAR`) y no reproducen la BD actual. `CONTEXTO_TABLAS_PARA_JAVA.md` dice “sin triggers” y “29 tablas”, cuando hay 2 triggers y 30 tablas de negocio. **7 tablas de negocio** (`empresa`, `estado_empresa`, `estado_suscripcion`, `plan_suscripcion`, `suscripcion`, `pago_suscripcion`, `tipo_marca`) **no tienen `CREATE` en ningún script versionado**.

## Anexo B — Inventario por capa

| Capa | Archivos | Observaciones |
|---|---|---|
| `config` | 1 | `ConexionBD` |
| `security` | 1 | `PasswordHasher` (BCrypt coste 12) |
| `dao` | 16 | 118 `SQL_*`, CRUD completo solo en Servicios/Finanzas/Agenda/Personal |
| `controller` | 15 | 14 controllers de vista + `Navegacion`; 4 lanzadores en `org/example` |
| `model/mainmodels` | 27 | 22 entidades + 5 dominios constantes |
| `model/login` | 4 | Sesión y DTO de login |
| `model/signup` | 2 | DTO de alta |
| `view` | 14 FXML | 297 `fx:id`; 0 estilos inline |
| `styles` | 13 CSS | 10 hojas en paleta; 3 de login con deuda de color |
| BD | 30 tablas + 4 backups | 40 FK, 2 triggers, sin RLS |

---

*Fin del informe. Este documento es el único artefacto creado por la revisión; no se modificó código, configuración ni base de datos.*
