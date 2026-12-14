-- =====================================================================
-- 20261213_03_cliente_creado_en_up.sql
-- Fecha de registro del cliente (decisión B.6)
-- Base: sistema_agenda_y_clientes_mecanico (PostgreSQL 17)
-- Fecha: 2026-12-13
--
-- QUÉ HACE
--   Agrega cliente.creado_en para que la vista pueda mostrar la fecha de
--   registro real. La columna es nullable: los clientes históricos quedan en
--   NULL (no se inventa una fecha) y los nuevos registros usan now().
--
-- EJECUCIÓN
--   psql -h <host> -p 5432 -U admin -d sistema_agenda_y_clientes_mecanico \
--        -v ON_ERROR_STOP=1 -f 20261213_03_cliente_creado_en_up.sql
--   Reversión: 20261213_03_cliente_creado_en_down.sql
-- =====================================================================

\set ON_ERROR_STOP on
SET search_path = public, pg_catalog;

BEGIN;
SET LOCAL lock_timeout = '10s';

ALTER TABLE public.cliente
    ADD COLUMN IF NOT EXISTS creado_en TIMESTAMPTZ;

ALTER TABLE public.cliente
    ALTER COLUMN creado_en SET DEFAULT now();

COMMIT;

\echo 'OK: cliente.creado_en agregada (NULL para históricos, now() para nuevos).'
