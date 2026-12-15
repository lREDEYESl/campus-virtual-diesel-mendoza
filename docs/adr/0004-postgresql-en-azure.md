# ADR 0004 — PostgreSQL 16 como único motor

## Estado

Aceptado. Refleja `pom.xml`, `application-dev.yml` y `application-azure.yml`.

## Decisión

El único motor de datos es PostgreSQL 16, driver `org.postgresql.Driver` y módulo Flyway `flyway-database-postgresql`.

- Desarrollo: `jdbc:postgresql://localhost:5432/campus_diesel_db`, usuario `diesel_admin`, perfil `dev`.
- Azure: perfil `azure`, host `AZURE_DB_HOST`, base `campus_diesel_db`, `sslmode=require`. El servidor flexible es `psqlcdmnorthcentralus` en el grupo `rg-campus-diesel`.
- Pruebas: H2 en memoria con `MODE=PostgreSQL` (`application-test.yml`). No es el motor de producción.

Hay un único esquema `public`. Las tablas y columnas permanecen en plural. `constancias` conserva `usuario_id` y `curso_id`.

## Consecuencia

No hay dependencia ni URL de SQL Server en la configuración activa. El informe no debe citar Azure SQL ni `sql-diesel-mendoza-hyo` como base del LMS actual.
