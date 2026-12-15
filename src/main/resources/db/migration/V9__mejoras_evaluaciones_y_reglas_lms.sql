-- Varias evaluaciones por curso, casillas de verificación y una constancia por persona y curso.
-- PostgreSQL 16. No altera V1..V8.

ALTER TABLE preguntas DROP CONSTRAINT IF EXISTS chk_preguntas_tipo;
ALTER TABLE preguntas ADD CONSTRAINT chk_preguntas_tipo CHECK (
    tipo IN ('SELECCION_MULTIPLE', 'CASILLAS_VERIFICACION', 'VERDADERO_FALSO', 'RESPUESTA_CORTA', 'CASO_ESTUDIO')
);

CREATE TABLE IF NOT EXISTS respuestas_intento_opciones (
    respuesta_intento_id BIGINT NOT NULL REFERENCES respuestas_intento (id) ON DELETE CASCADE,
    opcion_id BIGINT NOT NULL REFERENCES opciones_respuesta (id),
    PRIMARY KEY (respuesta_intento_id, opcion_id)
);

DO $$
DECLARE
    nombre text;
BEGIN
    FOR nombre IN
        SELECT con.conname
        FROM pg_constraint con
        JOIN pg_class rel ON rel.oid = con.conrelid
        JOIN pg_namespace ns ON ns.oid = rel.relnamespace
        JOIN pg_attribute att ON att.attrelid = rel.oid AND att.attnum = con.conkey[1]
        WHERE ns.nspname = current_schema()
          AND rel.relname = 'evaluaciones'
          AND con.contype = 'u'
          AND array_length(con.conkey, 1) = 1
          AND att.attname = 'curso_id'
    LOOP
        EXECUTE format('ALTER TABLE evaluaciones DROP CONSTRAINT IF EXISTS %I', nombre);
    END LOOP;

    FOR nombre IN
        SELECT idx.relname
        FROM pg_index ix
        JOIN pg_class tabla ON tabla.oid = ix.indrelid
        JOIN pg_class idx ON idx.oid = ix.indexrelid
        JOIN pg_namespace ns ON ns.oid = tabla.relnamespace
        JOIN pg_attribute att ON att.attrelid = tabla.oid AND att.attnum = ix.indkey[0]
        WHERE ns.nspname = current_schema()
          AND tabla.relname = 'evaluaciones'
          AND ix.indisunique
          AND NOT ix.indisprimary
          AND ix.indnatts = 1
          AND att.attname = 'curso_id'
          AND NOT EXISTS (SELECT 1 FROM pg_constraint con WHERE con.conindid = ix.indexrelid)
    LOOP
        EXECUTE format('DROP INDEX IF EXISTS %I', nombre);
    END LOOP;
END $$;

ALTER TABLE constancias DROP CONSTRAINT IF EXISTS uq_constancias_intento;

DO $$
DECLARE
    nombre text;
BEGIN
    FOR nombre IN
        SELECT con.conname
        FROM pg_constraint con
        JOIN pg_class rel ON rel.oid = con.conrelid
        JOIN pg_namespace ns ON ns.oid = rel.relnamespace
        JOIN pg_attribute att ON att.attrelid = rel.oid AND att.attnum = ANY (con.conkey)
        WHERE ns.nspname = current_schema()
          AND rel.relname = 'constancias'
          AND con.contype = 'u'
          AND att.attname = 'intento_id'
    LOOP
        EXECUTE format('ALTER TABLE constancias DROP CONSTRAINT IF EXISTS %I', nombre);
    END LOOP;

    FOR nombre IN
        SELECT idx.relname
        FROM pg_index ix
        JOIN pg_class tabla ON tabla.oid = ix.indrelid
        JOIN pg_class idx ON idx.oid = ix.indexrelid
        JOIN pg_namespace ns ON ns.oid = tabla.relnamespace
        JOIN pg_attribute att ON att.attrelid = tabla.oid AND att.attnum = ANY (ix.indkey)
        WHERE ns.nspname = current_schema()
          AND tabla.relname = 'constancias'
          AND ix.indisunique
          AND NOT ix.indisprimary
          AND att.attname = 'intento_id'
          AND NOT EXISTS (SELECT 1 FROM pg_constraint con WHERE con.conindid = ix.indexrelid)
    LOOP
        EXECUTE format('DROP INDEX IF EXISTS %I', nombre);
    END LOOP;
END $$;

DELETE FROM constancias c
USING constancias d
WHERE c.usuario_id = d.usuario_id
  AND c.curso_id = d.curso_id
  AND c.id > d.id;

CREATE UNIQUE INDEX IF NOT EXISTS uq_constancias_usuario_curso ON constancias (usuario_id, curso_id);
