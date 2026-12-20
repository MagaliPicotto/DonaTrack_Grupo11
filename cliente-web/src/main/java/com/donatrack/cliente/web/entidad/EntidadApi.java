package com.donatrack.cliente.web.entidad;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.donatrack.cliente.conexiones.ConexionBroker;
import com.donatrack.cliente.conexiones.ConexionDonaciones;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.seguridad.UsuarioActual;
import com.donatrack.cliente.seguridad.UsuarioWeb;
import com.donatrack.cliente.ui.Ui.Opcion;
import com.fasterxml.jackson.databind.JsonNode;

/**
 * Lo que ve y hace la entidad beneficiaria logueada (R10 a R14), contra los endpoints que ya existen:
 * donaciones (necesidades, donaciones asignadas, historial, recepción) y el broker (seguimiento y ubicación del
 * camión). Todas las llamadas van con el token del usuario; el "¿es tuyo?" lo controla cada servicio.
 * <p>
 * En las pantallas las necesidades y donaciones se identifican con un código corto (N-/D- y los primeros 8
 * caracteres del id, como en el admin) y se resuelven buscando entre las de la entidad.
 */
@Component
public class EntidadApi {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ConexionDonaciones donaciones;
    private final ConexionBroker broker;
    private final String urlFotos;

    public EntidadApi(ConexionDonaciones donaciones, ConexionBroker broker,
            @Value("${app.donaciones.public-url}") String urlPublicaDonaciones) {
        this.donaciones = donaciones;
        this.broker = broker;
        this.urlFotos = urlPublicaDonaciones + "/fotos/recepcion/";
    }

    // ---------------------------------------------------------------- entidad logueada

    /** Id de la entidad del usuario logueado (lo resolvió el login con GET /personas/yo). */
    public UUID idEntidad() {
        UsuarioWeb usuario = UsuarioActual.obtener();
        if (usuario == null || usuario.getIdEntidad() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Tu usuario no está vinculado a una entidad.");
        }
        return usuario.getIdEntidad();
    }

    /** Razón social y dirección de la entidad (GET /entidades/{id}, público). */
    public DatosEntidad datosEntidad() {
        JsonNode e = donaciones.sinAviso().getRequest("/entidades/" + idEntidad(), null, JsonNode.class);
        if (e == null) {
            return new DatosEntidad("Tu entidad", null, null, null);
        }
        JsonNode dir = e.path("direccion");
        String direccion = (dir.path("calle").asText("") + " " + dir.path("numero").asText("")).trim();
        String ciudad = dir.path("ciudad").asText("");
        if (!ciudad.isBlank()) {
            direccion = direccion.isBlank() ? ciudad : direccion + ", " + ciudad;
        }
        return new DatosEntidad(texto(e, "razonSocial"), direccion.isBlank() ? null : direccion,
                numero(dir, "latitud"), numero(dir, "longitud"));
    }

    // ---------------------------------------------------------------- necesidades (R10)

    public List<Necesidad> necesidades(boolean activas) {
        JsonNode lista = donaciones.getRequest("/entidades/" + idEntidad() + "/necesidades",
                Map.of("activa", String.valueOf(activas)), JsonNode.class);
        List<Necesidad> resultado = new ArrayList<>();
        if (lista != null) {
            lista.forEach(n -> resultado.add(necesidad(n)));
        }
        return resultado;
    }

    /** Necesidad de la entidad (vigente o dada de baja) por su código corto. */
    public Necesidad necesidad(String codigo) {
        return buscarPorCodigo(codigo, necesidades(true))
                .or(() -> buscarPorCodigo(codigo, necesidades(false)))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la necesidad."));
    }

