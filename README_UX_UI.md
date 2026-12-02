# Mejoras de experiencia e interfaz (Entrega 6)

Este documento resume los cambios de interfaz y experiencia de uso hechos para cerrar la Entrega 6 y la devolución de la entrega anterior (trabajo del 1 y 2 de diciembre de 2026). Está ordenado por tema y cuenta qué cambió para quien usa DonaTrack.

- **Secciones 1 a 13:** qué cambió en cada parte del sitio.
- **Sección 14:** el área del chofer y los usuarios internos (choferes y administradores).
- **Sección 15:** "Mi impacto" y "Mi perfil" del donante, con datos reales.
- **Sección 16:** velocidad: pantallas que hacían muchas llamadas a los servicios y ahora hacen pocas.
- **Sección 17:** cómo probarlo.
- **Sección 18:** qué falta.
- **Sección 19:** la guía de experiencia e interfaz que seguimos. Hay que respetarla en lo que falta, para que el sitio se siga viendo y comportando igual.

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

## 3. Bajas y reactivación (pestañas)

**Antes:** al dar de baja un donante o una entidad no había vuelta atrás. No se podían volver a activar, y su documento quedaba ocupado, así que tampoco se los podía registrar de nuevo.

**Ahora** todo lo que se puede dar de baja se ve en **dos pestañas**, cada una con la cantidad entre paréntesis, y lo que se puede recuperar tiene un botón **"Reactivar"**:

- **Donantes (administrador):** pestañas **"Activos"** y **"Dados de baja"**.
  - Los dados de baja muestran la fecha de baja y un botón **"Reactivar"**, en el listado y en su detalle.
  - Al reactivar, el donante vuelve a poder **iniciar sesión con su cuenta de siempre** y a registrar donaciones, y se le crea de nuevo su perfil de incentivos.
- **Entidades (administrador):** pestañas **"Activas"** y **"Dadas de baja"**, con el mismo botón **"Reactivar"**.
  - Al reactivar, la entidad vuelve a poder iniciar sesión y sus necesidades vuelven a participar de la asignación.
  - Las entidades dadas de baja solo las ve el administrador; en el sitio público no aparecen.
- **Necesidades (entidad):** pestañas **"Vigentes"** e **"Inactivas"**. Antes las inactivas quedaban en una sección al pie de la página. Cada inactiva tiene su botón **"Reactivar"**.
- **Camiones (administrador):** pestañas **"Disponibles"** y **"No disponibles"**.
  - Un camión no disponible sigue en la flota pero no recibe rutas.
  - **Acción rápida:** cada fila tiene un botón **"Marcar disponible"** o **"Marcar no disponible"** que cambia el estado al instante, sin entrar a editar el camión.
  - La baja de un camión **borra el camión para siempre**. La confirmación ahora lo dice claramente, sugiere marcarlo como "No disponible" si es algo temporal y el botón dice **"Borrar definitivamente"**.

En todas las pestañas se conservan la búsqueda, el orden y la cantidad por página.

**La baja se confirma en una ventana emergente**, sin ir a otra página. Antes, "Baja" llevaba a una pantalla aparte solo para confirmar.
- Ahora se abre una ventana sobre el listado (o sobre el detalle) con:
  - la pregunta y la consecuencia;
  - una advertencia si corresponde (por ejemplo, que la entidad tiene necesidades vigentes);
  - el botón rojo que dice exactamente qué pasa ("Confirmar baja", "Borrar definitivamente").
- "Cancelar" o Esc la cierran.
- Así funciona en donantes, entidades y camiones, igual que ya funcionaba en las necesidades.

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
  - **Quién la inició:** "Iniciada por Juan Pérez a las 08:15", o "Todavía no se inició".
  - **Pasar la ruta a otro chofer:** si el que la inició no puede terminarla, el administrador elige a otro de los choferes habilitados del camión.
- **"Ver en el mapa"** en cada tarjeta: el mapa muestra solo la ruta de ese camión y se acerca a ella; "Ver todas las rutas" vuelve a mostrarlas todas.
- **Filtros por patente y por estado de la ruta** (sin iniciar, en curso, terminada), y las tarjetas **de a 10 por página**. El mapa muestra todas las que cumplen el filtro y el resumen de arriba sigue siendo del día completo.
- **Ícono de camión** con su patente en el mapa.

---

## 8. Ranking del administrador

