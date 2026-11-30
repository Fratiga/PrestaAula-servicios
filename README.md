# PrestaAula · Microservicios

Dos microservicios en **Spring Boot 4 (Kotlin)** que respaldan la app móvil PrestaAula (préstamo de equipos del CRA, Colegio Marcela Paz).
La app Android está en <https://github.com/Fratiga/PrestaAula>.

| Servicio | Puerto | Qué guarda | Base de datos |
|---|---|---|---|
| `equipos-service` | 8081 | Inventario de equipos | H2 en archivo `equipos-service/data` |
| `prestamos-service` | 8082 | Reservas y préstamos, con la regla de que no se crucen | H2 en archivo `prestamos-service/data` |

`prestamos-service` le pregunta a `equipos-service` si un equipo existe y está disponible, así que conviene encender primero el de equipos.

## Integrantes

[Nombre completo del estudiante] (trabajo individual).

## Cómo ejecutar

Requisitos: JDK 21.

```
iniciar-servicios.bat
```

O a mano, en dos terminales:

```
cd equipos-service    && ./gradlew bootRun
cd prestamos-service  && ./gradlew bootRun
```

La primera vez cada servicio crea su base y carga datos de ejemplo (11 equipos y un historial de préstamos). Para volver a empezar de cero basta borrar la carpeta `data` de cada servicio.
Consola de la base de datos: `http://localhost:8081/h2-console` y `http://localhost:8082/h2-console` (JDBC URL `jdbc:h2:file:./data/equipos-db` o `./data/prestamos-db`, usuario `sa`, sin clave).

## Endpoints

### equipos-service

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/equipos?soloActivos=false` | Lista el inventario |
| GET | `/api/equipos/{id}` | Un equipo |
| POST | `/api/equipos` | Crea un equipo. 201; 400 si falta un dato; 409 si el código ya existe |
| PUT | `/api/equipos/{id}` | Modifica un equipo |
| PATCH | `/api/equipos/{id}/mantencion` | Cuerpo `{"enMantencion": true}` |
| DELETE | `/api/equipos/{id}` | Baja lógica (204) |

Ejemplo de cuerpo para crear: `{"tipo":"PROYECTOR","marca":"Epson","modelo":"X41","codigo":"PY-009","observaciones":""}`

### prestamos-service

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/prestamos?equipoId=&docenteCorreo=` | Lista préstamos, con filtros opcionales |
| GET | `/api/prestamos/{id}` | Un préstamo |
| POST | `/api/prestamos` | Reserva (`inmediato: false`) o préstamo inmediato (`true`). 409 si se cruza; 422 si el bloque final es anterior, o es fin de semana |
| PATCH | `/api/prestamos/{id}/retirar` | RESERVADO → RETIRADO |
| PATCH | `/api/prestamos/{id}/cancelar` | RESERVADO → CANCELADO |
| PATCH | `/api/prestamos/{id}/devolver` | Cuerpo `{"condicion":"BUENO\|CON_DETALLES\|DANADO","observaciones":""}` |

Ejemplo de cuerpo para reservar:
`{"equipoId":7,"docenteNombre":"Carolina Muñoz","docenteCorreo":"carolina.munoz@colegio.cl","curso":"7°A","fecha":"2026-12-01","bloque":3,"bloqueFin":4}`

Todos los errores responden `{"mensaje": "..."}`.

## Estructura de cada servicio

```
controller/   Recibe la petición HTTP (EquipoController, PrestamoController) y ManejadorErrores
service/      Reglas de negocio (EquipoService, PrestamoService) y las excepciones de dominio
repository/   Interfaces de Spring Data JPA
model/        Entidades JPA
dto/          Lo que entra y sale por HTTP, con sus validaciones
client/       (prestamos) EquipoClient: consulta al servicio de equipos con RestClient
config/       DatosIniciales: datos de ejemplo
```

## Pruebas

```
cd equipos-service   && ./gradlew test   # 7 pruebas
cd prestamos-service && ./gradlew test   # 17 pruebas
```
