-- Contenido teórico por lección, Biblioteca Técnica independiente de lecciones y tipos alineados.
-- Compatible con PostgreSQL y con H2 en MODE=PostgreSQL.

ALTER TABLE lecciones ADD COLUMN IF NOT EXISTS contenido_teorico TEXT NULL;

ALTER TABLE contenidos ALTER COLUMN leccion_id DROP NOT NULL;
ALTER TABLE contenidos ADD COLUMN IF NOT EXISTS es_biblioteca_tecnica BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE contenidos ADD COLUMN IF NOT EXISTS categoria VARCHAR(80) NULL;
ALTER TABLE contenidos ADD COLUMN IF NOT EXISTS marca_referencia VARCHAR(120) NULL;
ALTER TABLE contenidos ADD COLUMN IF NOT EXISTS texto_nota TEXT NULL;
ALTER TABLE contenidos ADD COLUMN IF NOT EXISTS creado_por BIGINT NULL;

ALTER TABLE contenidos DROP CONSTRAINT IF EXISTS fk_contenidos_creado_por;
ALTER TABLE contenidos ADD CONSTRAINT fk_contenidos_creado_por FOREIGN KEY (creado_por) REFERENCES usuarios (id);

ALTER TABLE contenidos DROP CONSTRAINT IF EXISTS chk_contenidos_tipo;
ALTER TABLE contenidos ADD CONSTRAINT chk_contenidos_tipo CHECK (
    tipo IN ('PDF', 'VIDEO', 'IMAGEN', 'DIAGRAMA', 'DOCUMENTO', 'PRESENTACION', 'ENLACE', 'SIMULADOR', 'NOTA_TECNICA', 'TEXTO_TEORICO')
);

ALTER TABLE contenidos DROP CONSTRAINT IF EXISTS chk_contenidos_publicado;
ALTER TABLE contenidos ADD CONSTRAINT chk_contenidos_publicado CHECK (
    estado <> 'PUBLICADO' OR ruta_archivo IS NOT NULL OR enlace_externo IS NOT NULL OR texto_nota IS NOT NULL
);

ALTER TABLE contenidos DROP CONSTRAINT IF EXISTS chk_contenidos_ubicacion;
ALTER TABLE contenidos ADD CONSTRAINT chk_contenidos_ubicacion CHECK (
    leccion_id IS NOT NULL OR es_biblioteca_tecnica = TRUE
);

ALTER TABLE preguntas DROP CONSTRAINT IF EXISTS chk_preguntas_tipo;
ALTER TABLE preguntas ADD CONSTRAINT chk_preguntas_tipo CHECK (
    tipo IN ('SELECCION_MULTIPLE', 'VERDADERO_FALSO', 'CASO_ESTUDIO')
);
