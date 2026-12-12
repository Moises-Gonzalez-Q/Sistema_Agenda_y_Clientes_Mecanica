-- Migracion ejecutada: 2026-12-11
-- Base: sistema_agenda_y_clientes_mecanico (159.112.143.28:5432)
-- Rol: rol_mecanico (usuario moises)
-- Decisiones: D1 tipo_marca.codigo, D2 modelo.id_marca, D3 CHECK estado_taller,
--              D4 indice unico parcial de patente, C1 modelo.es_automovil,
--              C2 FK compuesta vehiculo-modelo-marca-tipo, C3 marca.id_tipo_marca NOT NULL,
--              C4 triggers de coherencia marca/tipo/modelo/vehiculo.
--
-- IMPORTANTE: la aplicacion NO ejecuta DDL. Este script lo aplica el equipo/DBA
-- con respaldo previo. Ejecutar una sola vez sobre la BD indicada.
--
-- Respaldo previo (tablas en el mismo esquema; se pueden eliminar tras verificar):
CREATE TABLE IF NOT EXISTS backup_20261211_tipo_marca AS SELECT * FROM tipo_marca;
CREATE TABLE IF NOT EXISTS backup_20261211_marca AS SELECT * FROM marca;
CREATE TABLE IF NOT EXISTS backup_20261211_modelo AS SELECT * FROM modelo;
CREATE TABLE IF NOT EXISTS backup_20261211_vehiculo AS SELECT * FROM vehiculo;