Al revisar las pantallas encontramos que **el ranking mensual del administrador daba error cuando había posiciones cargadas**: intentaba mostrar "donaciones" y "kilos", datos que el ranking no tiene. Ahora la tabla muestra lo que realmente informa el servicio de incentivos: **puesto, donante, categoría y misiones completadas**.

---

## 9. Buscadores en listas largas

- **Registrar donación, paso "¿Quién dona?":** antes había una lista desplegable con todos los donantes, inmanejable con miles. Ahora hay un **buscador**: se escriben al menos 2 letras del nombre, la razón social o el número de documento, aparecen hasta 10 resultados y se elige uno con el botón "Elegir". Si no hay coincidencias, lo avisa.
- **Listas desplegables con búsqueda en un solo campo:** en lugar de la lista común aparece **un único campo**. Se escribe y debajo se ven solo las opciones que coinciden; se elige con el mouse, con el dedo o con las flechas y Enter.
  - No distingue mayúsculas ni acentos: escribir "cordoba" encuentra "Córdoba".
  - Si lo escrito no coincide con ninguna opción, lo avisa ("No hay opciones que coincidan") y no deja guardar un valor inventado.
  - Se usa en todas las listas de más de 12 opciones (ciudades, donaciones pendientes en Asignación, etc.) y siempre en la **subcategoría** de "Registrar donación" y de "Nueva necesidad".
  - Si las opciones se cargan después (por ejemplo, las ciudades al elegir la provincia), el campo se arma en ese momento.
  - La lista de opciones se muestra por encima de todo, así que ninguna tarjeta la recorta.

---

## 10. Tooltips (ayudas "?")

Se agregó un botón **"?"** que, al pasar el mouse, al tocarlo en el celular o al llegar con el teclado, muestra una breve explicación. Se cierra con Esc o tocando afuera. Su zona para tocar mide 48 × 48 px, como pide el enunciado para pantallas táctiles.

La explicación aparece **por encima de todo**: antes, si el "?" estaba cerca del borde de una tarjeta, la burbuja quedaba cortada. Si no entra arriba del "?", se muestra abajo.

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

Revisamos todo el sitio contra las consideraciones de maquetado del enunciado:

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

### Pruebas automáticas del sitio

Muchas pruebas automáticas del front estaban rotas desde que se agregó el inicio de sesión: seguían esperando los datos de ejemplo del principio y entraban sin usuario. Las pusimos al día:

- Ahora entran **con un usuario de cada tipo** (donante, entidad, administrador y chofer) y recorren todas las pantallas de su área.
- Comprueban que **sin sesión** cada área pida iniciar sesión, y que **un tipo de cuenta no pueda entrar al área de otro**.
- Cubren lo nuevo:
  - las pestañas de bajas y el botón "Reactivar";
  - las necesidades vigentes e inactivas;
  - la confirmación de recepción;
  - el seguimiento;
  - los incentivos;
  - las páginas de error.
- Resultado al 2 de diciembre: **todas las pruebas pasan** en cada parte del sistema: front (224), donaciones (215), logística (78), autenticación (39) y broker (14). Encontraron errores reales, ya corregidos: el del ranking (sección 8) y los tres primeros de la lista de la sección 13 ("No tenés permiso", sesión expirada y el mapa).

---

## 13. Retoques en el resto de las pantallas

Repasamos las pantallas que no se habían tocado y corregimos lo que se veía mal o confundía:

- **"No tenés permiso":** el botón "Iniciar sesión con otra cuenta" no servía, porque con una sesión abierta el login vuelve al inicio. Ahora dice **"Cerrar sesión y entrar con otra cuenta"** y cierra la sesión primero.
- **Detalle de una entidad (sitio público):** el texto "¿Querés ayudar?" decía que el equipo te crea la cuenta (ya no es así, el registro es abierto) y no tenía ningún botón. Ahora se actualizó el texto y, si no iniciaste sesión, hay un botón **"Crear mi cuenta de donante"**.
- **Categorías (administrador):**
  - El contador decía "1 subcategorías"; ahora respeta el singular.
  - La fila para agregar una subcategoría se acomoda en el celular.
  - El aviso final explica claramente **dónde se usan** las categorías.
  - "Unidad de medida" tiene un tooltip.
