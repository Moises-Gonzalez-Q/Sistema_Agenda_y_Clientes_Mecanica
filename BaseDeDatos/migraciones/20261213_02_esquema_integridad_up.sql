-- =====================================================================
-- 20261213_02_esquema_integridad_up.sql
-- Plan de mitigación pre-entrega — integridad mínima del esquema (UP)
-- Base: sistema_agenda_y_clientes_mecanico (PostgreSQL 17)
-- Fecha: 2026-12-13
--
-- FILOSOFÍA
--   Solo cambios estructurales IMPRESCINDIBLES para que la aplicación no
--   pueda guardar datos incoherentes. NO se renombran tablas, NO se cambian
--   tipos, NO se borran tablas/columnas, NO se tocan datos de negocio.
--   Todo es aditivo y reversible.
--
-- EJECUCIÓN (obligatorio)
--   * Requiere SUPERUSUARIO (o rol DBA); `rol_mecanico` no sirve.
--     Si la sesión entra como moises con SET role=rol_mecanico: RESET ROLE;
--   * Aplicar SOLO después de desplegar la versión de la aplicación que
--     valida montos > 0 (F2-03 del plan). La app actual acepta monto = 0 y
--     fallaría con 23514; esta migración está pensada para el orden del plan.
--   * Requiere que la credencial legacy en texto plano ya esté reseteada
--     (Fase 1 / Anexo F del plan); si no, aborta sin cambios.
--   * Ejemplo:
--       psql -h <host> -p 5432 -U admin -d sistema_agenda_y_clientes_mecanico \
--            -v ON_ERROR_STOP=1 -f 20261213_02_esquema_integridad_up.sql
--   * Reversión: 20261213_02_esquema_integridad_down.sql
--
-- CAMBIOS
--   C1. UNIQUE lower(btrim(nombre_empresa)) en empresa.
--   C2. UNIQUE (id_empresa, lower(btrim(nombre_usuario))) en usuario.
--   C3. UNIQUE (id_empresa, codigo_pago) en pago (después de C6).
--   C4. UNIQUE lower(btrim(nombre_accion)) + seed de 'actualizar' y
--       'cambiar estado' (la app las usa y no existen).
--   C5. CHECK de dominio: usuario.rol, orden_trabajo.estado,
--       pago.monto_a_pagar>0, gasto.monto>0, usuario.passwd BCrypt.
--   C6. pago.id_empresa NOT NULL (backfill defensivo; hoy 0 NULL).
--   C7. setval de estado (3->5) y estado_empresa (2->3).
--
-- NO SE HACE: UNIQUE de pago por orden (puede haber abonos); CHECK de
--   prioridad/avance/kilometraje; quitar NOT NULL de empresa fechas;
--   columnas color/creado_en/estado_nuevo/nivel/codigo; normalizar datos demo;
--   roles/TLS (van en 01 y en la fase operativa).
-- =====================================================================

\set ON_ERROR_STOP on
SET search_path = public, pg_catalog;

-- ---------------------------------------------------------------------
-- 0. PRECHEQUEO: no aplicar dos veces y dependencias
-- ---------------------------------------------------------------------
DO $$
BEGIN
    IF to_regclass('public.uq_empresa_nombre_lower') IS NOT NULL
       OR to_regclass('public.uq_usuario_empresa_nombre_lower') IS NOT NULL
       OR to_regclass('public.uq_pago_empresa_codigo') IS NOT NULL
       OR to_regclass('public.uq_accion_nombre_lower') IS NOT NULL
       OR to_regclass('public.backup_20261213_secuencias') IS NOT NULL
       OR to_regclass('public.backup_20261213_accion_agregada') IS NOT NULL
       OR to_regclass('public.backup_20261213_pago_empresa_nula') IS NOT NULL THEN
        RAISE EXCEPTION
            'La migración ya fue aplicada o dejó residuos (backups/índices). Ejecute el DOWN o limpie los residuos antes de reintentar.';
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_mecanico') THEN
        RAISE EXCEPTION
            'Falta el rol app_mecanico. Ejecute primero 20261213_01_rol_app_up.sql.';
    END IF;
