-- =====================================================================
-- 20261213_02_esquema_integridad_down.sql
-- Reversión de 20261213_02_esquema_integridad_up.sql
-- Fecha: 2026-12-13
--
-- Revierte, en orden inverso, todo lo que hizo el UP:
--   1. Valida que la BD siga siendo reversible (sin auditoría sobre las
--      acciones sembradas; catálogos con los mismos max_id).
--   2. Quita CHECKs, índices y NOT NULL.
--   3. Elimina solo las acciones sembradas por el UP.
--   4. Restaura las secuencias estado/estado_empresa/accion.
--   5. Elimina las tablas de respaldo de esta migración.
--
-- ADVERTENCIAS
--   * Requiere SUPERUSUARIO y ejecutarse con el mismo criterio que el UP.
--   * Si la app ya usó las acciones sembradas ('actualizar', 'cambiar estado')
--     en evento_historial/historial_pagos (FK NO ACTION), el DOWN se BLOQUEA
--     a propósito: en ese caso el rollback real es restaurar el pg_dump.
--   * Si los catálogos crecieron después del UP (nuevos ids), el DOWN se
--     bloquea para no retroceder secuencias y provocar colisiones.
--   * setval NO es transaccional: se ejecuta al final, tras validar todo.
--   * La contraseña reseteada en la Fase 1 NO se restaura en claro (riesgo de
--     seguridad); para volver a ese estado se restaura el dump completo.
-- =====================================================================

\set ON_ERROR_STOP on
SET search_path = public, pg_catalog;

BEGIN;
SET LOCAL lock_timeout = '10s';
SET LOCAL search_path = public, pg_catalog;

-- 0. Guardas: superusuario y respaldos del UP presentes
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = current_user AND rolsuper) THEN
        RAISE EXCEPTION
            'Este script requiere superusuario. current_user=%, session_user=%.',
            current_user, session_user;
    END IF;

    IF to_regclass('public.backup_20261213_secuencias') IS NULL
       OR to_regclass('public.backup_20261213_accion_agregada') IS NULL
       OR to_regclass('public.backup_20261213_pago_empresa_nula') IS NULL THEN
        RAISE EXCEPTION
            'Faltan los respaldos backup_20261213_*; no se revierte sin ellos. Restaure el pg_dump si el UP falló a medias.';
    END IF;
END
$$;

-- 1. ¿Reversible? Si las acciones sembradas ya tienen auditoría, bloquear.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM public.backup_20261213_accion_agregada b
        WHERE EXISTS (SELECT 1 FROM public.evento_historial e WHERE e.id_accion = b.id_accion)
           OR EXISTS (SELECT 1 FROM public.historial_pagos h WHERE h.id_accion = b.id_accion)
    ) THEN
        RAISE EXCEPTION
            'DOWN bloqueado: las acciones sembradas ya tienen auditoría (FK NO ACTION). Restaure el pg_dump verificado para revertir con exactitud.';
    END IF;
END
$$;

-- 2. Quitar estructura creada por el UP
ALTER TABLE public.usuario       DROP CONSTRAINT IF EXISTS usuario_passwd_bcrypt_ck;
ALTER TABLE public.usuario       DROP CONSTRAINT IF EXISTS usuario_rol_ck;
ALTER TABLE public.orden_trabajo DROP CONSTRAINT IF EXISTS orden_trabajo_estado_ck;
ALTER TABLE public.pago          DROP CONSTRAINT IF EXISTS pago_monto_ck;
ALTER TABLE public.gasto         DROP CONSTRAINT IF EXISTS gasto_monto_ck;

DROP INDEX IF EXISTS public.uq_empresa_nombre_lower;
DROP INDEX IF EXISTS public.uq_usuario_empresa_nombre_lower;
DROP INDEX IF EXISTS public.uq_pago_empresa_codigo;
DROP INDEX IF EXISTS public.uq_accion_nombre_lower;

ALTER TABLE public.pago
    ALTER COLUMN id_empresa DROP NOT NULL;

-- 3. Eliminar solo las acciones insertadas por el UP
--    (la guarda de auditoría del paso 1 ya comprobó que no están referenciadas)
DELETE FROM public.accion a
USING public.backup_20261213_accion_agregada b
WHERE a.id_accion = b.id_accion;

-- 4. Validar que los catálogos no crecieron desde el UP y restaurar secuencias.
--    Se valida TODO antes de tocar setval (que no es transaccional).
DO $$
DECLARE
    r record;
    v_max bigint;
BEGIN
    FOR r IN SELECT * FROM public.backup_20261213_secuencias LOOP
        EXECUTE format('SELECT max(%I) FROM public.%I', r.columna, r.tabla)
           INTO v_max;
        IF v_max IS DISTINCT FROM r.max_id THEN
            RAISE EXCEPTION
                'DOWN bloqueado: %.% cambió después del UP (max actual %, esperado %). Restaure el pg_dump.',
                r.tabla, r.columna, v_max, r.max_id;
        END IF;
    END LOOP;
END
$$;

-- 5. Verificación de la reversión estructural (antes de setval)
DO $$
BEGIN
    IF to_regclass('public.uq_empresa_nombre_lower') IS NOT NULL
       OR to_regclass('public.uq_usuario_empresa_nombre_lower') IS NOT NULL
       OR to_regclass('public.uq_pago_empresa_codigo') IS NOT NULL
       OR to_regclass('public.uq_accion_nombre_lower') IS NOT NULL THEN
        RAISE EXCEPTION 'Reversión: quedaron índices creados por el UP';
    END IF;

    IF EXISTS (SELECT 1 FROM pg_constraint
               WHERE connamespace = 'public'::regnamespace
                 AND conname IN ('usuario_passwd_bcrypt_ck','usuario_rol_ck',
                                 'orden_trabajo_estado_ck','pago_monto_ck',
                                 'gasto_monto_ck')) THEN
        RAISE EXCEPTION 'Reversión: quedaron CHECKs creados por el UP';
    END IF;

    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public'
                 AND table_name = 'pago'
                 AND column_name = 'id_empresa'
                 AND is_nullable = 'NO') THEN
        RAISE EXCEPTION 'Reversión: pago.id_empresa sigue NOT NULL';
    END IF;
END
$$;


DO $$
DECLARE
    r record;
BEGIN
    FOR r IN SELECT secuencia, last_value, is_called
             FROM public.backup_20261213_secuencias LOOP
        PERFORM setval(r.secuencia::regclass, r.last_value, r.is_called);
    END LOOP;
END
$$;

-- 6. Eliminar las tablas de respaldo de esta migración
DROP TABLE public.backup_20261213_accion_agregada;
DROP TABLE public.backup_20261213_pago_empresa_nula;
DROP TABLE public.backup_20261213_secuencias;

DO $$
BEGIN
    IF to_regclass('public.backup_20261213_secuencias') IS NOT NULL
       OR to_regclass('public.backup_20261213_accion_agregada') IS NOT NULL
       OR to_regclass('public.backup_20261213_pago_empresa_nula') IS NOT NULL THEN
        RAISE EXCEPTION 'Reversión: quedaron tablas backup_20261213_*';
    END IF;
END
$$;

COMMIT;

\echo 'OK: esquema revertido (índices, CHECKs, NOT NULL, semilla, secuencias y respaldos).'
\echo 'NOTA: si el DOWN se ejecuta después de que la app haya usado la BD,'
\echo '      revise que las secuencias restauradas no colisionen con nuevos ids.'
\echo '      Para una reversión absoluta tras uso, restaure el pg_dump verificado.'
