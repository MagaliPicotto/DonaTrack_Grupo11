# Pendientes del área "Público y acceso"

Este archivo lista lo que el área pública necesita fuera de su alcance y por qué se resolvió así por ahora.
Ninguno de estos cambios se hizo en archivos compartidos.

## 1. Cambios necesarios en archivos compartidos

| Archivo | Cambio propuesto | Motivo y solución temporal |
|---|---|---|
| `fragments/layout.html` | Agregar `lang="es"` al `<html>`. | WCAG 3.1.1. Por ahora cada página del área pone `lang="es"` en su `div#cuerpo`. |
| `fragments/toast.html` (no existe) | Crear el fragment del toast con `role="status"` o `role="alert"`, botón de cierre y autocierre. | Copia local en `publico/parciales/toast.html` + `js/publico/avisos.js`. El documento de estructura base lo nombra, pero el archivo no existe. |
| `fragments/empty-state.html` (no existe) | Crear el estado vacío con ícono, título, texto y slot de acción. | Copia local en `publico/parciales/vacio.html`. |
| `fragments/footer.html` (no existe) | Crear el pie común. | Copia local en `publico/parciales/pie.html`. |
| `fragments/breadcrumb.html` (no existe) | Crear el breadcrumb. | En el nivel 3 se usa `page-header` con `volverHref`. |
| `fragments/input.html`, `select.html`, `textarea.html` | Agregar las props `describedBy` (para `aria-describedby`) e `inputmode`. | Sin `aria-describedby`, el error no se asocia al campo (WCAG 1.3.1 y 3.3.1). Hay una copia accesible en `publico/parciales/campos.html`, con el mismo marcado y las mismas clases `dt-*`. |
| `fragments/field.html` | Poner `id` a los mensajes de error y ayuda (`{paraId}-error` / `{paraId}-ayuda`) y agregar la prop `opcional`. | Mismo motivo. Cuando esté, `parciales/campos.html` se puede reemplazar por `field` + `input`. |
| `fragments/callout.html` | Prop `rol` (hoy es fijo `role="note"`) y slot de contenido (lista, enlaces, `<details>`). | El resumen de errores necesita `role="alert"` y enlaces a cada campo. Se usan las clases `dt-callout` en `parciales/resumen-errores.html`, y el login envuelve el callout en un `div role="alert"`. |
| `fragments/navbar.html` | (a) Menú móvil o comportamiento responsive. (b) Slot o prop para el menú de usuario con "Salir". (c) Poder ocultar la campana. | (a) A 360 px la navbar desborda. `publico.css` la deja hacer wrap y oculta el nombre del logo por debajo de 480 px, solo dentro de `.pub-pagina`. (b) Con la sesión demo, "Salir" está en una barra debajo de la navbar. (c) La campana del usuario demo apunta a `/`. |
| `fragments/progress-bar.html` | Prop `etiquetaAccesible` (`aria-label` o `aria-labelledby` del `role="progressbar"`). | Hoy la barra no tiene nombre accesible propio. El texto visible "8 de 30 unidades" está al lado. |
| `fragments/icon-button.html` | Admitir atributos `data-*`. | `registro.js` encuentra el botón "Quitar" por la clase `.dt-iconbtn` dentro de la fila. |
| `fragments/icon.html` | Agregar íconos `calendar`, `log-out`, `image` y `lock`. | Se usan `clock`, `upload` y `shield` como reemplazo. |
| `static/css/donatrack.css` | (a) Áreas táctiles de 48×48: `.dt-btn--sm/md` (32/40 px), `.dt-iconbtn` (32), `.dt-chip` (40), `.dt-input` (44), `.dt-inputwrap__toggle` (32) y `.dt-nav__link` (20). (b) Tokens de tipografía responsive (`.text-display` mide 56 px también en celular). (c) El `main` global tiene padding fijo de 24 px. | `publico.css` lo resuelve solo dentro de `.pub-pagina` (`min-height`/`min-width: var(--space-12)`, `font-size` con `calc()` de tokens y padding de `.pub-main`). Conviene moverlo a la base para todas las áreas. |
| `static/js/donatrack.js` | El documento de estructura menciona el menú móvil y el cierre de avisos, pero hoy solo resuelve el toggle de contraseña. | Comportamiento local en `js/publico/avisos.js` y `formularios.js`. |
| `pom.xml` | Agregar `spring-boot-starter-validation` y pasar a Bean Validation. | Por ahora se usa `publico.validacion.ValidadorFormularios`, que devuelve `Map<campo, mensaje>`. Las reglas son las mismas que se pondrían con `@NotBlank`, `@Email` y `@Pattern`. |

## 2. Dependencias de backend para pasar de mock a API real

Cada interfaz de `publico.api` tiene hoy un `*Mock` con `@Profile("!api")`. Hay que crear la versión `*Rest` con `@Profile("api")`; los controllers y las vistas no cambian.

