-- =====================================================================
-- 20261213_03_cliente_creado_en_down.sql
-- Reversión de la fecha de registro del cliente
-- Fecha: 2026-12-13
--
-- Revierte exactamente lo agregado por el UP.
-- ADVERTENCIA: elimina la fecha de registro de todos los clientes.
-- =====================================================================

\set ON_ERROR_STOP on
SET search_path = public, pg_catalog;

BEGIN;
SET LOCAL lock_timeout = '10s';

ALTER TABLE public.cliente
    DROP COLUMN IF EXISTS creado_en;

COMMIT;

\echo 'OK: cliente.creado_en eliminada.'
