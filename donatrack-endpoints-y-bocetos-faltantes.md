# DonaTrack — Endpoints faltantes y bocetos a completar

Versión 2 · 2026-11-11. **Reemplaza a la versión anterior.**
Criterio de verdad: **1) la consigna del TP Anual 2026** (los "Req. UI n°" son los 20 requerimientos mínimos de UI/UX; E1…E7 son las entregas), **2) los bocetos** del PDF de la entrega 1, **3) el código actual** del repo.
Prioridad: **P1** = lo exige la consigna y hoy no está · **P2** = lo exige la consigna de forma indirecta o lo piden los bocetos · **P3** = opcional.
"(verificar)" = no pude confirmarlo leyendo solo controllers y DTOs.

---

## 0. Qué cambió respecto de la versión anterior

La consigna resuelve varias dudas que antes quedaban como decisiones abiertas:

| Tema | Resolución según la consigna |
|---|---|
| Puntos y nivel "Bronce" | **No existen.** Hay 3 categorías (Colaborador, Sostenedor, Transformador), visibles públicamente junto al nombre de usuario, y una **insignia por misión**. Las misiones son secuenciales dentro de cada categoría. El boceto de Incentivos y el de Ranking hay que corregirlos. |
| Ranking | Es de **donantes**, por **cantidad de misiones cumplidas en el mes**, se **persiste** y se **destacan los 3 primeros** en una sección visible. Admin ve el historial (Req. UI 19). |
| Confirmación de recepción | La **entidad** confirma la recepción en el sistema (la entrega pasa a *Entregada* y queda registrado el camión) y **luego carga fotos** (Req. UI 12). No hay un estado nuevo de "pendiente de confirmación". Si no la recibió, la marca *No recibida* y la revisan los administradores. |
| Notificaciones | Se envían por **email, SMS y WhatsApp**. La consigna **no pide bandeja dentro de la app**, así que la campana de los bocetos pasa a opcional. |
| Camiones | Se conoce patente, volumen (m³), altura (m) y capacidad de carga (kg). La consigna solo habla de camiones "disponibles"; los estados "En ruta / Mantenimiento" del boceto no son requisito. |
| Chofer | La consigna lo menciona (inicia la ruta, usa su "aplicación"), pero el login y los requerimientos mínimos de UI solo contemplan donante, entidad y administrador. El chofer queda por API (o una vista mínima para la demo). |
| Autenticación | Es un **servicio propio** que gestiona tokens desde el servidor frontend hacia los servicios, con **SSO y Social-Login** (E6). El cliente es **server-side rendering con motor de plantillas** (`cliente-web` ya es Spring + Thymeleaf). |
| Incentivos solo para humanas | El Req. UI 7 habla de "persona **humana** donante", mientras que la analítica (E2) dice "humana o representante de una jurídica". Hay que decidir si las jurídicas ven Incentivos. |

---

## 1. Endpoints que hay que crear

### 1.1 Servicio de autenticación (nuevo) — E6
| # | Endpoint | Para qué | Prio |
|---|---|---|---|
| A1 | `POST /auth/login` | Credenciales → token y rol (DONANTE / ENTIDAD / ADMIN) con `idPersona`/`idEntidad`. Lo consume el servidor del cliente web | P1 |
| A2 | `GET /auth/social/{proveedor}` + `/callback` | SSO con Social-Login (entregable 3 de E6) | P1 |
| A3 | `POST /auth/usuarios` (interno) | Donaciones crea credenciales al registrar un donante o una entidad, al registrarlo la persona administradora y al importar el CSV ("se lo crea y se le envían sus credenciales") | P1 |
| A4 | `POST /auth/activar-cuenta` | Primer acceso desde el mail de bienvenida: el donante registrado en el depósito define su contraseña | P1 |
| A5 | `GET /auth/me` | Usuario y rol actual para el header | P1 |
| A6 | Validación del token y autorización por rol en **todos** los servicios (un donante solo ve lo suyo; una entidad solo lo suyo) | Seguridad (E6/E7) | P1 |
| A7 | `POST /auth/refresh`, `POST /auth/logout` | Sesión | P2 |
| A8 | `POST /auth/olvide-contrasena` y `/restablecer-contrasena` | El boceto tiene "¿Olvidaste tu contraseña?"; la consigna no lo pide | P2 |

