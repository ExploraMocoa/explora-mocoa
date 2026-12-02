# Informe de pruebas HTTP — Explora Mocoa

**Fecha:** 2026-12-01  
**Backend actualizado probado:** `http://localhost:8081`  
**Backend preexistente solicitado:** `http://localhost:8080` (no se detuvo ni reinició)  
**Base de datos:** MySQL local configurado por la aplicación.  
**Alcance:** autenticación JWT, roles, módulos solicitados, validación, propiedad, persistencia y acceso ADMIN.

## Resumen

| Prueba | Resultado |
|---|---:|
| Maven (`mvnw.cmd clean verify`) | 40 aprobadas; 0 fallos; 0 errores; 0 omitidas |
| HTTP contra la aplicación actualizada | 55 aprobadas; 0 fallidas |
| Respuestas verificadas | `200`, `201`, `400`, `401`, `403`, `404` |

El backend existente en el puerto 8080 se mantuvo intacto. Una primera ejecución contra él obtuvo 47/52 comprobaciones aprobadas: la creación de órdenes respondió `500`, lo que impidió completar cinco comprobaciones dependientes de la orden y su ítem. Se identificó que `OrdenService.create` estaba marcado como transacción de solo lectura y se corrigió. Para no detener un proceso de 8080 cuya pertenencia no pudo comprobarse, se ejecutó el backend actualizado en el puerto 8081. Allí la suite HTTP completa pasó 55/55, incluida la creación y lectura posterior de la orden y el ítem.

Por lo tanto, los resultados `55/55` corresponden al código actualizado en `localhost:8081`; **no** se afirma que el proceso preexistente de `localhost:8080` haya sido actualizado.

## Cobertura y resultados observados

| Módulo / flujo | Resultado real |
|---|---|
| Autenticación | Login ADMIN `200`; credenciales inválidas `401`; login vacío `400`; acceso protegido sin token o con JWT inválido `401`. |
| Roles y registros | Registro de TURISTA y PROPIETARIO `201`; auto-registro ADMIN `400`; identidad JWT y rol verificados sin imprimir tokens. |
| Usuarios | ADMIN lista usuarios `200`; TURISTA y PROPIETARIO reciben `403`; la respuesta no contiene el campo `contrasena`. |
| Categorías | Se reutilizó una categoría ya existente; creación por TURISTA `403`; payload incompleto `400`; ID inexistente `404`. |
| Lugares turísticos | Creación por PROPIETARIO `201`; TURISTA no puede crear (`403`); validación `400`; recurso inexistente `404`. La identidad del propietario al crear coincide con el principal autenticado, aunque se envíe otro ID. |
| Comidas | Creación `201`; falta de precio `400`. |
| Servicios | Creación y filtro por lugar `201`/`200`; otro propietario no puede crear, actualizar ni eliminar un servicio del lugar ajeno (`403`). |
| Eventos | Creación `201`; la identidad del propietario se deriva del usuario autenticado aunque el cuerpo envíe otro ID. |
| Reseñas | Creación por TURISTA `201`; calificación inválida `400`; otro TURISTA y un PROPIETARIO reciben `403` al actualizar; el autor y ADMIN pueden actualizar (`200`). |
| Órdenes | Creación con ID de usuario falsificado en el cuerpo `201`; la orden queda asignada al principal autenticado. Lectura/listado propio `200`; lectura, filtro, cambio de estado, recálculo y eliminación ajenos `403`; ADMIN conserva acceso (`200`). Estado inválido `400`. |
| Ítems de órdenes | Creación `201`; lectura individual y por orden `200`; total recalculado y persistido (`2 × 12 500 = 25 000`). Otro usuario recibe `403` al leer, filtrar, crear, actualizar o eliminar; ADMIN puede actualizar (`200`). |
| Lugares y reseñas — propiedad | Propietario/autor ajeno recibe `403`; dueño y ADMIN pueden actualizar (`200`). Eliminación de recurso ajeno devuelve `403`. |

## Correcciones verificadas

- Se exige propiedad del recurso o rol ADMIN en las operaciones comprobadas de lugares, reseñas, órdenes e ítems de órdenes.
- Se impide que IDs enviados por el cliente reasignen a otra persona la propiedad de lugares, reseñas, eventos u órdenes creados.
- Las consultas privadas de órdenes e ítems se limitan al dueño o ADMIN.
- Se extendieron las comprobaciones relacionadas a servicios y eventos asociados a lugares.
- Se retiró `@Transactional(readOnly = true)` de `OrdenService.create`, que realiza una escritura. En el backend actualizado, la orden se creó y el ítem quedó persistido con el total esperado.
- Se mantuvo el permiso administrativo comprobado en las rutas de actualización/listado. No se modificó deliberadamente `SecurityConfig.java`.

