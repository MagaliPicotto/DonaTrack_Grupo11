# Plan Entrega 6: Front (cliente-web) y cambios de backend

Fecha: 11/11/2026. Basado en el enunciado (Requerimientos mínimos de UI/UX R1–R20 y Entrega 6) y en el estado actual del código.
Los bocetos de la Entrega 1 son solo referencia visual: donde el enunciado y el boceto difieren, manda el enunciado.

## 1. Qué pide la Entrega 6

- **Cliente liviano desacoplado** (`cliente-web`, Thymeleaf): consume las APIs REST y no tiene lógica de negocio. Las vistas se renderizan con datos reales, nada fijo.
- **Servicio de autenticación**: gestiona los tokens de autorización del front hacia los servicios.
- **SSO con social login** (por ejemplo, Google).
- **Maquetado HTML/CSS de todas las pantallas**, con navegación entre ellas y estilos.
- **Consideraciones de maquetado** (son parte de la corrección):
  - Navegación con profundidad máxima de 3 niveles.
  - Microcopy: labels, tooltips, placeholders y hints en los flujos críticos.
  - Toasts, modals o banners para informar el resultado de toda acción, incluidos los errores.
  - Loaders, spinners o skeletons cuando la espera supere los 300 ms.
  - Responsive (móvil, tablet y desktop) sin superposiciones.
  - WCAG AA: HTML semántico, ARIA, foco visible y contraste.
  - Áreas clickeables de al menos 48x48 px.
  - Design tokens unificados (colores, tipografías, espaciados y bordes). Ya están en `static/css/donatrack.css`.

## 2. Bloqueantes de backend (sin esto no se pueden hacer los paneles)

### 2.1 Servicio de autenticación (nuevo)
No existe nada: no hay usuario, contraseña, rol ni vínculo entre usuario y donante o entidad.

Decisión a tomar:
- **Opción A (recomendada): Keycloak** en el docker-compose. Trae SSO y social login (Google) configurables sin código, y emite JWT. El front usa `spring-boot-starter-oauth2-client` y los servicios usan `oauth2-resource-server`.
- **Opción B: servicio propio** (`servicio-autenticacion`) con Spring Authorization Server o JWT a mano. Hay que programar el social login aparte.

Con cualquiera de las dos opciones hace falta:
- **Roles**: `DONANTE`, `ENTIDAD`, `ADMIN`.
- **Vínculo con el dominio**: guardar el `idDonante` o el `idEntidad` en el usuario o como claim del token.
- **Registro**: alta pública de donante y de entidad, que crea el usuario y además llama a donaciones (`POST /donantes` o `POST /entidades`).
- **Alta por admin y CSV**: el enunciado pide enviar el mail de bienvenida y, en el CSV, crear el usuario y mandar las credenciales (R20: "para otorgarles un usuario"). La importación tiene que crear usuarios.
- **Validación del token en los servicios**: donaciones, incentivos, logística y el broker deben validar el JWT, al menos en los endpoints privados. Los endpoints públicos (landing, mapa, entidades) quedan abiertos.
- **Consumo desde el front**: `cliente-web` reenvía el token en cada llamada mediante un interceptor del `RestClient`.

### 2.2 Servicio de donaciones: consultas generales y DTOs
- **Nuevo** `GET /donaciones-independientes` con filtros `estado`, `categoria`, `subcategoria`, `fechaDesde`, `fechaHasta` e `idEntidad`. Lo usan la landing (entregadas del último mes), el mapa, y el admin para listar las pendientes de asignación (EN_DEPOSITO) y las que puede marcar vencidas.
- **Filtros en** `GET /donantes/{id}/donaciones-independientes`: agregar `estado` y `categoria`/`subcategoria` (R5). Hoy solo filtra por fechas.
- **Campos nuevos en `DonacionResponse`**: `categoria`, `fechaDonacion` (fecha de la donación original), `idEntidad` y `razonSocialEntidad` (hoy solo trae el CUIT). También las fotos de recepción, si existen.
- **DTOs en vez de entidades JPA** en:
  - `GET /entidades`
  - `GET /entidades/{id}`
  - `GET /entidades/{id}/donaciones-asignadas`
  - `GET /donantes`
  - `GET /donantes/{id}`
