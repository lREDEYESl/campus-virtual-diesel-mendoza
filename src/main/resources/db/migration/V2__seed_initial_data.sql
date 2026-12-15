-- Semilla de presentacion del taller. La clave de los cuatro usuarios es Taller2026!
-- Hash BCrypt ($2a$, costo 10), identico para la semilla y verificable con BCryptPasswordEncoder.

INSERT INTO roles (codigo, nombre, nivel, descripcion) VALUES
    ('ROLE_ADMIN', 'Administrador', 4, 'Gestiona usuarios, roles, reportes y la bitacora del campus.'),
    ('ROLE_INSTRUCTOR', 'Instructor', 3, 'Crea cursos, contenidos y evaluaciones del laboratorio.'),
    ('ROLE_TECNICO', 'Técnico Operativo', 2, 'Cursa contenidos técnicos y rinde evaluaciones.'),
    ('ROLE_RECEPCIONISTA', 'Recepcionista', 1, 'Cursa protocolos de atencion y la aplicacion de gestion.');

INSERT INTO usuarios (correo, nombre_completo, dni, puesto, cambio_obligatorio) VALUES
    ('carlos.mendoza@dieselmendoza.pe', 'Ing. Carlos Mendoza', '20045120', 'Jefe de Taller / Administrador General', FALSE),
    ('javier.ramos@dieselmendoza.pe', 'Ing. Javier Ramos', '41258963', 'Instructor de Banco de Inyectores', FALSE),
    ('juan.perez@dieselmendoza.pe', 'Mecánico Juan Pérez', '45896321', 'Banco de Inyectores', FALSE),
    ('nuevo.tecnico@dieselmendoza.pe', 'Téc. Mario Huamán', '70124589', 'Diagnóstico Electrónico', TRUE);

INSERT INTO usuarios_roles (usuario_id, rol_id)
SELECT u.id, r.id
FROM usuarios u
JOIN roles r ON r.codigo IN ('ROLE_ADMIN', 'ROLE_INSTRUCTOR', 'ROLE_TECNICO')
WHERE u.correo = 'carlos.mendoza@dieselmendoza.pe';

INSERT INTO usuarios_roles (usuario_id, rol_id)
SELECT u.id, r.id
FROM usuarios u
JOIN roles r ON r.codigo = 'ROLE_INSTRUCTOR'
WHERE u.correo = 'javier.ramos@dieselmendoza.pe';

INSERT INTO usuarios_roles (usuario_id, rol_id)
SELECT u.id, r.id
FROM usuarios u
JOIN roles r ON r.codigo = 'ROLE_TECNICO'
WHERE u.correo = 'juan.perez@dieselmendoza.pe';

INSERT INTO usuarios_roles (usuario_id, rol_id)
SELECT u.id, r.id
FROM usuarios u
JOIN roles r ON r.codigo = 'ROLE_TECNICO'
WHERE u.correo = 'nuevo.tecnico@dieselmendoza.pe';

INSERT INTO credenciales (usuario_id, hash_contrasena, algoritmo, temporal)
SELECT u.id, '$2a$10$c3fyvLcLbIoE4LVsNOlktOemBG990rzD8RXsmtEWD7.9iWf7Aj0ha', 'BCRYPT', FALSE
FROM usuarios u;

INSERT INTO marcas (codigo, nombre, tipo) VALUES
    ('BOSCH', 'BOSCH', 'SISTEMA_INYECCION'),
    ('DENSO', 'DENSO', 'SISTEMA_INYECCION'),
    ('DELPHI', 'DELPHI', 'SISTEMA_INYECCION'),
    ('STANADYNE', 'STANADYNE', 'SISTEMA_INYECCION'),
    ('CATERPILLAR', 'CATERPILLAR', 'SISTEMA_INYECCION'),
    ('ZEXEL', 'ZEXEL', 'SISTEMA_INYECCION'),
    ('TOYOTA', 'Toyota', 'VEHICULO'),
    ('SCANIA', 'Scania', 'VEHICULO'),
    ('VOLVO_FMX', 'Volvo FMX', 'VEHICULO'),
    ('MERCEDES_BENZ_ACTROS', 'Mercedes-Benz Actros', 'VEHICULO'),
    ('CUMMINS_ISX', 'Cummins ISX', 'VEHICULO'),
    ('IVECO_TRAKKER', 'Iveco Trakker', 'VEHICULO'),
    ('JAC_MOTORS', 'JAC Motors', 'VEHICULO'),
    ('FOTON_AUMAN', 'Foton Auman', 'VEHICULO');

INSERT INTO competencias (codigo, nombre, descripcion, tipo, marca_id)
SELECT 'COMP_BOSCH', 'Sistemas de inyección BOSCH', 'Diagnóstico y reparación de sistemas de inyección BOSCH.', 'SISTEMA_INYECCION', m.id
FROM marcas m WHERE m.codigo = 'BOSCH';

INSERT INTO competencias (codigo, nombre, descripcion, tipo, marca_id)
SELECT 'COMP_DENSO', 'Sistemas de inyección DENSO', 'Diagnóstico y reparación de sistemas de inyección DENSO.', 'SISTEMA_INYECCION', m.id
FROM marcas m WHERE m.codigo = 'DENSO';

