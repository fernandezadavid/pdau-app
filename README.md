# pdau-app

API REST de tareas para la Tarea UT2.1 de PDAU. Spring Boot 4, Java 17, PostgreSQL, Flyway y seguridad HTTP Basic con BCrypt.

```text
Requisitos
- Java 17 o superior.
- PostgreSQL (yo usé la 17.12) y el cliente psql.
- Maven no hace falta: el proyecto trae el Maven Wrapper (mvnw).

Cómo arrancarlo
1. Crear el usuario y la base de datos (como superusuario de PostgreSQL):
     CREATE ROLE pdau LOGIN PASSWORD 'tu_clave';
     CREATE DATABASE pdau OWNER pdau;
2. En la raíz del proyecto, copiar .env.example como .env (es un archivo oculto) y poner las claves.
   En DB_PASSWORD va la misma clave del paso 1.
     cp .env.example .env
3. Cargar las variables y arrancar:
     set -a; source .env; set +a
     ./mvnw spring-boot:run
   Flyway crea la tabla tarea y mete 3 tareas de ejemplo en el primer arranque.
4. Probar:
     http://localhost:8080/                -> ruta principal
     http://localhost:8080/api/tareas      -> listado (público)
     http://localhost:8080/swagger-ui.html -> documentación interactiva
   POST, PUT, PATCH y DELETE piden el usuario y la clave de APP_ADMIN_USER y APP_ADMIN_PASSWORD.

Tests
  Yo los lancé contra una base de datos aparte para no tocar los datos de la aplicación.
  Crearla una vez (como superusuario de PostgreSQL):
     CREATE DATABASE pdau_prueba OWNER pdau;
  Después, con las variables del .env ya cargadas (paso 3):
     export DB_URL=jdbc:postgresql://localhost:5432/pdau_prueba
     ./mvnw test
  Salen 5 tests y ninguno falla. Cada test borra lo que crea.
```
