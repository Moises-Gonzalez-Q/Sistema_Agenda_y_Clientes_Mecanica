# Plan de implementación — Sincronización de suscripción por empresa

**Proyecto:** Sistema Mecánico
**Fecha:** 2026-12-11
**Estado:** plan aprobado para implementar. **No se ha ejecutado nada todavía.**
**Referencias (plan histórico):** `BaseDeDatos/CONTEXTO_TABLAS_PARA_JAVA.md`, `BaseDeDatos/PLAN_COMPATIBILIDAD_JAVA_DB.md`

> **Nota (2026-12-12):** la barra de suscripción del menú lateral y su `Timeline` de
> 60 s se eliminaron de `main-stage.fxml`, `MainStageController` y `SuscripcionController`
> (además de `MainStageController.refrescarBarraSuscripcion()`). Este documento queda como
> registro histórico del plan; hoy la sincronización de vencimientos ocurre al abrir
> `Suscripcion.fxml` y al pagar, no periódicamente.

---

## 1. Decisiones tomadas (contexto)

| # | Decisión |
|---|---|
| 1 | La sincronización de vencimiento se hace **solo para la empresa de la sesión activa**. No se actualizan otras empresas. |
| 2 | La barra de suscripción se **crea al iniciar sesión** y se **actualiza cada 60 segundos** (antes eran 10 s y se creaba en el login del DAO). |
| 3 | La **auto-creación de catálogos** (`obtenerOCrearPlanPrueba`, `obtenerOCrearEstadoActivo`, etc.) se mantiene **por ahora**; se revisará más adelante. |
| 4 | El objeto **`SesionUsuario` se refresca desde la base de datos después de cada cambio** (pago, vencimiento, sincronización). |
| 5 | La duración de prueba de **30 minutos** es intencional para la presentación y **no se modifica**. |

### Problemas que resuelve este plan

1. `actualizarVencidas()` actualiza `empresa.estado_empresa` pero **no** marca `suscripcion.id_estado = vencida`. La base queda inconsistente.
2. `SesionUsuario` se carga una sola vez y **nunca se refresca**; pagos/vencimientos no se reflejan en el objeto de sesión.
3. El login y un `Timeline` cada 10 s ejecutan un **UPDATE global** de todas las empresas.
4. El `Timeline` **no se detiene al cerrar sesión** y la instancia del controller queda en una variable estática: se acumulan timers y siguen escribiendo en la DB después del logout.
5. El controller guarda la instancia en `static` y no se limpia.

---

## 2. Flujo objetivo

### Al iniciar sesión
```
LoginController
  → LoginJdbcDAO.validarLogin(...)         (SOLO LECTURA: usuario + empresa + activo)
  → GestorSesion.iniciarSesion(sesion)
  → Navegacion.irAlMain()
      → MainStageController.initialize()
          1. sincronizarYRefrescarSesion()   (sincroniza SOLO esta empresa)
          2. mostrarSesion(sesion)            (ya con datos frescos)
          3. actualizarProgresoSuscripcion()
          4. iniciarControlSuscripcion(60 s)
```

### Cada 60 segundos (mientras la sesión está abierta)
```
Timeline
  → sincronizarYRefrescarSesion()   (UPDATE solo de la empresa de la sesión)
  → actualizarProgresoSuscripcion() (solo lectura + UI)
```

### Al pagar
```
SuscripcionController.pagarSuscripcion()
  → SuscripcionJdbcDAO.pagarSuscripcionPrueba(idEmpresa)   (transacción actual, sin cambios)
  → SuscripcionJdbcDAO.sincronizarEstadoEmpresa(idEmpresa) (obtiene estado real)
  → GestorSesion.refrescarSesion(estado)                   (actualiza SesionUsuario)
  → cargarSuscripcion()
  → MainStageController.refrescarBarraSuscripcion()
```

### Al cerrar sesión
```
MainStageController.cerrarSesion()
  → detenerControlSuscripcion()   (stop del Timeline + limpiar static)
  → GestorSesion.cerrarSesion()
  → Navegacion.irAlAuth()
```

### Al vencer (30 min)
```
Timeline (60 s) o al abrir la vista de suscripción
  → sincronizarEstadoEmpresa(idEmpresa)
      1. UPDATE suscripcion SET id_estado = vencida  (solo las activas vencidas de esa empresa)
      2. UPDATE empresa SET estado_empresa = impago   (solo si esa empresa se quedó sin suscripción vigente)
  → refrescar SesionUsuario
  → la UI muestra "Impaga / Renueva"
```

