-- Datos de demostración del tablero y ampliación de catálogos que V1 dejó cerrados.
-- El SQL corre en PostgreSQL 16 y en H2 en MODE=PostgreSQL: sin ENUM ni índices parciales.
-- El bloqueo, los intentos y el cambio obligatorio siguen en usuarios (V1), no en credenciales.

ALTER TABLE cursos ADD COLUMN nivel VARCHAR(40) NOT NULL DEFAULT 'NIVEL INTERMEDIO';
ALTER TABLE cursos ADD CONSTRAINT chk_cursos_nivel CHECK (
    nivel IN ('NIVEL BASICO', 'NIVEL INTERMEDIO', 'NIVEL AVANZADO')
);

ALTER TABLE notificaciones DROP CONSTRAINT chk_notificaciones_tipo;
ALTER TABLE notificaciones ADD CONSTRAINT chk_notificaciones_tipo CHECK (tipo IN (
    'CURSO_ASIGNADO',
    'EVALUACION_PENDIENTE',
    'CONSTANCIA_POR_VENCER',
    'LECCION_PUBLICADA',
    'EVALUACION_APROBADA'
));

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
    'EMISION_CONSTANCIA'
));

UPDATE usuarios
SET puesto = 'Jefe de Taller / Técnico Senior',
    actualizado_en = CURRENT_TIMESTAMP
WHERE correo = 'carlos.mendoza@dieselmendoza.pe';

INSERT INTO cursos (codigo, nombre, descripcion, estado, vigencia_meses, nivel, instructor_id, publicado_en)
SELECT 'CRDI-BOSCH-301',
       'Diagnóstico y Calibración de Inyectores Common Rail Bosch CRI / CRIN',
       'Determinación de microfugas, preinyección piloto, cálculo de código IMA/EMA y ajuste micrométrico de toberas en banco EPS 205.',
       'PUBLICADO',
       12,
       'NIVEL AVANZADO',
       u.id,
       CURRENT_TIMESTAMP
FROM usuarios u
WHERE u.correo = 'javier.ramos@dieselmendoza.pe';

INSERT INTO cursos (codigo, nombre, descripcion, estado, vigencia_meses, nivel, instructor_id, publicado_en)
SELECT 'DENSO-HP3-204',
       'Diagnóstico Denso Common Rail G2/G3 y Válvula SCV',
       'Diagnóstico de sistemas Denso Common Rail de segunda y tercera generación, prueba de la válvula SCV y control de presión de riel.',
       'PUBLICADO',
       12,
       'NIVEL INTERMEDIO',
       u.id,
       CURRENT_TIMESTAMP
FROM usuarios u
WHERE u.correo = 'javier.ramos@dieselmendoza.pe';

INSERT INTO cursos (codigo, nombre, descripcion, estado, vigencia_meses, nivel, instructor_id, publicado_en)
SELECT 'SCANIA-HPI-305',
       'Diagnóstico Scania HPI y Fugas en Retorno',
       'Diagnóstico del sistema HPI Scania, localización de fugas en la línea de retorno y verificación de estanqueidad en banco.',
       'PUBLICADO',
       12,
       'NIVEL AVANZADO',
       u.id,
       CURRENT_TIMESTAMP
FROM usuarios u
WHERE u.correo = 'javier.ramos@dieselmendoza.pe';

INSERT INTO cursos_competencias (curso_id, competencia_id)
SELECT c.id, k.id
FROM cursos c
JOIN competencias k ON k.codigo = 'COMP_BOSCH'
WHERE c.codigo = 'CRDI-BOSCH-301';

INSERT INTO cursos_competencias (curso_id, competencia_id)
SELECT c.id, k.id
FROM cursos c
JOIN competencias k ON k.codigo = 'COMP_DENSO'
WHERE c.codigo = 'DENSO-HP3-204';

INSERT INTO cursos_competencias (curso_id, competencia_id)
SELECT c.id, k.id
FROM cursos c
JOIN competencias k ON k.codigo = 'COMP_SCANIA'
WHERE c.codigo = 'SCANIA-HPI-305';