END
$$;

BEGIN;
SET LOCAL lock_timeout = '10s';
SET LOCAL search_path = public, pg_catalog;

-- ---------------------------------------------------------------------
-- 1. GUARDA Y PRECONDICIONES (abortan ANTES de cambiar nada)
-- ---------------------------------------------------------------------
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = current_user AND rolsuper) THEN
        RAISE EXCEPTION
            'Este script requiere superusuario. current_user=%, session_user=%.',
            current_user, session_user;
    END IF;

    IF EXISTS (SELECT 1 FROM public.empresa
               GROUP BY lower(btrim(nombre_empresa)) HAVING count(*) > 1) THEN
        RAISE EXCEPTION 'Precondición C1: hay empresas con nombre duplicado (case-insensitive)';
    END IF;

    IF EXISTS (SELECT 1 FROM public.usuario
               GROUP BY id_empresa, lower(btrim(nombre_usuario)) HAVING count(*) > 1) THEN
        RAISE EXCEPTION 'Precondición C2: hay usuarios duplicados por empresa';
    END IF;

    IF EXISTS (SELECT 1 FROM public.accion
               GROUP BY lower(btrim(nombre_accion)) HAVING count(*) > 1) THEN
        RAISE EXCEPTION 'Precondición C4: hay acciones duplicadas';
    END IF;

    IF EXISTS (SELECT 1 FROM public.usuario
               WHERE passwd !~ '^\$2[aby]\$[0-9]{2}\$[./A-Za-z0-9]{53}$') THEN
        RAISE EXCEPTION
            'Precondición C5: hay contraseñas fuera de formato BCrypt. Ejecute el reset de la credencial legacy (Fase 1) antes de esta migración.';
    END IF;

    IF EXISTS (SELECT 1 FROM public.usuario
               WHERE rol IS NULL OR rol NOT IN ('admin', 'operador')) THEN
        RAISE EXCEPTION 'Precondición C5: usuario.rol fuera de dominio (admin/operador)';
    END IF;

    IF EXISTS (SELECT 1 FROM public.orden_trabajo
               WHERE estado IS NOT NULL
                 AND estado NOT IN ('pendiente','en_proceso','listo','entregado','cancelado')) THEN
        RAISE EXCEPTION 'Precondición C5: orden_trabajo.estado fuera de dominio';
    END IF;

    IF EXISTS (SELECT 1 FROM public.pago WHERE monto_a_pagar <= 0) THEN
        RAISE EXCEPTION
            'Precondición C5: pago.monto_a_pagar <= 0. La app actual permite 0: despliegue primero la versión que valida > 0 (F2-03).';
    END IF;

    IF EXISTS (SELECT 1 FROM public.gasto WHERE monto <= 0) THEN
        RAISE EXCEPTION
            'Precondición C5: gasto.monto <= 0. La app actual permite 0: despliegue primero la versión que valida > 0 (F2-03).';
    END IF;
END
$$;

-- ---------------------------------------------------------------------
-- 2. RESPALDO MÍNIMO (dentro de la transacción: si el UP falla, no deja residuos)
-- ---------------------------------------------------------------------
CREATE TABLE public.backup_20261213_secuencias (
    tabla      text PRIMARY KEY,
    columna    text NOT NULL,
    secuencia  text NOT NULL,
    last_value bigint NOT NULL,
    is_called  boolean NOT NULL,
    max_id     bigint
);

INSERT INTO public.backup_20261213_secuencias
    (tabla, columna, secuencia, last_value, is_called, max_id)
SELECT 'estado', 'id_estado',
       pg_get_serial_sequence('public.estado', 'id_estado')::text,
       s.last_value, s.is_called,
       (SELECT max(id_estado) FROM public.estado)
FROM public.estado_id_estado_seq s;

INSERT INTO public.backup_20261213_secuencias
    (tabla, columna, secuencia, last_value, is_called, max_id)
SELECT 'estado_empresa', 'id_estado',
       pg_get_serial_sequence('public.estado_empresa', 'id_estado')::text,
       s.last_value, s.is_called,
       (SELECT max(id_estado) FROM public.estado_empresa)
