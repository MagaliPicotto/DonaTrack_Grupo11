package com.donatrack.cliente.web.admin;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import com.donatrack.cliente.conexiones.ConexionAutenticacion;
import com.donatrack.cliente.conexiones.ConexionBroker;
import com.donatrack.cliente.conexiones.ConexionDonaciones;
import com.donatrack.cliente.conexiones.ConexionIncentivos;
import com.donatrack.cliente.conexiones.errores.AvisosConexion;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.web.BienDonado;
import com.donatrack.cliente.web.DatosEntrega;
import com.donatrack.cliente.web.admin.AdminDatos.Camion;
import com.donatrack.cliente.web.admin.AdminDatos.Donacion;
import com.donatrack.cliente.web.admin.AdminDatos.Donante;
import com.donatrack.cliente.web.admin.AdminDatos.Entidad;
import com.donatrack.cliente.web.admin.AdminDatos.MesCantidad;
import com.donatrack.cliente.web.admin.AdminDatos.NecesidadEntidad;
import com.donatrack.cliente.web.admin.AdminDatos.OpcionAsignacion;
import com.donatrack.cliente.web.admin.AdminDatos.PosicionRanking;
import com.donatrack.cliente.web.admin.AdminDatos.Recomendacion;
import com.donatrack.cliente.web.admin.AdminDatos.Representante;
import com.donatrack.cliente.web.admin.AdminDatos.RutaCamion;
import com.donatrack.cliente.web.admin.AdminDatos.Transicion;
import com.donatrack.cliente.web.admin.DonanteForm.RepresentanteForm;
import com.donatrack.cliente.conexiones.Conexion;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/** AdminApi contra donaciones, incentivos, autenticación y el broker de logística. Todos los endpoints piden rol ADMIN. */
@Component
public class AdminApiRest implements AdminApi {

    private static final int TAMANIO = 100;
    private static final ObjectMapper JSON = new ObjectMapper();

    private final ConexionDonaciones donaciones;
    private final ConexionIncentivos incentivos;
    private final ConexionBroker broker;
    private final ConexionAutenticacion autenticacion;

    public AdminApiRest(ConexionDonaciones donaciones, ConexionIncentivos incentivos, ConexionBroker broker,
            ConexionAutenticacion autenticacion) {
        this.donaciones = donaciones;
        this.incentivos = incentivos;
        this.broker = broker;
        this.autenticacion = autenticacion;
    }

    // ---------------------------------------------------------------- utilidades

    private List<JsonNode> paginas(String url, Map<String, String> filtros) {
        List<JsonNode> todos = new ArrayList<>();
        int pagina = 0;
        int total;
        do {
            Map<String, String> consulta = new LinkedHashMap<>(filtros);
            consulta.put("pagina", String.valueOf(pagina));
            consulta.put("tamanio", String.valueOf(TAMANIO));
            JsonNode respuesta = donaciones.getRequest(url, consulta, JsonNode.class);
            if (respuesta == null || !respuesta.has("contenido")) {
                break;
            }
            respuesta.get("contenido").forEach(todos::add);
            total = respuesta.path("totalPaginas").asInt(0);
            pagina++;
        } while (pagina < total);
        return todos;
    }

    /** Una sola página del listado (los listados del servicio responden {contenido, totalPaginas, totalElementos}). */
    private <T> Pagina<T> pagina(String url, Map<String, String> filtros, int pagina, int tamanio,
            Function<JsonNode, T> mapeo) {
        int numero = Math.max(0, pagina);
        Map<String, String> consulta = new LinkedHashMap<>(filtros);
        consulta.put("pagina", String.valueOf(numero));
        consulta.put("tamanio", String.valueOf(tamanio));
        JsonNode respuesta = donaciones.getRequest(url, consulta, JsonNode.class);
        List<T> contenido = new ArrayList<>();
        if (respuesta == null) {
            return new Pagina<>(contenido, numero, 1, 0);
        }
        respuesta.path("contenido").forEach(n -> contenido.add(mapeo.apply(n)));
        return new Pagina<>(contenido, numero, Math.max(1, respuesta.path("totalPaginas").asInt(1)),
                respuesta.path("totalElementos").asLong(0));
    }

    /** Filtros del listado de donaciones como el input FiltroDonaciones de GraphQL (lo que no se filtra no va). */
    private static Map<String, Object> filtrosDonaciones(FiltroDonaciones filtro) {
        Map<String, Object> variables = new LinkedHashMap<>();
        if (filtro.estado() != null && !filtro.estado().isBlank()) {
            variables.put("estado", filtro.estado());
        }
        if (filtro.categoria() != null && !filtro.categoria().isBlank()) {
            variables.put("categoria", filtro.categoria());
        }
        LocalDate hoy = LocalDate.now();
        switch (filtro.vencimiento() == null ? "" : filtro.vencimiento()) {
            case "vencidas" -> variables.put("vencimientoHasta", hoy.minusDays(1).toString());
            case "proximos-30" -> {
                variables.put("vencimientoDesde", hoy.toString());
                variables.put("vencimientoHasta", hoy.plusDays(30).toString());
            }
            case "mas-30" -> variables.put("vencimientoDesde", hoy.plusDays(31).toString());
            case "sin-vencimiento" -> variables.put("sinVencimiento", true);
            default -> { }
        }
        return variables;
    }

    private static Map<String, String> filtroTexto(String q) {
        return q == null || q.isBlank() ? Map.of() : Map.of("q", q.trim());
    }

    private Optional<JsonNode> buscar(String url) {
        try {
            return Optional.ofNullable(donaciones.sinAviso().getRequest(url, null, JsonNode.class));
        } catch (ConexionException e) {
            if (e.getEstado() == 404) {
                return Optional.empty();
            }
            AvisosConexion.agregar(e.getMessage());
            throw e;
        }
    }

    private static String texto(JsonNode n, String campo) {
        JsonNode v = n.path(campo);
        return v.isNull() || v.isMissingNode() ? null : v.asText();
    }

    private static LocalDate fecha(JsonNode n, String campo) {
        String t = texto(n, campo);
        return t == null || t.isBlank() ? null : LocalDate.parse(t.substring(0, 10));
    }

    /** "2026-10-20T14:32:05" → "20/10/2026 14:32" (o solo la fecha si no trae hora). */
    static String fechaHora(String iso) {
        if (iso == null || iso.length() < 10) {
            return "";
        }
        String fecha = iso.substring(8, 10) + "/" + iso.substring(5, 7) + "/" + iso.substring(0, 4);
        return iso.length() >= 16 ? fecha + " " + iso.substring(11, 16) : fecha;
    }

    private static String contacto(JsonNode contactos, String... tipos) {
        for (String tipo : tipos) {
            for (JsonNode c : contactos) {
                if (tipo.equals(c.path("tipo").asText())) {
                    return c.path("detalle").asText();
                }
            }
        }
        return null;
    }

    private static String predeterminado(JsonNode contactos) {
        for (JsonNode c : contactos) {
            if (c.path("esPredeterminado").asBoolean(false)) {
                return c.path("tipo").asText();
            }
        }
        return "MAIL";
    }

    // ---------------------------------------------------------------- donaciones (GraphQL)

    /**
     * Campos de una donación que usa el admin. La entidad (asignacion) se pide solo donde se muestra: sin ella,
     * donaciones no busca las asignaciones.
     */
    private static final String CAMPOS_DONACION =
            "id descripcion categoria subcategoria estado fecha fechaVencimiento donante { id nombre }";
    private static final String CON_ENTIDAD = " asignacion { entidad { razonSocial } }";
    private static final String CAMPOS_HISTORIAL = "historial { estado fecha patenteCamion justificacion }";

