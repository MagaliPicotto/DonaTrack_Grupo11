# Mejoras de experiencia e interfaz (Entrega 6)

Este documento resume los cambios de interfaz y experiencia de uso hechos para cerrar la Entrega 6 y la devolución de la entrega anterior. Está ordenado por tema y cuenta qué cambió para quien usa DonaTrack.

---

## 1. Indicadores de carga

**Qué pide el enunciado:** mostrar un indicador mientras el sistema tarda más de 300 ms en responder.

- **Indicador general en todo el sitio:** al pasar a otra pantalla o enviar un formulario, si la respuesta tarda más de 300 ms, aparece un círculo girando con el texto "Cargando…" y la pantalla queda oscurecida para que no se toque nada dos veces. Si la respuesta es rápida no aparece, así no hay parpadeos.
- **Textos propios en las acciones lentas:**
  - Al **importar donantes**: "Importando donantes… con archivos grandes puede tardar varios minutos".
  - Al **asignar una donación** a una entidad: "Asignando la donación y cargándola en logística…".
- No aparece al abrir links en otra pestaña, al descargar archivos ni al cerrar ventanas emergentes.
- Al volver con el botón "atrás" del navegador se oculta solo.

---

## 2. Listados: páginas, cantidad por página y orden

**Problema que había:** los listados del administrador traían **todos** los registros de una vez. Con miles de donantes importados por CSV, las pantallas se volvían muy lentas.

### Paginación con cantidad elegible
- Todos los listados se muestran **por páginas**, con botones "Anterior" y "Siguiente" y el texto "Página X de Y · N resultados".
- En cada listado se puede elegir **cuántos mostrar por página: 10, 20, 50 o 100**.
- Al buscar o filtrar se conserva la cantidad elegida.
- Listados que ahora tienen páginas:
  - Administrador: **donaciones, donantes, entidades y camiones**.
  - Sitio público: **catálogo de entidades**.
  - Donante: **mis donaciones**.
  - Entidad: **historial de donaciones asignadas**.

### Ordenar tocando la columna
- En las tablas del administrador se puede **ordenar tocando el título de una columna**. Un segundo toque invierte el orden (ascendente o descendente). Una flecha muestra la columna y el sentido activos.
- Columnas ordenables:
  - **Donaciones:** descripción, vencimiento y estado.
  - **Donantes:** nombre y tipo.
  - **Entidades:** nombre, tipo y dirección (por ciudad).
  - **Camiones:** patente, volumen, altura, peso máximo y disponibilidad.
- El orden se aplica a **todos** los resultados, no solo a la página que se ve.
- Al buscar, filtrar o cambiar de página se conserva el orden elegido.

### Filtros resueltos en el servidor
- El filtro de **vencimiento** del listado de donaciones (vencidas, vencen en 30 días, vencen en más de 30 días, sin vencimiento) ahora lo resuelve el servicio de donaciones, junto con el estado y la categoría. Así los totales y las páginas son correctos.
- El listado de donaciones muestra el **nombre del donante** sin cargar a todos los donantes del sistema. En el sitio público ese nombre no se muestra.

---

## 3. Donantes dados de baja

- En el listado de donantes hay un selector **"Mostrar: Activos / Dados de baja / Todos"**.
- Los dados de baja aparecen con una etiqueta roja **"Dado de baja el dd/mm/aaaa"**.
- A los dados de baja no se les ofrecen los botones "Editar" ni "Baja".
- El título del listado cambia según lo elegido ("Donantes registrados", "Donantes dados de baja" o "Todos los donantes").

---

## 4. Importación de donantes por CSV

**Antes:** el resultado era un texto del tipo "X donantes procesados", y una sola fila con error cortaba toda la importación.

**Ahora:**
- El resultado muestra **cuatro números**:
  - **Agregados:** donantes nuevos.
  - **Ya existían:** el email ya estaba registrado; se actualizaron sus datos.
  - **Omitidos:** el documento ya lo tiene otra persona.
  - **Con error:** filas que no se pudieron leer.
