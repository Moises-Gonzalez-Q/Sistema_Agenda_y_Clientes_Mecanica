-- =====================================================================
-- 20261213_00_plan_mitigacion_up.sql  (script maestro — aplicar TODO)
-- Plan de mitigación pre-entrega — cambios de base de datos (UP)
-- Fecha: 2026-12-13
--
-- QUÉ HACE
--   Ejecuta, en orden, los dos cambios de BD del plan:
--     1) 20261213_01_rol_app_up.sql         -> rol app_mecanico (solo DML)
--     2) 20261213_02_esquema_integridad_up  -> índices únicos, CHECKs,
--        NOT NULL de tenant, semilla de acciones y secuencias.
--
-- EJECUCIÓN (obligatorio)
--   * Requiere SUPERUSUARIO (o rol DBA con privilegios de rol/DDL).
--     NO sirve `rol_mecanico` (NOLOGIN, no superusuario).
--   * Si la sesión entra como `moises` con `SET role=rol_mecanico`,
--     ejecutar primero:  RESET ROLE;
--   * Ejemplo:
--       psql -h <host> -p 5432 -U admin -d sistema_agenda_y_clientes_mecanico \
--            -v ON_ERROR_STOP=1 -f 20261213_00_plan_mitigacion_up.sql
--   * Ventana de mantenimiento, app detenida, respaldo previo verificado.
--
-- PRECONDICIONES DEL PASO 2 (se validan dentro del script y abortan sin cambios)
--   * La credencial legacy en texto plano ya fue reseteada (Fase 1).
--   * La versión desplegada de la app ya valida montos > 0 (F2-03), porque
--     los CHECK de pago/gasto rechazan 0.
--   * La app no está corriendo durante la migración.
--
-- REVERSIÓN
--   psql ... -v ON_ERROR_STOP=1 -f 20261213_00_plan_mitigacion_down.sql
--   (revierte en orden inverso; si el DOWN se bloquea por uso posterior,
--    restaure el pg_dump verificado).
-- =====================================================================

\set ON_ERROR_STOP on

\echo ''
\echo '=== MITIGACIÓN PRE-ENTREGA: APLICANDO CAMBIOS DE BD (UP) ==='
\echo 'Paso 1/2: rol de aplicación con mínimo privilegio...'
\ir 20261213_01_rol_app_up.sql

\echo 'Paso 2/2: integridad mínima del esquema...'
\ir 20261213_02_esquema_integridad_up.sql

\echo ''
\echo '=== UP COMPLETADO ==='
\echo 'Pendiente fuera de SQL: definir contraseña de app_mecanico, cambiar la'
\echo 'configuración de la app (usuario/contraseña por variable de entorno),'
\echo 'endurecer TLS y rotar/purgar las credenciales antiguas.'
\echo 'Ver PLAN_ACCION_REVISION_PRE_ENTREGA.md (Fases 1 y 2).'