### 1.2 Servicio de donaciones y donantes
| # | Endpoint | Pantalla / Requisito | Prio |
|---|---|---|---|
| D1 | `GET /donaciones-independientes` con filtros `estado`, `donante`, `categoria`, `subcategorias`, `vencimientoHasta`, `page` | Admin: pendientes de asignación y vencidas (Req. UI 16 y 17). Hoy solo se consulta por donante o por id | P1 |
| D2 | `GET /donaciones-independientes/{id}/historial` | Trazabilidad y auditoría de estados (E2): fecha, justificación de entrega fallida, patente del camión | P1 |
| D3 | `GET /donaciones-independientes/entregadas/mapa?categoria&zona` | Mapa interactivo de entregadas con detalle al hacer clic (Req. UI 2): categoría, descripción, cantidad, entidad, fecha, fotos y coordenadas. Las coordenadas hoy las geocodifica logística (ver decisión 4) | P1 |
| D4 | `GET /donaciones-independientes/destacadas?desde=` | Landing: "ejemplos destacados de donaciones del último mes" (Req. UI 1) | P1 |
| D5 | `GET /donaciones-independientes/entregadas/fotos?limite=` (público) | Landing: "visualización de fotos de donaciones entregadas sin login" (Req. UI 1.i). Las fotos las sube la entidad al confirmar | P1 |
| D6 | Subida y descarga de fotos: `POST /archivos/fotos` (multipart, varias) y `GET /archivos/{nombre}` | Foto opcional de cada bien al registrar la donación y fotos de la recepción. Hoy `rutaFoto` es un String | P1 |
| D7 | `POST /donantes/importar` **asíncrono** + `GET /importaciones/{id}` | CSV de más de 10.000 filas (Req. UI 20; hay un archivo de prueba de 20.000). Por email: si existe se actualiza, si no se crea el usuario y se envían credenciales. Respuesta con `{total, creados, actualizados, errores[fila, motivo]}` | P1 |
| D8 | `DELETE /donantes/{id}` | La consigna pide alta, **baja** y modificación de donantes; hoy no existe la baja | P2 |
| D9 | `PUT /donaciones/{id}` y `DELETE /donaciones/{id}` | "Operaciones CRUD sobre las donaciones" (E2); hoy hay alta, consultas y cambios de estado | P2 |
| D10 | `GET/POST/DELETE /donantes/{id}/representantes` | Las personas jurídicas tienen representantes habilitados (E1). Hoy el representante se identifica por documento al registrar la donación (verificar si ya se carga al crear la jurídica) | P2 |
| D11 | `GET /admin/estadisticas` | Panel admin: métricas agregadas y evolución general del sistema (E2). Incluye los KPIs con variación contra el mes anterior que muestra el boceto | P2 |
| D12 | `GET /estadisticas/publicas` | Contadores de la landing del boceto (donaciones, entidades, donantes activos, kg). La consigna no los exige | P2 |
| D13 | `GET /donantes/{id}/donaciones/resumen` y `GET /entidades/{id}/donaciones-asignadas/resumen` | KPIs por estado de los bocetos de Mis Donaciones y Donaciones Asignadas | P2 |
| D14 | `GET /entidades/{id}/necesidades/resumen` | KPIs de Mis Necesidades | P3 |
| D15 | `GET /catalogos/...` (unidades, tipos de documento, tipos de contacto, tipos jurídicos, tipos de período) y provincias/ciudades | Alimentar formularios; el front puede hardcodearlos | P3 |

### 1.3 Servicio de incentivos
| # | Endpoint | Pantalla / Requisito | Prio |
|---|---|---|---|
| I1 | `GET /perfiles-incentivos/categorias?ids=` (lote) o sumar nombre y categoría a las respuestas | La categoría debe verse junto al nombre en ranking y listados. Hoy `PosicionRankingResponse` solo trae `idPersona`, `posicion` y `misionesCompletadas` | P1 |
| I2 | `GET /ranking/periodos` | Historial de rankings (Req. UI 19): meses con ranking persistido. `GET /ranking?mes&anio&cantidadPosiciones` **ya existe** (por defecto 3, sirve para el top 3) | P2 |
| I3 | Acceso público al top 3 del mes | Sección visible de la aplicación (E2). Falta definir qué rutas son públicas | P1 |

Verificar que lo existente alcance para Req. UI 7 (misiones e insignias): `GET /perfiles-incentivos/{id}/misiones-disponibles` debería devolver cada misión con estado (bloqueada / en curso / completada), progreso y **distancia restante**, y `/insignias` las obtenidas y su visibilidad. La pérdida de progreso de "Racha" también debe verse (E3 la marca como aspecto a revisar).