INSERT INTO modulos (curso_id, titulo, descripcion, orden)
SELECT c.id, 'Fundamentos Common Rail CRI/CRIN', 'Arquitectura del sistema, presión de riel y normas de banco EPS 205.', 1
FROM cursos c WHERE c.codigo = 'CRDI-BOSCH-301';

INSERT INTO modulos (curso_id, titulo, descripcion, orden)
SELECT c.id, 'Código IMA/EMA y ajuste de toberas', 'Lectura de códigos de calibración y ajuste micrométrico.', 2
FROM cursos c WHERE c.codigo = 'CRDI-BOSCH-301';

INSERT INTO modulos (curso_id, titulo, descripcion, orden)
SELECT c.id, 'Pruebas de caudal de retorno', 'Medición de retorno en banco y criterios de microfuga.', 3
FROM cursos c WHERE c.codigo = 'CRDI-BOSCH-301';

INSERT INTO modulos (curso_id, titulo, descripcion, orden)
SELECT c.id, 'Sistema Denso G2/G3', 'Generaciones HP3, sensores de riel y válvula SCV.', 1
FROM cursos c WHERE c.codigo = 'DENSO-HP3-204';

INSERT INTO modulos (curso_id, titulo, descripcion, orden)
SELECT c.id, 'Sistema HPI', 'Unidad HPI, línea de retorno y estanqueidad.', 1
FROM cursos c WHERE c.codigo = 'SCANIA-HPI-305';

INSERT INTO lecciones (modulo_id, titulo, descripcion, orden)
SELECT m.id, 'Principios de presión, microfugas y retorno', 'Bases de presión, estanqueidad y caudal de retorno.', 1
FROM modulos m
JOIN cursos c ON c.id = m.curso_id
WHERE c.codigo = 'CRDI-BOSCH-301' AND m.orden = 1;

INSERT INTO lecciones (modulo_id, titulo, descripcion, orden)
SELECT m.id, 'Cálculo de código IMA/EMA', 'Interpretación de códigos y corrección en banco.', 1
FROM modulos m
JOIN cursos c ON c.id = m.curso_id
WHERE c.codigo = 'CRDI-BOSCH-301' AND m.orden = 2;

INSERT INTO lecciones (modulo_id, titulo, descripcion, orden)
SELECT m.id,
       'Módulo 3 • Pruebas de caudal de retorno en banco EPS 205',
       'Secuencia de prueba de retorno, registro de telemetría y criterio de liberación.',
       1
FROM modulos m
JOIN cursos c ON c.id = m.curso_id
WHERE c.codigo = 'CRDI-BOSCH-301' AND m.orden = 3;

INSERT INTO lecciones (modulo_id, titulo, descripcion, orden)
SELECT m.id, 'Válvula SCV y presión de riel', 'Prueba eléctrica e hidráulica de la SCV.', 1
FROM modulos m
JOIN cursos c ON c.id = m.curso_id
WHERE c.codigo = 'DENSO-HP3-204';

INSERT INTO lecciones (modulo_id, titulo, descripcion, orden)
SELECT m.id, 'Fugas en la línea de retorno', 'Localización de fugas y medición de retorno HPI.', 1
FROM modulos m
JOIN cursos c ON c.id = m.curso_id
WHERE c.codigo = 'SCANIA-HPI-305';

INSERT INTO contenidos (leccion_id, titulo, tipo, estado, ruta_archivo, descripcion, palabras_clave, orden, tamanio_bytes)
SELECT l.id,
       'Ficha de banco EPS 205',
       'PDF',
       'PUBLICADO',
       '/docs/ficha-banco-eps205.pdf',
       'Ficha técnica descargable del banco Bosch EPS 205 para la prueba de caudal de retorno.',
       'EPS 205,CRI,CRIN,banco,retorno',
       1,
       48000
