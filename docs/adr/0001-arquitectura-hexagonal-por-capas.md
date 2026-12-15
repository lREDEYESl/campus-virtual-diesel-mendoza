# ADR 0001 — Arquitectura hexagonal organizada por capas

## Estado

Aceptado. Refleja el código en `src/main/java/pe/com/dieselmendoza/campus`.

## Decisión

El backend es un monolito modular con arquitectura hexagonal organizada por capas, no por contextos de negocio en paquetes separados:

- `domain/`: modelos, excepciones y puertos (`domain/port/in`, `domain/port/out`). Sin Spring ni JDBC.
- `application/service/`: casos de uso que implementan los puertos de entrada y delegan en los de salida.
- `infrastructure/`: adaptadores web (`adapter/in/web`), persistencia JDBC y JPA (`adapter/out/persistence`), seguridad y configuración.

Las dependencias apuntan hacia `domain`. Los controladores no contienen reglas de negocio.

## Consecuencia

No se mueven ni se renombran estos paquetes. El informe debe describir esta estructura y no una división por bounded contexts (`usuarios/`, `academico/`, etc.), que ya no es el árbol del código.
