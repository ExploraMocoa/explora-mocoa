\# Explora Mocoa



Aplicación backend para la gestión de información turística de Mocoa, desarrollada con Java y Spring Boot.



\## 1. Tecnologías utilizadas



\- Java 17.

\- Spring Boot.

\- Maven.

\- MySQL.

\- Spring Data JPA.

\- Spring Security.

\- JWT para autenticación.

\- BCrypt para protección de contraseñas.

\- Postman para pruebas de API.



\## 2. Requisitos previos



Antes de ejecutar el proyecto, instalar:



\- JDK 17.

\- MySQL Server.

\- Git.

\- Postman.



\## 3. Clonar el repositorio



```bash

git clone https://github.com/ExploraMocoa/explora-mocoa.git

cd explora-mocoa

```



\## 4. Configuración de variables de entorno



Crear una copia del archivo de ejemplo:



```powershell

Copy-Item .env.example .env

```



Editar `.env` y configurar las siguientes variables con valores locales y privados:



| Variable | Descripción |

|---|---|

| DB\_URL | Dirección de conexión a MySQL |

| DB\_USERNAME | Usuario de MySQL |

| DB\_PASSWORD | Contraseña de MySQL |

| JWT\_SECRET | Clave privada para firmar tokens |

| JWT\_EXPIRATION | Tiempo de expiración del token |

| ADMIN\_NAME | Nombre del administrador inicial |

| ADMIN\_EMAIL | Correo del administrador |

| ADMIN\_PASSWORD | Contraseña del administrador |



No publicar el archivo `.env` ni compartir contraseñas, tokens o claves privadas.



\## 5. Base de datos



Crear la base de datos MySQL configurada en `DB\_URL`.



El nombre predeterminado de la base de datos es `explora\_mocoa`.



Verificar que MySQL esté iniciado y que las credenciales sean correctas antes de ejecutar la aplicación.



\## 6. Ejecutar el proyecto



En Windows, desde la carpeta raíz:



```powershell

.\\mvnw.cmd spring-boot:run

```



La aplicación utiliza el puerto configurado en Spring Boot, normalmente `8080`.



\## 7. Ejecutar las pruebas automatizadas



Para ejecutar las pruebas:



```powershell

.\\mvnw.cmd clean verify

```



Este comando compila el proyecto y ejecuta las verificaciones y pruebas configuradas en Maven.



\## 8. Endpoints de Comidas



| Método | Ruta | Descripción |

|---|---|---|

| GET | `/api/comidas` | Listar comidas |

| GET | `/api/comidas/{id}` | Consultar comida |

| POST | `/api/comidas` | Crear comida |

| PUT | `/api/comidas/{id}` | Actualizar comida |

| DELETE | `/api/comidas/{id}` | Eliminar comida |



Ejemplo de creación:



```json

{

&#x20; "nombre": "Maito de pescado",

&#x20; "descripcion": "Plato tradicional",

&#x20; "tipo": "Comida típica",

&#x20; "precio": 25000

}

```



\## 9. Endpoints de Servicios



| Método | Ruta | Descripción |

|---|---|---|

| GET | `/api/servicios` | Listar servicios |

| GET | `/api/servicios?lugarId={id}` | Filtrar servicios por lugar |

| GET | `/api/servicios/{id}` | Consultar servicio |

| POST | `/api/servicios` | Crear servicio |

| PUT | `/api/servicios/{id}` | Actualizar servicio |

| DELETE | `/api/servicios/{id}` | Eliminar servicio |



Ejemplo de creación:



```json

{

&#x20; "nombre": "Guianza turística",

&#x20; "descripcion": "Recorrido guiado",

&#x20; "precio": 35000,

&#x20; "lugarTuristico": {

&#x20;   "id": 1

&#x20; }

}

```



El identificador del lugar debe corresponder a un lugar existente y autorizado para el propietario autenticado.



\## 10. Seguridad y permisos



Las rutas de consulta del catálogo son públicas.



Las operaciones de creación, actualización y eliminación de comidas y servicios requieren autenticación y los roles `PROPIETARIO` o `ADMIN`.



Las solicitudes protegidas utilizan el encabezado:



```http

Authorization: Bearer TOKEN

```



Las respuestas de seguridad incluyen:



\- `401 Unauthorized`: falta un token válido.

\- `403 Forbidden`: el usuario autenticado no tiene permisos suficientes.



Los servicios también verifican la autorización del propietario sobre el lugar turístico asociado.



\## 11. Pruebas con Postman



Importar el archivo:



`ExploraMocoa.postman\_collection.json`



La colección contiene pruebas de autenticación, roles, consultas públicas, operaciones CRUD, validaciones y aislamiento entre usuarios.



Configurar las variables de la colección con credenciales y datos locales de prueba. La URL de pruebas HTTP utilizada en la colección es `http://localhost:8081`.



\## 12. Buenas prácticas



\- No publicar archivos `.env`.

\- No compartir tokens JWT.

\- Utilizar datos de demostración para las pruebas.

\- No eliminar información real durante las pruebas.

\- Ejecutar las pruebas automatizadas antes de entregar cambios.



\## 13. Alcance de esta documentación



Esta documentación describe la instalación, configuración, ejecución y endpoints de los módulos de Comidas y Servicios de Explora Mocoa.