BEGIN;
SET LOCAL lock_timeout = '10s';
ALTER TABLE tipo_marca ADD COLUMN codigo VARCHAR(20);
UPDATE tipo_marca SET codigo = CASE lower(trim(nombre_tipo)) WHEN 'automovil' THEN 'AUTOMOVIL' WHEN 'moto' THEN 'MOTO' WHEN 'automovil/moto' THEN 'AMBOS' END;
ALTER TABLE tipo_marca ALTER COLUMN codigo SET NOT NULL;
ALTER TABLE tipo_marca ADD CONSTRAINT uq_tipo_marca_codigo UNIQUE (codigo);
ALTER TABLE marca ALTER COLUMN id_tipo_marca SET NOT NULL;
ALTER TABLE modelo ADD COLUMN id_marca BIGINT;
ALTER TABLE modelo ADD COLUMN es_automovil BOOLEAN;
UPDATE modelo mo SET id_marca = m.id_marca, es_automovil = v.es_auto FROM (VALUES ('Corolla','Toyota',true),('Hilux','Toyota',true),('RAV4','Toyota',true),('Tucson','Hyundai',true),('Elantra','Hyundai',true),('Santa Fe','Hyundai',true),('Rio','Kia',true),('Sportage','Kia',true),('Morning','Kia',true),('Sail','Chevrolet',true),('Spark','Chevrolet',true),('Silverado','Chevrolet',true),('Ranger','Ford',true),('F-150','Ford',true),('Mustang','Ford',true),('Versa','Nissan',true),('Qashqai','Nissan',true),('Navara','Nissan',true),('Golf','Volkswagen',true),('Polo','Volkswagen',true),('Amarok','Volkswagen',true),('Mazda 3','Mazda',true),('CX-5','Mazda',true),('BT-50','Mazda',true),('Impreza','Subaru',true),('Forester','Subaru',true),('Outback','Subaru',true),('Clase A','Mercedes-Benz',true),('Clase C','Mercedes-Benz',true),('Sprinter','Mercedes-Benz',true),('A3','Audi',true),('A4','Audi',true),('Q5','Audi',true),('Wrangler','Jeep',true),('Compass','Jeep',true),('Grand Cherokee','Jeep',true),('XC40','Volvo',true),('XC60','Volvo',true),('S60','Volvo',true),('MT-03','Yamaha',false),('R3','Yamaha',false),('FZ-S','Yamaha',false),('Ninja 400','Kawasaki',false),('Z400','Kawasaki',false),('Versys 650','Kawasaki',false),('Monster','Ducati',false),('Panigale V4','Ducati',false),('Multistrada V4','Ducati',false),('Iron 883','Harley-Davidson',false),('Fat Boy','Harley-Davidson',false),('Sportster S','Harley-Davidson',false),('Duke 390','KTM',false),('RC 390','KTM',false),('Adventure 390','KTM',false),('Bonneville T120','Triumph',false),('Street Triple','Triumph',false),('Tiger 900','Triumph',false),('Meteor 350','Royal Enfield',false),('Himalayan 450','Royal Enfield',false),('Classic 350','Royal Enfield',false),('RS 660','Aprilia',false),('Tuono 660','Aprilia',false),('SR GT 200','Aprilia',false),('Pulsar NS200','Bajaj',false),('Dominar 400','Bajaj',false),('Boxer 150','Bajaj',false),('300NK','CFMoto',false),('450SR','CFMoto',false),('800MT','CFMoto',false),('TNT 150i','Benelli',false),('TRK 502X','Benelli',false),('Leoncino 500','Benelli',false),('Svartpilen 401','Husqvarna',false),('Vitpilen 401','Husqvarna',false),('Norden 901','Husqvarna',false),('Civic','Honda',true),('CR-V','Honda',true),('CB190R','Honda',false),('Africa Twin','Honda',false),('Swift','Suzuki',true),('Jimny','Suzuki',true),('Gixxer 250','Suzuki',false),('V-Strom 650','Suzuki',false),('Serie 3','BMW',true),('X5','BMW',true),('G 310 R','BMW',false),('R 1250 GS','BMW',false),('208','Peugeot',true),('3008','Peugeot',true),('Django 150','Peugeot',false),('XP400','Peugeot',false),('X60','Lifan',true),('Myway','Lifan',false),('KPR 200','Lifan',false),('KPT 200','Lifan',false),('Porter NP6','Piaggio',true),('Ape 50','Piaggio',false),('Liberty 150','Piaggio',false),('MP3 300','Piaggio',false),('Pik Up','Mahindra',true),('XUV500','Mahindra',true),('Mojo 300','Mahindra',false),('Centuro','Mahindra',false)) AS v(nombre_modelo, nombre_marca, es_auto) JOIN marca m ON m.nombre_marca = v.nombre_marca WHERE mo.nombre_modelo = v.nombre_modelo;
ALTER TABLE modelo ALTER COLUMN id_marca SET NOT NULL;
ALTER TABLE modelo ALTER COLUMN es_automovil SET NOT NULL;
ALTER TABLE modelo ADD CONSTRAINT modelo_marca_fk FOREIGN KEY (id_marca) REFERENCES marca(id_marca);
CREATE INDEX modelo_marca_idx ON modelo (id_marca);
CREATE INDEX modelo_marca_tipo_idx ON modelo (id_marca, es_automovil);
ALTER TABLE modelo ADD CONSTRAINT uq_modelo_marca_tipo UNIQUE (id_modelo, id_marca, es_automovil);
ALTER TABLE vehiculo ADD CONSTRAINT vehiculo_modelo_marca_tipo_fk FOREIGN KEY (id_modelo, id_marca, es_automovil) REFERENCES modelo (id_modelo, id_marca, es_automovil);
ALTER TABLE vehiculo ADD CONSTRAINT vehiculo_estado_taller_ck CHECK (estado_taller IS NULL OR estado_taller IN ('en_espera','en_taller','listo','entregado'));
CREATE UNIQUE INDEX vehiculo_patente_activa_uq ON vehiculo (lower(patente)) WHERE activo = true;
CREATE OR REPLACE FUNCTION validar_tipo_marca_modelo() RETURNS trigger AS $$
DECLARE
    tipo bigint;