- **Búsqueda de donantes** por nombre o documento (humanos y jurídicos), para registrar donaciones y para la tabla del admin.
- **Estadísticas generales** para la landing y los KPIs del admin, por ejemplo `GET /estadisticas`: donaciones entregadas, entidades, donantes y donaciones del mes.
- **Coordenadas**: agregar `latitud`/`longitud` a `Direccion`, ya sea cargadas en el alta o geocodificadas. Sin esto no hay mapa (R2).

### 2.3 Fotos (R1 y R12)
- **Situación actual**: `rutaFoto` de `Bien` y `foto` de la confirmación de entrega en logística son strings, y no hay upload ni forma de servir la imagen.
- **Upload multipart** para la foto del bien al registrar la donación (opcional según el enunciado).
- **Upload multipart para la recepción**: R12 pide que la entidad confirme la recepción cargando fotos. Las fotos tienen que quedar asociadas a la donación entregada para mostrarlas sin login (R1).
- **Endpoint para servir las imágenes** (`GET .../fotos/{archivo}`). Se puede reutilizar el mecanismo de `/difusiones/imagenes/{nombre}` de incentivos.

### 2.4 Logística: seguimiento de entregas activas (R9 y R14)
- **Ubicación del camión**: agregar `ubicacion` (lat/long) y `ultimaActualizacion` a `Camion`, más un endpoint para que el chofer (o un simulador) la actualice. Por ejemplo, `PATCH /camiones/{patente}/ubicacion`.
- **Consulta de entregas activas**: `GET` de entregas por id de donación o por lista de ids, con estado, camión, ubicación y última actualización. El broker tiene que exponer lo mismo, porque donaciones y el front no llaman directo a logística.
- **Bug de `listas-para-entrega`**: devuelve también entregas ya entregadas (pendiente conocido).

### 2.5 Confirmación de recepción (R12)
- ~~**Pendiente (E3)**~~: hecho. "No recibida" queda NO_RECIBIDA / ENTREGA_FALLIDA; el admin la lista con `GET /donaciones-independientes?estado=ENTREGA_FALLIDA` y la devuelve con `POST /donaciones-independientes/{id}/devolver-al-deposito`.
- **Situación actual**: el front hace dos llamadas, una al broker (`/entregas/{id}/recibida`) y otra a donaciones (`/donaciones-independientes/entregadas`).
- **Cambio**: que la orqueste el backend. Por ejemplo, un endpoint en donaciones que reciba la foto y llame al broker. Así el front hace una sola acción y no queda inconsistente si falla la mitad.

### 2.5.1 Importación CSV (R20)
- Se dejó como está (sincrónica). A tener en cuenta al probar con el archivo de 20.000 filas: puede cortar por timeout, una fila inválida corta el resto y no informa creados, actualizados ni errores. Dar usuario y credenciales depende de autenticación.

### 2.6 Incentivos
- **Ranking (R19)**: `PosicionRankingResponse` solo trae `idPersona`. Hay que agregar el nombre, o que el front lo cruce con donaciones. Para el historial, el front pide `GET /ranking?mes&anio` por cada mes; si se quiere evitar eso, agregar `GET /ranking/historial`.
- ~~**Volumen para las imágenes de difusión**~~: hecho (volumen `difusiones_data` en el compose).
- **Error 500 con perfil inexistente** (pendiente conocido): hace falta un `@RestControllerAdvice` que devuelva 404.
- **Sin cambios necesarios** para lo demás:
  - misiones disponibles
  - misión actual con progreso
  - insignias
  - categoría (Colaborador/Sostenedor/Transformador)
  - estadísticas, evolución y comparación