### 1.4 Servicio de logística (y su exposición vía broker)
| # | Endpoint | Pantalla / Requisito | Prio |
|---|---|---|---|
| L1 | `POST /camiones/{patente}/ubicacion` (lat, lng, timestamp) | Monitoreo de camiones en tiempo real (E3). No existe nada de ubicación de camiones: lo reporta la app del chofer o un simulador | P1 |
| L2 | `GET /entrega/seguimiento?idsDonacion=a,b,c` (lote) y `GET /donaciones/{idDonacion}/seguimiento` | Seguimiento en mapa (Req. UI 9 y 14): estado de la entrega, camión, última ubicación y **hora de última actualización**. Logística no puede invocar a donaciones, así que recibe los ids | P1 |
| L3 | `POST /entrega/{id}/fotos` (varias) y ajustar `POST /entrega/{id}/recibida` | Hoy `recibida` **exige una foto** en el body. La consigna: la entidad confirma y **luego** carga fotos (Req. UI 12) | P1 |
| L4 | `GET /entrega?estado=NO_RECIBIDA` (y por entidad) | Los administradores revisan las no recibidas (E3). `POST /entrega/{id}/pendiente` ya existe para devolverla a pendiente | P1 |
| L5 | Broker: exponer los endpoints anteriores y `/camiones` | Todo el front pasa por el broker, o llama directo a logística (decisión 3) | P1 |
| L6 | `POST /ruta/callback` | URL de callback para que el planificador externo informe las rutas (E3, requisito de implementación 1). Hoy se usa Google Routes de forma sincrónica (decisión 5) | P2 |
| L7 | `GET /ruta?fecha` y `GET /ruta/{id}` con camión y entregas ordenadas | Vista admin de rutas del día y app del chofer. No está en los requerimientos mínimos de UI (verificar qué devuelve hoy `GET /ruta/`) | P3 |

### 1.5 Servicio de notificaciones
Los endpoints REST no hacen falta. Hay que **verificar que se emitan** los eventos que pide la consigna:
- Donante inactivo más de 20 días (existe el job), donación asignada (donante y entidad), misión cumplida, cambio de categoría.
- **Inicio de ruta** a entidades y donantes de la ruta, con **enlace al mapa de seguimiento** (no lo encontré en el código).
- Entrega exitosa con comprobante de fecha, hora y camión (existe).
- Entrega no satisfactoria a entidad, donante **y administradores** (verificar).

Opcional (P3): `GET /notificaciones?idPersona`, `PATCH /notificaciones/{id}/leida` y `GET /notificaciones/no-leidas/count` si se mantiene la campana del boceto.

### 1.6 Transversales de las entregas finales (no son pantallas)
- **E7:** `/actuator/health` en cada servicio para el monitoreo y autorestart, rate limiting en el punto de entrada, y una interfaz **gRPC o GraphQL** (a elegir) en donaciones o logística.
- **E3:** documentación Swagger y colección de Postman por servicio.

---

## 2. Ajustes a endpoints que ya existen

| Endpoint actual | Ajuste | Para |
|---|---|---|
| `GET /donantes/{id}/donaciones-independientes` | filtros `estado`, `categoria`, `subcategorias` (varias) y paginación; sumar nombre de la entidad (hoy solo `organizacionCuit`), fotos y patente | Req. UI 5 |
| `DonacionResponse` | nombre de entidad y de donante, fecha de entrega | listas de donante, entidad y admin |
| `GET /donantes` | búsqueda `q`, filtro `tipo`, paginación | gestión de donantes y buscador de Registrar donación |
| `GET /entidades` | filtros `q` y `tipo`, cantidad de necesidades vigentes y de donaciones recibidas | Req. UI 6 |
| `EntidadBeneficiariaDto` | sumar descripción institucional (el boceto la muestra) y la lista de representantes con sus correos | registro y catálogo de entidades |
| `GET /entidades/{id}/donaciones-asignadas` | filtro por estado, donante y fechas, e `idEntrega` para poder confirmar | Req. UI 11 y 12 |
| `POST /donantes/{id}/donaciones` | el boceto no captura tipo de bien (perecedero/usable), vencimiento, "usado" ni representante; el request actual tampoco pide peso/volumen/altura aunque logística los usa para la capacidad | Req. UI 15 |
| Registro de donante por la persona administradora | enviar el **correo de bienvenida** con acceso (E1); hoy el boceto reutiliza el registro con contraseña | Req. UI 15 |
| `PATCH /camiones/{patente}` y `/disponibilidad` | confirmar que editan volumen, altura y peso | Req. UI 18 |

