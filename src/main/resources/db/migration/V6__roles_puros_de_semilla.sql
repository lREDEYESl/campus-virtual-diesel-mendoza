-- Cada cuenta de demostración conserva un único rol.

DELETE FROM usuarios_roles ur
USING usuarios u, roles r
WHERE ur.usuario_id = u.id
  AND ur.rol_id = r.id
  AND u.correo = 'carlos.mendoza@dieselmendoza.pe'
  AND r.codigo <> 'ROLE_ADMIN';

DELETE FROM usuarios_roles ur
USING usuarios u, roles r
WHERE ur.usuario_id = u.id
  AND ur.rol_id = r.id
  AND u.correo = 'javier.ramos@dieselmendoza.pe'
  AND r.codigo <> 'ROLE_INSTRUCTOR';

DELETE FROM usuarios_roles ur
USING usuarios u, roles r
WHERE ur.usuario_id = u.id
  AND ur.rol_id = r.id
  AND u.correo = 'juan.perez@dieselmendoza.pe'
  AND r.codigo <> 'ROLE_TECNICO';

DELETE FROM usuarios_roles ur
USING usuarios u, roles r
WHERE ur.usuario_id = u.id
  AND ur.rol_id = r.id
  AND u.correo = 'lucia.gomez@dieselmendoza.pe'
  AND r.codigo <> 'ROLE_RECEPCIONISTA';
