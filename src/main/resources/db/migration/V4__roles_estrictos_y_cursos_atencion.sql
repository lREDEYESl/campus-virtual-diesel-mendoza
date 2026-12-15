-- Roles diferenciados, contenidos con enlace y cursos de atención (ISO 29148).
-- Compatible con PostgreSQL 16 y con H2 en MODE=PostgreSQL.

ALTER TABLE contenidos ADD COLUMN enlace_externo VARCHAR(600) NULL;
ALTER TABLE contenidos ADD COLUMN descripcion_recurso TEXT NULL;

ALTER TABLE contenidos DROP CONSTRAINT chk_contenidos_tipo;
ALTER TABLE contenidos ADD CONSTRAINT chk_contenidos_tipo CHECK (
    tipo IN ('PDF', 'VIDEO', 'ENLACE', 'DIAGRAMA', 'PRESENTACION', 'SIMULADOR')
);

ALTER TABLE contenidos DROP CONSTRAINT chk_contenidos_publicado;
ALTER TABLE contenidos ADD CONSTRAINT chk_contenidos_publicado CHECK (
    estado <> 'PUBLICADO' OR ruta_archivo IS NOT NULL OR enlace_externo IS NOT NULL
);

ALTER TABLE lecciones ADD COLUMN duracion_estimada_min INTEGER NULL;
ALTER TABLE lecciones ADD CONSTRAINT chk_lecciones_duracion CHECK (
    duracion_estimada_min IS NULL OR duracion_estimada_min > 0
);

ALTER TABLE inscripciones ADD COLUMN avance_porcentaje INTEGER NOT NULL DEFAULT 0;
ALTER TABLE inscripciones ADD CONSTRAINT chk_inscripciones_avance CHECK (avance_porcentaje BETWEEN 0 AND 100);

ALTER TABLE usuarios DROP CONSTRAINT chk_usuarios_dni;
ALTER TABLE usuarios ALTER COLUMN dni SET DATA TYPE VARCHAR(12);
ALTER TABLE usuarios ADD CONSTRAINT chk_usuarios_dni CHECK (CHAR_LENGTH(dni) BETWEEN 8 AND 12);

ALTER TABLE bitacora_auditoria DROP CONSTRAINT chk_bitacora_tipo;
ALTER TABLE bitacora_auditoria ADD CONSTRAINT chk_bitacora_tipo CHECK (tipo_evento IN (
    'LOGIN_EXITOSO',
    'LOGIN_FALLIDO',
    'CUENTA_BLOQUEADA',
    'CAMBIO_PASSWORD',
    'SOLICITUD_RECUPERACION',
    'RESTABLECIMIENTO_PASSWORD',
    'CAMBIO_VISTA_ROL',
    'ACCESO_DENEGADO',
    'INICIO_SESION_FALLIDO',
    'ACCESO_NO_AUTORIZADO',
    'CAMBIO_ROL',
    'CAMBIO_CONTRASENA',
    'RESTABLECIMIENTO_CONTRASENA',
    'DESACTIVACION_USUARIO',
    'REACTIVACION_USUARIO',
    'CALIFICACION',
    'CORRECCION_NOTA',
    'EMISION_CONSTANCIA',
    'ALTA_USUARIO',
    'PUBLICACION_CURSO',
    'INSCRIPCION_CURSO'
));

INSERT INTO usuarios (correo, nombre_completo, dni, puesto, activo, cambio_obligatorio)
VALUES (
    'lucia.gomez@dieselmendoza.pe',
    'Lic. Lucía Gómez',
    '72458963',
    'Recepción y Atención al Cliente',
    TRUE,
    FALSE
);

INSERT INTO usuarios_roles (usuario_id, rol_id)
SELECT u.id, r.id
FROM usuarios u
JOIN roles r ON r.codigo = 'ROLE_RECEPCIONISTA'
WHERE u.correo = 'lucia.gomez@dieselmendoza.pe';

INSERT INTO credenciales (usuario_id, hash_contrasena, algoritmo, temporal)
SELECT u.id, '$2a$10$c3fyvLcLbIoE4LVsNOlktOemBG990rzD8RXsmtEWD7.9iWf7Aj0ha', 'BCRYPT', FALSE
FROM usuarios u
WHERE u.correo = 'lucia.gomez@dieselmendoza.pe';