    private static String listado(String operacion, String campos) {
        return "query " + operacion + "($filtro: FiltroDonaciones, $orden: OrdenDonaciones, $pagina: Int, $tamanio: Int) {"
                + " donaciones(filtro: $filtro, orden: $orden, pagina: $pagina, tamanio: $tamanio) {"
                + " totalElementos totalPaginas contenido { " + campos + " } } }";
    }

    private static final String Q_LISTADO = listado("AdminDonaciones", CAMPOS_DONACION + CON_ENTIDAD);
    private static final String Q_PENDIENTES = listado("AdminPendientesDeAsignar", CAMPOS_DONACION);
    private static final String Q_FALLIDAS = listado("AdminEntregasFallidas",
            CAMPOS_DONACION + CON_ENTIDAD + " motivoEntregaFallida");
    private static final String Q_CANTIDAD = "query AdminCantidadDonaciones($filtro: FiltroDonaciones) {"
            + " donaciones(filtro: $filtro, tamanio: 1) { totalElementos } }";
    private static final String Q_DONACION = "query AdminDonacion($id: UUID!) { donacion(id: $id) { "
            + CAMPOS_DONACION + CON_ENTIDAD + " } }";
    private static final String Q_DETALLE = "query AdminDetalleDonacion($id: UUID!) { donacion(id: $id) { "
            + CAMPOS_DONACION + CON_ENTIDAD + " " + CAMPOS_HISTORIAL + " } }";
    private static final String Q_HISTORIAL = "query AdminHistorial($id: UUID!) { donacion(id: $id) { "
            + CAMPOS_HISTORIAL + " } }";
    private static final String Q_ENTIDADES = "query AdminEntidadesDeDonaciones($ids: [UUID!]) {"
            + " donaciones(filtro: {ids: $ids}, tamanio: 100) { contenido { id asignacion { entidad { razonSocial } } } } }";

    private static Donacion donacion(JsonNode n) {
        String id = n.path("id").asText();
        JsonNode donante = n.path("donante");
        String nombreDonante = texto(donante, "nombre");
        EstadoDonacion estado;
        try {
            estado = EstadoDonacion.valueOf(n.path("estado").asText());
        } catch (IllegalArgumentException e) {
            estado = EstadoDonacion.EN_DEPOSITO;
        }
        return new Donacion(id, "D-" + id.substring(0, Math.min(8, id.length())).toUpperCase(),
                texto(n, "descripcion"), texto(n, "categoria"), texto(n, "subcategoria"),
                nombreDonante == null ? "—" : nombreDonante, texto(donante, "id"), fecha(n, "fecha"),
                fecha(n, "fechaVencimiento"), estado, texto(n.path("asignacion").path("entidad"), "razonSocial"),
                null, texto(n, "motivoEntregaFallida"));
    }

    /** Una página de donaciones. pagina y tamanio van siempre (el listado pide los totales). */
    private Pagina<Donacion> paginaDonaciones(Conexion conexion, String query, Map<String, Object> filtro,
            Orden orden, int pagina, int tamanio) {
        int numero = Math.max(0, pagina);
        Map<String, Object> variables = new HashMap<>();
        variables.put("filtro", filtro);
        variables.put("pagina", numero);
        variables.put("tamanio", tamanio);
        if (orden != null && orden.campo() != null) {
            variables.put("orden", Map.of("campo", orden.campo().toUpperCase(java.util.Locale.ROOT),
                    "direccion", "desc".equalsIgnoreCase(orden.direccion()) ? "DESC" : "ASC"));
        }
        JsonNode r = conexion.graphqlRequest(query, variables).path("donaciones");
        List<Donacion> contenido = new ArrayList<>();
        r.path("contenido").forEach(n -> contenido.add(donacion(n)));
        return new Pagina<>(contenido, numero, r.path("totalPaginas").asInt(0), r.path("totalElementos").asLong(0));
    }

    /** Todas las donaciones del filtro, de a 100 por pedido. */
    private List<Donacion> todasLasDonaciones(String query, Map<String, Object> filtro) {
        List<Donacion> todas = new ArrayList<>();
        int pagina = 0;
        Pagina<Donacion> actual;
        do {
            actual = paginaDonaciones(donaciones, query, filtro, null, pagina++, TAMANIO);
            todas.addAll(actual.contenido());
        } while (pagina < actual.totalPaginas());
        return todas;
    }

    @Override
    public List<Donacion> donaciones() {
        return todasLasDonaciones(Q_LISTADO, Map.of());
    }

    @Override
    public Pagina<Donacion> donaciones(FiltroDonaciones filtro, Orden orden, int pagina, int tamanio) {
        return paginaDonaciones(donaciones, Q_LISTADO, filtrosDonaciones(filtro), orden, pagina, tamanio);
    }

    @Override
    public List<Donacion> pendientesDeAsignar() {
        return todasLasDonaciones(Q_PENDIENTES, Map.of("estado", "EN_DEPOSITO")).stream()
                .filter(Donacion::pendienteDeAsignar).toList();
    }

    @Override
    public List<Donacion> donacionesDeDonante(String idDonante) {
        return todasLasDonaciones(Q_LISTADO, Map.of("idDonante", idDonante));
    }

    @Override
    public Map<String, Donacion> donacionesPorIds(java.util.Collection<String> ids) {
        Map<String, Donacion> resultado = new LinkedHashMap<>();
        if (ids == null || ids.isEmpty()) {
            return resultado;
        }
        // donaciones filtra por ids (separados por coma); se pide de a 100 para no armar URLs enormes.
        List<String> lista = new ArrayList<>(new java.util.LinkedHashSet<>(ids));
        for (int i = 0; i < lista.size(); i += 100) {
            String grupo = String.join(",", lista.subList(i, Math.min(i + 100, lista.size())));
            paginas("/donaciones-independientes", Map.of("ids", grupo)).stream()
                    .map(AdminApiRest::donacion).forEach(d -> resultado.put(d.id(), d));
        }
        return resultado;
    }

    @Override
    public java.util.Set<String> sinLlegadaDelCamion(List<Donacion> donaciones) {
        List<Donacion> enTraslado = donaciones.stream().filter(Donacion::admiteEntregaFallida).toList();
        List<Boolean> llegadas = com.donatrack.cliente.conexiones.EnParalelo.mapear(enTraslado, d -> {
            try {
                JsonNode s = broker.sinAviso().getRequest("/entregas/donaciones/" + d.id() + "/seguimiento", null,
                        JsonNode.class);
                return s == null || !s.path("camionLlego").isBoolean() || s.path("camionLlego").asBoolean();
            } catch (ConexionException e) {
                return true;
            }
        });
        java.util.Set<String> sinLlegada = new java.util.HashSet<>();
        for (int i = 0; i < enTraslado.size(); i++) {
            if (!llegadas.get(i)) {
                sinLlegada.add(enTraslado.get(i).id());
            }
        }
        return sinLlegada;
    }

    @Override
    public Optional<Donacion> donacion(String id) {
        return buscarDonacion(Q_DONACION, id).map(AdminApiRest::donacion);
    }

    /** Donación con su historial en un solo pedido (antes eran dos). */
    @Override
    public Optional<DetalleDonacion> detalle(String id) {
        return buscarDonacion(Q_DETALLE, id).map(n -> new DetalleDonacion(donacion(n), transiciones(n.path("historial"))));
    }

    @Override
    public List<BienDonado> bienesDeLaDonacion(String id) {
        return buscar("/donaciones-independientes/" + id).map(BienDonado::de).orElseGet(ArrayList::new);
    }

    @Override
    public String fotoRecepcion(String id) {
        return buscar("/donaciones-independientes/" + id).map(n -> texto(n, "fotoRecepcion")).orElse(null);
    }