- **Entregas fallidas (administrador):** la línea de cada caso mostraba "Camión null" (el dato no siempre viene). Ahora solo muestra lo que existe y, si falta el motivo, dice "Sin motivo informado".
- **Detalle de un donante (administrador):**
  - Si está **dado de baja**, lo avisa arriba con la fecha y ya no ofrece "Editar" ni "Dar de baja".
  - El medio de aviso se muestra como "Mail", "SMS" o "WhatsApp" (antes salía el código interno).
  - Si no tiene correo o teléfono, lo dice ("Sin correo cargado") en lugar de dejar un hueco o un link roto.
  - El subtítulo ya no queda con un "·" colgando cuando no hay dirección.
- **Detalle de una entidad (administrador):**
  - Las tarjetas de arriba usaban la calle como título. Ahora muestran dos indicadores claros: **donaciones recibidas** y **necesidades vigentes**.
  - Dirección, teléfono y correo pasaron a "Datos y contactos", con un aviso si falta alguno.
- **Cambiar y restablecer contraseña:** tooltip en "Contraseña nueva" con los requisitos y una recomendación de seguridad.
- **Páginas de error con el diseño de DonaTrack:** antes, una dirección mal escrita o una falla inesperada mostraban la página de error técnica en inglés, sin menú. Ahora hay una página propia con la cabecera del sitio, un mensaje claro según el caso ("No encontramos esa página", "No tenés permiso para ver esto", "Algo salió mal") y botones para volver al inicio o, si hay sesión, **a tu panel**.
- **"No tenés permiso" ahora aparece de verdad:** si alguien con una cuenta entraba a una sección de otro tipo de cuenta (por ejemplo, un donante en la administración), veía el error técnico. Ahora ve esta página.
- **"Tu sesión expiró":** pedía estar logueado para verla, justo cuando la sesión ya no existe. Ahora se puede abrir siempre.
- **Mapa público:** dos entidades de la misma ciudad escrita distinto ("Córdoba" y "cordoba") quedaban en el mismo punto y una tapaba a la otra. Ahora se reconocen como la misma ciudad y los marcadores se separan.
- **Aviso del resultado de cada acción (flotante):** antes el aviso ("Necesidad registrada", "No se pudo guardar…") ocupaba un lugar fijo arriba del contenido y quedaba ahí.
  - Ahora aparece como un **globo flotante arriba a la derecha**, debajo de la barra.
  - Los de **éxito, información y advertencia se cierran solos a los 6 segundos**. Si se pasa el mouse o el foco por encima, esperan.
  - Los de **error quedan hasta que se cierran con la X**, para que no se pierdan.
  - En cada pantalla se ve un solo aviso: el de la última acción.
  - Los errores de conexión con los servicios aparecen **abajo a la derecha**, uno debajo del otro, así no se tapan con el de la acción.
- **Botón "Página principal" en la barra de todas las áreas** (donante, entidad, administrador y chofer). Lleva al sitio público. En el celular se ve solo el ícono de la casa.
- **Entidades dentro del área del donante:** en la barra del donante, "Entidades" lo llevaba al sitio público y perdía su menú.
  - Ahora el catálogo y el detalle de cada entidad se ven **dentro de su área**, con su barra y sus migas ("Inicio › Entidades › Nombre").
  - Tiene la misma búsqueda por nombre o ciudad y las necesidades vigentes con su avance.
- **Nueva necesidad (entidad):** el formulario mostraba juntos "Frecuencia" y "Situación".
  - Ahora **"Frecuencia" aparece solo si la necesidad es recurrente** y **"Situación" solo si es extraordinaria**.
  - El campo que se muestra es obligatorio.
  - La subcategoría se busca escribiendo, en un solo campo.
- **Inicio de sesión:** antes era un formulario suelto.
  - Ahora es una **tarjeta con el formulario a la izquierda** y, en pantallas anchas, un **panel verde de DonaTrack a la derecha**: "Cada donación, de punta a punta", tres pasos de cómo funciona y las ilustraciones del sitio.
  - "Olvidé mi contraseña" quedó debajo de la contraseña, y la invitación a registrarse, al pie de la tarjeta.
  - En el celular queda solo la tarjeta.
  - Usamos el panel de color y no una foto de fondo porque el proyecto no tiene fotos propias, y una foto detrás del formulario baja el contraste del texto.
