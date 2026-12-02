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

    /** Donaciones del donante, más nuevas primero. estado: código de pantalla (deposito, asignada...) o null. */
    public List<Donacion> donaciones(String estado, String categoria, String subcategoria) {
        Map<String, String> filtros = new LinkedHashMap<>();
        Estado filtroEstado = Estado.porCodigo(estado);
        if (filtroEstado != null) {
            filtros.put("estado", filtroEstado.name());
        }
        if (categoria != null) {
            filtros.put("categoria", categoria);
        }
        if (subcategoria != null) {
            filtros.put("subcategoria", subcategoria);
        }
        JsonNode lista = donaciones.getRequest("/donantes/" + idDonante() + "/donaciones-independientes", filtros,
                JsonNode.class);
        List<Donacion> resultado = new ArrayList<>();
        if (lista != null) {
            lista.forEach(d -> resultado.add(donacion(d, List.of())));
        }
        resultado.sort(Comparator.comparing(Donacion::fechaOrden, Comparator.nullsLast(Comparator.reverseOrder())));
        return resultado;
    }

    /** Donación con su historial de estados (para el detalle). */
    public Donacion donacion(String codigo) {
        JsonNode encontrada = null;
        JsonNode lista = donaciones.getRequest("/donantes/" + idDonante() + "/donaciones-independientes", null,
                JsonNode.class);
        if (lista != null) {
            for (JsonNode d : lista) {
                if (("D-" + corto(d.path("idDonacion").asText())).equalsIgnoreCase(codigo)) {
                    encontrada = d;
                }
            }
        }
        if (encontrada == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Donación no encontrada");
        }
        return donacion(encontrada, historial(encontrada.path("idDonacion").asText()));
    }

    private List<EventoHistorial> historial(String idDonacion) {
        JsonNode lista = donaciones.sinAviso().getRequest("/donaciones-independientes/" + idDonacion + "/historial",
                null, JsonNode.class);
        List<EventoHistorial> eventos = new ArrayList<>();
        if (lista == null) {
            return eventos;
        }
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
        String id = d.path("idDonacion").asText();
        Estado estado = Estado.de(d.path("estado").asText());
        JsonNode bien = d.path("bienes").path(0);
        LocalDate fecha = fechaIso(d, "fecha");
        float cantidad = d.path("cantidadTotal").isNumber() ? d.path("cantidadTotal").floatValue()
                : bien.path("cantidad").floatValue();
        String entidad = texto(d, "razonSocialEntidad");
        return new Donacion(id, "D-" + corto(id), texto(d, "descripcionDonacion"), texto(d, "categoria"),
                texto(d, "subcategoria"), fecha == null ? "" : fecha.format(FECHA), estado.codigo, estado.etiqueta,
                estado.tono, entidad == null ? "Sin asignar" : entidad,
                cantidad == Math.rint(cantidad) ? String.valueOf((int) cantidad) : String.valueOf(cantidad),
                etiquetaUnidad(texto(bien, "unidad")), historial, fecha);
    }

    // ---------------------------------------------------------------- seguimiento (R9)

    /**
     * Camión de cada donación en traslado (broker → logística) y su ubicación. La "última actualización" es el
     * último cambio de estado de la donación (logística no informa otra).
     */
    public List<Seguimiento> seguimientos(List<Donacion> enTraslado) {
        // Tanda 1, en paralelo: el camión y la última actualización de cada donación.
        record Datos(String patente, String ultima) { }
        List<Datos> datos = com.donatrack.cliente.conexiones.EnParalelo.mapear(enTraslado, d -> {
            List<EventoHistorial> historial = historial(d.id());
            return new Datos(patenteDe(d.id()), historial.isEmpty() ? "—" : historial.get(historial.size() - 1).fecha());
        });
        // Tanda 2, en paralelo: la ubicación de cada camión, una sola vez aunque lleve varias donaciones.
        Map<String, Double[]> ubicacion = ubicaciones(datos.stream().map(Datos::patente).toList());
        List<Seguimiento> resultado = new ArrayList<>();
        for (int i = 0; i < enTraslado.size(); i++) {
            Donacion d = enTraslado.get(i);
            String patente = datos.get(i).patente();
            Double[] c = patente == null ? new Double[] {null, null} : ubicacion.get(patente);
            resultado.add(new Seguimiento(d.codigo(), d.nombre(), d.entidad(), patente, c[0], c[1], datos.get(i).ultima()));
        }
        return resultado;
    }

    /** Patente del camión que lleva la donación (broker); null si todavía no está en una entrega. */
    private String patenteDe(String idDonacion) {
        try {
            JsonNode s = broker.sinAviso().getRequest("/entregas/donaciones/" + idDonacion + "/seguimiento", null,
                    JsonNode.class);
            return s == null ? null : texto(s, "patenteCamion");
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

    public record Donacion(String id, String codigo, String nombre, String categoria, String subcategoria, String fecha,
            String estado, String estadoEtiqueta, String tono, String entidad, String cantidad, String unidad,
            List<EventoHistorial> historial, LocalDate fechaOrden) {
    }

    public record EventoHistorial(String fecha, String titulo, String detalle, String tono) {
    }

    public record Seguimiento(String codigo, String donacion, String entidad, String patente, Double latitud,
            Double longitud, String ultimaActualizacion) {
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
