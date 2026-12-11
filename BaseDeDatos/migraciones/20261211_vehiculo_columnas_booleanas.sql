-- ============================================================================
-- Vehículo: normalización de columnas booleanas y corrección de "automovil"
-- Fecha: 2026-12-11
--
-- Cambios:
--   1. es_automobil -> es_automovil (corrección ortográfica).
--   2. es_a_combustion y es_manual pasan de CHAR(1) ('S'/'N') a BOOLEAN.
--
-- Es idempotente: verifica el nombre y el tipo antes de alterar.
-- La tabla vehiculo estaba vacía al aplicar esta migración.
-- ============================================================================

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'vehiculo'
          AND column_name = 'es_automobil'
    ) THEN
        ALTER TABLE vehiculo RENAME COLUMN es_automobil TO es_automovil;
    END IF;

    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'vehiculo'
          AND column_name = 'es_a_combustion'
          AND data_type <> 'boolean'
    ) THEN
        ALTER TABLE vehiculo
            ALTER COLUMN es_a_combustion TYPE BOOLEAN
            USING (
                CASE
                    WHEN lower(trim(es_a_combustion)) IN ('s', '1', 't', 'true', 'si', 'sí')
                        THEN TRUE
                    ELSE FALSE
                END
            );
    END IF;

    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'vehiculo'
          AND column_name = 'es_manual'
          AND data_type <> 'boolean'
    ) THEN
        ALTER TABLE vehiculo
            ALTER COLUMN es_manual TYPE BOOLEAN
            USING (
                CASE
                    WHEN lower(trim(es_manual)) IN ('s', '1', 't', 'true', 'si', 'sí')
                        THEN TRUE
                    ELSE FALSE
                END
            );
    END IF;
END $$;