- **Accesos rápidos primero:** en el inicio del donante y de la entidad, los accesos rápidos pasaron arriba, justo debajo del resumen, antes de las últimas donaciones.
- **Nueva necesidad en su propia página:** el formulario de alta estaba al pie del listado de necesidades. Ahora el botón "Cargar necesidad" lleva a la página **"Nueva necesidad"**, con sus migas ("Inicio › Mis necesidades › Nueva necesidad"). Si falta un dato, vuelve a esa página con el aviso.
- **Incentivos sin perfil:** si un donante todavía no tiene perfil de incentivos, la pantalla de Incentivos lo devolvía a la página anterior con un error técnico. Ahora la pantalla abre igual, explica que el perfil no está listo y muestra el ranking. El perfil lo crea el sistema al registrar la cuenta: si falta, hay que pedir que lo activen.
- **Sin cambios, porque ya estaban bien:** recuperar contraseña, galería, legales y página de entidad no encontrada.

---

## 14. Área del chofer y usuarios internos

**Antes:** el área del chofer mostraba una ruta inventada, y no había forma de crear choferes ni administradores desde el sitio.

### Choferes habilitados en cada camión
- En el formulario de cada camión, el administrador **tilda qué choferes pueden manejarlo**. Puede haber varios: si uno falta, maneja otro de la lista sin tocar nada.
- En el listado de camiones, una columna muestra quién maneja cada uno.

### Área del chofer
- **Al entrar:**
  - si está habilitado en **un** camión, ve directamente la ruta de hoy de ese camión;
  - si está en **varios**, elige con cuál sale (solo entre los suyos) y puede cambiar después;
  - si no tiene ninguno, se le indica que hable con el administrador.
- **Hoja de ruta:** todas las paradas en orden, con dirección, cantidad de donaciones y estado; la próxima parada destacada y la barra de avance.
- **"Iniciar ruta":** queda registrado **qué chofer la inició y a qué hora**. Si otro chofer intenta iniciarla o seguirla, ve "Esta ruta la inició otro chofer" y se le indica que pida al administrador que se la pase.
- **Las entregas las confirma la entidad** al recibir, con una foto. El chofer ve en su hoja de ruta cómo avanzan.
- **Seguridad:** el chofer solo ve y opera las rutas de los camiones en los que está habilitado.

### Usuarios internos (nueva pestaña del administrador)
- **Pestañas "Choferes" y "Administradores"**, cada una con "Activos" y "Dados de baja", y un buscador por nombre o email.
- **En los choferes** se ve qué camiones maneja cada uno.
- **Alta:** nombre, apellido y email. **Le llega por mail una contraseña temporal**, que cambia la primera vez que entra. El administrador nunca conoce la contraseña.
- **Edición y baja**, esta última con confirmación en una ventana emergente. **Reactivar** a quien estaba dado de baja: entra con su contraseña de siempre.
- **Un administrador no puede darse de baja a sí mismo** (su fila dice "Vos") y no se puede dar de baja al último administrador activo.

---

## 15. "Mi impacto" y "Mi perfil" del donante

**Antes:** mostraban números inventados. **Ahora** salen de las estadísticas reales del donante.

- **Mi impacto:**
  - totales de **bienes donados, donaciones y organizaciones ayudadas**;
  - gráfico de los **últimos 6 meses** o de las **últimas 8 semanas** ("20 bienes · 3 donaciones");
  - **comparar dos semanas** (por defecto, la pasada contra esta).
- **Mi perfil:**
  - totales y **posición en el ranking**;
  - evolución de los últimos 6 meses;
  - **comparación del mes actual con el anterior**;
  - **organizaciones a las que llegaron sus donaciones**, de la que más recibió a la que menos;
  - **insignias** obtenidas.
- **Se habla de "bienes donados" y no de kilos:** el sistema cuenta unidades, no kilos.
- **Sin datos todavía** (o sin perfil de incentivos), las pantallas abren igual y lo explican.

---

## 16. Velocidad: pantallas que pedían datos de a uno

Varias pantallas le pedían datos a los servicios **de a uno, en fila** (uno por camión, por donación, por categoría...). Con pocos datos no se notaba; con datos reales se volvían lentas. Las revisamos todas:

| Pantalla | Antes | Ahora |
|---|---|---|
| Rutas de los camiones | unos 20 pedidos en fila (uno por camión, más la ubicación de cada uno) | **2** (las rutas del día ya armadas y los nombres de las entidades) |
| Entregas fallidas | 1 + uno por cada entrega fallida, para el motivo | **1** (el motivo viene con cada donación) |
| Panel del administrador | todas las pendientes y fallidas, con el historial de cada fallida | **una página de cada una con el total**; las entregadas por mes, en 1 pedido en lugar de 6 |
| Categorías (registrar donación, nueva necesidad, categorías) | 1 + uno por categoría | **2** |
| Alta y edición de entidad | todas las entidades, para ver si el nombre se repite | solo las que coinciden con ese nombre |
| Inicio y galería públicos | 100 entregas para mostrar 4 a 12 | **solo las que se muestran** (el doble, por si alguna no tiene foto) |
| Mapa público | 100 entregas para sacar la fecha de la última de cada entidad | **ninguna**: la fecha viene con cada entidad, y ya no queda vieja con más de 100 entregas |
| Seguimiento (donante y entidad) | 3 pedidos en fila por cada donación en camino | **2 tandas en paralelo**, y la ubicación de cada camión una sola vez |
| Mi perfil | 4 pedidos en fila | **los 4 a la vez** |

También dentro de los servicios: los listados de donaciones y de entidades buscaban en la base de datos, **por cada fila**, la entidad asignada, las entregas o las necesidades. Ahora lo buscan **para toda la página de una vez**.

Si algún servicio todavía es la versión anterior, cada pantalla lo detecta y vuelve a la forma de antes: no se rompe nada mientras se actualizan.

---

## 17. Cómo probarlo

1. Reconstruir donaciones, autenticación, el broker y el front, **volver a desplegar logística en Render**, y entrar como administrador.
2. **Listados:** en Donantes, Donaciones, Entidades y Camiones, cambiar la cantidad por página, pasar de página y tocar los títulos de las columnas.
3. **Bajas y reactivación:** dar de baja un donante y una entidad, verlos en la pestaña "Dados de baja" y reactivarlos; probar que puedan volver a iniciar sesión. Revisar también las pestañas de Necesidades (como entidad) y de Camiones.
4. **Importación:** importar un CSV con alguna fila mal cargada y revisar los cuatro números y la lista de filas no importadas.
5. **Línea de tiempo:** abrir el detalle de una donación que haya pasado por varios estados.
6. **Buscadores:**
    - En Registrar donación, buscar un donante por nombre o documento.
    - En la subcategoría, escribir parte del nombre y elegir con las flechas y Enter.
    - Escribir algo que no existe y salir del campo: tiene que volver a la opción elegida.
7. **Tooltips:** pasar el mouse (o tocar en el celular) los "?" de los formularios listados en la sección 10.
8. **Guías:** entrar al inicio de cada área por primera vez; tocar "Entendido" y recargar.
9. **Mapa:** en la página de inicio, tocar una entidad del mapa.
10. **Rutas:** en Camiones › Rutas, revisar el mapa, la leyenda y las tarjetas; probar con otro día.
11. **Ranking:** abrir el ranking mensual con datos cargados.
12. **Errores y permisos:**
    - Con sesión iniciada, escribir una dirección que no existe (por ejemplo, el final de la dirección de un donante cambiado). Tiene que aparecer "No encontramos esa página" con el botón "Ir a mi panel".
    - Entrar como donante y abrir la dirección de la administración. Tiene que aparecer "No tenés permiso".
13. **Avisos flotantes:** guardar algo. El aviso verde aparece arriba a la derecha y se va solo. Provocar un error: el aviso rojo queda hasta tocar la X.
14. **Donante:** tocar "Entidades" en su barra. Tiene que seguir dentro de su área. Probar también el botón "Página principal".
15. **Nueva necesidad:** cambiar el tipo entre recurrente y extraordinaria y ver que aparezca el campo que corresponde.
16. **Camiones:** usar "Marcar no disponible" y "Marcar disponible" desde el listado.
17. **Usuarios internos:** crear un chofer (revisar que le llegue el mail), darlo de baja y reactivarlo. Crear un administrador.
18. **Chofer:** en Camiones, tildar al chofer en un camión. Entrar como ese chofer, abrir la hoja de ruta e iniciarla. Entrar con otro chofer del mismo camión y ver el aviso de que la inició otro. Como administrador, en Rutas, ver "Iniciada por…" y pasarla al otro chofer.
19. **Rutas:** usar "Ver en el mapa" en una tarjeta, "Ver todas las rutas", y los filtros por patente y estado.
20. **Mi impacto y Mi perfil:** con un donante que tenga donaciones, revisar los totales, el gráfico por mes y por semana y la comparación.
21. **Celular:** repetir algunos pasos con la ventana angosta o desde un teléfono.

