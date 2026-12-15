**Campus Virtual Laboratorio Diesel Mendoza**  
LMS del personal de atención, diagnóstico y servicio técnico de Laboratorio Diesel Mendoza (San Agustín de Cajas, Huancayo). Monolito modular: API REST en Spring Boot que sirve además el SPA de React compilado.  
Cátedra de Arquitectura de Software, Universidad Peruana Los Andes, ciclo 2026-II.  
**Stack**  
- Backend: Java 21, Spring Boot 3.4.3, Spring Security (sesión), Spring Data JPA + JdbcTemplate, Flyway, OpenPDF + ZXing  
- Base de datos: PostgreSQL 16 (dev/Azure), H2 en modo PostgreSQL para pruebas  
- Frontend (`frontend/`): React 18, Vite 6, React Router 6, Tailwind CSS 3, framer-motion, recharts, sonner, lucide-react  
**Estructura**  
```  
src/main/java/.../campus   academico · auditoria · certificacion · evaluaciones · notificaciones · usuarios · shared  
 src/main/resources/static  SPA compilado (generado desde frontend/dist)  
 frontend/src               api · context · hooks · constants · components/{ui,layout,charts} · pages/{auth,public,admin,instructor,student}  
   
```  
**Ejecución local**  
```  
docker compose -f docker/docker-compose.yml up -d   # PostgreSQL 16 + Mailpit + app (perfil dev)  
 ./build-para-azure.sh                # npm install/build, copia a static y mvn package  
 java -jar target/campus-virtual-0.1.0-SNAPSHOT.jar  
   
```  
Aplicación en `http://localhost:8080`. Perfil por defecto `dev` (ver `.env.example`). Desarrollo del frontend con recarga en caliente: `npm --prefix frontend run dev` (proxy a `:8080`).  
**Usuarios de la semilla**  
  
|  |  |  
| - | - |  
| **Correo** |  **Rol** |  
| [carlos.mendoza@dieselmendoza.pe](mailto:carlos.mendoza@dieselmendoza.pe "mailto:carlos.mendoza@dieselmendoza.pe") |  Administrador |  
| [javier.ramos@dieselmendoza.pe](mailto:javier.ramos@dieselmendoza.pe "mailto:javier.ramos@dieselmendoza.pe") |  Instructor |  
| [juan.perez@dieselmendoza.pe](mailto:juan.perez@dieselmendoza.pe "mailto:juan.perez@dieselmendoza.pe") |  Técnico |  
| [nuevo.tecnico@dieselmendoza.pe](mailto:nuevo.tecnico@dieselmendoza.pe "mailto:nuevo.tecnico@dieselmendoza.pe") |  Técnico (cambio de clave obligatorio) |  
  
   
**Pruebas**  
```  
mvn test  
   
```  
