# Explora Mocoa

**Backend para la gestión de información turística de Mocoa, Putumayo.**

Explora Mocoa es una aplicación desarrollada con Java y Spring Boot que permite gestionar información turística, usuarios, lugares, servicios, comidas y otras funcionalidades relacionadas con la actividad turística.

## 1. Tecnologías utilizadas

- Java 17.
- Spring Boot.
- Maven.
- MySQL.
- Spring Data JPA.
- Spring Security.
- JWT para autenticación.
- BCrypt para protección de contraseñas.
- Postman para pruebas de API.

## 2. Requisitos previos

Antes de ejecutar el proyecto, instalar:

- JDK 17.
- MySQL Server.
- Git.
- Postman.

## 3. Clonar el repositorio

```bash
git clone https://github.com/ExploraMocoa/explora-mocoa.git
cd explora-mocoa
```

## 4. Configuración de variables de entorno

Crear una copia del archivo de ejemplo:

```powershell
Copy-Item .env.example .env
```

Configurar las siguientes variables en el archivo `.env`:

| Variable | Descripción |
|---|---|
| DB_URL | Dirección de conexión a MySQL |
| DB_USERNAME | Usuario de MySQL |
| DB_PASSWORD | Contraseña de MySQL |
| JWT_SECRET | Clave privada para firmar tokens |
| JWT_EXPIRATION | Tiempo de expiración del token |
| ADMIN_NAME | Nombre del administrador inicial |
| ADMIN_EMAIL | Correo del administrador |
| ADMIN_PASSWORD | Contraseña del administrador |

No publicar el archivo `.env` ni compartir contraseñas, tokens o claves privadas.

## 5. Base de datos

La aplicación utiliza MySQL.

El nombre predeterminado de la base de datos es `explora_mocoa`.

Antes de ejecutar la aplicación:

1. Verificar que MySQL esté iniciado.
2. Crear la base de datos configurada en `DB_URL`.
3. Comprobar las credenciales de conexión.
4. Verificar que las variables del archivo `.env` estén correctamente configuradas.

## 6. Cómo funciona el flujo completo (ejemplo)

### 6.1 Arranque por primera vez

1. Spring crea el `PasswordEncoder` basado en BCrypt y los demás componentes.
2. `DataInitializer.run()` inicializa los roles y el usuario administrador, de acuerdo con la configuración del proyecto.
3. La aplicación queda lista para recibir solicitudes de autenticación.

Las credenciales del administrador deben configurarse localmente mediante las variables de entorno correspondientes. No deben incluirse contraseñas reales en este documento ni en el repositorio.

### 6.2 Registro de turista

```http
POST /api/auth/register
Content-Type: application/json
```

Ejemplo de solicitud:

```json
{
  "nombre": "Usuario de prueba",
  "correo": "usuario@ejemplo.com",
  "contrasena": "<CONTRASENA_DE_PRUEBA>"
}
```

La respuesta contiene los datos del usuario y un token JWT. La contraseña se almacena utilizando BCrypt y no debe exponerse en las respuestas JSON.

### 6.3 Login

```http
POST /api/auth/login
Content-Type: application/json
```

Ejemplo de solicitud:

```json
{
  "correo": "<CORREO_CONFIGURADO>",
  "contrasena": "<CONTRASENA_CONFIGURADA>"
}
```

Una autenticación correcta devuelve un token JWT y los datos correspondientes al usuario autenticado. Las credenciales incorrectas producen una respuesta HTTP 401.

No se deben publicar contraseñas, tokens JWT ni datos privados de usuarios.

### 6.4 Consumir una ruta protegida

```http
GET /api/usuarios
Authorization: Bearer <TOKEN_JWT>
```

Flujo de autenticación:

1. `JwtAuthenticationFilter` extrae y valida el token.
2. `CustomUserDetailsService` reconstruye la identidad y los permisos del usuario.
3. `SecurityConfig` verifica el rol requerido para la ruta.
4. Si el usuario tiene permisos, la solicitud continúa.
5. Sin autenticación válida se responde HTTP 401. Con un rol insuficiente se responde HTTP 403.

---

## 7. Cómo probar rápidamente

1. Crear la base de datos si todavía no existe: `CREATE DATABASE explora_mocoa;`.
2. Configurar las variables locales en `.env`, tomando como referencia `.env.example`.
3. Iniciar el proyecto con `.\mvnw.cmd spring-boot:run` o desde el IDE.
4. Verificar que la aplicación inicie correctamente y que la configuración del administrador se haya aplicado.
5. Iniciar sesión mediante `POST /api/auth/login`, utilizando las credenciales configuradas localmente.
6. Copiar el token recibido y enviarlo en el encabezado `Authorization: Bearer <TOKEN_JWT>`.
7. Probar `GET /api/usuarios` con un usuario ADMIN: debe permitir el acceso.
8. Probar una ruta protegida sin token: debe responder HTTP 401.
9. Probar una ruta de administración con un usuario de rol TURISTA: debe responder HTTP 403.
10. Ver

## 7. Módulos del sistema

El proyecto contempla los siguientes módulos:

| Módulo | Descripción general |
|---|---|
| Autenticación | Registro e inicio de sesión de usuarios. |
| Usuarios y roles | Gestión de usuarios y control de permisos. |
| Categorías | Organización de información turística. |
| Lugares turísticos | Gestión de lugares y atractivos turísticos. |
| Comidas | Gestión de la oferta gastronómica. |
| Servicios | Gestión de servicios turísticos asociados a lugares. |
| Eventos | Gestión de eventos turísticos. |
| Reseñas | Registro y gestión de opiniones de los usuarios. |
| Órdenes | Gestión de órdenes. |
| Ítems de órdenes | Gestión de los elementos asociados a las órdenes. |
| Clima | Información pendiente de documentar una vez confirmada la integración realizada por Valery. |

## 8. Ejecución del proyecto

Desde la carpeta raíz del proyecto, en Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

La aplicación utiliza el puerto configurado en Spring Boot, normalmente `8080`.

## 9. Endpoints del módulo de Comidas

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/comidas` | Listar comidas. |
| GET | `/api/comidas/{id}` | Consultar una comida. |
| POST | `/api/comidas` | Crear una comida. |
| PUT | `/api/comidas/{id}` | Actualizar una comida. |
| DELETE | `/api/comidas/{id}` | Eliminar una comida. |

Ejemplo de creación:

```json
{
  "nombre": "Maito de pescado",
  "descripcion": "Plato tradicional",
  "tipo": "Comida típica",
  "precio": 25000
}
```

## 10. Endpoints del módulo de Servicios

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/servicios` | Listar servicios. |
| GET | `/api/servicios?lugarId={id}` | Filtrar servicios por lugar. |
| GET | `/api/servicios/{id}` | Consultar un servicio. |
| POST | `/api/servicios` | Crear un servicio. |
| PUT | `/api/servicios/{id}` | Actualizar un servicio. |
| DELETE | `/api/servicios/{id}` | Eliminar un servicio. |

Ejemplo de creación:

```json
{
  "nombre": "Guianza turística",
  "descripcion": "Recorrido guiado",
  "precio": 35000,
  "lugarTuristico": {
    "id": 1
  }
}
```

El identificador del lugar debe corresponder a un lugar existente y autorizado para el propietario autenticado.

## 11. Seguridad y permisos

La aplicación utiliza Spring Security y autenticación mediante JWT.

Los roles definidos en el sistema son:

- `TURISTA`
- `PROPIETARIO`
- `ADMIN`

Las consultas públicas del catálogo no requieren autenticación.

Las operaciones de escritura de comidas y servicios requieren los roles `PROPIETARIO` o `ADMIN También se verifica que el propietario tenga autorización sobre el lugar turístico relacionado con el servicio.

Las solicitudes protegidas utilizan el encabezado:

Authorization: Bearer TOKEN

Respuestas de seguridad:

Código

Significado

401 Unauthorized

Falta un token válido o no se ha autenticado el usuario.

403 Forbidden

El usuario autenticado no tiene permisos suficientes.

Para más información, consultar SEGURIDAD.md.

12. Pruebas automatizadas con Maven

Ejecutar:

.\mvnw.cmd clean verify

Este comando compila el proyecto y ejecuta las pruebas y verificaciones configuradas en Maven.

Las pruebas automatizadas utilizan una configuración de pruebas independiente con H2 en memoria.

13. Pruebas de API con Postman

Importar el archivo:

ExploraMocoa.postman_collection.json

La colección contiene solicitudes relacionadas con:

Autenticación.

Roles y permisos.

Consultas públicas.

Operaciones CRUD.

Validaciones.

Control de acceso entre usuarios.

Pruebas de Comidas y Servicios.

Configurar las variables de la colección con credenciales e identificadores locales de prueba.

La dirección utilizada para las pruebas HTTP documentadas es:

http://localhost:8081

Las solicitudes adicionales incorporadas para Comidas y Servicios deben ejecutarse para registrar sus resultados.

Para consultar los resultados y procedimientos, revisar PRUEBAS_API.md.

14. Documentación complementaria

El repositorio incluye los siguientes documentos:

Archivo

Contenido

README.md

Presentación, instalación, configuración y funcionamiento general del proyecto.

PRUEBAS_API.md

Resultados y procedimientos de pruebas de API.

SEGURIDAD.md

Descripción de autenticación, JWT, BCrypt y autorización.

15. Buenas prácticas

No publicar archivos .env.

No compartir contraseñas ni tokens JWT.

Utilizar datos de demostración para las pruebas.

No eliminar información real durante las pruebas.

Ejecutar las pruebas automatizadas antes de entregar cambios.

Mantener actualizada la documentación.

Verificar los permisos de acceso de cada módulo.

16. Alcance y pendientes de documentación

Este documento presenta la estructura general de Explora Mocoa, sus tecnologías, arquitectura, módulos y procedimientos de instalación y pruebas.

Los endpoints de Comidas y Servicios se describen con mayor detalle porque hacen parte del trabajo documentado en esta entrega.

La información específica de la integración del clima y los endpoints de los demás módulos deberá completarse con la información técnica confirmada por sus respectivos responsables.