    public void crearRecurrente(String subcategoria, String descripcion, float cantidad, String tipoPeriodo) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("subcategoria", subcategoria);
        cuerpo.put("descripcion", descripcion);
        cuerpo.put("cantidadSolicitada", cantidad);
        cuerpo.put("tipoPeriodo", tipoPeriodo);
        donaciones.postRequest("/necesidades/recurrente/" + idEntidad(), null, cuerpo, JsonNode.class);
    }

    public void crearExtraordinaria(String subcategoria, String descripcion, float cantidad, String situacion) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("subcategoria", subcategoria);
        cuerpo.put("descripcion", descripcion);
        cuerpo.put("cantidadSolicitada", cantidad);
        cuerpo.put("situacion", situacion);
        donaciones.postRequest("/necesidades/extraordinaria/" + idEntidad(), null, cuerpo, JsonNode.class);
    }

    public void modificar(Necesidad necesidad, String descripcion, float cantidad, String tipoPeriodo) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("descripcion", descripcion);
        cuerpo.put("cantidadSolicitada", cantidad);
        if (necesidad.recurrente()) {
            cuerpo.put("tipoPeriodo", tipoPeriodo);
            donaciones.putRequest("/necesidades/recurrente/" + necesidad.id(), null, cuerpo, JsonNode.class);
        } else {
            donaciones.putRequest("/necesidades/extraordinaria/" + necesidad.id(), null, cuerpo, JsonNode.class);
        }
    }

    /** Baja lógica (pasa a inactivas). */
    public void darDeBaja(Necesidad necesidad) {
        donaciones.deleteRequest("/necesidades/" + necesidad.id(), null, Void.class);
    }

    public void reactivar(Necesidad necesidad) {
        donaciones.patchRequest("/necesidades/" + necesidad.id() + "/reactivar", null, null, JsonNode.class);
    }

    /** Período actual y hasta tres anteriores de una necesidad recurrente, del más nuevo al más viejo. */
    public List<Periodo> periodos(Necesidad necesidad) {
        JsonNode lista = donaciones.sinAviso().getRequest("/necesidades/recurrente/" + necesidad.id() + "/periodos",
                null, JsonNode.class);
        List<JsonNode> todos = new ArrayList<>();
        if (lista != null) {
            lista.forEach(todos::add);
        }
        todos.sort(Comparator.comparing((JsonNode p) -> p.path("inicioPeriodo").asText("")).reversed());
        List<Periodo> resultado = new ArrayList<>();
        for (int i = 0; i < Math.min(4, todos.size()); i++) {
            JsonNode p = todos.get(i);
            int solicitada = Math.round(p.path("cantidadSolicitada").floatValue());
            int cubierta = Math.round(p.path("cantidadCubierta").floatValue());
            String nombre = fecha(p, "inicioPeriodo") + " al " + fecha(p, "finPeriodo") + (i == 0 ? " (actual)" : "");
            resultado.add(new Periodo(nombre, cubierta, solicitada,
                    solicitada == 0 ? 0 : Math.min(100, cubierta * 100 / solicitada)));
        }
        return resultado;
    }

    /** Subcategorías para el alta de necesidades: valor = nombre, etiqueta = «Categoría › Subcategoría». */
    public List<Opcion> subcategorias() {
        List<Opcion> opciones = new ArrayList<>();
        JsonNode todas = null;
        try {
            // Una sola llamada: cada subcategoría trae su categoría.
            todas = donaciones.sinAviso().getRequest("/subcategorias", null, JsonNode.class);
        } catch (com.donatrack.cliente.conexiones.errores.ConexionException e) {
            // Versión anterior de donaciones: se piden categoría por categoría.
        }
        if (todas != null && todas.isArray()) {
            todas.forEach(s -> opciones.add(new Opcion(s.path("nombre").asText(),
                    s.path("categoria").asText() + " › " + s.path("nombre").asText())));
            opciones.sort(Comparator.comparing(Opcion::etiqueta, String.CASE_INSENSITIVE_ORDER));
            return opciones;
        }
        JsonNode categorias = donaciones.getRequest("/categorias", null, JsonNode.class);
        if (categorias == null) {
            return opciones;
        }
        for (JsonNode c : categorias) {
            String categoria = c.path("nombre").asText();
            JsonNode subs = donaciones.getRequest("/categorias/" + categoria + "/subcategorias", null, JsonNode.class);
            if (subs != null) {
                subs.forEach(s -> opciones.add(new Opcion(s.path("nombre").asText(),
                        categoria + " › " + s.path("nombre").asText())));
            }
        }
        opciones.sort(Comparator.comparing(Opcion::etiqueta, String.CASE_INSENSITIVE_ORDER));
        return opciones;
    }

    private static Necesidad necesidad(JsonNode n) {
        boolean recurrente = "RECURRENTE".equals(n.path("tipo").asText());
        String tipoPeriodo = texto(n, "tipoPeriodo");
        String periodo = recurrente ? etiquetaPeriodo(tipoPeriodo) : texto(n, "situacion");
        String id = n.path("id").asText();
        return new Necesidad(id, "N-" + corto(id), texto(n, "descripcion"), texto(n, "subcategoria"),
                etiquetaUnidad(texto(n, "unidadMedida")), Math.round(n.path("cantidadSolicitada").floatValue()),
                Math.round(n.path("cantidadCubierta").floatValue()), recurrente ? "Recurrente" : "Extraordinaria",
                periodo == null ? "" : periodo, tipoPeriodo, recurrente ? "info" : "orange",
                n.hasNonNull("fechaAlta") ? java.time.LocalDateTime.parse(n.get("fechaAlta").asText()) : null);
    }

    public static List<Opcion> opcionesPeriodo() {
        return List.of("SEMANAL", "QUINCENAL", "MENSUAL", "TRIMESTRAL", "SEMESTRAL", "ANUAL").stream()
                .map(p -> new Opcion(p, etiquetaPeriodo(p))).toList();
    }

    private static String etiquetaPeriodo(String tipo) {
        if (tipo == null || tipo.isBlank()) {
            return "";
        }
        return tipo.charAt(0) + tipo.substring(1).toLowerCase();
    }

    /** Unidad de cada subcategoría (nombre → kg, litros, unidades…) en JSON, para mostrarla junto a la cantidad. */
    public String unidadesSubcategoriasJson() {
        java.util.Map<String, String> unidades = new java.util.TreeMap<>();
        try {
            JsonNode todas = donaciones.sinAviso().getRequest("/subcategorias", null, JsonNode.class);
            if (todas != null && todas.isArray()) {
                todas.forEach(s -> unidades.put(s.path("nombre").asText(), etiquetaUnidad(texto(s, "unidadMedida"))));
            }
        } catch (com.donatrack.cliente.conexiones.errores.ConexionException e) {
            // sin unidades: el input muestra «Unidad»
        }
        return new com.fasterxml.jackson.databind.ObjectMapper().valueToTree(unidades).toString();
    }

    static String etiquetaUnidad(String unidad) {
        if (unidad == null) {
            return "unidades";
        }
        return switch (unidad) {
            case "KILOGRAMO" -> "kg";
            case "GRAMO" -> "g";
            case "LITRO" -> "litros";
            case "MILILITRO" -> "ml";
            case "METRO" -> "metros";
            case "CENTIMETRO" -> "cm";
            default -> "unidades";
        };
    }

    // ---------------------------------------------------------------- donaciones asignadas (R11, R12)

    private static final String CAMPOS_DONACION = "id descripcion categoria subcategoria estado fecha cantidadTotal"
            + " fotoRecepcion bienes { cantidad unidad usado } asignacion { fecha }";
    private static final String CAMPOS_HISTORIAL = "historial { estado fecha patenteCamion justificacion }";

    private static String listado(String operacion, String campos) {
        return "query " + operacion + "($filtro: FiltroDonaciones, $pagina: Int, $tamanio: Int) {"
                + " donaciones(filtro: $filtro, pagina: $pagina, tamanio: $tamanio) { totalPaginas contenido { "
                + campos + " } } }";
    }

    /** Las que se le asignaron. Filtrar por su idEntidad es lo que le deja verlas en cualquier estado. */
    private static final String Q_DONACIONES = listado("EntidadDonaciones", CAMPOS_DONACION);
    private static final String Q_CON_HISTORIAL = listado("EntidadDonacionesConHistorial",
            CAMPOS_DONACION + " " + CAMPOS_HISTORIAL);
    private static final String Q_HISTORIALES = listado("EntidadHistoriales", "id " + CAMPOS_HISTORIAL);

    public List<DonacionAsignada> donaciones() {
        List<DonacionAsignada> resultado = new ArrayList<>();
        for (JsonNode d : asignadas(Q_DONACIONES, Map.of())) {
            resultado.add(donacion(d));
        }
        resultado.sort(Comparator.comparing(DonacionAsignada::fechaOrden, Comparator.nullsLast(Comparator.reverseOrder())));
        return resultado;
    }

    public DonacionAsignada donacion(String codigo) {
        return buscarPorCodigo(codigo, donaciones())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la donación."));
    }

    /** Donación con su historial (pantalla de detalle), en un solo pedido. */
    public Detalle detalle(String codigo) {
        for (JsonNode d : asignadas(Q_CON_HISTORIAL, Map.of())) {
            DonacionAsignada donacion = donacion(d);
            if (donacion.codigo().equalsIgnoreCase(codigo)) {
                return new Detalle(donacion, eventos(d.path("historial")));
            }
        }
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la donación.");
    }

    public record Detalle(DonacionAsignada donacion, List<Evento> historial) {
    }

    /** Cambios de estado de la donación, del más viejo al más nuevo. */
    public List<Evento> historial(DonacionAsignada donacion) {
        return historiales(List.of(donacion.id())).getOrDefault(donacion.id(), List.of());
    }

    /** Todas las donaciones asignadas a la entidad que cumplen el filtro, de a 100 por pedido. */
    private List<JsonNode> asignadas(String query, Map<String, Object> filtro) {
        Map<String, Object> conEntidad = new LinkedHashMap<>(filtro);
        conEntidad.put("idEntidad", idEntidad().toString());
        List<JsonNode> todas = new ArrayList<>();
        int pagina = 0;
        int total;
        do {
            Map<String, Object> variables = Map.of("filtro", conEntidad, "pagina", pagina, "tamanio", 100);
            JsonNode r = donaciones.graphqlRequest(query, variables).path("donaciones");
            r.path("contenido").forEach(todas::add);
            total = r.path("totalPaginas").asInt(0);
            pagina++;
        } while (pagina < total);
        return todas;
    }

    /** Historial de varias donaciones asignadas (un pedido cada 100), por id. Si falla, vacío (es informativo). */
    private Map<String, List<Evento>> historiales(List<String> ids) {
        Map<String, List<Evento>> porId = new java.util.HashMap<>();
        String idEntidad = idEntidad().toString();
        for (int desde = 0; desde < ids.size(); desde += 100) {
            List<String> lote = ids.subList(desde, Math.min(desde + 100, ids.size()));
            try {
                Map<String, Object> filtro = Map.of("idEntidad", idEntidad, "ids", lote);
                JsonNode r = donaciones.sinAviso().graphqlRequest(Q_HISTORIALES,
                        Map.of("filtro", filtro, "pagina", 0, "tamanio", 100));
                r.path("donaciones").path("contenido").forEach(d -> porId.put(d.path("id").asText(),
                        eventos(d.path("historial"))));
            } catch (ConexionException e) {
                // Sin historial: la pantalla se muestra igual.
            }
        }
        return porId;
    }

    private static List<Evento> eventos(JsonNode lista) {
        List<Evento> eventos = new ArrayList<>();
        for (JsonNode t : lista) {
            Estado estado = Estado.de(t.path("estado").asText());
            String detalle = texto(t, "justificacion");
            if (detalle == null && texto(t, "patenteCamion") != null) {
                detalle = "Camión " + texto(t, "patenteCamion");
            }
            // El servicio lo devuelve ordenado por fecha de cambio.
            eventos.add(new Evento(fechaHora(texto(t, "fecha")), estado.etiqueta(),
                    detalle == null ? estado.descripcion() : detalle, estado.tono()));
        }
        return eventos;
    }

    /** Confirma la recepción con la foto (parte "archivo"). */
    public void confirmarRecepcion(DonacionAsignada donacion, MultipartFile foto) throws IOException {
        byte[] bytes = foto.getBytes();
        String nombre = foto.getOriginalFilename() == null ? "recepcion.jpg" : foto.getOriginalFilename();
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        partes.add("archivo", new ByteArrayResource(bytes) {
            @Override
            public String getFilename() {
                return nombre;
            }
        });
        donaciones.multipartRequest("/donaciones-independientes/" + donacion.id() + "/recepcion", partes, JsonNode.class);
    }

    public void informarNoRecibida(DonacionAsignada donacion, String justificacion) {
        donaciones.postRequest("/donaciones-independientes/" + donacion.id() + "/no-recibida", null,
                Map.of("justificacion", justificacion), JsonNode.class);
    }

    public String urlFoto(DonacionAsignada donacion) {
        return donacion.fotoRecepcion() == null ? null : urlFotos + donacion.fotoRecepcion();
    }

    private static DonacionAsignada donacion(JsonNode d) {
        String id = d.path("id").asText();
        Estado estado = Estado.de(d.path("estado").asText());
        JsonNode bien = d.path("bienes").path(0);
        LocalDate asignada = fechaIso(d.path("asignacion"), "fecha");
        LocalDate registrada = fechaIso(d, "fecha");
        LocalDate orden = asignada != null ? asignada : registrada;
        Boolean usado = bien.path("usado").isBoolean() ? bien.path("usado").asBoolean() : null;
        float cantidad = d.path("cantidadTotal").isNumber() ? d.path("cantidadTotal").floatValue()
                : bien.path("cantidad").floatValue();
        return new DonacionAsignada(id, "D-" + corto(id), texto(d, "descripcion"), texto(d, "categoria"),
                texto(d, "subcategoria"), orden == null ? "" : orden.format(FECHA), estado.codigo(), estado.etiqueta(),
                estado.tono(), cantidad == Math.rint(cantidad) ? String.valueOf((int) cantidad) : String.valueOf(cantidad),
                etiquetaUnidad(texto(bien, "unidad")), usado == null ? "—" : (usado ? "Usado" : "Nuevo"),
                texto(d, "fotoRecepcion"), orden);
    }

    // ---------------------------------------------------------------- seguimiento (R14)

    /**
     * Seguimiento de las donaciones en traslado y de las listas para entrega: camión de la entrega (broker →
     * logística) y, si ya salió, su ubicación; si todavía no salió, el día de su ruta. La "última actualización" es el
     * último cambio de estado de la donación (logística no informa otra).
     */
    public List<Seguimiento> seguimientos(List<DonacionAsignada> donaciones) {
        // El historial de todas en un solo pedido (antes, uno por donación).
        Map<String, List<Evento>> historiales = historiales(donaciones.stream().map(DonacionAsignada::id).toList());
        // Tanda 1, en paralelo: la entrega de cada donación (camión y día de la ruta).
        record Datos(String patente, LocalDate dia, String ultima) { }
        List<Datos> datos = com.donatrack.cliente.conexiones.EnParalelo.mapear(donaciones, d -> {
            List<Evento> historial = historiales.getOrDefault(d.id(), List.of());
            JsonNode s = seguimientoDe(d.id());
            return new Datos(s == null ? null : texto(s, "patenteCamion"), s == null ? null : fechaIso(s, "fechaEntrega"),
                    historial.isEmpty() ? "—" : historial.get(historial.size() - 1).fecha());
        });
        // Tanda 2, en paralelo: la ubicación de cada camión que ya salió, una sola vez aunque lleve varias donaciones.
        List<String> enCamino = new ArrayList<>();
        for (int i = 0; i < donaciones.size(); i++) {
            if ("transito".equals(donaciones.get(i).estado())) {
                enCamino.add(datos.get(i).patente());
            }
        }
        Map<String, Double[]> ubicacion = ubicaciones(enCamino);
        List<Seguimiento> resultado = new ArrayList<>();
        for (int i = 0; i < donaciones.size(); i++) {
            DonacionAsignada d = donaciones.get(i);
            String patente = datos.get(i).patente();
            boolean salio = "transito".equals(d.estado());
            Double[] c = !salio || patente == null ? new Double[] {null, null} : ubicacion.get(patente);
            resultado.add(new Seguimiento(d.codigo(), d.nombre(), patente, c[0], c[1], datos.get(i).ultima(), salio,
                    datos.get(i).dia()));
        }
        return resultado;
    }

    /**
     * Códigos de las donaciones en traslado a cuya parada el camión todavía no llegó (logística: el chofer todavía no
     * pasó a esa parada con «siguiente» ni terminó el recorrido). Hasta entonces no se puede confirmar la recepción ni
     * informar que no se recibió. Si logística no responde, no se bloquea (logística igual lo valida al confirmar).
     */
    public java.util.Set<String> sinPasoDelCamion(List<DonacionAsignada> donaciones) {
        List<DonacionAsignada> enTraslado = donaciones.stream().filter(d -> "transito".equals(d.estado())).toList();
        List<Boolean> pasos = com.donatrack.cliente.conexiones.EnParalelo.mapear(enTraslado, d -> {
            JsonNode s = seguimientoDe(d.id());
            return s == null || !s.path("camionLlego").isBoolean() || s.path("camionLlego").asBoolean();
        });
        java.util.Set<String> sinPaso = new java.util.HashSet<>();
        for (int i = 0; i < enTraslado.size(); i++) {
            if (!pasos.get(i)) {
                sinPaso.add(enTraslado.get(i).codigo());
            }
        }
        return sinPaso;
    }

    /**
     * Las que todavía no salieron (asignadas y listas para entrega), con el camión y la fecha de entrega prevista de
     * las que ya están en una ruta. Las asignadas todavía no tienen camión: la ruta se arma de noche.
     */
    public List<ProximaEntrega> proximasEntregas(List<DonacionAsignada> pendientes) {
        return com.donatrack.cliente.conexiones.EnParalelo.mapear(pendientes, d -> {
            if (!"lista".equals(d.estado())) {
                return new ProximaEntrega(d, null, null);
            }
            JsonNode s = seguimientoDe(d.id());
            if (s == null) {
                return new ProximaEntrega(d, null, null);
            }
            LocalDate fecha = fechaIso(s, "fechaEntrega");
            return new ProximaEntrega(d, texto(s, "patenteCamion"), fecha == null ? null : fecha.format(FECHA));
        });
    }

    /**
     * Ruta completa de los camiones que llevan estas entregas (mismo mapa que el admin), la del día de cada una: con
     * el camión las que van en camino y sin él las que todavía no salieron.
     */
    public List<java.util.Map<String, Object>> mapaRutas(List<Seguimiento> seguimientos) {
        return com.donatrack.cliente.web.MapaRutasCamiones.deRutas(broker, seguimientos.stream()
                .map(s -> new com.donatrack.cliente.web.MapaRutasCamiones.RutaBuscada(s.patente(), s.diaRuta(), s.codigo()))
                .toList());
    }

    /** Los bienes de la donación, con su foto (GET /donaciones-independientes/{id}); vacía si donaciones no responde. */
    public List<com.donatrack.cliente.web.BienDonado> bienes(DonacionAsignada donacion) {
        try {
            return com.donatrack.cliente.web.BienDonado.de(donaciones.sinAviso().getRequest(
                    "/donaciones-independientes/" + donacion.id(), null, JsonNode.class));
        } catch (ConexionException e) {
            return List.of();
        }
    }

    /**
     * Camión, entrega prevista, dirección y cómo va el recorrido, según logística; null si la donación todavía no
     * tiene entrega.
     */
    public com.donatrack.cliente.web.DatosEntrega datosEntrega(DonacionAsignada donacion) {
        return com.donatrack.cliente.web.DatosEntrega.de(seguimientoDe(donacion.id()));
    }

    /** Entrega de la donación en logística (estado, camión y fecha); null si todavía no tiene una. */
    private JsonNode seguimientoDe(String idDonacion) {
        try {
            return broker.sinAviso().getRequest("/entregas/donaciones/" + idDonacion + "/seguimiento", null,
                    JsonNode.class);
        } catch (ConexionException e) {
            return null;
        }
    }

    /** Ubicación de cada camión, pedida una sola vez por patente y todas en paralelo. */
    private Map<String, Double[]> ubicaciones(java.util.Collection<String> patentes) {
        List<String> distintas = patentes.stream().filter(java.util.Objects::nonNull).distinct().toList();
        List<Double[]> coordenadas = com.donatrack.cliente.conexiones.EnParalelo.mapear(distintas, patente -> {
            try {
                JsonNode u = broker.sinAviso().getRequest("/camiones/" + patente + "/ubicacion", null, JsonNode.class);
                return u == null ? new Double[] {null, null} : new Double[] {numero(u, "latitud"), numero(u, "longitud")};
            } catch (ConexionException e) {
                return new Double[] {null, null};
            }
        });
        Map<String, Double[]> porPatente = new java.util.HashMap<>();
        for (int i = 0; i < distintas.size(); i++) {
            porPatente.put(distintas.get(i), coordenadas.get(i));
        }
        return porPatente;
    }


    // ---------------------------------------------------------------- utilidades

    private static <T extends ConCodigo> Optional<T> buscarPorCodigo(String codigo, List<T> lista) {
        return lista.stream().filter(x -> x.codigo().equalsIgnoreCase(codigo)).findFirst();
    }