    @Override
    public DatosEntrega datosEntrega(Donacion donacion) {
        if (!java.util.EnumSet.of(EstadoDonacion.LISTO_PARA_ENTREGAR, EstadoDonacion.EN_TRASLADO, EstadoDonacion.ENTREGADO,
                EstadoDonacion.ENTREGA_FALLIDA).contains(donacion.estado())) {
            return null;
        }
        DatosEntrega datos;
        try {
            datos = DatosEntrega.de(broker.sinAviso().getRequest("/entregas/donaciones/" + donacion.id() + "/seguimiento",
                    null, JsonNode.class));
        } catch (ConexionException e) {
            datos = null;
        }
        if (datos == null) {
            return donacion.camion() == null ? null : DatosEntrega.soloCamion(donacion.camion());
        }
        if (datos.camion() == null && donacion.camion() != null) {
            datos = datos.conCamion(donacion.camion());
        }
        if (datos.idChofer() != null) {
            String id = datos.idChofer();
            datos = datos.conChofer(choferes().stream().filter(c -> c.id().equals(id)).map(AdminDatos.Chofer::nombre)
                    .findFirst().orElse(null));
        }
        return datos;
    }

    @Override
    public List<Transicion> historial(String id) {
        return buscarDonacion(Q_HISTORIAL, id).map(n -> transiciones(n.path("historial"))).orElseGet(ArrayList::new);
    }

    /** La donación de la query, o vacío si no existe (donación responde null). */
    private Optional<JsonNode> buscarDonacion(String query, String id) {
        JsonNode n = donaciones.graphqlRequest(query, Map.of("id", id)).path("donacion");
        return n.isObject() ? Optional.of(n) : Optional.empty();
    }

    private static List<Transicion> transiciones(JsonNode lista) {
        List<Transicion> resultado = new ArrayList<>();
        for (JsonNode t : lista) {
            EstadoDonacion estado;
            try {
                estado = EstadoDonacion.valueOf(t.path("estado").asText());
            } catch (IllegalArgumentException e) {
                continue;
            }
            String detalle = texto(t, "justificacion");
            if (detalle == null && texto(t, "patenteCamion") != null) {
                detalle = "Camión " + texto(t, "patenteCamion");
            }
            resultado.add(new Transicion(estado.getEtiqueta(), estado.getTono(), fechaHora(texto(t, "fecha")), detalle));
        }
        return resultado;
    }

    /** Con el motivo que informó la entidad: viene en el mismo listado (motivoEntregaFallida). */
    @Override
    public List<Donacion> entregasFallidas() {
        return todasLasDonaciones(Q_FALLIDAS, Map.of("estado", "ENTREGA_FALLIDA"));
    }

    @Override
    public Pagina<Donacion> entregasFallidas(int cantidad) {
        Pagina<Donacion> pagina = paginaDonaciones(donaciones.sinAviso(), Q_FALLIDAS, Map.of("estado", "ENTREGA_FALLIDA"),
                null, 0, cantidad);
        return new Pagina<>(pagina.contenido(), 0, pagina.totalPaginas(), pagina.totalElementos());
    }

    @Override
    public Pagina<Donacion> pendientesDeAsignar(int cantidad) {
        // Las vencidas que el job todavía no marcó se filtran acá (no se listan como pendientes).
        Pagina<Donacion> pagina = paginaDonaciones(donaciones.sinAviso(), Q_PENDIENTES, Map.of("estado", "EN_DEPOSITO"),
                null, 0, cantidad);
        return new Pagina<>(pagina.contenido().stream().filter(Donacion::pendienteDeAsignar).toList(), 0,
                pagina.totalPaginas(), pagina.totalElementos());
    }

    /** Solo el total: donaciones no arma la lista ni busca asignaciones. */
    @Override
    public int cantidadEntregasFallidas() {
        JsonNode r = donaciones.sinAviso().graphqlRequest(Q_CANTIDAD,
                Map.of("filtro", Map.of("estado", "ENTREGA_FALLIDA")));
        return r.path("donaciones").path("totalElementos").asInt(0);
    }

    @Override
    public void marcarVencida(String id) {
        donaciones.patchRequest("/donaciones-independientes/" + id + "/vencida", null, null, Void.class);
    }

    @Override
    public void registrarEntregaFallida(String id, String justificacion) {
        // Mismo camino que la entidad: la entrega queda NO_RECIBIDA en logística (si no, después no se la puede
        // devolver al depósito) y todas las donaciones de esa entrega pasan a ENTREGA_FALLIDA.
        donaciones.postRequest("/donaciones-independientes/" + id + "/no-recibida", null,
                Map.of("justificacion", justificacion), JsonNode.class);
    }

    @Override
    public void devolverAlDeposito(String id) {
        donaciones.postRequest("/donaciones-independientes/" + id + "/devolver-al-deposito", null, null, Void.class);
    }

    @Override
    public List<Map<String, String>> registrarDonacion(String idDonante, NuevaDonacion datos) {
        ObjectNode cuerpo = JSON.createObjectNode();
        cuerpo.put("descripcion", datos.descripcion());
        if (datos.documentoRepresentante() != null && !datos.documentoRepresentante().isBlank()) {
            cuerpo.putObject("representante").put("tipoDocumento", datos.tipoDocumentoRepresentante())
                    .put("numeroDocumento", datos.documentoRepresentante());
        }
        ArrayNode bienes = cuerpo.putArray("bienes");
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        for (int i = 0; i < datos.bienes().size(); i++) {
            NuevoBien b = datos.bienes().get(i);
            ObjectNode bien = bienes.addObject();
            boolean perecedero = b.vencimiento() != null && !b.vencimiento().isBlank();
            bien.put("tipoBien", perecedero ? "PERECEDERO" : "USABLE");
            bien.put("subcategoria", b.subcategoria());
            bien.put("unidad", b.unidad());
            bien.put("descripcion", b.descripcion());
            bien.put("cantidad", b.cantidad());
            if (perecedero) {
                bien.put("fechaVencimiento", b.vencimiento());
            }
            if (b.usado() != null) {
                bien.put("usado", b.usado());
            }
            if (b.foto() != null) {
                // Las fotos van como foto0, foto1, ... según la posición del bien en "bienes".
                HttpHeaders tipoFoto = new HttpHeaders();
                tipoFoto.setContentType(MediaType.parseMediaType(b.foto().tipo() == null ? "application/octet-stream" : b.foto().tipo()));
                String nombre = b.foto().nombre() == null || b.foto().nombre().isBlank() ? "foto" : b.foto().nombre();
                partes.add("foto" + i, new HttpEntity<>(new ByteArrayResource(b.foto().contenido()) {
                    @Override
                    public String getFilename() {
                        return nombre;
                    }
                }, tipoFoto));
            }
        }

        HttpHeaders cabecera = new HttpHeaders();
        cabecera.setContentType(MediaType.APPLICATION_JSON);
        partes.add("datos", new HttpEntity<>(cuerpo.toString(), cabecera));
        JsonNode r = donaciones.multipartRequest("/donantes/" + idDonante + "/donaciones", partes, JsonNode.class);
        List<Map<String, String>> lotes = new ArrayList<>();
        if (r != null) {
            for (JsonNode d : r.path("donacionesIndependientes")) {
                Map<String, String> lote = new LinkedHashMap<>();
                lote.put("id", d.path("idDonacion").asText());
                lote.put("estado", d.path("estado").asText());
                lote.put("categoria", d.path("categoria").asText(""));
                lote.put("subcategoria", d.path("subcategoria").asText(""));
                lote.put("cantidad", d.path("cantidadTotal").asText(""));
                lote.put("vencimiento", d.path("fechaVencimiento").isTextual() ? d.path("fechaVencimiento").asText() : "");
                lotes.add(lote);
            }
        }
        return lotes;
    }