BEGIN
    SELECT id_tipo_marca INTO tipo FROM marca WHERE id_marca = NEW.id_marca;
    IF tipo IS NULL THEN
        RAISE EXCEPTION 'La marca % no tiene tipo definido', NEW.id_marca;
    END IF;
    IF tipo = 1 AND NEW.es_automovil IS DISTINCT FROM true THEN
        RAISE EXCEPTION 'La marca % es de automoviles; el modelo debe ser automovil', NEW.id_marca;
    END IF;
    IF tipo = 2 AND NEW.es_automovil IS DISTINCT FROM false THEN
        RAISE EXCEPTION 'La marca % es de motos; el modelo debe ser moto', NEW.id_marca;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;
;
DROP TRIGGER IF EXISTS modelo_tipo_marca_ck ON modelo;
CREATE TRIGGER modelo_tipo_marca_ck BEFORE INSERT OR UPDATE ON modelo FOR EACH ROW EXECUTE FUNCTION validar_tipo_marca_modelo();
CREATE OR REPLACE FUNCTION validar_tipo_marca_vehiculo() RETURNS trigger AS $$
DECLARE
    tipo bigint;
BEGIN
    SELECT id_tipo_marca INTO tipo FROM marca WHERE id_marca = NEW.id_marca;
    IF tipo IS NULL THEN
        RAISE EXCEPTION 'La marca % no tiene tipo definido', NEW.id_marca;
    END IF;
    IF tipo = 1 AND NEW.es_automovil IS DISTINCT FROM true THEN
        RAISE EXCEPTION 'La marca % es de automoviles; el vehiculo debe ser automovil', NEW.id_marca;
    END IF;
    IF tipo = 2 AND NEW.es_automovil IS DISTINCT FROM false THEN
        RAISE EXCEPTION 'La marca % es de motos; el vehiculo debe ser moto', NEW.id_marca;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;
;
DROP TRIGGER IF EXISTS vehiculo_tipo_marca_ck ON vehiculo;
CREATE TRIGGER vehiculo_tipo_marca_ck BEFORE INSERT OR UPDATE ON vehiculo FOR EACH ROW EXECUTE FUNCTION validar_tipo_marca_vehiculo();

-- Verificaciones
SELECT codigo, nombre_tipo FROM tipo_marca ORDER BY codigo;
SELECT count(*) FROM modelo WHERE id_marca IS NULL OR es_automovil IS NULL;
SELECT m.id_tipo_marca, count(*), count(*) FILTER (WHERE mo.es_automovil) AS autos,
       count(*) FILTER (WHERE NOT mo.es_automovil) AS motos
FROM modelo mo JOIN marca m USING (id_marca) GROUP BY 1 ORDER BY 1;
COMMIT;

-- ROLLBACK (ejecutar solo si se necesita deshacer):
-- DROP TRIGGER IF EXISTS vehiculo_tipo_marca_ck ON vehiculo;
-- DROP FUNCTION IF EXISTS validar_tipo_marca_vehiculo();
-- DROP TRIGGER IF EXISTS modelo_tipo_marca_ck ON modelo;
-- DROP FUNCTION IF EXISTS validar_tipo_marca_modelo();
-- DROP INDEX IF EXISTS vehiculo_patente_activa_uq;
-- ALTER TABLE vehiculo DROP CONSTRAINT IF EXISTS vehiculo_estado_taller_ck;
-- ALTER TABLE vehiculo DROP CONSTRAINT IF EXISTS vehiculo_modelo_marca_tipo_fk;
-- ALTER TABLE modelo DROP CONSTRAINT IF EXISTS uq_modelo_marca_tipo;
-- DROP INDEX IF EXISTS modelo_marca_tipo_idx;
-- DROP INDEX IF EXISTS modelo_marca_idx;
-- ALTER TABLE modelo DROP CONSTRAINT IF EXISTS modelo_marca_fk;
-- ALTER TABLE modelo DROP COLUMN IF EXISTS es_automovil;
-- ALTER TABLE modelo DROP COLUMN IF EXISTS id_marca;
-- ALTER TABLE marca ALTER COLUMN id_tipo_marca DROP NOT NULL;
-- ALTER TABLE tipo_marca DROP CONSTRAINT IF EXISTS uq_tipo_marca_codigo;
-- ALTER TABLE tipo_marca DROP COLUMN IF EXISTS codigo;