FROM lecciones l
JOIN modulos m ON m.id = l.modulo_id
JOIN cursos c ON c.id = m.curso_id
WHERE c.codigo = 'CRDI-BOSCH-301' AND m.orden = 3;

INSERT INTO contenidos_marcas (contenido_id, marca_id)
SELECT ct.id, mk.id
FROM contenidos ct
JOIN marcas mk ON mk.codigo = 'BOSCH'
WHERE ct.titulo = 'Ficha de banco EPS 205';

INSERT INTO inscripciones (curso_id, usuario_id, inscrito_por, origen, estado, inscrito_en)
SELECT c.id, alumno.id, instructor.id, 'INDIVIDUAL', 'ACTIVA', CURRENT_TIMESTAMP - INTERVAL '70' DAY
FROM cursos c
JOIN usuarios alumno ON alumno.correo = 'carlos.mendoza@dieselmendoza.pe'
JOIN usuarios instructor ON instructor.correo = 'javier.ramos@dieselmendoza.pe'
WHERE c.codigo = 'CRDI-BOSCH-301';

INSERT INTO inscripciones (curso_id, usuario_id, inscrito_por, origen, estado, inscrito_en)
SELECT c.id, alumno.id, instructor.id, 'INDIVIDUAL', 'ACTIVA', CURRENT_TIMESTAMP
FROM cursos c
JOIN usuarios alumno ON alumno.correo = 'carlos.mendoza@dieselmendoza.pe'
JOIN usuarios instructor ON instructor.correo = 'javier.ramos@dieselmendoza.pe'
WHERE c.codigo = 'DENSO-HP3-204';

INSERT INTO inscripciones (curso_id, usuario_id, inscrito_por, origen, estado, inscrito_en)
SELECT c.id, alumno.id, instructor.id, 'INDIVIDUAL', 'ACTIVA', CURRENT_TIMESTAMP - INTERVAL '70' DAY
FROM cursos c
JOIN usuarios alumno ON alumno.correo = 'carlos.mendoza@dieselmendoza.pe'
JOIN usuarios instructor ON instructor.correo = 'javier.ramos@dieselmendoza.pe'
WHERE c.codigo = 'SCANIA-HPI-305';

INSERT INTO inscripciones (curso_id, usuario_id, inscrito_por, origen, estado, inscrito_en)
SELECT c.id, alumno.id, instructor.id, 'INDIVIDUAL', 'ACTIVA', CURRENT_TIMESTAMP - INTERVAL '40' DAY
FROM cursos c
JOIN usuarios alumno ON alumno.correo = 'juan.perez@dieselmendoza.pe'
JOIN usuarios instructor ON instructor.correo = 'javier.ramos@dieselmendoza.pe'
WHERE c.codigo IN ('CRDI-BOSCH-301', 'DENSO-HP3-204', 'SCANIA-HPI-305');

INSERT INTO progreso_lecciones (inscripcion_id, leccion_id, completada, porcentaje, completada_en)
SELECT i.id, l.id, TRUE, 100, CURRENT_TIMESTAMP - INTERVAL '20' DAY
FROM inscripciones i
JOIN usuarios u ON u.id = i.usuario_id AND u.correo = 'carlos.mendoza@dieselmendoza.pe'
JOIN cursos c ON c.id = i.curso_id AND c.codigo = 'CRDI-BOSCH-301'
JOIN modulos m ON m.curso_id = c.id AND m.orden = 1
JOIN lecciones l ON l.modulo_id = m.id AND l.orden = 1;

INSERT INTO progreso_lecciones (inscripcion_id, leccion_id, completada, porcentaje, completada_en)
SELECT i.id, l.id, TRUE, 100, CURRENT_TIMESTAMP - INTERVAL '10' DAY
FROM inscripciones i
JOIN usuarios u ON u.id = i.usuario_id AND u.correo = 'carlos.mendoza@dieselmendoza.pe'
JOIN cursos c ON c.id = i.curso_id AND c.codigo = 'CRDI-BOSCH-301'
JOIN modulos m ON m.curso_id = c.id AND m.orden = 2
JOIN lecciones l ON l.modulo_id = m.id AND l.orden = 1;

