# Reglas de trabajo — Limpieza del campo Color de vehículos

**Fecha:** 2026-12-12
**Ámbito:** proyecto Java (`Sistema_Mecanico/src`).
**Persistencia:** estas reglas quedan registradas en este archivo como memoria de trabajo.

1. **No modificar la estructura de la base de datos.** La columna `vehiculo.color` se mantiene; la limpieza es solo en vistas FXML, controladores, modelos y consultas JDBC del proyecto Java.
2. **No dejar componentes huérfanos:** eliminar todo `fx:id`, variable de controller, campo de modelo y parámetro/columna SQL relacionado con `color` que pueda causar errores de compilación o ejecución.
3. **Mantener el código simple, limpio y con la misma estructura actual** del proyecto.
4. **Verificar el flujo completo de registro, visualización y edición de vehículos sin `color`** antes de dar la tarea por terminada.