---

## 3. Cambios por archivo

### 3.1 Nuevo DTO: `model/login/EstadoEmpresaSesion.java`

Objeto inmutable con el estado real de la empresa leído de la DB.

```java
package model.login;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public class EstadoEmpresaSesion {
    private final long idEmpresa;
    private final long estadoEmpresa;
    private final LocalDate fechaUltimoPago;
    private final OffsetDateTime horaUltimoPago;

    public EstadoEmpresaSesion(long idEmpresa, long estadoEmpresa,
                               LocalDate fechaUltimoPago, OffsetDateTime horaUltimoPago) {
        this.idEmpresa = idEmpresa;
        this.estadoEmpresa = estadoEmpresa;
        this.fechaUltimoPago = fechaUltimoPago;
        this.horaUltimoPago = horaUltimoPago;
    }

    public long getIdEmpresa() { return idEmpresa; }
    public long getEstadoEmpresa() { return estadoEmpresa; }
    public LocalDate getFechaUltimoPago() { return fechaUltimoPago; }
    public OffsetDateTime getHoraUltimoPago() { return horaUltimoPago; }
}
```

> Se usa para transportar el estado sin acoplar la UI al DAO.

---

### 3.2 `dao/SuscripcionJdbcDAO.java`

#### 3.2.1 Eliminar el UPDATE global

- Eliminar (o dejar `@Deprecated` sin uso y luego borrar):
  - `SQL_ACTUALIZAR_VENCIDAS`
  - `actualizarVencidas()`

#### 3.2.2 Nuevo método: sincronizar solo una empresa

```java
public EstadoEmpresaSesion sincronizarEstadoEmpresa(long idEmpresa) {
    // validar idEmpresa > 0
    // transacción (setAutoCommit(false)):
    //   1) marcar suscripciones activas vencidas de esa empresa
    //   2) degradar empresa a impago si se quedó sin suscripción vigente
    //   3) commit
    // 4) leer empresa y devolver EstadoEmpresaSesion
}
```

**SQL 1 — marcar suscripciones vencidas de la empresa:**

```sql
UPDATE suscripcion
   SET id_estado = ?                      -- 3 = vencida
 WHERE id_empresa = ?
   AND id_estado = ?                      -- 2 = activa
   AND creado_en + (? * INTERVAL '1 minute') <= now();   -- 30 min (constante de prueba)
```

**SQL 2 — empresa a impago solo si perdió su última suscripción vigente:**

```sql
UPDATE empresa e
   SET estado_empresa = 3
 WHERE e.id_empresa = ?
   AND e.estado_empresa = 2
   AND NOT EXISTS (
       SELECT 1
         FROM suscripcion s
        WHERE s.id_empresa = e.id_empresa
          AND s.id_estado = 2
          AND s.creado_en + (? * INTERVAL '1 minute') > now()
   );
```

Notas:
- El `estado_empresa = 2` evita tocar empresas “nuevas” (estado 1) que nunca pagaron.
- Al marcar la suscripción como `vencida` se libera el índice parcial `uq_suscripcion_activa`
  (`UNIQUE (id_empresa) WHERE id_estado = 2`), necesario para poder insertar una nueva
  suscripción activa al renovar.
- Los IDs 2 y 3 se mantienen como constantes (`ESTADO_SUSCRIPCION_ACTIVA_ID`,
  `ESTADO_SUSCRIPCION_VENCIDA_ID`) porque la auto-creación de catálogos se mantiene (decisión 3).

**SQL 3 — leer estado final de la empresa:**

```sql
SELECT id_empresa, estado_empresa, fecha_ultimo_pago, hora_ultimo_pago
  FROM empresa
 WHERE id_empresa = ?;
```

> Si no existe la empresa → `IllegalArgumentException`/`RuntimeException` con mensaje claro.

#### 3.2.3 Mantener sin cambios

- `pagarSuscripcionPrueba(...)` y los `obtenerOCrear*` (decisión 3).
- `buscarPorEmpresa`, `buscarUltimaPorEmpresa`, `listarPagosPorEmpresa`,
  `registrarPago`, `actualizarSuscripcion`, `actualizarEstado`, `listarPlanes`, etc.

---

### 3.3 `model/login/SesionUsuario.java`

Agregar un método genérico de refresco y reutilizarlo:

```java
public void refrescar(long estadoEmpresa, LocalDate fechaUltimoPago,
                      OffsetDateTime horaUltimoPago) {
    this.estadoEmpresa = estadoEmpresa;
    this.fechaUltimoPago = fechaUltimoPago;
    this.horaUltimoPago = horaUltimoPago;
}

public void registrarPagoEnSesion(LocalDate fechaPago, OffsetDateTime horaPago) {
    refrescar(ESTADO_ACTIVO, fechaPago, horaPago);
}
```

- Mantener constantes `ESTADO_NUEVO`, `ESTADO_ACTIVO`, `ESTADO_IMPAGO`.
- `tieneAccesoAlSistema()` sigue permitiendo estados 1, 2 y 3 (sin cambios).

---

### 3.4 `model/login/GestorSesion.java`

Agregar un helper para refrescar la sesión de forma centralizada:

```java
public static void refrescarSesion(EstadoEmpresaSesion estado) {
    if (sesionActual != null && estado != null) {
        sesionActual.refrescar(estado.getEstadoEmpresa(),
                               estado.getFechaUltimoPago(),
                               estado.getHoraUltimoPago());
    }
}
```

- Alternativa: exponer `public static void actualizarSesion(SesionUsuario nueva)`. Se elige
  la versión con `EstadoEmpresaSesion` para no duplicar lógica de mapeo.

---

### 3.5 `dao/LoginJdbcDAO.java`

- **Quitar** la línea:

```java
new SuscripcionJdbcDAO().actualizarVencidas();
```

- El login queda **solo lectura**: valida credenciales, `usuario.activo` y devuelve
  `SesionUsuario` con el estado actual de `empresa`.
- La sincronización se hace después, en `MainStageController.initialize()` (solo la empresa
  de la sesión).

---

### 3.6 `controller/MainStageController.java`

#### 3.6.1 Estado e inicialización

- Mantener `private static MainStageController instancia;` para el refresco externo,
  pero **limpiarla** al cerrar.
- Mantener `private Timeline controlSuscripcion;` y `SuscripcionJdbcDAO suscripcionDAO`.
- En `initialize()` (después de validar sesión):

```java
instancia = this;
sincronizarYRefrescarSesion();      // 1) sincroniza SOLO esta empresa + refresca SesionUsuario
mostrarSesion(sesion);              // 2) ya con datos frescos
actualizarProgresoSuscripcion();    // 3) pinta la barra
iniciarControlSuscripcion();        // 4) Timeline cada 60 s
```

#### 3.6.2 Nuevo método `sincronizarYRefrescarSesion()`

```java
private void sincronizarYRefrescarSesion() {
    SesionUsuario sesion = GestorSesion.obtenerSesion();
    if (sesion == null) return;
    try {
        EstadoEmpresaSesion estado =
                suscripcionDAO.sincronizarEstadoEmpresa(sesion.getIdEmpresa());
        GestorSesion.refrescarSesion(estado);   // SesionUsuario queda al día
    } catch (RuntimeException e) {
        e.printStackTrace();                    // no romper la UI por un fallo de sincronización
    }
}
```

#### 3.6.3 Timeline a 60 segundos

```java
private void iniciarControlSuscripcion() {
    detenerControlSuscripcion(); // evita timers duplicados
    controlSuscripcion = new Timeline(new KeyFrame(Duration.seconds(60), event -> {
        sincronizarYRefrescarSesion();
        actualizarProgresoSuscripcion();
    }));
    controlSuscripcion.setCycleCount(Animation.INDEFINITE);
    controlSuscripcion.play();
}
```

> `actualizarProgresoSuscripcion()` se mantiene igual (lee suscripción/plan y pinta
> etiqueta, barra, tiempo restante y botón). Como la sesión ya fue refrescada, el
> `lblEstado` y los datos quedan coherentes.

#### 3.6.4 Detener el Timeline

```java
private void detenerControlSuscripcion() {
    if (controlSuscripcion != null) {
        controlSuscripcion.stop();
        controlSuscripcion = null;
    }
    instancia = null;
}
```

#### 3.6.5 Cierre de sesión y cierre de ventana

- En `cerrarSesion()`:

```java
detenerControlSuscripcion();
GestorSesion.cerrarSesion();
Navegacion.irAlAuth(...);
```

- En `initialize()`, registrar el cierre de ventana (una sola vez):

```java
vbMenuLateral.sceneProperty().addListener((obs, oldScene, newScene) -> {
    if (newScene != null && newScene.getWindow() != null) {
        newScene.getWindow().setOnCloseRequest(event -> detenerControlSuscripcion());
    }
});
```