INSERT INTO progreso_lecciones (inscripcion_id, leccion_id, completada, porcentaje, completada_en)
SELECT i.id, l.id, FALSE, 65, NULL
FROM inscripciones i
JOIN usuarios u ON u.id = i.usuario_id AND u.correo = 'carlos.mendoza@dieselmendoza.pe'
JOIN cursos c ON c.id = i.curso_id AND c.codigo = 'CRDI-BOSCH-301'
JOIN modulos m ON m.curso_id = c.id AND m.orden = 3
JOIN lecciones l ON l.modulo_id = m.id AND l.orden = 1;

INSERT INTO progreso_lecciones (inscripcion_id, leccion_id, completada, porcentaje, completada_en)
SELECT i.id, l.id, FALSE, 20, NULL
FROM inscripciones i
JOIN usuarios u ON u.id = i.usuario_id AND u.correo = 'juan.perez@dieselmendoza.pe'
JOIN cursos c ON c.id = i.curso_id AND c.codigo = 'CRDI-BOSCH-301'
JOIN modulos m ON m.curso_id = c.id AND m.orden = 1
JOIN lecciones l ON l.modulo_id = m.id AND l.orden = 1;

INSERT INTO evaluaciones (
    curso_id, titulo, descripcion, nota_minima, tiempo_limite_minutos, maximo_intentos, estado, creado_por, publicado_en
)
SELECT c.id,
       'Prueba Práctica: Retorno Common Rail',
       'Medición de caudal de retorno en banco EPS 205. La prueba vence 48 horas después de publicarse.',
       14.00, 30, 2, 'PUBLICADA', u.id, CURRENT_TIMESTAMP
FROM cursos c
JOIN usuarios u ON u.correo = 'javier.ramos@dieselmendoza.pe'
WHERE c.codigo = 'CRDI-BOSCH-301';

INSERT INTO evaluaciones (
    curso_id, titulo, descripcion, nota_minima, tiempo_limite_minutos, maximo_intentos, estado, creado_por, publicado_en
)
SELECT c.id,
       'Módulo de Sensores Hall y CKP',
       'Evaluación de sensores Hall y CKP en la línea de combustión.',
       14.00, 30, 2, 'PUBLICADA', u.id, CURRENT_TIMESTAMP - INTERVAL '12' DAY
FROM cursos c
JOIN usuarios u ON u.correo = 'javier.ramos@dieselmendoza.pe'
WHERE c.codigo = 'CRDI-BOSCH-301';

INSERT INTO evaluaciones (
    curso_id, titulo, descripcion, nota_minima, tiempo_limite_minutos, maximo_intentos, estado, creado_por, publicado_en
)
SELECT c.id,
       'Calibración micrométrica de toberas CRI',
       'Ajuste micrométrico y registro de códigos IMA/EMA.',
       14.00, 30, 2, 'PUBLICADA', u.id, CURRENT_TIMESTAMP - INTERVAL '40' DAY
FROM cursos c
JOIN usuarios u ON u.correo = 'javier.ramos@dieselmendoza.pe'
WHERE c.codigo = 'CRDI-BOSCH-301';

INSERT INTO evaluaciones (
    curso_id, titulo, descripcion, nota_minima, tiempo_limite_minutos, maximo_intentos, estado, creado_por, publicado_en
)
SELECT c.id,
       'Diagnóstico de válvula SCV',
       'Prueba de la válvula SCV y de la presión de riel Denso.',
       14.00, 30, 2, 'PUBLICADA', u.id, CURRENT_TIMESTAMP - INTERVAL '30' DAY
FROM cursos c
JOIN usuarios u ON u.correo = 'javier.ramos@dieselmendoza.pe'
WHERE c.codigo = 'DENSO-HP3-204';

