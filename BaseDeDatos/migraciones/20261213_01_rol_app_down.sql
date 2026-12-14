-- =====================================================================
-- 20261213_01_rol_app_down.sql
-- Reversión EXACTA de 20261213_01_rol_app_up.sql
-- Fecha: 2026-12-13
--
-- Revierte absolutamente todo lo que hizo el UP:
--   1. Revocar los privilegios por defecto (default privileges).
--   2. Revocar todos los privilegios concedidos al rol.
--   3. Eliminar cualquier objeto/privilegio residual con DROP OWNED.
--   4. Eliminar el rol app_mecanico.
--
-- El UP exige superusuario y aborta si el rol ya existía, por lo que el DOWN
-- solo elimina un rol creado por este plan. No toca roles preexistentes.
--
-- Ejecución (obligatorio):
--   psql -h <host> -p 5432 -U admin -d sistema_agenda_y_clientes_mecanico \
--        -v ON_ERROR_STOP=1 -f 20261213_01_rol_app_down.sql
-- Si la sesión hereda rol_mecanico: RESET ROLE; antes de ejecutar.
-- =====================================================================

\set ON_ERROR_STOP on
SET search_path = public, pg_catalog;

BEGIN;
SET LOCAL lock_timeout = '10s';

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = current_user AND rolsuper) THEN
        RAISE EXCEPTION
            'Este script requiere superusuario. current_user=%, session_user=%.',
            current_user, session_user;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_mecanico') THEN
        RAISE NOTICE 'app_mecanico no existe: nada que revertir.';
    ELSE
        -- 1. Privilegios por defecto (si el rol dueño de las migraciones cambia,
        --    repetir el REVOKE para ese rol antes de la reversión).
        EXECUTE 'ALTER DEFAULT PRIVILEGES FOR ROLE rol_mecanico IN SCHEMA public
                 REVOKE ALL ON TABLES FROM app_mecanico';
        EXECUTE 'ALTER DEFAULT PRIVILEGES FOR ROLE rol_mecanico IN SCHEMA public
                 REVOKE ALL ON SEQUENCES FROM app_mecanico';

        -- 2. Privilegios directos (sobre todo el esquema para no dejar residuos)
        EXECUTE 'REVOKE ALL PRIVILEGES ON ALL TABLES IN SCHEMA public FROM app_mecanico';
        EXECUTE 'REVOKE ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public FROM app_mecanico';
        EXECUTE 'REVOKE USAGE ON SCHEMA public FROM app_mecanico';
        EXECUTE 'REVOKE CONNECT ON DATABASE sistema_agenda_y_clientes_mecanico FROM app_mecanico';

        -- 3. Cualquier privilegio/objeto residual del rol
        EXECUTE 'DROP OWNED BY app_mecanico';

        -- 4. Eliminar el rol
        EXECUTE 'DROP ROLE app_mecanico';
    END IF;
END
$$;

COMMIT;

\echo 'OK: rol app_mecanico eliminado y privilegios revocados.'
\echo 'NOTA OPERATIVA: restaurar la configuración anterior de la app (usuario/contraseña)'
\echo '               y aplicar la reversión de TLS/secretos si se ejecutó aparte.'