1. **Coordenadas de las entidades para el mapa.** `EntidadResponse` no trae latitud ni longitud, y `PuntoMapa` es solo del front. Se necesita agregarlas a `Direccion` o exponer `GET /entidades/mapa`, con la cantidad de donaciones recibidas y la fecha de la última entrega.
2. **Listado de fotos de recepción.** Hoy solo existe `GET /fotos/recepcion/{nombre}`. Falta `GET /fotos/recepcion?limite=` (o que `DonacionResponse` traiga la URL), con el bien, la cantidad, la unidad, la entidad, la fecha y la categoría. Con la categoría se habilita el filtro opcional por chips de la galería.
3. **Donaciones entregadas desde una fecha.** Usar `GET /donaciones-independientes?estado=ENTREGADO&entregadaDesde=`. `DonacionEntregada.unidad` y `fechaEntrega` son campos solo del front: hay que confirmar que el backend los expone.
4. **Registro público que cree el usuario en Keycloak.** `POST /donantes` y `POST /entidades` no crean credenciales. Se necesita un flujo que dé de alta a la persona en el servicio de autenticación con el correo y la contraseña del formulario, y que asigne el rol (`DONANTE` o `ENTIDAD`). La entidad queda pendiente de validación por una persona administradora.
5. **Login real con Keycloak y Google.** OAuth2 Authorization Code con Spring Security (`spring-boot-starter-oauth2-client`). `/oauth2/authorization/keycloak` es el endpoint estándar y Google se configura como Identity Provider en Keycloak. Cuando esté, se borran `SsoDemoController` y `AccesoApiMock`, el atributo de sesión `usuarioDemo` y `POST /logout-demo`, que pasa a ser el logout de Spring Security con CSRF. Las rutas `/sesion-expirada` y `/sin-permiso` quedan listas para `invalidSessionUrl` y `accessDeniedPage`.
6. **Recuperación de contraseña.** Usar el flujo "Forgot password" de Keycloak o un endpoint propio. La respuesta tiene que seguir siendo neutra: no revelar si el mail existe.
7. **Endpoint público del Top 3.** `GET /ranking` de incentivos hoy es para usuarios autenticados. Hace falta un endpoint público, sin datos sensibles, con el nombre, la categoría, la posición y las misiones completadas del mes.
8. **Estadísticas del sistema.** `GET /estadisticas/sistema` es para personas administradoras. Hace falta una versión pública que traiga solo los totales.

## 3. Decisiones tomadas

- **Registro público implementado aunque los bocetos lo sacaron.** La consigna manda (R1.ii y R3).
- **Login sin selector de rol.** El rol sale del usuario, como en el boceto final.
- **Campos accesibles locales** (`parciales/campos.html`). Se reproduce el marcado de `field` e `input` y se agrega `aria-describedby`, porque los fragments no lo permiten.
- **Formularios con `novalidate` y `required`.** Se ven siempre los mensajes del servidor (inline + resumen) y se conserva la semántica de obligatorio.
- **Un solo POST por registro.** Las secciones van en `<fieldset>` y el stepper es solo indicativo; `formularios.js` lo actualiza según la sección con foco.
- **Las filas de representantes vacías se descartan en el servidor** (`compactarRepresentantes`). Así un índice salteado no genera errores fantasma.
- **Género opcional** en las personas humanas y en los representantes, como en el boceto (sin asterisco). Si se elige, tiene que ser un valor del enum.
- **El correo es obligatorio en los tres registros** porque es el usuario de la cuenta. El teléfono es obligatorio solo para la entidad, como pide la consigna.
- **"Medio de contacto preferido" ofrece siempre las 3 opciones.** El servidor valida que el elegido esté cargado, para no depender de JS.
- **Leaflet 1.9.4 se sirve localmente** desde `static/vendor/leaflet/`. Se descargó de unpkg y se verificó con los hashes SRI oficiales (`leaflet.js` `sha256-20nQCchB9co0qIjJZRGuk2/Z9VM+kNiyxNV1lvTlZBo=`, `leaflet.css` `sha256-p4NxAoJBhIIN+hmNHrzRCf9tD/miZyoHS5obTRR9BMY=`).
- **Los tiles de OpenStreetMap se cargan desde `tile.openstreetmap.org`.** Para producción conviene un proveedor con SLA, por la política de uso de OSM.
- **El mapa desactiva el zoom con la rueda del mouse** para no interrumpir el scroll de la página. Si Leaflet no carga, se muestra un aviso y queda la lista alternativa.
- **Las fotos del mock son SVG propios** (`static/img/publico/`), con los colores hex de los tokens, porque un SVG cargado con `<img>` no puede leer variables CSS.
- **Sin filtro por categoría en la galería.** `FotoEntrega` no trae categoría y no se inventaron campos.
- **Etiquetas legibles y formatos es-AR en `publico.vista.Etiquetas`.** Las vistas lo usan como `${etiquetas...}` y lo agrega el `@ControllerAdvice` `NavegacionPublica`, que no depende de otros beans para no romper los tests de otras áreas.
- **Las estadísticas de la landing se formatean con separador de miles es-AR** ("2.847"). Por eso se actualizó `ClienteWebMvcTest`, que ahora también importa los mocks.
- **El 404 de una entidad (o de un id mal formado) devuelve `publico/no-encontrada.html` desde el controller**, sin tocar la página de error global.
- **Enlaces inline en párrafos.** Se les dio igualmente `min-height` de 48 px con `.pub-enlace`. La excepción "inline" de WCAG 2.5.8 no se usó salvo dentro de textos corridos.
- **Tras el login demo se llama a `changeSessionId()`** para evitar la fijación de sesión, aunque todavía no haya seguridad real.
