-- =====================================================================
-- 20261213_01_rol_app_up.sql
-- Plan de mitigación pre-entrega — rol de aplicación con mínimo privilegio
-- Base: sistema_agenda_y_clientes_mecanico (PostgreSQL 17)
-- Fecha: 2026-12-13
--
-- OBJETIVO
--   Crear un rol de login para la aplicación con SOLO DML
--   (SELECT/INSERT/UPDATE/DELETE) sobre las tablas de negocio y
--   USAGE sobre secuencias. Sin ownership, sin CREATE, sin TRUNCATE,
--   sin REFERENCES/TRIGGER, sin superusuario.
--   La aplicación deja de conectarse con el superusuario `moises`.
--
-- EJECUCIÓN (obligatorio)
--   * Requiere SUPERUSUARIO (o un rol con CREATEROLE + privilegios de DBA).
--     `rol_mecanico` es NOLOGIN y no es superusuario: no sirve para este script.
--   * Si la sesión entra como `moises` pero con `SET role=rol_mecanico`
--     (current_user=rol_mecanico), ejecutar primero:  RESET ROLE;
--   * Ejemplo:
--       psql -h <host> -p 5432 -U admin -d sistema_agenda_y_clientes_mecanico \
--            -v ON_ERROR_STOP=1 -f 20261213_01_rol_app_up.sql
--   * La contraseña NO se versiona: el DBA la fija después con
--       \password app_mecanico
--     o con ALTER ROLE ... PASSWORD :'...' desde el gestor de secretos.
--   * Reversión exacta: 20261213_01_rol_app_down.sql
--
-- DEPENDENCIAS
--   Ninguna. Debe ejecutarse ANTES de 20261213_02_esquema_integridad_up.sql.
-- =====================================================================

\set ON_ERROR_STOP on
SET search_path = public, pg_catalog;

BEGIN;
SET LOCAL lock_timeout = '10s';

-- 0. Guardas de ejecución
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = current_user AND rolsuper) THEN
        RAISE EXCEPTION
            'Este script requiere superusuario. current_user=%, session_user=%. Si la sesión hereda rol_mecanico, ejecute RESET ROLE antes de aplicar.',
            current_user, session_user;
    END IF;

    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_mecanico') THEN
        RAISE EXCEPTION
            'app_mecanico ya existe: el UP no se aplica dos veces. Use el DOWN o revise el estado.';
    END IF;
END
$$;

-- 1. Crear el rol (sin contraseña; fail-closed hasta fijarla aparte)
CREATE ROLE app_mecanico
    LOGIN
    NOSUPERUSER
    NOCREATEDB
    NOCREATEROLE
    NOREPLICATION
    NOBYPASSRLS
    CONNECTION LIMIT 10;

-- 2. Endurecimiento básico del rol
ALTER ROLE app_mecanico SET statement_timeout = '30s';
ALTER ROLE app_mecanico SET lock_timeout = '5s';
ALTER ROLE app_mecanico SET idle_in_transaction_session_timeout = '60s';
ALTER ROLE app_mecanico SET search_path = public, pg_catalog;

-- 3. Conexión y esquema
GRANT CONNECT ON DATABASE sistema_agenda_y_clientes_mecanico TO app_mecanico;
GRANT USAGE ON SCHEMA public TO app_mecanico;

-- 4. DML solo sobre las 29 tablas de negocio que la app usa o usará.
--    Se excluyen deliberadamente:
--      * backup_20261211_*  -> respaldos de migración (no son datos de negocio)
--      * estado_orden       -> tabla legacy sin uso (no se concede hasta decidir)
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE
    public.accion,
    public.agenda,
    public.categoria_gasto,
    public.cliente,
    public.empleado,
    public.empresa,
    public.estado,
    public.estado_empresa,
    public.estado_suscripcion,
    public.evento_historial,
    public.gasto,
    public.historial_orden_trabajo,
    public.historial_pagos,
    public.marca,
    public.metodo_de_pago,
    public.modelo,
    public.motivo,
    public.orden_trabajo,
    public.pago,
    public.pago_suscripcion,
    public.plan_suscripcion,
    public.repuestos,
    public.servicio,
    public.servicios_orden,
    public.suscripcion,
    public.tipo_marca,
    public.turno,
    public.usuario,
    public.vehiculo
TO app_mecanico;

-- 5. Secuencias (identidad). USAGE es suficiente para INSERT en columnas identity.
GRANT USAGE ON ALL SEQUENCES IN SCHEMA public TO app_mecanico;

-- 6. Objetos futuros creados por el rol dueño (migraciones).
--    Si el equipo migra con otro rol, repetir estos ALTER para ese rol.
ALTER DEFAULT PRIVILEGES FOR ROLE rol_mecanico IN SCHEMA public
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO app_mecanico;
ALTER DEFAULT PRIVILEGES FOR ROLE rol_mecanico IN SCHEMA public
    GRANT USAGE ON SEQUENCES TO app_mecanico;

-- 7. Verificación: el rol no debe tener privilegios peligrosos
DO $$
DECLARE
    v_super boolean;
    v_createdb boolean;
    v_createrole boolean;
    v_truncate boolean;
    v_create_schema boolean;
BEGIN
    SELECT rolsuper, rolcreatedb, rolcreaterole
      INTO v_super, v_createdb, v_createrole
      FROM pg_roles WHERE rolname = 'app_mecanico';

    IF v_super OR v_createdb OR v_createrole THEN
        RAISE EXCEPTION 'app_mecanico tiene privilegios de administración; abortando';
    END IF;

    SELECT has_table_privilege('app_mecanico', 'public.usuario', 'TRUNCATE')
      INTO v_truncate;
    IF v_truncate THEN
        RAISE EXCEPTION 'app_mecanico tiene TRUNCATE; abortando';
    END IF;

    SELECT has_schema_privilege('app_mecanico', 'public', 'CREATE')
      INTO v_create_schema;
    IF v_create_schema THEN
        RAISE EXCEPTION 'app_mecanico tiene CREATE en public; abortando';
    END IF;

    IF NOT has_table_privilege('app_mecanico', 'public.cliente', 'SELECT')
       OR NOT has_table_privilege('app_mecanico', 'public.cliente', 'INSERT')
       OR NOT has_table_privilege('app_mecanico', 'public.cliente', 'UPDATE')
       OR NOT has_table_privilege('app_mecanico', 'public.cliente', 'DELETE') THEN
        RAISE EXCEPTION 'app_mecanico no tiene el DML esperado sobre cliente; abortando';
    END IF;

    IF NOT has_table_privilege('app_mecanico', 'public.pago', 'DELETE') THEN
        RAISE NOTICE 'Nota: app_mecanico no tiene DELETE sobre pago; será necesario hasta migrar el borrado físico (F4).';
    END IF;
END
$$;

COMMIT;

\echo 'OK: rol app_mecanico creado sin privilegios de administración.'
\echo 'PENDIENTE (fuera del repositorio): definir la contraseña del rol con un canal seguro.'
\echo '  Ejemplo interactivo:  psql -d sistema_agenda_y_clientes_mecanico -c "\password app_mecanico"'
\echo '  O bien: ALTER ROLE app_mecanico PASSWORD :''app_password'';  (variable psql, no versionar)'