INSERT INTO evaluaciones (
    curso_id, titulo, descripcion, nota_minima, tiempo_limite_minutos, maximo_intentos, estado, creado_por, publicado_en
)
SELECT c.id,
       'Fugas de retorno HPI',
       'Localización de fugas y criterio de liberación del sistema HPI.',
       14.00, 30, 2, 'PUBLICADA', u.id, CURRENT_TIMESTAMP - INTERVAL '25' DAY
FROM cursos c
JOIN usuarios u ON u.correo = 'javier.ramos@dieselmendoza.pe'
WHERE c.codigo = 'SCANIA-HPI-305';

INSERT INTO intentos_examen (
    evaluacion_id, usuario_id, numero_intento, estado, nota_final, iniciado_en, enviado_en, calificado_en, limite_en
)
SELECT e.id, u.id, 1, 'APROBADO', 18.00,
       CURRENT_TIMESTAMP - INTERVAL '12' DAY,
       CURRENT_TIMESTAMP - INTERVAL '12' DAY + INTERVAL '20' MINUTE,
       CURRENT_TIMESTAMP - INTERVAL '11' DAY,
       CURRENT_TIMESTAMP - INTERVAL '12' DAY + INTERVAL '30' MINUTE
FROM evaluaciones e
JOIN usuarios u ON u.correo = 'carlos.mendoza@dieselmendoza.pe'
WHERE e.titulo = 'Módulo de Sensores Hall y CKP';

INSERT INTO intentos_examen (
    evaluacion_id, usuario_id, numero_intento, estado, nota_final, iniciado_en, enviado_en, calificado_en, limite_en
)
SELECT e.id, u.id, 1, 'APROBADO', 15.00,
       CURRENT_TIMESTAMP - INTERVAL '40' DAY,
       CURRENT_TIMESTAMP - INTERVAL '40' DAY + INTERVAL '20' MINUTE,
       CURRENT_TIMESTAMP - INTERVAL '39' DAY,
       CURRENT_TIMESTAMP - INTERVAL '40' DAY + INTERVAL '30' MINUTE
FROM evaluaciones e
JOIN usuarios u ON u.correo = 'carlos.mendoza@dieselmendoza.pe'
WHERE e.titulo = 'Calibración micrométrica de toberas CRI';

INSERT INTO intentos_examen (
    evaluacion_id, usuario_id, numero_intento, estado, nota_final, iniciado_en, enviado_en, calificado_en, limite_en
)
SELECT e.id, u.id, 1, 'APROBADO', 16.00,
       CURRENT_TIMESTAMP - INTERVAL '30' DAY,
       CURRENT_TIMESTAMP - INTERVAL '30' DAY + INTERVAL '20' MINUTE,
       CURRENT_TIMESTAMP - INTERVAL '29' DAY,
       CURRENT_TIMESTAMP - INTERVAL '30' DAY + INTERVAL '30' MINUTE
FROM evaluaciones e
JOIN usuarios u ON u.correo = 'carlos.mendoza@dieselmendoza.pe'
WHERE e.titulo = 'Diagnóstico de válvula SCV';

INSERT INTO intentos_examen (
    evaluacion_id, usuario_id, numero_intento, estado, nota_final, iniciado_en, enviado_en, calificado_en, limite_en
)
SELECT e.id, u.id, 1, 'APROBADO', 17.00,
       CURRENT_TIMESTAMP - INTERVAL '25' DAY,
       CURRENT_TIMESTAMP - INTERVAL '25' DAY + INTERVAL '20' MINUTE,
       CURRENT_TIMESTAMP - INTERVAL '24' DAY,
       CURRENT_TIMESTAMP - INTERVAL '25' DAY + INTERVAL '30' MINUTE
FROM evaluaciones e
JOIN usuarios u ON u.correo = 'carlos.mendoza@dieselmendoza.pe'
WHERE e.titulo = 'Fugas de retorno HPI';

INSERT INTO constancias (intento_id, codigo, nota_final, emitida_en, vence_en)
SELECT ie.id, 'LDF-CRDI-HALL-18', 18.00,
       CURRENT_TIMESTAMP - INTERVAL '11' DAY,
       CURRENT_TIMESTAMP + INTERVAL '300' DAY