### 2.7 Notificaciones
- **Pendiente (después de autenticación)**: avisar a los administradores cuando una entrega falla (hoy no existen admins en el sistema), y avisar del inicio de ruta a donantes y entidades con link al mapa de seguimiento (`FRONT_URL/seguimiento/{idDonacion}`), moviendo la lógica de `PATCH /en-traslado` al gestor.
- **Situación actual**: R8 y R13 piden que se *reciban* notificaciones, y eso ya se cumple por mail, SMS o WhatsApp.
- **Verificar** que estén todos los eventos:
  - donación asignada (al donante y a la entidad)
  - misión cumplida
  - cambio de categoría
  - entidad que recibe la donación (al donante y a la entidad)
  - inicio de ruta, con link al mapa de seguimiento
- **Opcional**: campanita in-app. Requiere `GET /notificaciones?idPersona=` y guardar destinatario, fecha y si fue leída. No es obligatorio.
- **Bug conocido**: un body sin `tipoContacto` da 500.

## 3. Pantallas del front (según el enunciado)

Leyenda: ✅ el back alcanza · ⚠️ requiere cambios de back (sección 2) · 🆕 sin back.

### Públicas (sin login)
| Pantalla | Req. | Back |
|---|---|---|
| Landing: propósito, donaciones destacadas del último mes, links a fotos, registro/login y legal | R1 | ⚠️ 2.2 (listado general + estadísticas) |
| Galería de fotos de donaciones entregadas | R1 | ⚠️ 2.3 |
| Información legal y privacidad (Ley 25.326 de datos personales y Ley 26.653 de accesibilidad web) | R1 | estática |
| Mapa de donaciones entregadas: marcadores con detalle al hacer clic (Leaflet + OpenStreetMap) | R2 | ⚠️ 2.2 (lat/long + listado) |
| Registro de donante: humana (nombre, apellido, fecha de nacimiento, documento, género, dirección, mail obligatorio, teléfono/WhatsApp opcionales, contacto predeterminado) o jurídica (razón social, tipo, rubro, contactos) | R3 | ⚠️ 2.1 |
| Registro de entidad beneficiaria: razón social, dirección completa, teléfono, mails de representantes | R3 | ⚠️ 2.1 |
| Login con usuario y contraseña + social login | R4 | ⚠️ 2.1 |
| Catálogo de entidades beneficiarias con detalle (y sus necesidades) | R6 | ⚠️ 2.2 (DTO) |

### Donante
| Pantalla | Req. | Back |
|---|---|---|
| Mis donaciones, con filtros por estado y categoría/subcategoría | R5 | ⚠️ 2.2 |
| Detalle de donación con historial de estados | R5 | ✅ / agregar el historial al DTO |
| Seguimiento en mapa de entregas activas (camión, ubicación, última actualización) | R9 | ⚠️ 2.4 |
| Incentivos: categoría, misión actual con progreso, misiones e insignias, visibilidad de insignias (solo persona humana) | R7 | ✅ |
| Mi perfil / estadísticas: totales, evolución, comparación mensual, organizaciones ayudadas, posición en ranking (Entrega 2) | E2 | ✅ (posición en ranking: verificar) |

### Entidad beneficiaria
| Pantalla | Req. | Back |
|---|---|---|
| Mis necesidades: listado con progreso + alta (recurrente/extraordinaria) + editar/borrar | R10 | ✅ |
| Donaciones asignadas con su estado | R11 | ⚠️ 2.2 (DTO) |
| Confirmar recepción con fotos | R12 | ⚠️ 2.3 + 2.5 |
| Seguimiento en mapa de entregas activas | R14 | ⚠️ 2.4 |