    @Override
    public Map<String, List<String>> categorias() {
        Map<String, List<String>> resultado = new LinkedHashMap<>();
        JsonNode lista = donaciones.getRequest("/categorias", null, JsonNode.class);
        List<String> nombres = new ArrayList<>();
        if (lista != null) {
            lista.forEach(c -> nombres.add(c.path("nombre").asText()));
        }
        nombres.sort(String.CASE_INSENSITIVE_ORDER);
        nombres.forEach(nombre -> resultado.put(nombre, new ArrayList<>()));
        JsonNode todas = subcategoriasDeTodas();
        if (todas != null) {
            // Una sola llamada: cada subcategoría trae su categoría.
            todas.forEach(x -> resultado.computeIfAbsent(x.path("categoria").asText(), k -> new ArrayList<>())
                    .add(x.path("nombre").asText()));
        } else {
            for (String nombre : nombres) {
                JsonNode s = donaciones.getRequest("/categorias/" + nombre + "/subcategorias", null, JsonNode.class);
                if (s != null) {
                    s.forEach(x -> resultado.get(nombre).add(x.path("nombre").asText()));
                }
            }
        }
        resultado.values().forEach(subs -> subs.sort(String.CASE_INSENSITIVE_ORDER));
        return resultado;
    }

    @Override
    public void crearCategoria(String nombre) {
        donaciones.postRequest("/categorias", null, Map.of("nombre", nombre), Void.class);
    }

    @Override
    public void crearSubcategoria(String categoria, String nombre, String unidadMedida, String datoRequerido) {
        Map<String, String> cuerpo = new LinkedHashMap<>();
        cuerpo.put("nombre", nombre);
        cuerpo.put("unidadMedida", unidadMedida);
        if (datoRequerido != null && !datoRequerido.isBlank()) {
            cuerpo.put("datoRequerido", datoRequerido);
        }
        donaciones.postRequest("/categorias/" + categoria + "/subcategorias", null, cuerpo, Void.class);
    }