---

## 3. Decisiones pendientes

1. ¿Los donantes **jurídicos** ven la sección Incentivos? (Req. UI 7 dice "humana").
2. **Mapeo de estados** de la consigna a los bocetos (ver sección 5).
3. ¿El front llama a logística **a través del broker** o directo? El broker hoy no expone `/camiones`.
4. **Coordenadas** para el mapa: ¿se geocodifica en donaciones o se consultan a logística? (Logística las guarda en `Direccion.latitud/longitud`.)
5. **Planificador de rutas:** ¿se mantiene Google Routes sincrónico o se implementa el callback que describe la consigna?
6. **Auth propia o Keycloak/Spring Authorization Server** para cumplir SSO y Social-Login.
7. **Notificaciones en la app:** ¿se descarta la campana de los bocetos o se implementa la bandeja?
8. **Datos de la persona humana:** la consigna pide "edad"; el boceto y el DER usan fecha de nacimiento.

---

## 4. Bocetos que faltan

### P1 — los pide la consigna y no están
1. **Landing, secciones faltantes:** galería pública de fotos de donaciones entregadas (Req. UI 1.i), enlaces a información legal y de privacidad (1.iii) y las donaciones destacadas del último mes con propósito y objetivos.
2. **Información legal y de privacidad** (términos y política; la consigna linkea la Ley de Protección de Datos Personales).
3. **Registro de entidad beneficiaria** (la pestaña existe pero solo se bosquejó el flujo de donante): razón social, dirección completa, teléfono y correos de los representantes designados.
4. **Registro de persona jurídica donante:** razón social, tipo (Gubernamental, ONG, Empresa, Institución), rubro, medios de contacto y representantes.
5. **Seguimiento de entregas en mapa** para donante y entidad (Req. UI 9 y 14): marcadores de camiones con ubicación y "última actualización", y la entrega asociada. Hoy solo hay un botón "Seguir".
6. **Confirmar recepción con fotos (entidad):** carga de fotos y la opción "No recibí la entrega" (Req. UI 12; E3 pide gestionar la recepción en todos los casos).
7. **Detalle de donación con historial de estados:** bienes, fotos, entidad asignada, camión, justificación de entrega fallida y comprobante. Lo usan donante, entidad y administrador.
8. **Mi impacto / perfil del donante:** totales históricos, gráficos de evolución por período, comparación mensual, organizaciones ayudadas, posición en el ranking, categoría visible y configuración de visibilidad de insignias. Es un requisito de la analítica (E2) y no está en ningún boceto.
9. **Asignación de donación (admin):** resultado de los algoritmos (intersección o ambos rankings), entidad y necesidad con lo que falta cubrir, y confirmación (Req. UI 17). Incluye la ejecución a demanda.
10. **Top 3 mensual** en una sección visible (landing o inicio del donante).
11. **Historial de rankings (admin):** selector de mes (Req. UI 19). El botón "Ver historial" no tiene pantalla.
12. **Revisión de entregas no recibidas (admin):** listado, motivo y decisión de devolver al depósito (E3).
13. **Alta y edición de camión:** patente, volumen (m³), altura (m), capacidad de carga (kg) y disponibilidad. Los botones "Agregar camión" y "Gestionar" no tienen formulario.
14. **Resultado de la importación CSV:** progreso para más de 10.000 filas, creados, actualizados y errores por fila.
15. **Activación de cuenta** (primer acceso desde el mail de bienvenida) y **botones de login social** (SSO).

### P2
16. **Registrar entrega fallida (admin):** justificación obligatoria, por ejemplo "tocamos timbre pero nadie respondió" (E2).
17. **Listado general de donaciones (admin)** con filtros por estado, categoría y vencimiento.
18. **Editar necesidad** (los campos editables dependen del tipo), confirmación de eliminar, necesidades inactivas con "Reactivar" e historial de períodos de las recurrentes.
19. **Detalle público de entidad** ("Ver Detalle"): perfil y necesidades vigentes.
20. **Detalle de donante (admin):** datos, contactos, representantes, donaciones y perfil de incentivos.
21. **Analítica general del sistema (admin):** evolución general (E2).
22. **Donación registrada:** resultado mostrando las donaciones independientes generadas por la segmentación.
23. **Recuperar contraseña** (el boceto de login lo linkea).
24. **Estados transversales** que exige el maquetado de E6: toasts de resultado, loaders o skeletons para esperas mayores a 300 ms, estados vacíos, errores, sesión expirada y sin permiso, tooltips y onboarding hints. La navegación debe llegar a cada función en **máximo 3 niveles**.

