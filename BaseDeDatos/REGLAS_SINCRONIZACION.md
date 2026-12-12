# Reglas de trabajo — Sincronización de datos y esquema

Vigentes desde 2026-12-11. Persistidas aquí como memoria de trabajo.

1. **Separación de responsabilidades:** los datos **no viven en la memoria**, viven en la
   base de datos. La sesión y los objetos son solo una vista/caché de lo persistido.
2. **Objetos actualizados:** todo objeto que contenga información (por ejemplo
   `SesionUsuario`) debe **actualizarse o recrearse** cada vez que cambie el dato
   correspondiente en la base de datos (pago, vencimiento, sincronización, etc.).
3. Solo el **plan** vive en el código/repositorio de momento, mientras se planifica cómo
   se trabajará (`PLAN_SINCRONIZACION_SUSCRIPCION.md`). El plan no es una regla de negocio
   ejecutable.
4. **Mantener el código fácil de leer y de entender**: nombres claros, métodos acotados,
   sin lógica duplicada y con responsabilidades separadas (DAO ↔ modelo ↔ controller).
5. Antes de dar por terminada la tarea, **revisar que los requerimientos y estas reglas se
   cumplen** (compilación, pruebas y verificación de los problemas corregidos).
6. **Sincronización de esquema:** todo cambio de esquema debe quedar reflejado en el
   modelado (`BaseDeDatos/DB`), en los scripts/migraciones del repositorio y en la
   documentación (`DB_FISICA_MIGRADA.md`, `MODELO_RELACIONAL.md`,
   `CONTEXTO_TABLAS_PARA_JAVA.md`). La BD y los fuentes del repositorio deben ser
   reproducibles y consistentes; el script de migración es la fuente ejecutable de
   referencia y la aplicación no ejecuta DDL.
