# pdau-app

API REST de tareas para PDAU. La hice en la Tarea UT2.1 y en la UT2.2 le añadí login con JWT para usarla desde mi cliente en React ([pdau-cliente](https://github.com/fernandezadavid/pdau-cliente)).

Spring Boot 4, Java 17, PostgreSQL, Flyway y Spring Security con tokens JWT y BCrypt. Los cambios de la UT2.2 están explicados en [CAMBIOS_UT2_2.md](CAMBIOS_UT2_2.md).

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
   APP_JWT_SECRET es la clave con la que se firman los tokens. Tiene que tener 32 caracteres
   como mínimo. Yo la generé así:
     python3 -c "import secrets; print(secrets.token_urlsafe(48))"
     cp .env.example .env
3. Cargar las variables y arrancar:
     set -a; source .env; set +a
     ./mvnw spring-boot:run
   Flyway crea la tabla tarea y mete 3 tareas de ejemplo en el primer arranque.
4. Probar:
     http://localhost:8080/                -> ruta principal
     http://localhost:8080/api/tareas      -> listado (público)
     http://localhost:8080/swagger-ui.html -> documentación interactiva

Login con JWT
  POST /api/auth/login con {"usuario": "...", "password": "..."} devuelve un token.
  El usuario y la clave son los de APP_ADMIN_USER y APP_ADMIN_PASSWORD.
  POST, PUT, PATCH y DELETE piden la cabecera:
     Authorization: Bearer <token>
  El token caduca a los APP_JWT_MINUTOS minutos (30 si no se pone nada).
  GET /api/auth/yo dice de quién es el token y sirve para comprobar si sigue valiendo.
  En Swagger se usa el botón Authorize y se pega el token.

Tests
  Yo los lancé contra una base de datos aparte para no tocar los datos de la aplicación.
  Crearla una vez (como superusuario de PostgreSQL):
     CREATE DATABASE pdau_prueba OWNER pdau;
  Después, con las variables del .env ya cargadas (paso 3):
     export DB_URL=jdbc:postgresql://localhost:5432/pdau_prueba
     ./mvnw test
  Salen 14 tests y ninguno falla (9 del login y los tokens, 4 de las tareas y el de arranque).
  Cada test borra lo que crea.
```
