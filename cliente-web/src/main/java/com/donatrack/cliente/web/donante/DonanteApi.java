package com.donatrack.cliente.web.donante;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.donatrack.cliente.conexiones.ConexionBroker;
import com.donatrack.cliente.conexiones.ConexionDonaciones;
import com.donatrack.cliente.conexiones.ConexionIncentivos;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.seguridad.UsuarioActual;
import com.donatrack.cliente.seguridad.UsuarioWeb;
import com.fasterxml.jackson.databind.JsonNode;

/**
 * Lo que ve y hace la persona donante logueada (R5, R7, R9), contra los endpoints que ya existen: donaciones
 * (sus donaciones e historial), incentivos (perfil, misiones, insignias, ranking) y el broker (seguimiento y
 * ubicación del camión). Todas las llamadas van con el token del usuario.
 * <p>
 * Las donaciones se identifican en las pantallas con un código corto (D- y los primeros 8 caracteres del id).
 */
@Component
public class DonanteApi {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ConexionDonaciones donaciones;
    private final ConexionIncentivos incentivos;
    private final ConexionBroker broker;

    public DonanteApi(ConexionDonaciones donaciones, ConexionIncentivos incentivos, ConexionBroker broker) {
        this.donaciones = donaciones;
        this.incentivos = incentivos;
        this.broker = broker;
    }

    /** Id del donante logueado (lo resolvió el login con GET /personas/yo). Es también su id en incentivos. */
    public UUID idDonante() {
        UsuarioWeb usuario = UsuarioActual.obtener();
        if (usuario == null || usuario.getIdPersona() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Tu usuario no está vinculado a un donante.");
        }
        return usuario.getIdPersona();
    }

    /** Si el donante es persona humana (GET /personas/yo). Las insignias son de personas humanas (R7). */
    public boolean esPersonaHumana() {
        JsonNode yo = donaciones.sinAviso().getRequest("/personas/yo", null, JsonNode.class);
        return yo != null && "HUMANA".equals(texto(yo, "tipoPersona"));
    }

    // ---------------------------------------------------------------- donaciones (R5)

    private static final String CAMPOS_DONACION = "id descripcion categoria subcategoria estado fecha cantidadTotal"
            + " bienes { cantidad unidad } asignacion { entidad { razonSocial } }";
    private static final String CAMPOS_HISTORIAL = "historial { estado fecha patenteCamion justificacion }";

    private static String listado(String operacion, String campos) {
        return "query " + operacion + "($filtro: FiltroDonaciones, $pagina: Int, $tamanio: Int) {"
                + " donaciones(filtro: $filtro, pagina: $pagina, tamanio: $tamanio) { totalPaginas contenido { "
                + campos + " } } }";
    }

    /** Sus donaciones. Filtrar por su idDonante es lo que le deja ver las suyas en cualquier estado. */
    private static final String Q_DONACIONES = listado("DonanteDonaciones", CAMPOS_DONACION);
    /** Con el historial: donaciones lo busca en una sola consulta para toda la página. */
    private static final String Q_CON_HISTORIAL = listado("DonanteDonacionesConHistorial",
            CAMPOS_DONACION + " " + CAMPOS_HISTORIAL);
    private static final String Q_HISTORIALES = listado("DonanteHistoriales", "id " + CAMPOS_HISTORIAL);

    /** Donaciones del donante, más nuevas primero. estado: código de pantalla (deposito, asignada...) o null. */
    public List<Donacion> donaciones(String estado, String categoria, String subcategoria) {
        Map<String, Object> filtro = new LinkedHashMap<>();
        Estado filtroEstado = Estado.porCodigo(estado);
        if (filtroEstado != null) {
            filtro.put("estado", filtroEstado.name());
        }
        if (categoria != null) {
            filtro.put("categoria", categoria);
        }
        if (subcategoria != null) {
            filtro.put("subcategoria", subcategoria);
        }
        List<Donacion> resultado = new ArrayList<>();
        for (JsonNode d : suyas(Q_DONACIONES, filtro)) {
            resultado.add(donacion(d, List.of()));
        }
        resultado.sort(Comparator.comparing(Donacion::fechaOrden, Comparator.nullsLast(Comparator.reverseOrder())));
        return resultado;
    }