- Debajo aparece la lista **"Filas que no se importaron"**, con el número de fila y el motivo. Por ejemplo: "Fila 7: tipo de documento inválido: DNIX". Se muestran las primeras 50.
- **Una fila con error ya no corta la importación:** se informa y se sigue con la siguiente.
- Las filas vacías que agrega Excel al exportar (",,,," o ";;;") se ignoran.
- La ayuda de la pantalla muestra el orden correcto de las columnas del archivo.

---

## 5. Historial de estados de una donación

- **Se agregó la hora** a cada cambio de estado (antes solo había fecha): ahora se ve "dd/mm/aaaa hh:mm".
- **Línea de tiempo:** el historial se muestra como una línea vertical con un punto de color por estado (verde, azul, amarillo, naranja o rojo, según el tipo de estado). El estado actual queda destacado con la etiqueta **"Actual"**.
- Está en el detalle de la donación de las tres áreas: **administrador**, **donante** y **entidad**.

---

## 6. Mapa de la página de inicio

Se reorganizó la ventana que aparece al tocar una entidad en el mapa, con una **jerarquía de textos** clara:

1. **Tipo de organización** como antetítulo, en mayúsculas y en verde (por ejemplo "ONG").
2. **Nombre de la entidad** como título, más grande y en negrita.
3. **Rubro** debajo, en gris.
4. Una línea divisoria y los **datos con su etiqueta**: donaciones recibidas (destacado en grande), ubicación y fecha de la última entrega.
5. Un **botón "Ver entidad"**, en lugar de un link de texto.

---

## 7. Rutas de los camiones

**Antes:** una tabla con la patente, la fecha y la cantidad de entregas de cada camión. No se veía el recorrido, ni en qué parada iba cada camión, ni cómo venían las entregas.

**Ahora** la pantalla "Rutas de los camiones" del administrador muestra:

- **Elegir el día:** por defecto hoy, con un botón "Volver a hoy" si se mira otro día.
- **Resumen del día:** camiones con ruta, entregas en total, entregadas, por entregar y no recibidas.
- **Mapa de recorridos:**
  - Cada camión con **su propio color** y la línea de su recorrido.
  - Las paradas **numeradas en el orden de la ruta**. Las que ya se cerraron se ven en gris.
  - El **camión** con su patente, en la última entrega que cerró (o en el depósito, si todavía no cerró ninguna).
  - Al tocar una parada se ve el número, la entidad, la dirección y el estado.
  - Una **leyenda** con el color y el estado de cada camión, y un "?" que explica cómo leer el mapa.
- **Una tarjeta por camión** con:
  - Estado de la ruta: **Sin iniciar, En curso o Terminada**.
  - **Barra de avance** ("3 de 5 paradas cerradas").
  - **Próxima parada** a visitar.
  - La **lista de paradas en orden**, cada una con la entidad, la dirección, la cantidad de donaciones y su estado (Pendiente, En camino, Entregada o No recibida).

---

## 8. Ranking del administrador

Al revisar las pantallas encontramos que **el ranking mensual del administrador daba error cuando había posiciones cargadas**: intentaba mostrar "donaciones" y "kilos", datos que el ranking no tiene. Ahora la tabla muestra lo que realmente informa el servicio de incentivos: **puesto, donante, categoría y misiones completadas**.

---

## 9. Buscadores en listas largas

- **Registrar donación, paso "¿Quién dona?":** antes había una lista desplegable con todos los donantes, inmanejable con miles. Ahora hay un **buscador**: se escriben al menos 2 letras del nombre, la razón social o el número de documento, aparecen hasta 10 resultados y se elige uno con el botón "Elegir". Si no hay coincidencias, lo avisa.
- **Todas las listas desplegables con más de 12 opciones** del sitio (subcategorías, ciudades, donaciones pendientes en Asignación, etc.) tienen ahora un **campo para filtrar escribiendo**. No distingue mayúsculas ni acentos: escribir "cordoba" encuentra "Córdoba". Si las opciones se cargan después (por ejemplo las ciudades al elegir la provincia), el filtro aparece en ese momento.

