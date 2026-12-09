# Cambios en el servidor para la UT2.2

En la UT2.2 hice un cliente en React ([pdau-cliente](https://github.com/fernandezadavid/pdau-cliente)) que usa esta API. Para que el cliente tuviera un login de verdad cambié la autenticación HTTP Basic de la UT2.1 por tokens JWT. El resto de la API (rutas de tareas, base de datos, migraciones y middleware) sigue igual.

No he tocado las migraciones V1 y V2 de Flyway. No hizo falta una V3 porque la tabla `tarea` no cambia y el usuario sigue llegando por variables de entorno.

## Archivos nuevos

| Archivo | Para qué |
|---|---|
| `src/main/java/es/dam/pdau/auth/AuthController.java` | `POST /api/auth/login` (usuario y contraseña, devuelve el token) y `GET /api/auth/yo` (quién es el dueño del token). |
| `src/main/java/es/dam/pdau/auth/TokenService.java` | Crea el JWT firmado con HS256. Lleva emisor, usuario, fecha de creación, caducidad y roles. |
| `src/main/java/es/dam/pdau/auth/dto/LoginRequest.java` | Cuerpo del login, validado con Bean Validation. |
| `src/main/java/es/dam/pdau/auth/dto/LoginResponse.java` | Respuesta del login: token, tipo, caducidad, usuario y roles. |
| `src/main/java/es/dam/pdau/auth/dto/UsuarioActual.java` | Respuesta de `/api/auth/yo`. |
| `src/test/java/es/dam/pdau/AuthApiTests.java` | 9 tests del login y de los tokens (correcto, clave mala, token manipulado, caducado, firmado con otra clave...). |

## Archivos modificados

| Archivo | Qué cambié y por qué |
|---|---|
| `pom.xml` | Añado `spring-boot-starter-security-oauth2-resource-server`, que trae lo necesario para firmar y validar JWT. |
| `config/SeguridadConfig.java` | Quito `httpBasic()` y pongo `oauth2ResourceServer().jwt()`. Añado el `AuthenticationManager` para el login, el codificador y el decodificador de JWT (que comprueba firma, caducidad y emisor) y el conversor que lee los roles del token. La respuesta 401 ahora lleva `WWW-Authenticate: Bearer`, porque con `Basic` el navegador sacaría su propia ventana de login encima del cliente. |
| `web/ManejadorErrores.java` | Un login con datos incorrectos devuelve 401 "Usuario o contraseña incorrectos" en vez de caer en el error 500 genérico. |
| `application.properties` | `app.jwt.secreto` (variable `APP_JWT_SECRET`, sin valor por defecto) y `app.jwt.minutos` (`APP_JWT_MINUTOS`, 30 por defecto). |
| `.env.example` | Las dos variables nuevas del JWT. |
| `config/OpenApiConfig.java` y `tarea/TareaController.java` | Swagger pasa de esquema `basicAuth` a `bearerAuth`, así el botón Authorize pide el token. |
| `src/test/java/es/dam/pdau/TareaApiTests.java` | Los tests de escritura ahora hacen login y mandan el token en vez de usuario y contraseña. |

## Lo que no cambié

- CORS ya permitía `http://localhost:5173`, que es el puerto de Vite, y las cabeceras `Authorization` y `Content-Type`. No hizo falta tocarlo.
- Las lecturas (`GET /api/tareas`) siguen siendo públicas. Las escrituras piden un token de un usuario con rol `ADMIN`.
- La clave del token nunca va en el código ni en el repositorio. Si falta o tiene menos de 32 caracteres, la aplicación no arranca.