    /** Donación con su historial de estados (para el detalle), en un solo pedido. */
    public Donacion donacion(String codigo) {
        for (JsonNode d : suyas(Q_CON_HISTORIAL, new LinkedHashMap<>())) {
            if (("D-" + corto(d.path("id").asText())).equalsIgnoreCase(codigo)) {
                return donacion(d, historial(d.path("historial")));
            }
        }
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Donación no encontrada");
    }

    /** Todas las donaciones del donante que cumplen el filtro, de a 100 por pedido. */
    private List<JsonNode> suyas(String query, Map<String, Object> filtro) {
        filtro.put("idDonante", idDonante().toString());
        List<JsonNode> todas = new ArrayList<>();
        int pagina = 0;
        int total;
        do {
            Map<String, Object> variables = Map.of("filtro", filtro, "pagina", pagina, "tamanio", 100);
            JsonNode r = donaciones.graphqlRequest(query, variables).path("donaciones");
            r.path("contenido").forEach(todas::add);
            total = r.path("totalPaginas").asInt(0);
            pagina++;
        } while (pagina < total);
        return todas;
    }

    /** Historial de varias donaciones del donante (un pedido cada 100), por id. Si falla, vacío (es informativo). */
    private Map<String, List<EventoHistorial>> historiales(List<String> ids) {
        Map<String, List<EventoHistorial>> porId = new java.util.HashMap<>();
        if (ids.isEmpty()) {
            return porId;
        }
        String idDonante = idDonante().toString();
        for (int desde = 0; desde < ids.size(); desde += 100) {
            List<String> lote = ids.subList(desde, Math.min(desde + 100, ids.size()));
            try {
                Map<String, Object> filtro = Map.of("idDonante", idDonante, "ids", lote);
                JsonNode r = donaciones.sinAviso().graphqlRequest(Q_HISTORIALES,
                        Map.of("filtro", filtro, "pagina", 0, "tamanio", 100));
                r.path("donaciones").path("contenido").forEach(d -> porId.put(d.path("id").asText(),
                        historial(d.path("historial"))));
            } catch (ConexionException e) {
                // Sin la última actualización: el seguimiento se muestra igual.
            }
        }
        return porId;
    }

    private static List<EventoHistorial> historial(JsonNode lista) {
        List<EventoHistorial> eventos = new ArrayList<>();
        for (JsonNode t : lista) {
            Estado estado = Estado.de(t.path("estado").asText());
            String detalle = texto(t, "justificacion");
            if (detalle == null && texto(t, "patenteCamion") != null) {
                detalle = "Camión " + texto(t, "patenteCamion");
            }
            // El servicio lo devuelve ordenado por fecha de cambio.
            eventos.add(new EventoHistorial(fechaHora(texto(t, "fecha")), estado.etiqueta,
                    detalle == null ? estado.descripcion : detalle, estado.tono));
        }
        return eventos;
    }

    private static Donacion donacion(JsonNode d, List<EventoHistorial> historial) {
        String id = d.path("id").asText();
        Estado estado = Estado.de(d.path("estado").asText());
        JsonNode bien = d.path("bienes").path(0);
        LocalDate fecha = fechaIso(d, "fecha");
        float cantidad = d.path("cantidadTotal").isNumber() ? d.path("cantidadTotal").floatValue()
                : bien.path("cantidad").floatValue();
        String entidad = texto(d.path("asignacion").path("entidad"), "razonSocial");
        return new Donacion(id, "D-" + corto(id), texto(d, "descripcion"), texto(d, "categoria"),
                texto(d, "subcategoria"), fecha == null ? "" : fecha.format(FECHA), estado.codigo, estado.etiqueta,
                estado.tono, entidad == null ? "Sin asignar" : entidad,
                cantidad == Math.rint(cantidad) ? String.valueOf((int) cantidad) : String.valueOf(cantidad),
                etiquetaUnidad(texto(bien, "unidad")), historial, fecha);
    }

    // ---------------------------------------------------------------- seguimiento (R9)

    /**
     * Ruta completa de los camiones que llevan estas donaciones (mismo mapa que el admin), la del día de cada una: con
     * el camión las que van en camino y sin él las que todavía no salieron.
     */
    public List<java.util.Map<String, Object>> mapaRutas(List<Seguimiento> seguimientos) {
        return com.donatrack.cliente.web.MapaRutasCamiones.deRutas(broker, seguimientos.stream()
                .map(s -> new com.donatrack.cliente.web.MapaRutasCamiones.RutaBuscada(s.patente(), s.diaRuta(), s.codigo()))
                .toList());
    }