---

## 10. Tooltips (ayudas "?")

Se agregó un botón **"?"** que, al pasar el mouse, al tocarlo en el celular o al llegar con el teclado, muestra una breve explicación. Se cierra con Esc o tocando afuera. Su zona para tocar mide 48 × 48 px, como pide el enunciado para pantallas táctiles.

### Dónde están

**Administrador · Registrar donación**
- *DNI del representante que entrega:* las personas jurídicas donan a través de un representante; se registra quién trajo la donación.
- *Categoría y subcategoría:* las entidades piden por subcategoría; elegir la correcta permite asignar bien la donación.
- *Unidad de medida:* unidad en la que se cuenta la cantidad (kg, litros, unidades).
- *Fecha de vencimiento:* solo para perecederos; si vence antes de entregarse, la donación pasa a "Vencida".
- *Estado del bien:* nuevo o usado; la entidad lo ve al recibir la donación.

**Administrador · Camiones (alta y edición)**
- *Volumen de carga:* logística lo usa para decidir qué donaciones entran en cada viaje.
- *Altura de carga:* un bien más alto no se carga en ese camión.
- *Peso máximo:* el peso total de un viaje no puede superarlo.
- *Disponibilidad:* un camión no disponible sigue en la flota pero no recibe rutas nuevas (por ejemplo, si está en el taller).

**Administrador · Otros**
- *Asignación, "Donación pendiente":* son las donaciones en depósito y sin vencer; al elegir una se ven las entidades que recomiendan los algoritmos de selección.
- *Alta y edición de donantes, "Medio de aviso predeterminado":* por ese medio le llegan al donante los avisos.

**Entidad · Necesidades**
- *Tipo de necesidad:* diferencia entre recurrente (se repite cada período) y extraordinaria (por una situación puntual).
- *Subcategoría:* las donaciones se asignan por subcategoría, y la unidad sale de ella.
- *Cantidad objetivo:* cuánto se necesita en total, o por período.
- *Frecuencia:* cada cuánto se renueva la necesidad.
- *Situación:* qué origina una necesidad extraordinaria; ayuda a priorizarla.
- Al **editar** una necesidad: cómo afecta cambiar la cantidad o la frecuencia en las recurrentes.

**Entidad · Confirmar recepción**
- *Justificación (cuando no se recibió):* qué contar, y que el equipo revisa el caso.

**Entidad y donante · Seguimiento en el mapa**
- *Última actualización:* qué significa ese dato y de dónde sale la ubicación del camión.

**Donante · Incentivos**
- *Posición en el ranking:* por qué se muestra el del último mes cerrado.
- *Mostrar mis insignias:* cómo se ganan las insignias y dónde se ven.

**Registro de donantes y entidades**
- *Contraseña:* mínimo de 8 caracteres y la recomendación de combinar letras y números.
- *WhatsApp (opcional):* que permite recibir avisos por WhatsApp.
- *CUIT* (entidades): formato y que no puede repetirse.
- *Tipo de organización* (entidades): las opciones posibles.

---

## 11. Guías de primeros pasos

**Qué pide el enunciado:** ayudas de primer uso ("onboarding hints") en los flujos críticos.

En la pantalla de inicio de cada área aparece una tarjeta con los **pasos básicos**. Desaparece al tocar **"Entendido"** y no vuelve a mostrarse en ese navegador.

