-- Preguntas abiertas de calificación manual: caso de estudio y respuesta larga.
-- PostgreSQL 16. No altera V1..V9.

ALTER TABLE preguntas DROP CONSTRAINT IF EXISTS chk_preguntas_tipo;
ALTER TABLE preguntas ADD CONSTRAINT chk_preguntas_tipo CHECK (
    tipo IN (
        'SELECCION_MULTIPLE',
        'CASILLAS_VERIFICACION',
        'VERDADERO_FALSO',
        'RESPUESTA_CORTA',
        'CASO_ESTUDIO',
        'RESPUESTA_LARGA'
    )
);

ALTER TABLE notificaciones DROP CONSTRAINT IF EXISTS chk_notificaciones_tipo;
ALTER TABLE notificaciones ADD CONSTRAINT chk_notificaciones_tipo CHECK (tipo IN (
    'CURSO_ASIGNADO',
    'EVALUACION_PENDIENTE',
    'CONSTANCIA_POR_VENCER',
    'LECCION_PUBLICADA',
    'EVALUACION_APROBADA',
    'EVALUACION_CALIFICADA'
));