### P3
25. Gestión de entidades por el admin (alta, edición, baja). La consigna pide el CRUD por API, pero no figura en los requerimientos de UI.
26. Rutas del día y hoja de ruta; vista mínima del chofer para iniciar ruta (fuera de los requerimientos mínimos de UI).
27. Bandeja de notificaciones (solo si se decide mantener la campana).
28. Gestión de catálogo de categorías y subcategorías.

---

## 5. Ajustes a los bocetos existentes (donde la consigna manda)

| Boceto | Ajuste |
|---|---|
| **Mis Incentivos** | Quitar puntos, "Bronce" y "Puntos totales". Mostrar categoría actual (Colaborador / Sostenedor / Transformador), misión actual con progreso y distancia restante, misiones en orden secuencial (las siguientes bloqueadas) e insignias obtenidas |
| **Ranking** | Ordenar y mostrar por **misiones cumplidas en el mes**, no por puntos ni cantidad de donaciones; mostrar categoría junto al nombre; destacar el top 3 |
| **Mis Donaciones (donante)** | Filtros obligatorios por **estado** y **categoría/subcategoría(s)** (selección múltiple). Estados de la consigna: En depósito, Asignación realizada, Lista para entregar, En traslado, Entregada, Entrega fallida, Vencida. Los 5 KPIs del boceto deben agruparlos (propuesta: Pendiente = En depósito; Asignada = Asignación realizada + Lista para entregar; En tránsito; Entregada; Vencida; y "Entrega fallida" mostrada como reprogramada) |
| **Donaciones Asignadas (entidad)** | Eliminar el estado "Pendiente de confirmación". El botón **Confirmar recepción** aparece cuando la entrega está **En traslado** y abre la carga de fotos; sumar "No recibí la entrega". "Seguir entrega" debe abrir el mapa de seguimiento |
| **Camiones** | Mostrar patente, volumen, altura y capacidad en kg; estado Disponible / No disponible (quitar "En ruta" y "Mantenimiento" o derivarlos). El código "CAM-001" no existe: se identifica por patente |
| **Registrar Necesidad** | Subcategoría y descripción breve; para **recurrente** agregar tipo de período (semanal, quincenal, mensual, trimestral, semestral, anual) e inicio opcional; **Situación** solo en extraordinaria; la unidad sale de la subcategoría; no existe "urgencia/prioridad" |
| **Registrar Donación** | Agregar tipo de bien (perecedero/usable), **fecha de vencimiento** para perecederos, **nuevo/usado** donde corresponda y representante cuando el donante es jurídico |
| **Registrar Donante (admin)** | Sin campo de contraseña: la persona administradora carga los datos y el sistema envía el correo de bienvenida. Persona humana: nombre, apellido, edad, documento, género, dirección y al menos un contacto (email obligatorio; teléfono y WhatsApp opcionales) con contacto predeterminado |
| **Login** | Sumar login social; los tres perfiles son Donante, Entidad y Administrador (sin chofer) |
| **Landing** | Los contadores no los pide la consigna (se pueden mantener); sumar galería de fotos y enlaces legales; el enlace "Mapa" y "Entidades" funcionan sin login |
| **Mapa de donaciones** | Alineado con la consigna (entregadas, detalle al clic). Mantener la leyenda por categoría |
| **Header de todos los paneles** | La campana de notificaciones es opcional (decisión 7) |
| **Importación** | Aclarar que sirve para "otorgar un usuario" a donantes ya registrados y mostrar el resultado de la carga |

---

## 6. Ya cubierto por endpoints existentes

Categorías y subcategorías (`/categorias`); alta, edición, contactos y dirección de donantes; `POST /donantes/{id}/donaciones`; cambios de estado (`vencida`, `en-traslado`, `entregadas`, `entrega-fallida`); asignación (`/asignaciones/generar-posibles`, `/posibles/{id}`, `/realizadas`, `/asignar`); CRUD de entidades y de necesidades (incluye `reactivar` y `/periodos`); CRUD de camiones y disponibilidad; ranking por `mes`, `anio` y `cantidadPosiciones`; perfil de incentivos, misiones, insignias y visibilidad; estadísticas del donante (`/estadisticas`, `/evolucion`, `/comparacion`); `recibida`, `no-recibida` y `pendiente` de entregas; `ruta/generar`, `siguiente` e `iniciar`.