- **Donante, "Cómo funciona DonaTrack":** llevás la donación al depósito, la asignamos y te avisamos, la seguís en el mapa y cada donación suma a tus misiones e insignias.
- **Entidad, "Cómo recibir donaciones":** cargás tus necesidades, te avisamos cuando te asignan una donación, seguís el camión y confirmás la recepción con una foto.
- **Administrador, "Tareas principales":** registrar las donaciones que llegan, asignar las pendientes, mantener la flota de camiones e importar donantes por CSV.

---

## 12. Accesibilidad, navegación y diseño adaptable

Revisamos todo el sitio contra las consideraciones de maquetado del enunciado. Además, ahora las pruebas automáticas de las pantallas del administrador entran con un usuario administrador y recorren todas sus pantallas, para detectar errores como el del ranking.



| Consideración | Resultado |
|---|---|
| **Navegación de 3 niveles como máximo** | Había un caso de 4 niveles (Inicio › Mis donaciones › Detalle › Seguimiento, en el área del donante). Se corrigió a Inicio › Mis donaciones › Seguimiento. Las demás pantallas ya cumplían. |
| **Contraste (WCAG AA)** | Todos los textos cumplen. El borde amarillo de los avisos de advertencia no llegaba al mínimo y se oscureció. |
| **Foco visible** | Todos los elementos interactivos muestran un contorno azul al recorrerlos con el teclado. |
| **Etiquetas para lectores de pantalla** | Imágenes con texto alternativo, botones con nombre, campos con etiqueta y tablas con encabezados en todas las pantallas. Los encabezados ordenables y la línea de tiempo indican a los lectores de pantalla el orden y el estado actual. |
| **Zonas para tocar de 48 × 48 px** | Botones, pestañas, campos, links del menú, tooltips y encabezados ordenables. |
| **Avisos del resultado de cada acción** | Las 32 acciones del sistema informan si salieron bien o mal, con un aviso o un banner. |
| **Diseño adaptable (celular, tablet y computadora)** | Las grillas pasan a una columna en el celular, las tablas se pueden desplazar de costado y no hay anchos fijos que rompan la pantalla. |
| **Estilo visual unificado** | Todos los componentes nuevos usan los mismos colores, tipografías, espaciados y bordes que el resto del sitio. |

---

## 13. Cómo probarlo

1. Reconstruir el servicio de donaciones y el front, y entrar como administrador.
2. **Listados:** en Donantes, Donaciones, Entidades y Camiones, cambiar la cantidad por página, pasar de página y tocar los títulos de las columnas.
3. **Donantes dados de baja:** en Donantes, elegir "Dados de baja" o "Todos".
4. **Importación:** importar un CSV con alguna fila mal cargada y revisar los cuatro números y la lista de filas no importadas.
5. **Línea de tiempo:** abrir el detalle de una donación que haya pasado por varios estados.
6. **Buscadores:** en Registrar donación, buscar un donante por nombre o documento; en una lista larga, escribir para filtrar.
7. **Tooltips:** pasar el mouse (o tocar en el celular) los "?" de los formularios listados en la sección 8.
8. **Guías:** entrar al inicio de cada área por primera vez; tocar "Entendido" y recargar.
9. **Mapa:** en la página de inicio, tocar una entidad del mapa.
10. **Rutas:** en Camiones › Rutas, revisar el mapa, la leyenda y las tarjetas; probar con otro día.
11. **Ranking:** abrir el ranking mensual con datos cargados.
12. **Celular:** repetir algunos pasos con la ventana angosta o desde un teléfono.

---

## 14. Lo que sigue pendiente de la Entrega 6

- **Inicio de sesión con Google (SSO con login social):** es un entregable explícito y todavía no está hecho.
- **Pantallas que todavía muestran datos de ejemplo:** el área del chofer, las notificaciones de donante y entidad, y "Mi impacto" y "Mi perfil" del donante.
- **Probar todo con el sistema levantado:** estos cambios pasaron las pruebas automáticas, pero el orden de los listados recién se puede comprobar con la base real.
