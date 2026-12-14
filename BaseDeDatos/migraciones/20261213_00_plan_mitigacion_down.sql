-- =====================================================================
-- 20261213_00_plan_mitigacion_down.sql  (script maestro — revertir TODO)
-- Plan de mitigación pre-entrega — cambios de base de datos (DOWN)
-- Fecha: 2026-12-13
--
-- QUÉ HACE
--   Revierte en orden inverso absolutamente todos los cambios del UP:
--     1) 20261213_02_esquema_integridad_down -> secuencias, NOT NULL,
--        CHECKs, acciones sembradas, índices y tablas de respaldo.
--     2) 20261213_01_rol_app_down           -> privilegios, default
--        privileges, DROP OWNED y eliminación del rol app_mecanico.
--
-- EJECUCIÓN (obligatorio)
--   * Requiere SUPERUSUARIO (o rol DBA). Si la sesión hereda rol_mecanico:
--     RESET ROLE; antes de ejecutar.
--   * Ejemplo:
--       psql -h <host> -p 5432 -U admin -d sistema_agenda_y_clientes_mecanico \
--            -v ON_ERROR_STOP=1 -f 20261213_00_plan_mitigacion_down.sql
--
-- ADVERTENCIA
--   * El DOWN del esquema puede BLOQUEARSE a propósito si la app ya auditó
--     con las acciones sembradas o si los catálogos crecieron. En ese caso el
--     rollback real es restaurar el pg_dump verificado.
--   * setval no es transaccional: el DOWN lo ejecuta al final, tras validar.
--   * No revierte cambios operativos externos al SQL (TLS, rotación de
--     contraseñas, purga de secretos, configuración de la app): esos tienen
--     su propio procedimiento de rollback en el plan (Fase 1).
--   * La contraseña reseteada en la Fase 1 no se restaura en claro.
-- =====================================================================

\set ON_ERROR_STOP on

\echo ''
\echo '=== MITIGACIÓN PRE-ENTREGA: REVIRTIENDO CAMBIOS DE BD (DOWN) ==='
\echo 'Paso 1/2: revirtiendo integridad del esquema...'
\ir 20261213_02_esquema_integridad_down.sql

\echo 'Paso 2/2: revirtiendo rol de aplicación...'
\ir 20261213_01_rol_app_down.sql

\echo ''
\echo '=== DOWN COMPLETADO ==='
\echo 'La BD queda como antes del plan. Restaurar la configuración de la app'
\echo 'y aplicar el rollback operativo de TLS/secretos si corresponde.'