/** "2026-10-20T14:32:05" → "20/10/2026 14:32". */
    private static String fechaHora(String iso) {
        if (iso == null || iso.length() < 10) {
            return "";
        }
        String fecha = iso.substring(8, 10) + "/" + iso.substring(5, 7) + "/" + iso.substring(0, 4);
        return iso.length() >= 16 ? fecha + " " + iso.substring(11, 16) : fecha;
    }

    private static String corto(String id) {
        return id.substring(0, Math.min(8, id.length())).toUpperCase();
    }

    private static String texto(JsonNode n, String campo) {
        JsonNode v = n.path(campo);
        return v.isNull() || v.isMissingNode() || v.asText().isBlank() ? null : v.asText();
    }

    private static Double numero(JsonNode n, String campo) {
        JsonNode v = n.path(campo);
        return v.isNumber() ? v.asDouble() : null;
    }

    private static LocalDate fechaIso(JsonNode n, String campo) {
        String t = texto(n, campo);
        return t == null ? null : LocalDate.parse(t.substring(0, 10));
    }

    private static String fecha(JsonNode n, String campo) {
        LocalDate f = fechaIso(n, campo);
        return f == null ? "—" : f.format(FECHA);
    }

    /** Estados de una donación como los muestran las pantallas de la entidad. */
    enum Estado {
        EN_DEPOSITO("deposito", "En depósito", "neutral", "Donación registrada en el depósito."),
        ASIGNADO("asignada", "Asignada", "info", "Asignada a tu entidad."),
        LISTO_PARA_ENTREGAR("lista", "Lista para entrega", "info", "Preparada y con camión asignado."),
        EN_TRASLADO("transito", "En tránsito", "orange", "El camión salió hacia tu entidad."),
        ENTREGADO("entregada", "Entregada", "success", "Recepción confirmada."),
        ENTREGA_FALLIDA("fallida", "Entrega fallida", "danger", "La entrega no se concretó."),
        VENCIDO("vencida", "Vencida", "danger", "La donación venció en el depósito.");

        private final String codigo;
        private final String etiqueta;
        private final String tono;
        private final String descripcion;

        Estado(String codigo, String etiqueta, String tono, String descripcion) {
            this.codigo = codigo;
            this.etiqueta = etiqueta;
            this.tono = tono;
            this.descripcion = descripcion;
        }

        static Estado de(String nombre) {
            try {
                return valueOf(nombre);
            } catch (IllegalArgumentException | NullPointerException e) {
                return EN_DEPOSITO;
            }
        }

        String codigo() { return codigo; }
        String etiqueta() { return etiqueta; }
        String tono() { return tono; }
        String descripcion() { return descripcion; }
    }

    interface ConCodigo {
        String codigo();
    }

    // ---------------------------------------------------------------- datos de las pantallas

    public record DatosEntidad(String razonSocial, String direccion, Double latitud, Double longitud) {
    }

    /** periodo: frecuencia (recurrente) o situación (extraordinaria). tipoPeriodo: SEMANAL, MENSUAL... o null. */
    public record Necesidad(String id, String codigo, String descripcion, String subcategoria, String unidad,
            int solicitada, int cubierta, String tipo, String periodo, String tipoPeriodo, String tono,
            java.time.LocalDateTime fechaAlta)
            implements ConCodigo {

        /** Sin fecha de carga (las necesidades cargadas antes de que se guardara). */
        public Necesidad(String id, String codigo, String descripcion, String subcategoria, String unidad,
                         int solicitada, int cubierta, String tipo, String periodo, String tipoPeriodo, String tono) {
            this(id, codigo, descripcion, subcategoria, unidad, solicitada, cubierta, tipo, periodo, tipoPeriodo, tono, null);
        }

        public boolean recurrente() {
            return "Recurrente".equals(tipo);
        }
    }

    public record Periodo(String nombre, int cubierta, int solicitada, int porcentaje) {
    }

    /** estado: deposito, asignada, lista, transito, entregada, fallida o vencida. */
    public record DonacionAsignada(String id, String codigo, String nombre, String categoria, String subcategoria,
            String fecha, String estado, String estadoEtiqueta, String tono, String cantidad, String unidad,
            String condicion, String fotoRecepcion, LocalDate fechaOrden) implements ConCodigo {
    }

    /** Donación que todavía no salió; patente y fechaEntrega (dd/MM/yyyy) son null si no está en una ruta. */
    public record ProximaEntrega(DonacionAsignada donacion, String patente, String fechaEntrega) {
    }

    /** fecha: dd/MM/yyyy HH:mm. */
    public record Evento(String fecha, String estado, String detalle, String tono) {

        /** Para la línea de tiempo (fragments/linea-tiempo). */
        public String titulo() {
            return estado;
        }
    }

    /**
     * enCamino: el camión ya salió (tiene ubicación). diaRuta: el día de la ruta en la que está (null si logística no
     * lo informa: el mapa usa la de hoy).
     */
    public record Seguimiento(String codigo, String donacion, String patente, Double latitud, Double longitud,
            String ultimaActualizacion, boolean enCamino, LocalDate diaRuta) {

        public Seguimiento(String codigo, String donacion, String patente, Double latitud, Double longitud,
                String ultimaActualizacion) {
            this(codigo, donacion, patente, latitud, longitud, ultimaActualizacion, true, null);
        }

        /** dd/MM/yyyy, o null. */
        public String fechaRuta() {
            return diaRuta == null ? null : diaRuta.format(FECHA);
        }
    }
}