> Con esto se evita el timer huérfano y la acumulación de timers al re-loguear.

#### 3.6.6 Refresco externo

- `public static void refrescarBarraSuscripcion()` se mantiene; solo actúa si
  `instancia != null` y la sesión existe.

---

### 3.7 `controller/SuscripcionController.java`

#### 3.7.1 Al cargar la vista

Reemplazar:

```java
suscripcionDAO.actualizarVencidas();
```

por:

```java
SesionUsuario sesion = GestorSesion.obtenerSesion();
if (sesion != null) {
    EstadoEmpresaSesion estado = suscripcionDAO.sincronizarEstadoEmpresa(sesion.getIdEmpresa());
    GestorSesion.refrescarSesion(estado);
}
suscripcionActual = suscripcionDAO.buscarUltimaPorEmpresa(sesion.getIdEmpresa());
```

#### 3.7.2 Al pagar

```java
long id = suscripcionDAO.pagarSuscripcionPrueba(sesion.getIdEmpresa());
// Refrescar SIEMPRE desde la DB (decisión 4)
EstadoEmpresaSesion estado = suscripcionDAO.sincronizarEstadoEmpresa(sesion.getIdEmpresa());
GestorSesion.refrescarSesion(estado);
mostrarAlerta(...);
cargarSuscripcion();
MainStageController.refrescarBarraSuscripcion();
```

> `pagarSuscripcionPrueba` ya deja `empresa.estado_empresa = 2` y las fechas; el refresco
> desde DB garantiza que el objeto en memoria coincida con lo persistido.

---

### 3.8 Imports y limpieza

- `SuscripcionController`: importar `model.login.EstadoEmpresaSesion`.
- `MainStageController`: importar `model.login.EstadoEmpresaSesion`.
- `SuscripcionJdbcDAO`: importar `model.login.EstadoEmpresaSesion`.
- Buscar y eliminar cualquier uso restante de `actualizarVencidas()`:

```bash
grep -R "actualizarVencidas" Sistema_Mecanico/src/main/java
```

Debe quedar **vacío** antes de compilar.

---

## 4. Orden de implementación

| Paso | Acción | Verificación |
|---|---|---|
| 1 | Crear `EstadoEmpresaSesion` | Compila |
| 2 | Agregar `SesionUsuario.refrescar(...)` y `GestorSesion.refrescarSesion(...)` | Compila |
| 3 | Agregar `SuscripcionJdbcDAO.sincronizarEstadoEmpresa(...)` (scoped) | Compila; probar con una empresa en transacción manual |
| 4 | Quitar `actualizarVencidas()` de `LoginJdbcDAO` | Login sigue funcionando (solo lectura) |
| 5 | Actualizar `MainStageController` (sync al iniciar, timer 60 s, detener en logout/cierre) | Barra se crea al iniciar sesión; no hay timers duplicados |
| 6 | Actualizar `SuscripcionController` (sync al cargar y al pagar + refresh de sesión) | Pagar actualiza DB y objeto de sesión |
| 7 | Eliminar `SQL_ACTUALIZAR_VENCIDAS` y `actualizarVencidas()` del DAO | `grep` sin resultados |
| 8 | Compilar y ejecutar pruebas funcionales | Ver sección 6 |

---

## 5. Pruebas funcionales

> Para no esperar 30 minutos reales en pruebas, se puede:
> - bajar temporalmente `Suscripcion.DURACION_PRUEBA_MINUTOS` en una rama de prueba, **o**
> - en una empresa de prueba, mover `suscripcion.creado_en` al pasado:
>   `UPDATE suscripcion SET creado_en = now() - interval '31 minutes' WHERE id_suscripcion = <id>;`
>   (solo datos de prueba; no aplicar a datos de la presentación).

| # | Prueba | Resultado esperado |
|---|---|---|
| 1 | Iniciar sesión con empresa sin suscripción | No hay error; estado “Nuevo”; barra “sin pago” |
| 2 | Pagar suscripción | Se insertan `suscripcion` y `pago_suscripcion`; `empresa.estado_empresa = 2`; `SesionUsuario` refrescado; UI muestra activa y tiempo restante |
| 3 | Consultar DB tras el pago | `suscripcion.id_estado = 2`, pago registrado, empresa activa |
| 4 | Esperar vencimiento (o adelantar `creado_en`) | A los ≤60 s: `suscripcion.id_estado = 3`, `empresa.estado_empresa = 3`, UI “Impaga”; sesión refrescada |
| 5 | Consultar DB tras vencer | Suscripción vencida y empresa impaga (datos coherentes) |
| 6 | Pagar estando vencida | Se marca la anterior como vencida (ya está), se crea nueva activa y pago; empresa vuelve a 2 |
| 7 | Cerrar sesión y esperar 2 minutos | No hay `UPDATE` ni logs del timer (el Timeline se detuvo) |
| 8 | Iniciar sesión 3 veces seguidas | Un solo timer activo (no se acumulan) |
| 9 | Empresa A vence; empresa B no | Solo se modifican filas de A (álcance por empresa) |
| 10 | Usuario inactivo | Login rechazado (comportamiento actual se mantiene) |