INSERT INTO cursos (codigo, nombre, descripcion, estado, vigencia_meses, nivel, instructor_id, publicado_en)
SELECT 'ATEN-PROT-101',
       'Protocolo Estándar de Recepción, Comunicación de Diagnósticos y Entrega Vehicular',
       'Secuencia de recepción, comunicación del diagnóstico al cliente y entrega del vehículo en el taller de la Sierra Central.',
       'PUBLICADO',
       NULL,
       'NIVEL BASICO',
       u.id,
       CURRENT_TIMESTAMP
FROM usuarios u
WHERE u.correo = 'javier.ramos@dieselmendoza.pe';

INSERT INTO cursos (codigo, nombre, descripcion, estado, vigencia_meses, nivel, instructor_id, publicado_en)
SELECT 'SIST-GEST-102',
       'Operación de la Nueva Aplicación Web de Gestión de Servicios, Clientes y Repuestos',
       'Uso de la aplicación interna para registrar servicios, clientes y repuestos sin interrumpir la atención en mostrador.',
       'PUBLICADO',
       12,
       'NIVEL BASICO',
       u.id,
       CURRENT_TIMESTAMP
FROM usuarios u
WHERE u.correo = 'javier.ramos@dieselmendoza.pe';

INSERT INTO cursos_competencias (curso_id, competencia_id)
SELECT c.id, k.id
FROM cursos c
JOIN competencias k ON k.codigo = 'COMP_PROTOCOLO_RECEPCION'
WHERE c.codigo = 'ATEN-PROT-101';

INSERT INTO cursos_competencias (curso_id, competencia_id)
SELECT c.id, k.id
FROM cursos c
JOIN competencias k ON k.codigo = 'COMP_APP_GESTION'
WHERE c.codigo = 'SIST-GEST-102';

INSERT INTO modulos (curso_id, titulo, descripcion, orden)
SELECT c.id,
       'Recepción y entrega',
       'Protocolo de mostrador desde el ingreso del vehículo hasta la entrega.',
       1
FROM cursos c
WHERE c.codigo = 'ATEN-PROT-101';

INSERT INTO modulos (curso_id, titulo, descripcion, orden)
SELECT c.id,
       'Aplicación de gestión',
       'Operación diaria de servicios, clientes y repuestos.',
       1
FROM cursos c
WHERE c.codigo = 'SIST-GEST-102';

INSERT INTO lecciones (modulo_id, titulo, descripcion, orden, duracion_estimada_min)
SELECT m.id,
       'Recepción del vehículo y comunicación del diagnóstico',
       'Cómo recibir la unidad, registrar la falla reportada y explicar el diagnóstico.',
       1,
       25
FROM modulos m
JOIN cursos c ON c.id = m.curso_id
WHERE c.codigo = 'ATEN-PROT-101';

INSERT INTO lecciones (modulo_id, titulo, descripcion, orden, duracion_estimada_min)
SELECT m.id,
       'Entrega vehicular y cierre con el cliente',
       'Checklist de entrega, conformidad y registro del servicio concluido.',
       2,
       20
FROM modulos m
JOIN cursos c ON c.id = m.curso_id
WHERE c.codigo = 'ATEN-PROT-101';

INSERT INTO lecciones (modulo_id, titulo, descripcion, orden, duracion_estimada_min)
SELECT m.id,
       'Servicios, clientes y repuestos en la aplicación',
       'Alta de orden, consulta de cliente y reserva de repuesto.',
       1,
       30
FROM modulos m
JOIN cursos c ON c.id = m.curso_id
WHERE c.codigo = 'SIST-GEST-102';

INSERT INTO contenidos (
    leccion_id, titulo, tipo, estado, ruta_archivo, enlace_externo, descripcion, descripcion_recurso, palabras_clave, orden, tamanio_bytes
)
SELECT l.id,
       'Ficha de protocolo de recepción',
       'PDF',
       'PUBLICADO',
       '/docs/protocolo-recepcion-101.pdf',
       NULL,
       'Ficha descargable del protocolo de recepción y entrega.',
       'Manual de mostrador para recepción, diagnóstico comunicado y entrega.',
       'recepcion,protocolo,entrega',
       1,
       42000
FROM lecciones l
JOIN modulos m ON m.id = l.modulo_id
JOIN cursos c ON c.id = m.curso_id
WHERE c.codigo = 'ATEN-PROT-101' AND l.orden = 1;

