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
| `servicio-donaciones` | 8080 | Donaciones y donantes |
| `servicio-notificaciones` | 8081 | Envío de notificaciones |
| `servicio-incentivos` | 8082 | Misiones, ranking y estadísticas |
| `servicio-logistica` | — | Gestión de entregas (desplegado en Render: https://donatrack-grupo11.onrender.com/api, no se levanta con Docker) |
| `broker` | 8084 | Integración con el servicio de logística |
| `cliente-web` | 8085 | Interfaz web (Thymeleaf). Consume las APIs; no tiene base propia |
| `rabbitmq` | 5672 / 15672 | Cola de mensajes (panel web en el puerto 15672) |
| `n8n` | 5678 | Orquesta la difusión de hitos en Instagram |

## Build individual

Si necesitás reconstruir un solo servicio:

```bash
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

Por defecto usa donaciones en `http://localhost:8080/api`, incentivos en `http://localhost:8082/api`, el broker en `http://localhost:8084/api` y logística en Render (`https://donatrack-grupo11.onrender.com/api`). Esas URLs se pisan con `DONACIONES_URL`, `INCENTIVOS_URL`, `BROKER_URL` y `LOGISTICA_URL`.