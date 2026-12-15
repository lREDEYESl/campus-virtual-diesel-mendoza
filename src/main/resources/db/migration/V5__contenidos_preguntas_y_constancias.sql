-- Tipos de material, verdadero/falso y constancia ligada a la persona y al curso.

ALTER TABLE contenidos ADD COLUMN IF NOT EXISTS nombre_archivo_original VARCHAR(255);
ALTER TABLE contenidos ADD COLUMN IF NOT EXISTS mime_type VARCHAR(120);
ALTER TABLE contenidos ADD COLUMN IF NOT EXISTS url_archivo VARCHAR(500);

ALTER TABLE contenidos DROP CONSTRAINT IF EXISTS chk_contenidos_tipo;
ALTER TABLE contenidos ADD CONSTRAINT chk_contenidos_tipo CHECK (
    tipo IN ('PDF', 'VIDEO', 'IMAGEN', 'DIAGRAMA', 'DOCUMENTO', 'PRESENTACION', 'ENLACE', 'SIMULADOR')
);

ALTER TABLE preguntas DROP CONSTRAINT IF EXISTS chk_preguntas_tipo;
ALTER TABLE preguntas ADD CONSTRAINT chk_preguntas_tipo CHECK (
    tipo IN ('SELECCION_MULTIPLE', 'VERDADERO_FALSO', 'CASO_ESTUDIO')
);

ALTER TABLE cursos ADD COLUMN IF NOT EXISTS audiencia_objetivo VARCHAR(20) NOT NULL DEFAULT 'TODOS';

ALTER TABLE respuestas_intento ADD COLUMN IF NOT EXISTS ruta_adjunto VARCHAR(500);

ALTER TABLE constancias ADD COLUMN IF NOT EXISTS codigo_verificacion VARCHAR(64);
ALTER TABLE constancias ADD COLUMN IF NOT EXISTS usuario_id BIGINT;
ALTER TABLE constancias ADD COLUMN IF NOT EXISTS curso_id BIGINT;
ALTER TABLE constancias ALTER COLUMN intento_id DROP NOT NULL;

UPDATE constancias c
SET usuario_id = ie.usuario_id
FROM intentos_examen ie
WHERE c.intento_id = ie.id AND c.usuario_id IS NULL;

UPDATE constancias c
SET curso_id = e.curso_id
FROM intentos_examen ie
JOIN evaluaciones e ON e.id = ie.evaluacion_id
WHERE c.intento_id = ie.id AND c.curso_id IS NULL;

UPDATE constancias
SET codigo_verificacion = codigo
WHERE (codigo_verificacion IS NULL OR codigo_verificacion = '') AND codigo IS NOT NULL;

UPDATE constancias
SET usuario_id = (SELECT MIN(id) FROM usuarios)
WHERE usuario_id IS NULL;

UPDATE constancias
SET curso_id = (SELECT MIN(id) FROM cursos)
WHERE curso_id IS NULL;

UPDATE constancias
SET codigo_verificacion = 'LDF-2026-' || LPAD(id::text, 8, '0')
WHERE codigo_verificacion IS NULL OR codigo_verificacion = '';

UPDATE constancias
SET codigo = codigo_verificacion
WHERE (codigo IS NULL OR codigo = '') AND codigo_verificacion IS NOT NULL;

ALTER TABLE constancias ALTER COLUMN usuario_id SET NOT NULL;
ALTER TABLE constancias ALTER COLUMN curso_id SET NOT NULL;
ALTER TABLE constancias ALTER COLUMN codigo_verificacion SET NOT NULL;

ALTER TABLE constancias DROP CONSTRAINT IF EXISTS fk_constancias_usuario;
ALTER TABLE constancias ADD CONSTRAINT fk_constancias_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id);

ALTER TABLE constancias DROP CONSTRAINT IF EXISTS fk_constancias_curso;
ALTER TABLE constancias ADD CONSTRAINT fk_constancias_curso FOREIGN KEY (curso_id) REFERENCES cursos (id);

CREATE UNIQUE INDEX IF NOT EXISTS uq_constancias_codigo_verificacion ON constancias (codigo_verificacion);