### Persona administradora
| Pantalla | Req. | Back |
|---|---|---|
| Panel con KPIs | — | ⚠️ 2.2 (estadísticas) |
| Registrar donante (mismo formulario que el registro público, con mail de bienvenida) | R15 | ⚠️ 2.1 |
| Registrar donación: buscar donante, representante si es jurídica, bienes (subcategoría, descripción, cantidad, unidad, usado, vencimiento, foto) | R15 | ⚠️ 2.2 (búsqueda) + 2.3 (foto) |
| Donaciones en depósito → marcar vencida | R16 | ⚠️ 2.2 (listado por estado) |
| Pendientes de asignación → ver opciones de los algoritmos (coincidencias de ambos o las dos listas) → elegir entidad | R17 | ✅ (`generar-posibles`, `posibles/{id}`, `asignar`) + listado 2.2 |
| Camiones: alta, baja, modificación, disponibilidad (patente, volumen, altura, peso) | R18 | ✅ |
| Ranking mensual (top 3) + historial | R19 | ⚠️ 2.6 (nombres) |
| Importar donantes por CSV (más de 10.000 filas, con loader y resultado) | R20 | ✅ endpoint / ⚠️ 2.1 (crear usuarios) |
| Revisión de entregas "No recibida" → volver a pendiente | E3 | ✅ en logística, falta exponerlo en el broker |

## 4. Cambios respecto a los bocetos
- **Categorías**: el boceto muestra "Bronce/Plata/puntos"; hay que usar Colaborador / Sostenedor / Transformador con misiones e insignias. No hay sistema de puntos.
- **Mapa, entidades y fotos**: el boceto los pone después del login, pero son públicos (R1, R2). Mis donaciones e incentivos sí requieren login.
- **Estado del camión**: el boceto muestra "Mantenimiento/En ruta", pero el modelo solo tiene disponible o no disponible. Se usa eso, salvo que se decida extender el modelo.
- **Filtro por tipo de entidad**: el boceto filtra por Comedor/Escuela/Hogar, pero el modelo no tiene ese campo. Opciones: sacar el filtro (usar buscador por nombre o ciudad) o agregar `tipo_entidad` (cambio de esquema).
- **Pantallas sin boceto que hay que hacer**:
  - registro de entidad
  - mapa de seguimiento de camiones
  - confirmación con fotos
  - galería de fotos
  - legal y privacidad
  - historial de rankings
  - estadísticas del donante
  - revisión de entregas no recibidas
- **Campos que faltan en el formulario de bienes del boceto**: usado (para mobiliario/vestimenta) y fecha de vencimiento (para perecederos).
- **Navegación**: menú superior según el rol y como máximo 3 niveles. En el admin conviene mantener los tabs del boceto (Donaciones / Donantes / Camiones / Ranking / Importar).

## 5. Cambios de esquema (para actualizar el DER)
| Schema | Cambio | Motivo |
|---|---|---|
| nuevo `auth` (o Keycloak) | `usuario(id, email, password_hash, rol, id_donante, id_entidad, proveedor)` | 2.1 |
| `comun.direccion` | + `latitud`, `longitud` | mapa R2 |
| `donaciones` | tabla de fotos de recepción (`id_donacion_independiente`, `ruta`, `fecha`) o columna `ruta_foto_recepcion` | R1/R12 |
| `donaciones.entidad_beneficiaria` (opcional) | + `tipo_entidad`, `descripcion` | filtro y cards del catálogo |
| `notificaciones.notificacion` (opcional) | + `id_persona`, `fecha`, `leida` | campanita in-app |
| Mongo logística (no va al DER relacional) | `Camion` + `ubicacion`, `ultimaActualizacion` | R9/R14 |

## 6. Orden sugerido
1. Definir el servicio de autenticación (Keycloak o propio) y levantarlo en el compose.
2. Donaciones: DTOs, listado general filtrable, búsqueda de donantes, lat/long y estadísticas.
3. Front: layout por rol, login/registro, landing, mapa y catálogo de entidades (lo público primero).
4. Paneles de donante, entidad y admin, con los endpoints que ya existen.
5. Fotos (upload y visualización) y confirmación de recepción orquestada.
6. Logística: ubicación de camiones, consulta de entregas y mapa de seguimiento.
7. Pasada final de UX: toasts, loaders, responsive, WCAG y 48 px.
