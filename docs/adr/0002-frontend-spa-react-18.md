# ADR 0002 — Frontend SPA en React 18

## Estado

Aceptado. Refleja `frontend/package.json` y el empaquetado de `./build-para-azure.sh`.

## Decisión

La interfaz es una SPA de React 18.3, Vite 6 y Tailwind CSS 3. El enrutado es React Router 6. El cliente llama a `/api/**` con credenciales de sesión. El build de Vite se copia a `src/main/resources/static` y Spring Boot lo sirve en el puerto 8080. No hay Thymeleaf ni Bootstrap.

## Consecuencia

Un solo artefacto JAR publica la SPA y la API. El informe no debe describir vistas de servidor ni un frontend separado en producción.