    @Override
    public List<SubcategoriaInfo> subcategoriasInfo() {
        JsonNode todas = subcategoriasDeTodas();
        if (todas == null) {
            return AdminApi.super.subcategoriasInfo();
        }
        List<SubcategoriaInfo> resultado = new ArrayList<>();
        todas.forEach(x -> {
            String categoria = x.path("categoria").asText();
            String dato = x.path("datoRequerido").asText("");
            resultado.add(new SubcategoriaInfo(categoria, x.path("nombre").asText(), x.path("unidadMedida").asText("UNIDAD"),
                    dato.isBlank() ? ("Alimentos".equalsIgnoreCase(categoria) ? "VENCIMIENTO" : "ESTADO") : dato));
        });
        resultado.sort(java.util.Comparator.comparing((SubcategoriaInfo i) -> i.categoria(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(SubcategoriaInfo::nombre, String.CASE_INSENSITIVE_ORDER));
        return resultado;
    }

    // ---------------------------------------------------------------- donantes

    private static Donante donante(JsonNode n, int donaciones) {
        boolean juridica = "JURIDICA".equals(n.path("tipoPersona").asText());
        JsonNode contactos = n.path("contactos");
        String nombre = juridica ? texto(n, "razonSocial") : (texto(n, "nombre") + " " + texto(n, "apellido"));
        if (n.has("nombreORazonSocial")) {
            nombre = n.path("nombreORazonSocial").asText();
        }
        String tipo = juridica ? etiquetaJuridica(texto(n, "tipoJuridico")) : "Persona humana";
        String documento;
        if (n.has("documento") && n.get("documento").isObject()) {
            documento = n.path("documento").path("tipo").asText() + " " + n.path("documento").path("detalle").asText();
        } else {
            documento = n.path("tipoDocumento").asText("") + " " + n.path("documento").asText("");
        }
        JsonNode dir = n.path("direccion");
        String direccion = dir.isObject()
                ? (dir.path("calle").asText("") + " " + dir.path("numero").asText("") + ", " + dir.path("ciudad").asText(""))
                        .trim()
                : "";
        return new Donante(n.path("id").asText(), nombre, tipo, juridica, 0,
                n.has("cantidadDonaciones") ? n.path("cantidadDonaciones").asInt() : donaciones, 0, null,
                documento.trim(), direccion, contacto(contactos, "MAIL"), contacto(contactos, "SMS", "WHATSAPP"),
                predeterminado(contactos), representantesDe(n).stream().map(r -> new Representante(
                        texto(r, "nombre"), texto(r, "apellido"),
                        r.path("documento").isObject()
                                ? (r.path("documento").path("tipo").asText("") + " " + r.path("documento").path("detalle").asText("")).trim()
                                : null,
                        texto(r, "fechaNacimiento"), texto(r, "genero"))).toList(),
                fecha(n, "fechaBaja"));
    }

    private static String etiquetaJuridica(String tipo) {
        return switch (tipo == null ? "" : tipo) {
            case "ONG" -> "ONG";
            case "INSTITUCION" -> "Institución";
            case "GUBERNAMENTAL" -> "Gubernamental";
            default -> "Empresa";
        };
    }

    @Override
    public List<Donante> donantes(String q) {
        return paginas("/donantes", filtroTexto(q)).stream().map(n -> donante(n, 0)).toList();
    }

    @Override
    public Pagina<Donante> donantes(String q, String estado, Orden orden, int pagina, int tamanio) {
        Map<String, String> consulta = new LinkedHashMap<>(filtroTexto(q));
        if (estado != null && !estado.isBlank()) {
            consulta.put("estado", estado);
        }
        consulta.putAll(orden.comoParametros());
        return pagina("/donantes", consulta, pagina, tamanio, n -> donante(n, 0));
    }

    @Override
    public Optional<Donante> donante(String id) {
        return buscar("/donantes/" + id).map(n -> {
            long cantidad = donacionesDeDonante(id).size();
            return donante(n, (int) cantidad);
        });
    }

    @Override
    public Optional<DonanteForm> formularioDonante(String id) {
        return buscar("/donantes/" + id).map(n -> {
            DonanteForm f = new DonanteForm();
            boolean juridica = "JURIDICA".equals(n.path("tipoPersona").asText());
            JsonNode contactos = n.path("contactos");
            JsonNode dir = n.path("direccion");
            f.setTipo(juridica ? DonanteForm.JURIDICA : DonanteForm.HUMANA);
            f.setNombre(texto(n, "nombre"));
            f.setApellido(texto(n, "apellido"));
            f.setFechaNacimiento(texto(n, "fechaNacimiento"));
            f.setGenero(texto(n, "genero"));
            f.setRazonSocial(texto(n, "razonSocial"));
            f.setTipoJuridico(texto(n, "tipoJuridico"));
            f.setRubro(texto(n, "rubro"));
            f.setTipoDocumento(n.path("documento").path("tipo").asText("DNI"));
            if (juridica) {
                f.setCuit(n.path("documento").path("detalle").asText());
            } else {
                f.setNumeroDocumento(n.path("documento").path("detalle").asText());
            }
            f.setCalle(texto(dir, "calle"));
            f.setAltura(dir.path("numero").isNull() ? null : dir.path("numero").asText(null));
            f.setCiudad(texto(dir, "ciudad"));
            f.setProvincia(texto(dir, "provincia"));
            f.setCorreo(contacto(contactos, "MAIL"));
            f.setTelefono(contacto(contactos, "SMS"));
            f.setWhatsapp(contacto(contactos, "WHATSAPP"));
            f.setContactoPredeterminado(predeterminado(contactos));
            List<JsonNode> representantes = representantesDe(n);
            if (juridica && !representantes.isEmpty()) {
                f.setRepresentantes(new ArrayList<>(representantes.stream().map(r -> {
                    RepresentanteForm rf = new RepresentanteForm();
                    rf.setNombre(texto(r, "nombre"));
                    rf.setApellido(texto(r, "apellido"));
                    rf.setTipoDocumento(r.path("documento").path("tipo").asText("DNI"));
                    rf.setDocumento(texto(r.path("documento"), "detalle"));
                    rf.setFechaNacimiento(texto(r, "fechaNacimiento"));
                    rf.setGenero(texto(r, "genero"));
                    return rf;
                }).toList()));
            }
            return f;
        });
    }

    /** Representante de una jurídica (PersonaHumanaRequestDTO con documento). Lo vacío no se manda. */
    static ObjectNode representante(String nombre, String apellido, String tipoDocumento, String documento,
            String fechaNacimiento, String genero) {
        ObjectNode h = humana(nombre, apellido, fechaNacimiento, genero);
        if (documento != null && !documento.isBlank()) {
            h.putObject("documento").put("tipo", tipoDocumento == null || tipoDocumento.isBlank() ? "DNI" : tipoDocumento)
                    .put("detalle", documento.trim());
        }
        return h;
    }

    /** Representantes que devuelve donaciones en el detalle de una jurídica (vacío si no tiene). */
    private static List<JsonNode> representantesDe(JsonNode n) {
        List<JsonNode> lista = new ArrayList<>();
        n.path("representantes").forEach(lista::add);
        return lista;
    }

    private static ObjectNode humana(String nombre, String apellido, String fechaNacimiento, String genero) {
        ObjectNode h = JSON.createObjectNode();
        h.put("nombre", nombre);
        h.put("apellido", apellido);
        if (fechaNacimiento != null && !fechaNacimiento.isBlank()) {
            h.put("fechaNacimiento", fechaNacimiento);
        }
        if (genero != null && !genero.isBlank()) {
            h.put("genero", genero);
        }
        return h;
    }

    private static ObjectNode direccion(String calle, String altura, String ciudad, String provincia) {
        ObjectNode d = JSON.createObjectNode();
        d.put("calle", calle);
        if (altura != null && altura.matches("\\d+")) {
            d.put("numero", Integer.parseInt(altura));
        }
        d.put("ciudad", ciudad);
        d.put("provincia", provincia);
        d.put("pais", "Argentina");
        return d;
    }

    private static void agregarContacto(ArrayNode contactos, String tipo, String detalle, String predeterminado) {
        if (detalle != null && !detalle.isBlank()) {
            contactos.addObject().put("tipo", tipo).put("detalle", detalle.trim())
                    .put("esPredeterminado", tipo.equals(predeterminado));
        }
    }

    /** Cuerpo de POST /donantes y PUT /donantes/{id} (CrearDonanteDTO). */
    public static ObjectNode cuerpoDonante(DonanteForm f) {
        ObjectNode cuerpo = JSON.createObjectNode();
        ObjectNode generica = cuerpo.putObject("personaGenerica");
        ArrayNode contactos = generica.putArray("contactos");
        String pred = f.getContactoPredeterminado();
        agregarContacto(contactos, "MAIL", f.getCorreo(), pred);
        agregarContacto(contactos, "SMS", f.getTelefono(), pred);
        agregarContacto(contactos, "WHATSAPP", f.getWhatsapp(), pred);
        generica.set("direccion", direccion(f.getCalle(), f.getAltura(), f.getCiudad(), f.getProvincia()));
        if (f.esJuridica()) {
            cuerpo.put("tipoPersona", "JURIDICA");
            generica.putObject("documento").put("tipo", "CUIT").put("detalle", f.getCuit());
            ObjectNode j = cuerpo.putObject("personaJuridica");
            j.put("razonSocial", f.getRazonSocial());
            j.put("tipoJuridico", f.getTipoJuridico());
            j.put("rubro", f.getRubro());
            ArrayNode reps = j.putArray("representantes");
            for (RepresentanteForm r : f.getRepresentantes()) {
                if (r.getNombre() == null || r.getNombre().isBlank()) {
                    continue;
                }
                reps.add(representante(r.getNombre().trim(), r.getApellido() == null ? null : r.getApellido().trim(),
                        r.getTipoDocumento(), r.getDocumento(), r.getFechaNacimiento(), r.getGenero()));
            }
        } else {
            cuerpo.put("tipoPersona", "HUMANA");
            generica.putObject("documento").put("tipo", f.getTipoDocumento()).put("detalle", f.getNumeroDocumento());
            cuerpo.set("personaHumana", humana(f.getNombre(), f.getApellido(), f.getFechaNacimiento(), f.getGenero()));
        }
        return cuerpo;
    }

    @Override
    public void crearDonante(DonanteForm form) {
        // Donaciones crea el donante y le pide el usuario a autenticación (contraseña temporal por mail).
        donaciones.postRequest("/donantes", Map.of("conUsuario", "true"), cuerpoDonante(form), JsonNode.class);
    }

    @Override
    public void modificarDonante(String id, DonanteForm form) {
        donaciones.putRequest("/donantes/" + id, null, cuerpoDonante(form), Void.class);
    }

    @Override
    public void reactivarDonante(String id) {
        donaciones.patchRequest("/donantes/" + id + "/reactivar", null, null, Void.class);
    }

    @Override
    public void reactivarEntidad(String id) {
        donaciones.patchRequest("/entidades/" + id + "/reactivar", null, null, Void.class);
    }

    @Override
    public void darDeBajaDonante(String id) {
        donaciones.deleteRequest("/donantes/" + id, null, Void.class);
    }

    @Override
    public ResumenImportacion importarDonantes(String nombreArchivo, byte[] contenido) {
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        partes.add("archivo", new ByteArrayResource(contenido) {
            @Override
            public String getFilename() {
                return nombreArchivo;
            }
        });
        // Con miles de filas donaciones tarda minutos (crea cada donante y su perfil en incentivos): sin timeout.
        return donaciones.sinTimeout().multipartRequest("/donantes/importar", partes, ResumenImportacion.class);
    }

    // ---------------------------------------------------------------- entidades

    private Entidad entidad(JsonNode n, List<NecesidadEntidad> necesidades) {
        JsonNode contactos = n.path("contactos");
        JsonNode dir = n.path("direccion");
        return new Entidad(n.path("id").asText(), texto(n, "razonSocial"), n.path("documento").path("detalle").asText(""),
                texto(n, "tipoJuridico"), texto(n, "rubro"), dir.path("calle").asText("") + " " + dir.path("numero").asText("").trim(),
                dir.path("ciudad").asText(""), dir.path("provincia").asText(""), contacto(contactos, "SMS", "WHATSAPP"),
                contacto(contactos, "MAIL"), null, n.path("donacionesRecibidas").asInt(0), List.<Representante>of(),
                necesidades, fecha(n, "fechaBaja"));
    }

    @Override
    public List<Entidad> entidades(String q) {
        return paginas("/entidades", filtroTexto(q)).stream().map(n -> entidad(n, List.of())).toList();
    }

    @Override
    public Pagina<Entidad> entidades(String q, String estado, Orden orden, int pagina, int tamanio) {
        Map<String, String> consulta = new LinkedHashMap<>(filtroTexto(q));
        if (estado != null && !estado.isBlank()) {
            consulta.put("estado", estado);
        }
        consulta.putAll(orden.comoParametros());
        return pagina("/entidades", consulta, pagina, tamanio, n -> entidad(n, List.of()));
    }

    @Override
    public Optional<Entidad> entidad(String id) {
        return buscar("/entidades/" + id).map(n -> {
            List<NecesidadEntidad> necesidades = new ArrayList<>();
            JsonNode lista = donaciones.sinAviso().getRequest("/entidades/" + id + "/necesidades",
                    Map.of("activa", "true"), JsonNode.class);
            if (lista != null) {
                for (JsonNode x : lista) {
                    boolean recurrente = "RECURRENTE".equals(x.path("tipo").asText());
                    necesidades.add(new NecesidadEntidad(texto(x, "subcategoria"), texto(x, "descripcion"),
                            recurrente ? "Recurrente" : "Extraordinaria", Math.round(x.path("cantidadCubierta").floatValue()),
                            Math.round(x.path("cantidadSolicitada").floatValue()), texto(x, "unidadMedida")));
                }
            }
            return entidad(n, necesidades);
        });
    }

    @Override
    public void crearEntidad(EntidadForm f) {
        donaciones.postRequest("/entidades", Map.of("conUsuario", "true"), cuerpoEntidad(f), JsonNode.class);
    }

    @Override
    public void modificarEntidad(String id, EntidadForm f) {
        donaciones.putRequest("/entidades/" + id, null, cuerpoEntidad(f), JsonNode.class);
    }

    /** Formato de EntidadBeneficiariaDto del servicio de donaciones (alta y modificación). */
    /** Cuerpo de POST /entidades y PUT /entidades/{id} (EntidadBeneficiariaDto). */
    public static ObjectNode cuerpoEntidad(EntidadForm f) {
        ObjectNode cuerpo = JSON.createObjectNode();
        cuerpo.put("razonSocial", f.getRazonSocial());
        cuerpo.put("tipoJuridico", f.getTipoJuridico());
        cuerpo.put("rubro", f.getRubro());
        ArrayNode contactos = cuerpo.putArray("contactos");
        agregarContacto(contactos, "MAIL", f.getCorreo(), "MAIL");
        agregarContacto(contactos, "SMS", f.getTelefono(), "MAIL");
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(.*?)\\s+(\\d+)$").matcher(f.getCalle().trim());
        cuerpo.set("direccion", m.matches() ? direccion(m.group(1), m.group(2), f.getLocalidad(), f.getProvincia())
                : direccion(f.getCalle().trim(), null, f.getLocalidad(), f.getProvincia()));
        cuerpo.putObject("documento").put("tipo", "CUIT").put("detalle", f.getCuit());
        return cuerpo;
    }

    @Override
    public void darDeBajaEntidad(String id) {
        donaciones.deleteRequest("/entidades/" + id, null, Void.class);
    }

    @Override
    public int cantidadEntidades() {
        JsonNode r = donaciones.sinAviso().getRequest("/entidades", Map.of("pagina", "0", "tamanio", "1"), JsonNode.class);
        return r == null ? 0 : r.path("totalElementos").asInt(0);
    }

    // ---------------------------------------------------------------- asignación

    @Override
    public Recomendacion recomendacion(String idDonacion) {
        try {
            JsonNode lista = donaciones.sinAviso().getRequest("/asignaciones/posibles/" + idDonacion, null, JsonNode.class);
            List<OpcionAsignacion> opciones = new ArrayList<>();
            if (lista != null) {
                for (JsonNode o : lista) {
                    JsonNode nec = o.path("necesidad");
                    opciones.add(new OpcionAsignacion(nec.path("id").asText(), texto(o, "razonSocial"),
                            texto(nec, "subcategoria"), texto(nec, "descripcion")));
                }
            }
            return new Recomendacion(opciones);
        } catch (ConexionException e) {
            if (e.getEstado() == 404) {
                return Recomendacion.sinOpciones();
            }
            AvisosConexion.agregar(e.getMessage());
            throw e;
        }
    }

    @Override
    public void asignar(String idDonacion, String idNecesidad) {
        donaciones.postRequest("/asignaciones/asignar", null,
                Map.of("idDonacion", idDonacion, "idNecesidad", idNecesidad), Void.class);
    }

    // ---------------------------------------------------------------- camiones y rutas
    // Alta, modificación y baja de camiones: logística responde texto plano ("Camión agregado exitosamente."), no JSON.

    private static Camion camion(JsonNode n) {
        List<String> choferes = new ArrayList<>();
        n.path("idsChoferes").forEach(id -> choferes.add(id.asText()));
        return new Camion(n.path("patente").asText(), n.path("volumen").asDouble(), n.path("altura").asDouble(),
                n.path("peso").asDouble(), n.path("disponible").asBoolean(), choferes);
    }

    private static Map<String, Object> cuerpo(Camion c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("patente", c.patente());
        m.put("volumen", c.volumen());
        m.put("altura", c.altura());
        m.put("peso", c.peso());
        m.put("disponible", c.disponible());
        if (c.idsChoferes() != null) {
            m.put("idsChoferes", c.idsChoferes());
        }
        return m;
    }

    @Override
    public List<Camion> camiones() {
        JsonNode lista = broker.getRequest("/camiones", null, JsonNode.class);
        List<Camion> resultado = new ArrayList<>();
        if (lista != null) {
            lista.forEach(n -> resultado.add(camion(n)));
        }
        return resultado;
    }

    @Override
    public Optional<Camion> camion(String patente) {
        try {
            return Optional.ofNullable(broker.sinAviso().getRequest("/camiones/" + patente, null, JsonNode.class))
                    .map(AdminApiRest::camion);
        } catch (ConexionException e) {
            if (e.getEstado() == 404) {
                return Optional.empty();
            }
            AvisosConexion.agregar(e.getMessage());
            throw e;
        }
    }

    @Override
    public void agregarCamion(Camion camion) {
        broker.postRequest("/camiones", null, cuerpo(camion), String.class);
    }

    @Override
    public void modificarCamion(Camion camion) {
        broker.patchRequest("/camiones/" + camion.patente(), null, cuerpo(camion), String.class);
    }

    /** autenticación: GET /choferes. Si autenticación no responde, lista vacía (el formulario lo avisa). */
    @Override
    public List<AdminDatos.Chofer> choferes() {
        try {
            JsonNode lista = autenticacion.sinAviso().getRequest("/choferes", null, JsonNode.class);
            List<AdminDatos.Chofer> choferes = new ArrayList<>();
            if (lista != null) {
                for (JsonNode c : lista) {
                    String nombre = ((c.path("nombre").asText("") + " " + c.path("apellido").asText("")).trim());
                    choferes.add(new AdminDatos.Chofer(c.path("id").asText(), nombre.isBlank() ? texto(c, "email") : nombre,
                            texto(c, "email"), c.path("activo").asBoolean(true)));
                }
            }
            choferes.sort(java.util.Comparator.comparing(AdminDatos.Chofer::nombre, String.CASE_INSENSITIVE_ORDER));
            return choferes;
        } catch (ConexionException e) {
            return List.of();
        }
    }

    @Override
    public List<AdminDatos.UsuarioInterno> usuariosInternos(String tipo, boolean bajas) {
        JsonNode lista = autenticacion.getRequest("/" + tipoValido(tipo), bajas ? Map.of("estado", "bajas") : null,
                JsonNode.class);
        List<AdminDatos.UsuarioInterno> usuarios = new ArrayList<>();
        if (lista != null) {
            lista.forEach(u -> usuarios.add(usuarioInterno(tipo, u)));
        }
        return usuarios;
    }

    @Override
    public Optional<AdminDatos.UsuarioInterno> usuarioInterno(String tipo, String id) {
        try {
            JsonNode u = autenticacion.sinAviso().getRequest("/" + tipoValido(tipo) + "/" + id, null, JsonNode.class);
            return Optional.ofNullable(u).map(n -> usuarioInterno(tipo, n));
        } catch (ConexionException e) {
            if (e.getEstado() == 404) {
                return Optional.empty();
            }
            throw e;
        }
    }

    @Override
    public void crearChofer(String nombre, String apellido, String email) {
        autenticacion.postRequest("/choferes", null, Map.of("nombre", nombre, "apellido", apellido, "email", email),
                JsonNode.class);
    }

    @Override
    public void crearAdmin(String nombre, String apellido, String email) {
        // Sin contraseña: autenticación genera una temporal y la manda por mail.
        autenticacion.postRequest("/admins", null, Map.of("nombre", nombre, "apellido", apellido, "email", email),
                JsonNode.class);
    }

    @Override
    public void reactivarUsuarioInterno(String tipo, String id) {
        autenticacion.patchRequest("/" + tipoValido(tipo) + "/" + id + "/reactivar", null, null, JsonNode.class);
    }

    @Override
    public void modificarUsuarioInterno(String tipo, String id, String nombre, String apellido, String email) {
        autenticacion.putRequest("/" + tipoValido(tipo) + "/" + id, null,
                Map.of("nombre", nombre, "apellido", apellido, "email", email), JsonNode.class);
    }

    @Override
    public void darDeBajaUsuarioInterno(String tipo, String id) {
        autenticacion.deleteRequest("/" + tipoValido(tipo) + "/" + id, null, String.class);
    }

    private static String tipoValido(String tipo) {
        if (!"choferes".equals(tipo) && !"admins".equals(tipo)) {
            throw new IllegalArgumentException("tipo es choferes o admins");
        }
        return tipo;
    }

    private static AdminDatos.UsuarioInterno usuarioInterno(String tipo, JsonNode u) {
        LocalDate alta = null;
        try {
            String texto = texto(u, "fechaAlta");
            alta = texto == null ? null : LocalDate.parse(texto.length() > 10 ? texto.substring(0, 10) : texto);
        } catch (java.time.format.DateTimeParseException e) {
            // Sin fecha legible: se muestra «—».
        }
        return new AdminDatos.UsuarioInterno(tipo, texto(u, "id"), texto(u, "nombre"), texto(u, "apellido"),
                texto(u, "email"), alta, u.path("activo").asBoolean(true));
    }

    @Override
    public void reasignarChofer(String patente, LocalDate fecha, String idChofer) {
        broker.patchRequest("/rutas/chofer", Map.of("patente", patente, "fecha", fecha.toString(), "idChofer", idChofer),
                null, String.class);
    }

    @Override
    public void eliminarCamion(String patente) {
        broker.deleteRequest("/camiones/" + patente, null, String.class);
    }

    /**
     * Rutas del día en dos llamadas: broker GET /rutas?fecha= (rutas ya armadas por logística: ubicación del camión y
     * paradas con dirección, estado y donaciones) y donaciones para el nombre de las entidades. Si el broker o
     * logística todavía no tienen esa consulta (versión anterior desplegada), se arma como antes, camión por camión.
     */
    @Override
    public List<AdminDatos.RutaDetalle> rutas(LocalDate fecha) {
        try {
            return rutasDelDia(fecha);
        } catch (ConexionException e) {
            return rutasCamionPorCamion(fecha);
        }
    }

    private List<AdminDatos.RutaDetalle> rutasDelDia(LocalDate fecha) {
        JsonNode lista = broker.sinAviso().getRequest("/rutas", Map.of("fecha", fecha.toString()), JsonNode.class);
        if (lista == null || !lista.isArray()) {
            return List.of();
        }
        List<JsonNode> conParadas = new ArrayList<>();
        lista.forEach(r -> {
            if (r.path("paradas").size() > 0) {
                conParadas.add(r);
            }
        });
        Map<String, String> entidadPorDonacion = entidadesDeDonaciones(conParadas.stream()
                .flatMap(r -> java.util.stream.StreamSupport.stream(r.path("paradas").spliterator(), false))
                .flatMap(p -> java.util.stream.StreamSupport.stream(p.path("idsDonaciones").spliterator(), false))
                .map(JsonNode::asText).distinct().toList());
        return rutasDeLista(lista, fecha, entidadPorDonacion);
    }

    /**
     * Rutas armadas desde la respuesta de GET /rutas?fecha= (las sin paradas no van). También las usa el seguimiento
     * de la entidad y del donante (sin nombres de entidades: las paradas quedan con su dirección).
     */
    public static List<AdminDatos.RutaDetalle> rutasDeLista(JsonNode lista, LocalDate fecha,
                                                            Map<String, String> entidadPorDonacion) {
        List<AdminDatos.RutaDetalle> rutas = new ArrayList<>();
        if (lista == null || !lista.isArray()) {
            return rutas;
        }
        for (JsonNode r : lista) {
            if (r.path("paradas").size() == 0) {
                continue;
            }
            List<AdminDatos.ParadaRuta> paradas = new ArrayList<>();
            for (JsonNode p : r.path("paradas")) {
                paradas.add(parada(p.path("orden").asInt(paradas.size() + 1), p.path("direccionEntrega"),
                        texto(p, "estado"), p.path("idsDonaciones"), entidadPorDonacion));
            }
            rutas.add(new AdminDatos.RutaDetalle(texto(r, "patenteCamion"), fecha, paradas,
                    r.path("latitudCamion").isNumber() ? r.path("latitudCamion").asDouble() : null,
                    r.path("longitudCamion").isNumber() ? r.path("longitudCamion").asDouble() : null,
                    texto(r, "idChofer"), instante(texto(r, "fechaInicio")), r.path("paradaActual").asInt(0),
                    instante(texto(r, "fechaFin"))));
        }
        return rutas;
    }

    /** "2026-12-02T08:15:30" → LocalDateTime; null si no viene o no se entiende. */
    public static java.time.LocalDateTime instante(String texto) {
        try {
            return texto == null ? null : java.time.LocalDateTime.parse(texto);
        } catch (java.time.format.DateTimeParseException e) {
            return null;
        }
    }

    /** Una parada: dirección legible ("Calle 123, Ciudad"), entidad (por su primera donación), estado y coordenadas. */
    public static AdminDatos.ParadaRuta parada(int orden, JsonNode dir, String estado, JsonNode donaciones,
                                                Map<String, String> entidadPorDonacion) {
        List<String> ids = new ArrayList<>();
        donaciones.forEach(d -> ids.add(d.asText()));
        if (dir == null || dir.isMissingNode() || dir.isNull()) {
            return new AdminDatos.ParadaRuta(orden, "—", "—", estado, donaciones.size(), null, null, ids);
        }
        String direccion = (dir.path("calle").asText("") + " " + (dir.path("numero").asInt(0) > 0
                ? dir.path("numero").asText() : "")).trim();
        String ciudad = dir.path("ciudad").asText("");
        if (!ciudad.isBlank()) {
            direccion = direccion.isBlank() ? ciudad : direccion + ", " + ciudad;
        }
        String entidad = donaciones.size() == 0 ? "—" : entidadPorDonacion.getOrDefault(donaciones.get(0).asText(), "—");
        return new AdminDatos.ParadaRuta(orden, direccion.isBlank() ? "—" : direccion, entidad, estado, donaciones.size(),
                dir.path("latitud").isNumber() ? dir.path("latitud").asDouble() : null,
                dir.path("longitud").isNumber() ? dir.path("longitud").asDouble() : null, ids);
    }

    /** Forma anterior (una llamada por camión): queda como respaldo hasta que el broker y logística nuevos estén desplegados. */
    private List<AdminDatos.RutaDetalle> rutasCamionPorCamion(LocalDate fecha) {
        // Todas las entregas de logística, por id: de ahí salen estado, dirección y donaciones de cada parada.
        Map<String, JsonNode> entregas = new HashMap<>();
        JsonNode lista = broker.sinAviso().getRequest("/entregas", null, JsonNode.class);
        if (lista != null) {
            lista.forEach(e -> entregas.put(e.path("idEntrega").asText(), e));
        }
        record Armada(Camion camion, List<String> ids) { }
        List<Armada> armadas = new ArrayList<>();
        for (Camion c : camiones()) {
            try {
                JsonNode ruta = broker.sinAviso().getRequest("/rutas",
                        Map.of("patente", c.patente(), "fecha", fecha.toString()), JsonNode.class);
                List<String> ids = new ArrayList<>();
                if (ruta != null) {
                    ruta.path("idEntregas").forEach(id -> ids.add(id.asText()));
                }
                if (!ids.isEmpty()) {
                    armadas.add(new Armada(c, ids));
                }
            } catch (ConexionException e) {
                // El camión no tiene ruta para esa fecha.
            }
        }
        Map<String, String> entidadPorDonacion = entidadesDeDonaciones(armadas.stream()
                .flatMap(a -> a.ids().stream()).map(entregas::get).filter(java.util.Objects::nonNull)
                .flatMap(e -> java.util.stream.StreamSupport.stream(e.path("idsDonaciones").spliterator(), false))
                .map(JsonNode::asText).distinct().toList());
        List<AdminDatos.RutaDetalle> rutas = new ArrayList<>();
        for (Armada a : armadas) {
            List<AdminDatos.ParadaRuta> paradas = new ArrayList<>();
            for (int i = 0; i < a.ids().size(); i++) {
                JsonNode e = entregas.get(a.ids().get(i));
                if (e == null) {
                    paradas.add(new AdminDatos.ParadaRuta(i + 1, "—", "—", null, 0, null, null));
                    continue;
                }
                paradas.add(parada(i + 1, e.path("direccionEntrega"), texto(e, "estadoActual"),
                        e.path("idsDonaciones"), entidadPorDonacion));
            }
            Double latitud = null;
            Double longitud = null;
            try {
                JsonNode u = broker.sinAviso().getRequest("/camiones/" + a.camion().patente() + "/ubicacion", null,
                        JsonNode.class);
                if (u != null && u.path("latitud").isNumber()) {
                    latitud = u.path("latitud").asDouble();
                    longitud = u.path("longitud").asDouble();
                }
            } catch (ConexionException e) {
                // Sin ubicación: la ruta se muestra igual.
            }
            rutas.add(new AdminDatos.RutaDetalle(a.camion().patente(), fecha, paradas, latitud, longitud));
        }
        return rutas;
    }

    /** Razón social de la entidad de cada donación (de a 100 ids; solo se piden el id y la razón social). */
    private Map<String, String> entidadesDeDonaciones(List<String> ids) {
        Map<String, String> entidades = new HashMap<>();
        for (int desde = 0; desde < ids.size(); desde += 100) {
            List<String> lote = ids.subList(desde, Math.min(desde + 100, ids.size()));
            try {
                JsonNode r = donaciones.sinAviso().graphqlRequest(Q_ENTIDADES, Map.of("ids", lote));
                r.path("donaciones").path("contenido").forEach(d -> entidades.put(d.path("id").asText(),
                        d.path("asignacion").path("entidad").path("razonSocial").asText("—")));
            } catch (ConexionException e) {
                // Sin nombres de entidades: las paradas se muestran con su dirección.
            }
        }
        return entidades;
    }

    @Override
    public List<RutaCamion> rutasDelDia() {
        LocalDate hoy = LocalDate.now();
        List<RutaCamion> rutas = new ArrayList<>();
        for (Camion c : camiones()) {
            try {
                JsonNode r = broker.sinAviso().getRequest("/rutas",
                        Map.of("patente", c.patente(), "fecha", hoy.toString()), JsonNode.class);
                if (r != null && r.path("idEntregas").size() > 0) {
                    rutas.add(new RutaCamion(c.patente(), hoy, r.path("idEntregas").size()));
                }
            } catch (ConexionException e) {
                // El camión no tiene ruta para hoy.
            }
        }
        return rutas;
    }

    // ---------------------------------------------------------------- ranking y panel

    @Override
    public List<YearMonth> periodosConRanking() {
        JsonNode lista = incentivos.getRequest("/ranking", null, JsonNode.class);
        java.util.TreeSet<YearMonth> periodos = new java.util.TreeSet<>(java.util.Comparator.reverseOrder());
        if (lista != null) {
            for (JsonNode r : lista) {
                int mes = r.path("mes").asInt(0);
                int anio = r.path("anio").asInt(0);
                if (mes >= 1 && mes <= 12 && anio > 0) {
                    periodos.add(YearMonth.of(anio, mes));
                }
            }
        }
        return new ArrayList<>(periodos);
    }

    @Override
    public List<PosicionRanking> ranking(YearMonth periodo) {
        try {
            JsonNode r = incentivos.sinAviso().getRequest("/ranking",
                    Map.of("mes", String.valueOf(periodo.getMonthValue()), "anio", String.valueOf(periodo.getYear()),
                            "cantidadPosiciones", "10"),
                    JsonNode.class);
            List<PosicionRanking> resultado = new ArrayList<>();
            if (r != null) {
                for (JsonNode p : r.path("posiciones")) {
                    resultado.add(new PosicionRanking(p.path("posicion").asInt(), texto(p, "nombre"), texto(p, "categoria"),
                            p.path("misionesCompletadas").asInt()));
                }
            }
            return resultado;
        } catch (ConexionException e) {
            if (e.getEstado() == 404) {
                return List.of();
            }
            AvisosConexion.agregar(e.getMessage());
            throw e;
        }
    }

    private static List<YearMonth> ultimosMeses() {
        YearMonth actual = YearMonth.now();
        List<YearMonth> meses = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            meses.add(actual.minusMonths(i));
        }
        return meses;
    }

    @Override
    public List<MesCantidad> donacionesPorMes() {
        List<YearMonth> meses = ultimosMeses();
        JsonNode r = incentivos.getRequest("/estadisticas/sistema", Map.of("desde", meses.get(0).atDay(1).toString(),
                "hasta", LocalDate.now().toString(), "agrupacion", "mes"), JsonNode.class);
        Map<String, Integer> porMes = new HashMap<>();
        if (r != null) {
            r.path("evolucion").forEach(p -> porMes.put(p.path("periodo").asText(), p.path("cantidadDonaciones").asInt()));
        }
        return meses.stream().map(m -> new MesCantidad(abreviatura(m), porMes.getOrDefault(m.toString(), 0))).toList();
    }

    /** donaciones: GET /subcategorias (todas, con su categoría). null si donaciones todavía no tiene esa consulta. */
    private JsonNode subcategoriasDeTodas() {
        try {
            return donaciones.sinAviso().getRequest("/subcategorias", null, JsonNode.class);
        } catch (ConexionException e) {
            return null;
        }
    }

    /**
     * donaciones: GET /estadisticas/entregadas?desde&hasta (una llamada para los 6 meses). Si donaciones todavía no
     * tiene esa consulta, se cuenta mes por mes como antes.
     */
    @Override
    public List<MesCantidad> entregadasPorMes() {
        List<YearMonth> meses = ultimosMeses();
        try {
            JsonNode r = donaciones.sinAviso().getRequest("/estadisticas/entregadas", Map.of(
                    "desde", meses.get(0).toString(), "hasta", meses.get(meses.size() - 1).toString()), JsonNode.class);
            if (r != null && r.isArray()) {
                Map<String, Integer> porMes = new HashMap<>();
                r.forEach(m -> porMes.put(m.path("mes").asText(), m.path("cantidad").asInt()));
                return meses.stream().map(m -> new MesCantidad(abreviatura(m), porMes.getOrDefault(m.toString(), 0))).toList();
            }
        } catch (ConexionException e) {
            // Versión anterior de donaciones: se cuenta mes por mes.
        }
        return entregadasMesPorMes(meses);
    }

    private List<MesCantidad> entregadasMesPorMes(List<YearMonth> meses) {
        List<MesCantidad> resultado = new ArrayList<>();
        for (YearMonth m : meses) {
            JsonNode r = donaciones.sinAviso().getRequest("/donaciones-independientes",
                    Map.of("estado", "ENTREGADO", "entregadaDesde", m.atDay(1).toString(), "entregadaHasta",
                            m.atEndOfMonth().toString(), "pagina", "0", "tamanio", "1"),
                    JsonNode.class);
            resultado.add(new MesCantidad(abreviatura(m), r == null ? 0 : r.path("totalElementos").asInt(0)));
        }
        return resultado;
    }

    private static String abreviatura(YearMonth m) {
        String mes = m.getMonth().getDisplayName(java.time.format.TextStyle.SHORT, AdminDatos.ES_AR).replace(".", "");
        return Character.toUpperCase(mes.charAt(0)) + mes.substring(1);
    }

}