INSERT INTO contenidos (
    leccion_id, titulo, tipo, estado, ruta_archivo, enlace_externo, descripcion, descripcion_recurso, palabras_clave, orden
)
SELECT l.id,
       'Video: comunicación del diagnóstico en mostrador',
       'VIDEO',
       'PUBLICADO',
       NULL,
       'https://www.youtube.com/watch?v=aqz-KE-bpKQ',
       'Demostración breve de cómo explicar el diagnóstico al cliente.',
       'Video de práctica de comunicación en recepción.',
       'video,diagnostico,cliente',
       2
FROM lecciones l
JOIN modulos m ON m.id = l.modulo_id
JOIN cursos c ON c.id = m.curso_id
WHERE c.codigo = 'ATEN-PROT-101' AND l.orden = 1;

INSERT INTO contenidos (
    leccion_id, titulo, tipo, estado, ruta_archivo, enlace_externo, descripcion, descripcion_recurso, palabras_clave, orden
)
SELECT l.id,
       'Documentación de referencia del fabricante',
       'ENLACE',
       'PUBLICADO',
       NULL,
       'https://www.boschaftermarket.com/es/es/',
       'Enlace externo a la documentación de referencia para explicar el trabajo realizado.',
       'Portal de documentación técnica para apoyar la explicación al cliente.',
       'enlace,bosch,documentacion',
       1
FROM lecciones l
JOIN modulos m ON m.id = l.modulo_id
JOIN cursos c ON c.id = m.curso_id
WHERE c.codigo = 'ATEN-PROT-101' AND l.orden = 2;

INSERT INTO contenidos (
    leccion_id, titulo, tipo, estado, ruta_archivo, enlace_externo, descripcion, descripcion_recurso, palabras_clave, orden, tamanio_bytes
)
SELECT l.id,
       'Guía de la aplicación de gestión',
       'PDF',
       'PUBLICADO',
       '/docs/aplicacion-gestion-102.pdf',
       NULL,
       'Guía operativa de servicios, clientes y repuestos.',
       'Manual corto de la aplicación interna del taller.',
       'aplicacion,repuestos,clientes',
       1,
       36000
FROM lecciones l
JOIN modulos m ON m.id = l.modulo_id
JOIN cursos c ON c.id = m.curso_id
WHERE c.codigo = 'SIST-GEST-102';

INSERT INTO contenidos (
    leccion_id, titulo, tipo, estado, ruta_archivo, enlace_externo, descripcion, descripcion_recurso, palabras_clave, orden
)
SELECT l.id,
       'Video: orden de servicio y repuestos',
       'VIDEO',
       'PUBLICADO',
       NULL,
       'https://www.youtube.com/watch?v=aqz-KE-bpKQ',
       'Recorrido de una orden de servicio en la aplicación.',
       'Video de la aplicación de gestión.',
       'video,gestion,repuestos',
       2
FROM lecciones l
JOIN modulos m ON m.id = l.modulo_id
JOIN cursos c ON c.id = m.curso_id
WHERE c.codigo = 'SIST-GEST-102';

INSERT INTO contenidos (
    leccion_id, titulo, tipo, estado, ruta_archivo, enlace_externo, descripcion, descripcion_recurso, palabras_clave, orden
)
SELECT l.id,
       'Acceso a la aplicación de gestión del taller',
       'ENLACE',
       'PUBLICADO',
       NULL,
       'https://gestion.dieselmendoza.pe/servicios',
       'Enlace de trabajo a la aplicación de servicios, clientes y repuestos.',
       'Abre la aplicación interna en una pestaña nueva.',
       'enlace,gestion,servicios',
       3
FROM lecciones l
JOIN modulos m ON m.id = l.modulo_id
JOIN cursos c ON c.id = m.curso_id
WHERE c.codigo = 'SIST-GEST-102';

INSERT INTO inscripciones (curso_id, usuario_id, inscrito_por, origen, estado)
SELECT c.id, alumna.id, instructor.id, 'INDIVIDUAL', 'ACTIVA'
FROM cursos c
JOIN usuarios alumna ON alumna.correo = 'lucia.gomez@dieselmendoza.pe'
JOIN usuarios instructor ON instructor.correo = 'javier.ramos@dieselmendoza.pe'
WHERE c.codigo IN ('ATEN-PROT-101', 'SIST-GEST-102');
