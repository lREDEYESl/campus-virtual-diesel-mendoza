# ADR 0005 — Seguridad con Spring Security

## Estado

Aceptado. Refleja `infrastructure/config/SecurityConfig.java`.

## Decisión

La sesión es por cookie HTTP. El login está en `/api/auth/**`. CSRF protege las mutaciones, salvo el login. Las rutas quedan así:

- `/api/admin/**`: `ROLE_ADMIN`
- `/api/instructor/**`: `ROLE_INSTRUCTOR`
- `/api/aula/**`: `ROLE_TECNICO` y `ROLE_RECEPCIONISTA`
- SPA (GET/HEAD fuera de `/api`): pública, para que el enrutador de React reciba `index.html`

Controles alineados a OWASP: cookies `HttpOnly` y `SameSite=Lax` (y `Secure` en Azure), cabeceras de contenido, política de referencia, CSP, límite de intentos de acceso y sin traza en las respuestas de error. No hay autorregistro.

## Consecuencia

El rol lo resuelve el backend. La interfaz no ofrece un selector manual de rol.