---

## 6. Criterios de aceptación

- [ ] `LoginJdbcDAO` no ejecuta ningún `UPDATE`.
- [ ] Existe `sincronizarEstadoEmpresa(idEmpresa)` y **solo** toca esa empresa.
- [ ] Al vencer, la DB queda coherente: `suscripcion.id_estado = 3` y `empresa.estado_empresa = 3`.
- [ ] Al pagar, la DB y `SesionUsuario` quedan coherentes en la misma sesión.
- [ ] La barra aparece al iniciar sesión y se refresca cada 60 s.
- [ ] El `Timeline` se detiene al cerrar sesión y al cerrar ventana; no quedan timers huérfanos.
- [ ] No se acumulan timers tras varios inicios de sesión.
- [ ] `grep -R "actualizarVencidas"` no devuelve resultados.
- [ ] Compila y las 10 pruebas funcionales pasan.
- [ ] No se modifica el esquema de la base ni los datos de otras empresas.

---

## 7. Fuera de alcance (para esta iteración)

- Auto-creación de catálogos (se mantiene como está, decisión 3).
- Cambiar la duración de prueba (30 min, decisión 5).
- Implementar duración real por plan (`duracion_dias` / `fecha_fin`) — se hará al pasar a producción.
- Panel de administración y roles (se verá después).
- Seeds de `marca`, `modelo` y demás catálogos (se verán después).
- Agenda, Servicios, Personal, Finanzas e Historial.
- Reconciliar `PLAN_COMPATIBILIDAD_JAVA_DB.md` (solo documentación, sin impacto funcional).
- Optimización de la consulta en hilo de UI (si se detecta lentitud, mover a `Task`).

---

## 8. Riesgos y notas

1. **Sincronización perezosa de otras empresas:** si una empresa no inicia sesión, su estado
   no se actualiza hasta que lo haga. Es consecuencia de la decisión 1 y es aceptable para
   la demo.
2. **Timer en el hilo de JavaFX:** la consulta es pequeña e indexada por `id_empresa`; si en
   la demo se notara lentitud, se puede mover a `CompletableFuture`/`Task` y actualizar la UI
   con `Platform.runLater`.
3. **Catálogos auto-creados:** mientras no se cambie (decisión 3), el primer pago crea el
   plan/estado/método de prueba. Evitar borrar esas filas antes de la presentación.
4. **IDs 2 y 3 de `estado_suscripcion`:** el código sigue asumiendo esos IDs (creados por el
   flujo de pago). Si se resetea la base y se siembran catálogos con otros IDs, habrá que
   ajustar las constantes; queda anotado para la limpieza posterior.
5. **Concurrencia:** pagar y vencer al mismo tiempo podría competir; a escala de demo es
   improbable. Las operaciones van en transacción y el índice parcial protege la unicidad
   de la suscripción activa.

---

## 9. Archivos afectados (resumen)

| Archivo | Tipo de cambio |
|---|---|
| `model/login/EstadoEmpresaSesion.java` | **Nuevo** |
| `model/login/SesionUsuario.java` | `refrescar(...)`; `registrarPagoEnSesion` delega |
| `model/login/GestorSesion.java` | `refrescarSesion(EstadoEmpresaSesion)` |
| `dao/SuscripcionJdbcDAO.java` | + `sincronizarEstadoEmpresa`; − `actualizarVencidas` |
| `dao/LoginJdbcDAO.java` | − llamada a `actualizarVencidas` |
| `controller/MainStageController.java` | sync inicial, timer 60 s, ciclo de vida |
| `controller/SuscripcionController.java` | sync al cargar/pagar + refresh de sesión |
| `BaseDeDatos/PLAN_COMPATIBILIDAD_JAVA_DB.md` | (opcional) actualizar estado a implementado |

---

**Fin del plan.** No se ha modificado ningún archivo Java ni la base de datos.