INSERT INTO competencias (codigo, nombre, descripcion, tipo, marca_id)
SELECT 'COMP_DELPHI', 'Sistemas de inyección DELPHI', 'Diagnóstico y reparación de sistemas de inyección DELPHI.', 'SISTEMA_INYECCION', m.id
FROM marcas m WHERE m.codigo = 'DELPHI';

INSERT INTO competencias (codigo, nombre, descripcion, tipo, marca_id)
SELECT 'COMP_STANADYNE', 'Sistemas de inyección STANADYNE', 'Diagnóstico y reparación de sistemas de inyección STANADYNE.', 'SISTEMA_INYECCION', m.id
FROM marcas m WHERE m.codigo = 'STANADYNE';

INSERT INTO competencias (codigo, nombre, descripcion, tipo, marca_id)
SELECT 'COMP_CATERPILLAR', 'Sistemas de inyección CATERPILLAR', 'Diagnóstico y reparación de sistemas de inyección CATERPILLAR.', 'SISTEMA_INYECCION', m.id
FROM marcas m WHERE m.codigo = 'CATERPILLAR';

INSERT INTO competencias (codigo, nombre, descripcion, tipo, marca_id)
SELECT 'COMP_ZEXEL', 'Sistemas de inyección ZEXEL', 'Diagnóstico y reparación de sistemas de inyección ZEXEL.', 'SISTEMA_INYECCION', m.id
FROM marcas m WHERE m.codigo = 'ZEXEL';

INSERT INTO competencias (codigo, nombre, descripcion, tipo, marca_id)
SELECT 'COMP_TOYOTA', 'Marca vehicular Toyota', 'Procedimientos de diagnóstico y servicio para vehículos Toyota.', 'MARCA_VEHICULAR', m.id
FROM marcas m WHERE m.codigo = 'TOYOTA';

INSERT INTO competencias (codigo, nombre, descripcion, tipo, marca_id)
SELECT 'COMP_SCANIA', 'Marca vehicular Scania', 'Procedimientos de diagnóstico y servicio para vehículos Scania.', 'MARCA_VEHICULAR', m.id
FROM marcas m WHERE m.codigo = 'SCANIA';

INSERT INTO competencias (codigo, nombre, descripcion, tipo, marca_id)
SELECT 'COMP_VOLVO_FMX', 'Marca vehicular Volvo FMX', 'Procedimientos de diagnóstico y servicio para Volvo FMX.', 'MARCA_VEHICULAR', m.id
FROM marcas m WHERE m.codigo = 'VOLVO_FMX';

INSERT INTO competencias (codigo, nombre, descripcion, tipo, marca_id)
SELECT 'COMP_MB_ACTROS', 'Marca vehicular Mercedes-Benz Actros', 'Procedimientos de diagnóstico y servicio para Mercedes-Benz Actros.', 'MARCA_VEHICULAR', m.id
FROM marcas m WHERE m.codigo = 'MERCEDES_BENZ_ACTROS';

INSERT INTO competencias (codigo, nombre, descripcion, tipo, marca_id)
SELECT 'COMP_CUMMINS_ISX', 'Marca vehicular Cummins ISX', 'Procedimientos de diagnóstico y servicio para Cummins ISX.', 'MARCA_VEHICULAR', m.id
FROM marcas m WHERE m.codigo = 'CUMMINS_ISX';

INSERT INTO competencias (codigo, nombre, descripcion, tipo, marca_id)
SELECT 'COMP_IVECO_TRAKKER', 'Marca vehicular Iveco Trakker', 'Procedimientos de diagnóstico y servicio para Iveco Trakker.', 'MARCA_VEHICULAR', m.id
FROM marcas m WHERE m.codigo = 'IVECO_TRAKKER';

INSERT INTO competencias (codigo, nombre, descripcion, tipo, marca_id)
SELECT 'COMP_JAC', 'Marca vehicular JAC Motors', 'Procedimientos de diagnóstico y servicio para JAC Motors.', 'MARCA_VEHICULAR', m.id
FROM marcas m WHERE m.codigo = 'JAC_MOTORS';

INSERT INTO competencias (codigo, nombre, descripcion, tipo, marca_id)
SELECT 'COMP_FOTON_AUMAN', 'Marca vehicular Foton Auman', 'Procedimientos de diagnóstico y servicio para Foton Auman.', 'MARCA_VEHICULAR', m.id
FROM marcas m WHERE m.codigo = 'FOTON_AUMAN';

INSERT INTO competencias (codigo, nombre, descripcion, tipo, marca_id) VALUES
    (
        'COMP_PROTOCOLO_RECEPCION',
        'Protocolo de Recepción y Entrega de Vehículos',
        'Atención homogénea desde la recepción del vehículo hasta su entrega.',
        'PROTOCOLO_ATENCION',
        NULL
    ),
    (
        'COMP_APP_GESTION',
        'Operación de Aplicación Web de Gestión y Repuestos',
        'Uso de la aplicación de gestión: clientes, repuestos y reportes.',
        'SISTEMA_INTERNO',
        NULL
    );