---

## 18. Lo que sigue pendiente de la Entrega 6

- **Inicio de sesión con Google (SSO con login social):** es un entregable explícito y todavía no está hecho.
- **Notificaciones dentro del sitio (para más adelante):** se sacaron la campana y las pantallas de notificaciones de donante y entidad, que mostraban datos de ejemplo. El TP pide **enviar** notificaciones por mail, SMS o WhatsApp, y eso ya funciona. Si después se quiere una bandeja dentro del sitio, hay que hacerla desde cero. El administrador conserva su campana, que lleva a las entregas fallidas.
- **Cargar los choferes de cada camión:** los camiones existentes no tienen choferes habilitados; hay que tildarlos en cada uno.
- **Probar todo con el sistema levantado:** estos cambios pasaron las pruebas automáticas, pero algunas cosas solo se pueden comprobar con la base y los servicios reales:
  - el orden de los listados;
  - que un donante, una entidad o un usuario interno reactivados puedan volver a iniciar sesión;
  - el mapa de rutas y la hoja de ruta del chofer con datos reales;
  - "Mi impacto" y "Mi perfil" con datos reales;
  - que una dirección inexistente lleve a la página de error.
- **Error al crear una necesidad** ("Ya existe un registro con esos datos"): falta el registro de errores del servicio de donaciones para ver la causa.
- **Visitante sin sesión en una dirección inexistente:** lo lleva al inicio de sesión en lugar de "No encontramos esa página". Pasa porque la seguridad pide iniciar sesión para todo lo que no es público. Lo consideramos aceptable.

---

## 19. Guía de experiencia e interfaz (para seguir con lo que falta)

Estas son las reglas que usamos en todo el sitio. Una pantalla nueva tiene que respetarlas para que no se note que la hizo otra persona.

### 19.1 Estilo visual

- **Una sola tipografía:** Instrument Sans. Los títulos usan tamaños fijos:
  - título de página grande (32 px);
  - título de tarjeta (20 px);
  - título de ítem (18 px);
  - texto normal, texto chico y etiquetas.

  No se inventan tamaños nuevos.
- **Colores con significado:**
  - **Verde** (color principal de DonaTrack): acciones principales y todo lo que salió bien o está completo.
  - **Azul:** información y cosas en curso, como "En tránsito" o una ayuda.
  - **Amarillo:** advertencias y cosas que requieren atención, como "Dado de baja" en un detalle o "vence pronto".
  - **Rojo:** errores, bajas y acciones que no se pueden deshacer.
  - **Gris:** lo neutro o cerrado, como una parada ya visitada o una insignia bloqueada.
- **El mismo estado siempre tiene el mismo color** en todas las áreas. Una donación "Entregada" es verde para el administrador, el donante y la entidad.
- **Fondo crema claro y tarjetas blancas** con bordes redondeados. Los espacios siguen una escala fija (4, 8, 12, 16, 24, 32 y 48 px).
- **Íconos de línea simples** del mismo juego en todo el sitio, siempre acompañados de texto. Un ícono solo no explica nada.

### 19.2 Cómo se arma una pantalla

Todas las pantallas de un área siguen el mismo orden, de arriba hacia abajo:

1. **Barra superior** del área, con las secciones como pestañas. Del lado derecho está la cuenta, con "Cerrar sesión".
2. **Migas de pan** (por ejemplo, "Inicio › Mis donaciones › Seguimiento"). **Nunca más de 3 niveles**, como pide el enunciado.
3. **Encabezado de la página:** título, una frase que explica para qué sirve la pantalla, el botón "Volver" si corresponde y, a la derecha, la acción principal (por ejemplo, "Registrar donación").
4. **Resumen** con tarjetas de números, cuando sirve para entender la situación de un vistazo.
5. **Contenido:** listado, formulario o detalle.

En el celular todo pasa a una sola columna, y las tablas se deslizan de costado en lugar de achicarse.

### 19.3 Reglas de comportamiento