FROM public.estado_empresa_id_estado_seq s;

INSERT INTO public.backup_20261213_secuencias
    (tabla, columna, secuencia, last_value, is_called, max_id)
SELECT 'accion', 'id_accion',
       pg_get_serial_sequence('public.accion', 'id_accion')::text,
       s.last_value, s.is_called,
       (SELECT max(id_accion) FROM public.accion)
FROM public.accion_id_accion_seq s;

CREATE TABLE public.backup_20261213_pago_empresa_nula AS
SELECT id_pago, id_empresa
FROM public.pago
WHERE id_empresa IS NULL;

CREATE TABLE public.backup_20261213_accion_agregada (
    id_accion     bigint PRIMARY KEY,
    nombre_accion varchar(50) NOT NULL,
    descripcion   text
);


-- ---------------------------------------------------------------------
-- C6. Tenant obligatorio en pago (ANTES del índice de C3)
-- ---------------------------------------------------------------------
UPDATE public.pago p
SET id_empresa = c.id_empresa
FROM public.orden_trabajo ot
JOIN public.vehiculo v ON v.id_vehiculo = ot.id_vehiculo
JOIN public.cliente c  ON c.id_cliente  = v.id_cliente
WHERE ot.id_orden_trabajo = p.id_orden_trabajo
  AND p.id_empresa IS NULL;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM public.pago WHERE id_empresa IS NULL) THEN
        RAISE EXCEPTION 'C6: quedan pagos sin id_empresa tras el backfill; revisar antes de continuar';
    END IF;

    IF EXISTS (SELECT 1 FROM public.pago
               GROUP BY id_empresa, codigo_pago HAVING count(*) > 1) THEN
        RAISE EXCEPTION 'C3: el backfill de id_empresa creó códigos de pago duplicados por empresa';
    END IF;
END
$$;

ALTER TABLE public.pago
    ALTER COLUMN id_empresa SET NOT NULL;

-- ---------------------------------------------------------------------
-- C1/C2. Integridad de la clave de login
-- ---------------------------------------------------------------------
CREATE UNIQUE INDEX uq_empresa_nombre_lower
    ON public.empresa (lower(btrim(nombre_empresa)));

CREATE UNIQUE INDEX uq_usuario_empresa_nombre_lower
    ON public.usuario (id_empresa, lower(btrim(nombre_usuario)));

-- ---------------------------------------------------------------------
-- C3. Integridad de la numeración de facturas
-- ---------------------------------------------------------------------
CREATE UNIQUE INDEX uq_pago_empresa_codigo
    ON public.pago (id_empresa, codigo_pago);

-- ---------------------------------------------------------------------
-- C4. Catálogo de acciones: unicidad + semilla de acciones usadas por la app
-- ---------------------------------------------------------------------
CREATE UNIQUE INDEX uq_accion_nombre_lower
    ON public.accion (lower(btrim(nombre_accion)));

WITH nuevas AS (
    INSERT INTO public.accion (nombre_accion, descripcion)
    SELECT v.nombre, v.descripcion
    FROM (VALUES
              ('actualizar',    'Acción de auditoría: actualizar'),
              ('cambiar estado','Acción de auditoría: cambiar estado')
         ) AS v(nombre, descripcion)
    WHERE NOT EXISTS (
        SELECT 1 FROM public.accion a
        WHERE lower(btrim(a.nombre_accion)) = lower(btrim(v.nombre))
    )
    RETURNING id_accion, nombre_accion, descripcion
)
INSERT INTO public.backup_20261213_accion_agregada (id_accion, nombre_accion, descripcion)
SELECT id_accion, nombre_accion, descripcion FROM nuevas;

-- ---------------------------------------------------------------------
-- C5. CHECKs de dominio e importes
-- ---------------------------------------------------------------------
ALTER TABLE public.usuario
    ADD CONSTRAINT usuario_passwd_bcrypt_ck
    CHECK (passwd ~ '^\$2[aby]\$[0-9]{2}\$[./A-Za-z0-9]{53}$');