FROM intentos_examen ie
JOIN evaluaciones e ON e.id = ie.evaluacion_id
JOIN usuarios u ON u.id = ie.usuario_id
WHERE e.titulo = 'Módulo de Sensores Hall y CKP'
  AND u.correo = 'carlos.mendoza@dieselmendoza.pe';

INSERT INTO constancias (intento_id, codigo, nota_final, emitida_en, vence_en)
SELECT ie.id, 'LDF-CRDI-TOB-15', 15.00,
       CURRENT_TIMESTAMP - INTERVAL '39' DAY,
       CURRENT_TIMESTAMP + INTERVAL '280' DAY
FROM intentos_examen ie
JOIN evaluaciones e ON e.id = ie.evaluacion_id
JOIN usuarios u ON u.id = ie.usuario_id
WHERE e.titulo = 'Calibración micrométrica de toberas CRI'
  AND u.correo = 'carlos.mendoza@dieselmendoza.pe';

INSERT INTO constancias (intento_id, codigo, nota_final, emitida_en, vence_en)
SELECT ie.id, 'LDF-DENSO-SCV-16', 16.00,
       CURRENT_TIMESTAMP - INTERVAL '29' DAY,
       CURRENT_TIMESTAMP + INTERVAL '290' DAY
FROM intentos_examen ie
JOIN evaluaciones e ON e.id = ie.evaluacion_id
JOIN usuarios u ON u.id = ie.usuario_id
WHERE e.titulo = 'Diagnóstico de válvula SCV'
  AND u.correo = 'carlos.mendoza@dieselmendoza.pe';

INSERT INTO constancias (intento_id, codigo, nota_final, emitida_en, vence_en)
SELECT ie.id, 'LDF-SCANIA-HPI-17', 17.00,
       CURRENT_TIMESTAMP - INTERVAL '24' DAY,
       CURRENT_TIMESTAMP + INTERVAL '300' DAY
FROM intentos_examen ie
JOIN evaluaciones e ON e.id = ie.evaluacion_id
JOIN usuarios u ON u.id = ie.usuario_id
WHERE e.titulo = 'Fugas de retorno HPI'
  AND u.correo = 'carlos.mendoza@dieselmendoza.pe';

INSERT INTO notificaciones (usuario_id, tipo, titulo, mensaje, leida, creada_en)
SELECT u.id,
       'LECCION_PUBLICADA',
       'Nueva lección subida',
       'Ing. Javier Ramos actualizó las tablas de precargas para bombas CP3.',
       FALSE,
       CURRENT_TIMESTAMP - INTERVAL '45' MINUTE
FROM usuarios u
WHERE u.correo = 'carlos.mendoza@dieselmendoza.pe';

INSERT INTO notificaciones (usuario_id, tipo, titulo, mensaje, leida, creada_en)
SELECT u.id,
       'CONSTANCIA_POR_VENCER',
       'Renovación Bosch en 15 días',
       'Tu acreditación técnica de calibrador CRI expira el 30 de abril.',
       FALSE,
       CURRENT_TIMESTAMP - INTERVAL '2' DAY
FROM usuarios u
WHERE u.correo = 'carlos.mendoza@dieselmendoza.pe';

INSERT INTO notificaciones (usuario_id, tipo, titulo, mensaje, leida, creada_en)
SELECT u.id,
       'EVALUACION_APROBADA',
       'Evaluación Aprobada: 18/20',
       'Módulo de Sensores Hall y CKP en línea de combustión.',
       FALSE,
       CAST(SUBSTRING(CAST((CURRENT_TIMESTAMP - INTERVAL '1' DAY) AS VARCHAR) FROM 1 FOR 10) || ' 17:15:00' AS TIMESTAMP)
FROM usuarios u
WHERE u.correo = 'carlos.mendoza@dieselmendoza.pe';