- **Toda acción avisa cómo terminó.** Después de guardar, borrar, importar o asignar, aparece un aviso flotante arriba a la derecha, verde si salió bien y rojo si no, con el motivo en palabras claras. Los verdes se van solos a los 6 segundos; los rojos quedan hasta cerrarlos. Nunca se vuelve a la pantalla en silencio.
- **Lo que aparece encima de todo** (avisos, explicaciones "?", listas de opciones) **nunca queda cortado** por una tarjeta.
- **Los campos que no aplican no se muestran.** Si un dato depende de otro (por ejemplo, "Frecuencia" solo para necesidades recurrentes), aparece recién cuando corresponde.
- **Las acciones frecuentes están a un toque.** Lo que se hace seguido (marcar un camión disponible, reactivar algo dado de baja) tiene su botón en la fila del listado, sin pasar por un formulario.
- **Las pantallas no piden datos de a uno.** Si hay que mostrar una lista, se pide la lista entera en un solo pedido (o una página). Nunca "un pedido por fila". Si hace falta pedir varias cosas distintas, se piden a la vez.
- **Nadie se pierde de su área.** Lo que un usuario consulta (por ejemplo, las entidades para el donante) se ve dentro de su panel, con su barra. Para ir al sitio público está el botón "Página principal".
- **Si algo tarda, se avisa.** El indicador "Cargando…" aparece solo cuando la respuesta tarda más de 300 ms. Las acciones lentas tienen un texto propio que dice qué está pasando ("Importando donantes…").
- **Nada queda vacío sin explicación.** Una lista sin resultados muestra un mensaje que dice por qué y qué se puede hacer ("No encontramos donaciones. Probá cambiar los filtros").
- **Lo que no se puede deshacer se confirma.** Las bajas abren una ventana emergente (nunca una página aparte) que explica la consecuencia. El botón dice exactamente qué va a pasar ("Borrar definitivamente", no "Aceptar").
- **Lo que se puede deshacer, se puede deshacer.** Lo dado de baja va a una pestaña aparte con un botón "Reactivar", en lugar de desaparecer.
- **Se muestra solo lo que tiene sentido.** Si algo está dado de baja no se ofrece "Editar". Si una donación no está en camino no se ofrece "Ver seguimiento".
- **Los datos que faltan se dicen.** Se escribe "Sin correo cargado" o "Sin motivo informado", nunca un hueco, un "null" ni un código interno.
- **Listas largas:**
  - van por páginas (10, 20, 50 o 100 por página);
  - se ordenan tocando la columna;
  - las listas desplegables con más de 12 opciones (y siempre las de subcategoría) son un solo campo donde se escribe para buscar y se elige;
  - al buscar o cambiar de página se conserva todo lo elegido.
- **Ayuda en el lugar:** un "?" al lado de un campo cuyo significado no es obvio, con una explicación de una o dos oraciones. La primera vez que se entra al inicio de un área aparece una guía de pasos básicos que se puede cerrar.
- **Errores con la misma cara del sitio:** las páginas "No encontramos esa página", "No tenés permiso" y "Algo salió mal" siempre ofrecen un camino de vuelta (al inicio o al panel).

### 19.4 Cómo escribimos los textos

- **En español rioplatense y de "vos":** "Cargá", "Elegí", "Probá de nuevo".
- **Botones con verbo y objeto:** "Registrar donación", "Reactivar entidad", "Ver seguimiento". Nunca "OK" ni "Enviar" a secas.
- **Mensajes cortos y concretos:** primero qué pasó y después qué hacer. Por ejemplo: "No se registró la necesidad. Falta la frecuencia".
- **Sin palabras técnicas:** nada de "error 500", "id", "null", "request" ni nombres de servicios. Los códigos de donación se muestran cortos (por ejemplo, "D-1A2B3C4D").
- **Fechas** como dd/mm/aaaa y, cuando importa el momento, con la hora (dd/mm/aaaa hh:mm).
- **Singular y plural correctos:** "1 donación", "3 donaciones".

### 19.5 Accesibilidad (obligatoria en todo lo nuevo)

- Todo se puede usar **solo con el teclado** y el foco se ve (contorno azul).
- Las **zonas para tocar miden al menos 48 × 48 px**.
- Los textos cumplen el **contraste AA**.
- Cada imagen tiene texto alternativo, cada campo su etiqueta y cada botón de solo ícono un nombre para lectores de pantalla.
- **Un solo título principal por página**, y los demás títulos en orden.
- El estado nunca se comunica **solo con color**: siempre hay también texto o ícono.

### 19.6 Componentes que ya existen

Antes de hacer algo nuevo, conviene usar lo que ya está:

- **Componentes base:** se ven funcionando en el catálogo de la dirección **/componentes** del sitio:
  - botones y botones de ícono;
  - etiquetas de estado de colores;
  - avisos destacados;
  - tarjetas y tarjetas de números;
  - campos de formulario;
  - listas desplegables;
  - zona para subir archivos;
  - pestañas;
  - barra de progreso;
  - pasos de un formulario largo;
  - mensaje de lista vacía.
- **Agregados en esta entrega:** todavía no están en el catálogo, pero se pueden ver en uso en las pantallas que los tienen:
  - la ayuda "?" (por ejemplo, en Registrar donación);
  - la línea de tiempo (detalle de una donación);
  - la paginación con orden por columna (Donantes del administrador);
  - la guía de primeros pasos (inicio de cada área);
  - el mapa de recorridos (Rutas).

### 19.7 Referencia rápida para quien programe

Esta es la única parte técnica del documento, pensada para quien siga con el código.

- **Estilos:**
  - los colores, tamaños y espacios están definidos una sola vez en el archivo de estilos general del sitio (`donatrack.css`); no se escriben colores sueltos;
  - el sitio público suma `publico.css`;
  - `estilos.css` es de la primera versión y ya no se usa.
- **Componentes:** están en la carpeta `templates/fragments`, uno por archivo (botón, etiqueta, aviso, campo, pestañas, paginación, línea de tiempo, ayuda "?", guía de primeros pasos, etc.). Cada archivo explica arriba cómo se usa.
- **Confirmar una baja:** el componente `fragments/confirmacion` dibuja el botón y la ventana emergente con el formulario que confirma.
- **Avisos después de una acción:** el controlador los deja con `Avisos.avisar` (el administrador usa `AdminVista.avisar`). Indica el tono (verde, rojo o amarillo), un título y un texto.
- **Pestañas que cambian un dato del listado** (como Activos y Dados de baja): `Pestanas.pestana`. Conservan la búsqueda, el orden y la cantidad por página.
- **Listados:** `Paginacion` para las páginas y `Ordenamiento` para el orden por columna.
- **Lista con búsqueda en un solo campo:** pasar buscable=true al componente de lista desplegable (`fragments/select`). Las de más de 12 opciones lo hacen solas.
- **Campo que depende de otro:** envolverlo en un bloque con el atributo `data-dt-mostrar-si="nombreDelCampo=VALOR"`. Oculto queda deshabilitado y no se envía.
- **Algo que flota sobre la página** (como una lista o una burbuja): usar la función `dtUbicarFlotante` de `js/donatrack.js`, que lo ubica con posición fija para que ninguna tarjeta lo corte.
- **Texto propio del indicador de carga** en un formulario lento: atributo `data-dt-cargando-texto`. Para que no aparezca: `data-dt-sin-cargando`.
- **Páginas de error:** una sola plantilla (`publico/error`) que arma `ErroresController` según el código.
- **Pedir varias cosas a la vez:** `EnParalelo.mapear` hace los pedidos en paralelo (como mucho 8 a la vez) llevando la sesión del usuario, para que cada pedido salga con su token.
- **Si un servicio puede estar en la versión anterior:** probar el pedido nuevo y, si responde error, volver a la forma de antes (como hace `AdminApiRest.rutas`).
- **Chofer:** `ChoferApi` (sus camiones, la hoja de ruta e iniciar). El broker verifica con el token que el camión sea suyo.
- **Usuarios internos:** `AdminUsuariosController` contra autenticación (`/choferes` y `/admins`).
- **Pruebas:**
  - cada pantalla nueva lleva su prueba automática;
  - para entrar con un usuario de cada tipo se usa `SeguridadDePrueba`;
  - los datos de los servicios se reemplazan por datos de prueba, como en `EntidadVistasTest` o `DonanteAreaTest`.
- **Una trampa de las plantillas:** dentro de una página, no llamar `titulo` ni `contenido` a un dato propio. Esos nombres los usa el diseño general de la página y se pisan.

### 19.8 Qué falta hacer con esta guía

Todas las pantallas están conectadas a los servicios reales. Las notificaciones dentro del sitio se sacaron por ahora (ver la sección 18). Lo que se agregue de ahora en más tiene que llevar:
- **el aviso** de cómo terminó cada acción;
- **el mensaje** cuando no hay datos;
- **la carga** cuando algo tarda;
- **la prueba automática**.

También falta el botón **"Ingresar con Google"**. Va en la pantalla de inicio de sesión, debajo del formulario, con el estilo de botón secundario y el logo de Google.