ALTER TABLE public.usuario
    ADD CONSTRAINT usuario_rol_ck
    CHECK (rol IN ('admin', 'operador'));

ALTER TABLE public.orden_trabajo
    ADD CONSTRAINT orden_trabajo_estado_ck
    CHECK (estado IS NULL OR estado IN
        ('pendiente','en_proceso','listo','entregado','cancelado'));

ALTER TABLE public.pago
    ADD CONSTRAINT pago_monto_ck
    CHECK (monto_a_pagar > 0);

ALTER TABLE public.gasto
    ADD CONSTRAINT gasto_monto_ck
    CHECK (monto > 0);

-- ---------------------------------------------------------------------
-- C7. Sincronizar secuencias identity desfasadas
-- ---------------------------------------------------------------------
SELECT setval(
    pg_get_serial_sequence('public.estado', 'id_estado')::regclass,
    (SELECT max(id_estado) FROM public.estado),
    true
);

SELECT setval(
    pg_get_serial_sequence('public.estado_empresa', 'id_estado')::regclass,
    (SELECT max(id_estado) FROM public.estado_empresa),
    true
);

-- ---------------------------------------------------------------------
-- 3. VERIFICACIÓN DENTRO DE LA TRANSACCIÓN
-- ---------------------------------------------------------------------
DO $$
BEGIN
    IF to_regclass('public.uq_empresa_nombre_lower') IS NULL
       OR to_regclass('public.uq_usuario_empresa_nombre_lower') IS NULL
       OR to_regclass('public.uq_pago_empresa_codigo') IS NULL
       OR to_regclass('public.uq_accion_nombre_lower') IS NULL THEN
        RAISE EXCEPTION 'Verificación: faltan índices únicos';
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_constraint
                   WHERE conname = 'usuario_passwd_bcrypt_ck'
                     AND conrelid = 'public.usuario'::regclass)
       OR NOT EXISTS (SELECT 1 FROM pg_constraint
                   WHERE conname = 'usuario_rol_ck'
                     AND conrelid = 'public.usuario'::regclass)
       OR NOT EXISTS (SELECT 1 FROM pg_constraint
                   WHERE conname = 'orden_trabajo_estado_ck'
                     AND conrelid = 'public.orden_trabajo'::regclass)
       OR NOT EXISTS (SELECT 1 FROM pg_constraint
                   WHERE conname = 'pago_monto_ck'
                     AND conrelid = 'public.pago'::regclass)
       OR NOT EXISTS (SELECT 1 FROM pg_constraint
                   WHERE conname = 'gasto_monto_ck'
                     AND conrelid = 'public.gasto'::regclass) THEN
        RAISE EXCEPTION 'Verificación: faltan CHECKs';
    END IF;

    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'public'
                 AND table_name = 'pago'
                 AND column_name = 'id_empresa'
                 AND is_nullable = 'YES') THEN
        RAISE EXCEPTION 'Verificación: pago.id_empresa sigue siendo nullable';
    END IF;

    IF NOT EXISTS (SELECT 1 FROM public.accion WHERE lower(btrim(nombre_accion)) = 'actualizar')
       OR NOT EXISTS (SELECT 1 FROM public.accion WHERE lower(btrim(nombre_accion)) = 'cambiar estado') THEN
        RAISE EXCEPTION 'Verificación: faltan acciones sembradas';
    END IF;

    IF (SELECT last_value FROM public.estado_id_estado_seq) <
       (SELECT max(id_estado) FROM public.estado) THEN
        RAISE EXCEPTION 'Verificación: secuencia estado sigue desfasada';
    END IF;

    IF (SELECT last_value FROM public.estado_empresa_id_estado_seq) <
       (SELECT max(id_estado) FROM public.estado_empresa) THEN
        RAISE EXCEPTION 'Verificación: secuencia estado_empresa sigue desfasada';
    END IF;
END
$$;

COMMIT;

\echo 'OK: integridad mínima aplicada (4 índices, 5 CHECK, NOT NULL, acciones y secuencias).'
\echo 'Siguiente: validaciones post-migración del plan (Anexo A/E) y smoke de lectura/escritura.'
