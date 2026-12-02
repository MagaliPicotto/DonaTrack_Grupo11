# Grupo11
## Integrantes:     
Magali Picotto  
Luciano Ezequiel Tapia    
Dante Medina   
Nahuel Sáez       
Felipe Carosella             
Santino Oyero Pierri            
Juan Ignacio Pereda Soto          

## Requisitos

- [Docker](https://docs.docker.com/get-docker/)
- [Docker Compose](https://docs.docker.com/compose/)

## Levantar el proyecto

Desde la raíz del repositorio:

```bash
cp .env.example .env
```

Completar en `.env` las credenciales de correo para el servicio de notificaciones:

```env
MAIL_USERNAME=tu-correo@gmail.com
MAIL_PASSWORD=tu-contraseña-de-aplicacion-de-16-caracteres
```

La contraseña de aplicación se puede generar en la configuración de seguridad de la cuenta de Gmail: Seguridad > Verificación en dos pasos (activada) > Contraseñas de app.

Para la difusión de hitos en Instagram (workflow de n8n), completar también:

```env
IG_USER_ID=tu-id-de-cuenta-de-instagram
META_ACCESS_TOKEN=tu-token-de-acceso-de-meta
OPENAI_API_KEY=tu-api-key-de-openai
APP_BASE_URL_PUBLIC=https://tu-dominio.ngrok-free.app/api
```

Al arrancar, n8n importa solo la credencial de OpenAI y el workflow `DonaTrack - Difusión de Hitos en Instagram.json` (ver `n8n/init.sh`); no hace falta entrar a `http://localhost:5678`. El workflow se reimporta en cada arranque, así que los cambios se hacen en el JSON del repo.

Instagram baja la imagen generada desde incentivos, así que incentivos tiene que estar expuesto con ngrok (el dominio va en `APP_BASE_URL_PUBLIC`, con `/api`):

```bash
ngrok http 8082 --url=tu-dominio.ngrok-free.app
```

### Autenticación (Keycloak)

Keycloak y los secretos de los servicios tienen valores por defecto para desarrollo, así que no hace falta completar nada para probar en local. Fuera de local, definir en `.env` (ver `.env.example`):

```env
INTERNAL_API_TOKEN=un-valor-largo-y-aleatorio   # openssl rand -hex 32
KC_SECRET_SERVICIO_AUTENTICACION=...
KC_SECRET_DONATRACK_APP=...
```

El mismo `INTERNAL_API_TOKEN` hay que cargarlo como variable de entorno en el servicio de logística de Render: si no coincide, el broker no puede hablar con logística.

Keycloak importa `keycloak/donatrack-realm.json` **solo si el realm todavía no existe**. Si ya lo levantaron antes de estos cambios (cliente `donatrack-app`, rol `CHOFER`, atributo de contraseña temporal), hay que borrar el volumen de la base y volver a levantar: `docker compose down -v` (borra también los datos de donaciones e incentivos).

El diseño completo está en [SEGURIDAD_ENTREGA6.md](SEGURIDAD_ENTREGA6.md).

### Usuarios de prueba

Vienen en `keycloak/donatrack-realm.json`. Al arrancar, `servicio-donaciones` los vincula con los datos de ejemplo (puede tardar unos minutos, hasta que Keycloak y `servicio-autenticacion` estén listos):

| Rol | Email | Contraseña | Entra como |
|---|---|---|---|
| Admin | `admin@donatrack.com` | `admin123` | Persona administradora |
| Donante | `donante@donatrack.com` | `Donante123!` | Ana Pérez (DNI 40111222), con historial de donaciones de los últimos meses |
| Entidad beneficiaria | `entidad@donatrack.com` | `Entidad123!` | Comedor Los Amigos (CUIT 30555555555), con necesidades cargadas |

### Datos de ejemplo

`servicio-donaciones` carga datos de ejemplo al arrancar (se desactiva con `SEED_DATOS_EJEMPLO=false`). Solo agrega lo que falta, así que se puede reiniciar sin duplicar nada:

- Ubicaciones: las 23 provincias argentinas y CABA con sus ciudades principales, más algunas de Uruguay y Chile.
- Categorías: Alimentos, Indumentaria, Higiene y Útiles escolares, con sus subcategorías.
- 18 donantes (12 personas humanas y 6 jurídicas) de distintas provincias.
- 10 entidades beneficiarias con necesidades recurrentes y extraordinarias.
- Más de 30 donaciones repartidas en los últimos 6 meses. Las fechas son relativas al día en que arranca el servicio, así que siempre quedan al día (los vencimientos siempre caen en el futuro).

Si la base es de antes de estos datos (Ana y el comedor tienen otro email), los usuarios de prueba de donante y entidad no quedan vinculados: hay que borrar el volumen y volver a levantar con `docker compose down -v`.

Build y ejecución de todos los servicios:

```bash
docker compose up --build -d
```

Para ver el estado de los contenedores:

```bash
docker compose ps
```

Para detener el proyecto:

```bash
docker compose down
```

## Servicios

| Servicio | Puerto | Descripción |
|---|---|---|
| `keycloak` | 8180 | Servidor de identidad (consola de administración: admin / admin) |
| `servicio-autenticacion` | 8086 | Login, validación de tokens y gestión de usuarios sobre Keycloak |
| `servicio-donaciones` | 8080 | Donaciones y donantes |
| `servicio-notificaciones` | 8081 | Envío de notificaciones (solo por la cola de RabbitMQ, sin endpoints REST) |
| `servicio-incentivos` | 8082 | Misiones, ranking y estadísticas |
| `servicio-logistica` | — | Gestión de entregas (desplegado en Render: https://donatrack-grupo11-7060.onrender.com/api, no se levanta con Docker) |
| `broker` | 8084 | Integración con el servicio de logística |
| `cliente-web` | 8085 | Interfaz web (Thymeleaf). Consume las APIs; no tiene base propia |
| `rabbitmq` | 5672 / 15672 | Cola de mensajes (panel web en el puerto 15672) |
| `n8n` | 5678 | Orquesta la difusión de hitos en Instagram |

## Build individual

Si necesitás reconstruir un solo servicio:

```bash
docker compose build servicio-autenticacion
docker compose build servicio-donaciones
docker compose build servicio-notificaciones
docker compose build servicio-incentivos
docker compose build broker
docker compose build cliente-web
```

## Tests

Hace falta un JDK 17. Cada módulo trae `./mvnw`, así que no hace falta instalar Maven. Estos tests no levantan Docker ni los otros servicios. Notificaciones usa H2 en memoria solo para persistir el envío. El cliente web carga únicamente el slice de MVC.

Desde la raíz:

```bash
(cd servicio-autenticacion && ./mvnw test) && \
(cd servicio-donaciones-y-donantes && ./mvnw test) && \
(cd servicio-notificaciones && ./mvnw test) && \
(cd servicio-logistica && ./mvnw test) && \
(cd servicio-incentivos && ./mvnw test) && \
(cd broker-integracion-logistica && ./mvnw test) && \
(cd cliente-web && ./mvnw test)
```

Para un solo servicio, entrá a su carpeta y corré `./mvnw test`. Para una clase:

```bash
./mvnw test -Dtest=GestorDonacionesTest
```

### Tests de integración

`tests-integracion` llama por HTTP a servicios que ya tienen que estar levantados. Sin `DONATRACK_E2E=true` no corre ninguno.

```bash
docker compose up --build -d
cd tests-integracion
DONATRACK_E2E=true ./mvnw test
```

Por defecto usa donaciones en `http://localhost:8080/api`, incentivos en `http://localhost:8082/api`, el broker en `http://localhost:8084/api` y logística en Render (`https://donatrack-grupo11-7060.onrender.com/api`). Esas URLs se pisan con `DONACIONES_URL`, `INCENTIVOS_URL`, `BROKER_URL` y `LOGISTICA_URL`.

Los tests entran como la persona administradora (login en `AUTENTICACION_URL`, por defecto `http://localhost:8086/api`, con `ADMIN_EMAIL` / `ADMIN_CONTRASENA`) y usan el token interno (`INTERNAL_API_TOKEN`) en los endpoints que solo puede llamar otro servicio.

## Probar los endpoints con token

1. `POST http://localhost:8086/api/login` con `{"email":"admin@donatrack.com","contrasena":"admin123"}` → copiar `accessToken` (dura 5 minutos; `POST /api/refresh` con el `refreshToken` da uno nuevo).
2. En Swagger, botón **Authorize** con ese token; en Postman, Authorization → Bearer Token.
3. Para un endpoint interno (solo entre servicios), usar el valor de `INTERNAL_API_TOKEN` (por defecto `donatrack-token-interno-dev`).