    /**
     * Camión de cada donación en traslado o lista para entrega (broker → logística) y, si ya salió, su ubicación; si
     * no, el día de su ruta. La "última actualización" es el último cambio de estado de la donación (logística no
     * informa otra).
     */
    public List<Seguimiento> seguimientos(List<Donacion> donaciones) {
        // El historial de las que no lo traen, todas en un solo pedido (antes, uno por donación).
        Map<String, List<EventoHistorial>> historiales = historiales(donaciones.stream()
                .filter(d -> d.historial() == null || d.historial().isEmpty()).map(Donacion::id).toList());
        // Tanda 1, en paralelo: la entrega de cada donación (camión y día de la ruta).
        record Datos(String patente, LocalDate dia, String ultima) { }
        List<Datos> datos = com.donatrack.cliente.conexiones.EnParalelo.mapear(donaciones, d -> {
            List<EventoHistorial> historial = d.historial() == null || d.historial().isEmpty()
                    ? historiales.getOrDefault(d.id(), List.of()) : d.historial();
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
            Donacion d = donaciones.get(i);
            String patente = datos.get(i).patente();
            boolean salio = "transito".equals(d.estado());
            Double[] c = !salio || patente == null ? new Double[] {null, null} : ubicacion.get(patente);
            resultado.add(new Seguimiento(d.codigo(), d.nombre(), d.entidad(), patente, c[0], c[1],
                    datos.get(i).ultima(), salio, datos.get(i).dia()));
        }
        return resultado;
    }

    /**
     * Lo que el detalle muestra además del listado (GET /donaciones-independientes/{id}): los bienes con su foto, el
     * vencimiento, la fecha de asignación, la foto de recepción y el motivo si la entidad no la recibió. null si
     * donaciones no responde.
     */
    public Extras extras(Donacion donacion) {
        try {
            JsonNode n = donaciones.sinAviso().getRequest("/donaciones-independientes/" + donacion.id(), null, JsonNode.class);
            if (n == null) {
                return null;
            }
            LocalDate vence = fechaIso(n, "fechaVencimiento");
            LocalDate asignada = fechaIso(n, "fechaAsignacion");
            return new Extras(com.donatrack.cliente.web.BienDonado.de(n), vence == null ? null : vence.format(FECHA),
                    asignada == null ? null : asignada.format(FECHA), texto(n, "fotoRecepcion"), texto(n, "motivoEntregaFallida"));
        } catch (ConexionException e) {
            return null;
        }
    }

    /**
     * Camión, entrega prevista, dirección y cómo va el recorrido, según logística; null si la donación todavía no
     * tiene entrega.
     */
    public com.donatrack.cliente.web.DatosEntrega datosEntrega(Donacion donacion) {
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


    // ---------------------------------------------------------------- incentivos (R7)

    /**
     * Perfil de incentivos del donante. Si todavía no tiene (por ejemplo, incentivos no respondió cuando se creó su
     * cuenta), devuelve {@link Incentivos#SIN_PERFIL} en lugar de cortar la pantalla con un error.
     */
    public Incentivos incentivos() {
        UUID id = idDonante();
        JsonNode perfil;
        try {
            perfil = incentivos.sinAviso().getRequest("/perfiles-incentivos/" + id, null, JsonNode.class);
        } catch (ConexionException e) {
            if (e.getEstado() == 404) {
                return Incentivos.SIN_PERFIL;
            }
            throw e;
        }
        List<Insignia> obtenidas = new ArrayList<>();
        if (perfil != null) {
            for (JsonNode m : perfil.path("misionesCompletadas")) {
                obtenidas.add(new Insignia(texto(m, "insignia"), texto(m, "descripcion"), "check-circle", "success"));
            }
        }
        Mision actual = null;
        try {
            JsonNode m = incentivos.sinAviso().getRequest("/perfiles-incentivos/" + id + "/mision-actual", null, JsonNode.class);
            if (m != null && texto(m, "descripcionMision") != null) {
                actual = new Mision(texto(m, "descripcionMision"), texto(m, "descripcionMision"),
                        m.path("progresoActual").asInt(), m.path("objetivo").asInt(), texto(m, "descripcionInsignia"));
            }
        } catch (ConexionException e) {
            // Sin misión actual (por ejemplo, completó todas).
        }
        List<Mision> disponibles = new ArrayList<>();
        List<Insignia> bloqueadas = new ArrayList<>();
        JsonNode lista = incentivos.sinAviso().getRequest("/perfiles-incentivos/" + id + "/misiones-disponibles", null,
                JsonNode.class);
        if (lista != null) {
            for (JsonNode m : lista) {
                disponibles.add(new Mision(texto(m, "descripcion"), texto(m, "descripcion"), 0, m.path("objetivo").asInt(),
                        texto(m, "insignia")));
                bloqueadas.add(new Insignia(texto(m, "insignia"), texto(m, "descripcion"), "lock", "neutral"));
            }
        }
        return new Incentivos(perfil == null ? "—" : texto(perfil, "categoria"),
                perfil != null && perfil.path("insigniasVisibles").asBoolean(true), actual, obtenidas, bloqueadas,
                disponibles);
    }

    public void cambiarVisibilidadInsignias(boolean visibles) {
        incentivos.patchRequest("/perfiles-incentivos/" + idDonante() + "/visibilidad-insignias", null,
                Map.of("visible", visibles), JsonNode.class);
    }

    /** Ranking del último mes cerrado (incentivos lo guarda al cerrar el mes): top 3 y el puesto propio. */
    // ---------------------------------------------------------------- impacto y perfil (estadísticas de incentivos)

    /**
     * Totales del donante: donaciones, bienes donados, organizaciones ayudadas y posición en el ranking
     * (incentivos: GET /perfiles-incentivos/{id}/estadisticas). Sin perfil de incentivos, todo en cero.
     */
    public Analitica analitica() {
        try {
            JsonNode a = incentivos.sinAviso().getRequest("/perfiles-incentivos/" + idDonante() + "/estadisticas", null,
                    JsonNode.class);
            if (a == null) {
                return Analitica.VACIA;
            }
            return new Analitica(a.path("totalDonaciones").asInt(), a.path("totalBienesDonados").asInt(),
                    a.path("organizacionesAyudadas").asInt(),
                    a.path("posicionRanking").isNumber() ? a.path("posicionRanking").asInt() : null);
        } catch (ConexionException e) {
            if (e.getEstado() == 404) {
                return Analitica.VACIA;
            }
            throw e;
        }
    }

    /**
     * Donaciones, bienes y organizaciones por período (agrupacion: mes o semana) entre dos fechas, en una sola llamada
     * (incentivos: GET /perfiles-incentivos/{id}/estadisticas/evolucion). Sin perfil de incentivos, lista vacía.
     */
    public List<PeriodoImpacto> evolucion(LocalDate desde, LocalDate hasta, String agrupacion) {
        try {
            JsonNode lista = incentivos.sinAviso().getRequest("/perfiles-incentivos/" + idDonante() + "/estadisticas/evolucion",
                    Map.of("desde", desde.toString(), "hasta", hasta.toString(), "agrupacion", agrupacion), JsonNode.class);
            List<PeriodoImpacto> periodos = new ArrayList<>();
            if (lista != null) {
                for (JsonNode p : lista) {
                    periodos.add(new PeriodoImpacto(texto(p, "periodo"), p.path("cantidadDonaciones").asInt(),
                            p.path("cantidadBienesDonados").asInt(), p.path("organizacionesAyudadas").asInt()));
                }
            }
            return periodos;
        } catch (ConexionException e) {
            if (e.getEstado() == 404) {
                return List.of();
            }
            throw e;
        }
    }

    public Ranking ranking() {
        YearMonth mes = YearMonth.now().minusMonths(1);
        UUID id = idDonante();
        List<Posicion> top = new ArrayList<>();
        Integer propio = null;
        try {
            JsonNode r = incentivos.sinAviso().getRequest("/ranking", Map.of("mes", String.valueOf(mes.getMonthValue()),
                    "anio", String.valueOf(mes.getYear()), "cantidadPosiciones", "1000"), JsonNode.class);
            if (r != null) {
                for (JsonNode p : r.path("posiciones")) {
                    boolean esPropio = id.toString().equals(p.path("idPersona").asText());
                    if (esPropio) {
                        propio = p.path("posicion").asInt();
                    }
                    if (top.size() < 3) {
                        top.add(new Posicion(p.path("posicion").asInt(), texto(p, "nombre"),
                                p.path("misionesCompletadas").asInt(), esPropio));
                    }
                }
            }
        } catch (ConexionException e) {
            // 404: todavía no hay ranking guardado para ese mes.
        }
        return new Ranking(mes.getMonthValue() + "/" + mes.getYear(), propio, top);
    }

    // ---------------------------------------------------------------- utilidades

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

    private static String etiquetaUnidad(String unidad) {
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

    /** Estados de una donación como los muestran las pantallas del donante. */
    enum Estado {
        EN_DEPOSITO("deposito", "En depósito", "warning", "La donación está en el depósito esperando una entidad."),
        ASIGNADO("asignada", "Asignada", "info", "Se asignó a una entidad beneficiaria."),
        LISTO_PARA_ENTREGAR("lista", "Lista para entrega", "info", "Preparada y con camión asignado."),
        EN_TRASLADO("transito", "En tránsito", "orange", "Inició el recorrido hacia la entidad."),
        ENTREGADO("entregada", "Entregada", "success", "La entidad confirmó la recepción."),
        ENTREGA_FALLIDA("fallida", "Entrega fallida", "danger", "La entrega no se concretó."),
        VENCIDO("vencida", "Vencida", "danger", "La donación superó su fecha de vencimiento.");

        final String codigo;
        final String etiqueta;
        final String tono;
        final String descripcion;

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

        static Estado porCodigo(String codigo) {
            for (Estado e : values()) {
                if (e.codigo.equals(codigo)) {
                    return e;
                }
            }
            return null;
        }
    }

    // ---------------------------------------------------------------- datos de las pantallas

    /** Fechas dd/MM/yyyy o null; fotoRecepcion: nombre del archivo (GET /fotos/recepcion/{nombre}) o null. */
    public record Extras(List<com.donatrack.cliente.web.BienDonado> bienes, String vencimiento, String asignada,
            String fotoRecepcion, String motivo) {
    }

    public record Donacion(String id, String codigo, String nombre, String categoria, String subcategoria, String fecha,
            String estado, String estadoEtiqueta, String tono, String entidad, String cantidad, String unidad,
            List<EventoHistorial> historial, LocalDate fechaOrden) {
    }

    public record EventoHistorial(String fecha, String titulo, String detalle, String tono) {
    }

    /**
     * enCamino: el camión ya salió (tiene ubicación). diaRuta: el día de la ruta en la que está (null si logística no
     * lo informa: el mapa usa la de hoy).
     */
    public record Seguimiento(String codigo, String donacion, String entidad, String patente, Double latitud,
            Double longitud, String ultimaActualizacion, boolean enCamino, LocalDate diaRuta) {

        public Seguimiento(String codigo, String donacion, String entidad, String patente, Double latitud,
                Double longitud, String ultimaActualizacion) {
            this(codigo, donacion, entidad, patente, latitud, longitud, ultimaActualizacion, true, null);
        }

        /** dd/MM/yyyy, o null. */
        public String fechaRuta() {
            return diaRuta == null ? null : diaRuta.format(FECHA);
        }
    }

    public record Mision(String titulo, String descripcion, int progreso, int objetivo, String insignia) {
    }

    public record Insignia(String nombre, String descripcion, String icono, String tono) {
    }

    /** categoria null: el donante todavía no tiene perfil de incentivos (ver {@link #SIN_PERFIL}). */
    public record Incentivos(String categoria, boolean insigniasVisibles, Mision misionActual,
            List<Insignia> obtenidas, List<Insignia> bloqueadas, List<Mision> disponibles) {

        public static final Incentivos SIN_PERFIL = new Incentivos(null, false, null, List.of(), List.of(), List.of());

        public boolean tienePerfil() {
            return categoria != null;
        }
    }

    public record Posicion(int puesto, String donante, int misiones, boolean propio) {
    }

    /** posicion: puesto en el ranking, o null si no figura. */
    public record Analitica(int donaciones, int bienes, int organizaciones, Integer posicion) {
        public static final Analitica VACIA = new Analitica(0, 0, 0, null);
    }

    /** periodo: "2026-11" (mes) o "2026-11-02 al 2026-11-08" (semana), tal como lo arma incentivos. */
    public record PeriodoImpacto(String periodo, int donaciones, int bienes, int organizaciones) {
    }

    /** puesto: posición propia en el ranking del período, o null si no figura (o no hay ranking guardado). */
    public record Ranking(String periodo, Integer puesto, List<Posicion> top3) {
    }
}
