# ADR 0003 — Persistencia JDBC y migraciones Flyway

## Estado

Aceptado. Refleja los adaptadores `*PersistenceAdapter` y `src/main/resources/db/migration`.

## Decisión

Las consultas y escrituras de negocio usan `JdbcTemplate`. El esquema lo posee Flyway (`V1` a `V11`). En Azure, `spring.jpa.hibernate.ddl-auto` es `none`. Hibernate no crea ni altera tablas en ese perfil.

Existen entidades `@Entity` y la dependencia `spring-boot-starter-data-jpa` para mapeo puntual (por ejemplo constancias y el arranque de pruebas con H2). No son el mecanismo que define el esquema de producción ni reemplazan a los adaptadores JDBC.

## Consecuencia

El informe debe decir JDBC + Flyway. No debe decir que el acceso a datos es solo Spring Data JPA ni que Hibernate genera el esquema en Azure.