## Resultados de seguridad

Las cuatro rutas inicialmente reportadas se repitieron con dos usuarios distintos. El propietario/autor ajeno recibió `403`; las actualizaciones propias y las autorizadas para ADMIN respondieron `200`:

| Ruta | Resultado ajeno | Propietario/autor | ADMIN |
|---|---:|---:|---:|
| `PUT /api/lugares/{id}` | `403` | `200` | `200` |
| `PUT /api/resenas/{id}` | `403` | `200` | `200` |
| `PATCH /api/ordenes/{id}/estado` | `403` | `200` | `200` |
| `PUT /api/items-orden/{id}` | `403` | `200` | `200` |

También se probaron lecturas y eliminaciones cruzadas, creación de ítems para una orden ajena, filtros por IDs de otra cuenta y modificaciones de servicios/eventos relacionados. Las solicitudes ajenas denegadas respondieron `403`. No se detectaron nuevos casos de acceso horizontal en las operaciones ejercitadas.

## Persistencia y datos de prueba

Las pruebas usaron MySQL local, reutilizaron una categoría existente y crearon cuentas/recursos de demostración para evitar modificar registros existentes. Se hicieron actualizaciones temporales autorizadas para verificar dueño/ADMIN y se restauraron. **No se ejecutó ninguna petición DELETE ni se eliminaron datos**; los registros creados permanecen en la base de datos. No se incluyeron credenciales ni tokens en este informe.

## Colección Postman

La colección está en [ExploraMocoa.postman_collection.json](./ExploraMocoa.postman_collection.json). Su variable `baseUrl` apunta al servidor actualizado probado (`http://localhost:8081`). Las variables de credenciales e IDs están vacías y los scripts almacenan JWT como variables locales de colección. Las cuatro regresiones IDOR esperan `403`, que fue el resultado observado en el servidor actualizado.

Para apuntar a `localhost:8080`, primero reinicie allí la aplicación con el código actualizado y cambie `baseUrl` en Postman. Las pruebas no guardan credenciales ni tokens en el archivo.

## Límites

- La ejecución HTTP verificada fue contra el backend actualizado en `8081`, no contra el proceso preexistente de `8080`.
- No se reinició ni detuvo el listener preexistente de `8080` para evitar interrumpir un proceso cuya pertenencia al workspace no pudo confirmarse.
- No se hicieron commits ni push. La base de datos no se limpió.

## Revisión de configuración

- La configuración principal obtiene la conexión MySQL, la clave JWT y las credenciales del administrador de variables de entorno. Spring Boot importa el archivo local `.env`; `.gitignore` lo excluye y `.env.example` solo contiene valores de ejemplo.
- Las pruebas Maven usan una configuración separada con H2 en memoria y `create-drop`; no se conectan a MySQL ni eliminan sus registros.
- `mvn clean verify` pasó con JDK 17: 40 pruebas aprobadas, sin fallos ni errores.
- La prueba de arranque con `.env` cargó los parámetros e intentó conectarse a MySQL, pero el servidor rechazó la autenticación. Actualiza `DB_USERNAME`/`DB_PASSWORD` en tu `.env` local con credenciales vigentes antes de iniciar el backend. No se imprimieron sus valores.
- Se retiraron los secretos literales del árbol de trabajo y de los ejemplos documentales. Si esos valores estuvieron en commits previos, rótalos antes de publicar; este cambio no reescribe el historial Git.
- Las modificaciones preexistentes de `SecurityConfig.java` se revisaron y conservaron.

## Actualización del 2 de diciembre de 2026

La ejecución más reciente de mvnw.cmd clean verify terminó correctamente:
40 pruebas ejecutadas, 0 fallidas, 0 errores y 0 omitidas.

La colección Postman fue ampliada con ocho solicitudes adicionales para
Comidas y Servicios: actualización, solicitudes sin token y restricciones
para el rol TURISTA. Estas ocho solicitudes están incorporadas en el archivo
de colección; Las ocho solicitudes adicionales se ejecutaron correctamente: actualización de comidas y servicios (200), solicitudes sin token (401) y restricciones para TURISTA (403).