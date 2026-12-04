package com.donatrack.cliente.publico.api.rest;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.donatrack.cliente.conexiones.ConexionDonaciones;
import com.donatrack.cliente.conexiones.ConexionIncentivos;
import com.donatrack.cliente.publico.api.DonacionesPublicasApi;
import com.donatrack.cliente.publico.api.dto.DonacionEntregada;
import com.donatrack.cliente.publico.api.dto.Entidad;
import com.donatrack.cliente.publico.api.dto.EstadisticasSistema;
import com.donatrack.cliente.publico.api.dto.FotoEntrega;
import com.donatrack.cliente.publico.api.dto.PuntoMapa;
import com.fasterxml.jackson.databind.JsonNode;

/**
 * DonacionesPublicasApi contra los servicios reales: estadísticas en incentivos,
 * entregadas y fotos en donaciones. Las fallas salen como ConexionException (ya dejaron su aviso); decide el controller.
 * <p>
 * Pendiente de backend: DonacionResponse no trae fechaEntrega, así que {@code fechaEntrega} es la fecha de asignación
 * (aproximación); no hay endpoint de fotos, por eso salen de las entregadas; y las entidades no tienen coordenadas,
 * por eso el mapa las ubica por ciudad con {@link CoordenadasCiudades} (parche hasta el refactor).
 */
@Component
public class DonacionesPublicasApiRest implements DonacionesPublicasApi {

    static final int TAMANIO_PAGINA = 100;

    private final ConexionDonaciones donaciones;
    private final ConexionIncentivos incentivos;
    private final String urlPublica;
    private final LocalDate estadisticasDesde;
    private final Clock reloj;

    @Autowired
    public DonacionesPublicasApiRest(ConexionDonaciones donaciones, ConexionIncentivos incentivos,
            @Value("${app.donaciones.public-url}") String urlPublica,
            @Value("${app.publico.estadisticas-desde:2020-01-01}") String estadisticasDesde) {
        this(donaciones, incentivos, urlPublica, LocalDate.parse(estadisticasDesde), Clock.systemDefaultZone());
    }

    DonacionesPublicasApiRest(ConexionDonaciones donaciones, ConexionIncentivos incentivos, String urlPublica,
            LocalDate estadisticasDesde, Clock reloj) {
        this.donaciones = donaciones;
        this.incentivos = incentivos;
        this.urlPublica = urlPublica.endsWith("/") ? urlPublica.substring(0, urlPublica.length() - 1) : urlPublica;
        this.estadisticasDesde = estadisticasDesde;
        this.reloj = reloj;
    }

    @Override
    public EstadisticasSistema estadisticas() {
        Map<String, String> consulta = new LinkedHashMap<>();
        consulta.put("desde", estadisticasDesde.toString());
        consulta.put("hasta", LocalDate.now(reloj).toString());
        return incentivos.getRequest("/estadisticas/sistema", consulta, EstadisticasSistema.class);
    }

    @Override
    public List<DonacionEntregada> entregadasDesde(LocalDate desde) {
        return entregadasDesde(desde, TAMANIO_PAGINA);
    }

    /** Una sola página del tamaño pedido (máximo 100): para mostrar pocas no se descargan 100. */
    @Override
    public List<DonacionEntregada> entregadasDesde(LocalDate desde, int cantidad) {
        if (cantidad <= 0) {
            return List.of();
        }
        Map<String, Object> filtro = new LinkedHashMap<>();
        filtro.put("estado", "ENTREGADO");
        if (desde != null) {
            filtro.put("entregadaDesde", desde.toString());
        }
        JsonNode r = donaciones.graphqlRequest(Q_ENTREGADAS,
                Map.of("filtro", filtro, "tamanio", Math.min(cantidad, TAMANIO_PAGINA)));
        List<DonacionEntregada> entregadas = new ArrayList<>();
        r.path("donaciones").path("contenido").forEach(d -> entregadas.add(entregada(d)));
        return entregadas.stream()
                .sorted(Comparator.comparing(DonacionEntregada::fechaEntrega,
                        Comparator.nullsLast(Comparator.<LocalDate>reverseOrder())))
                .toList();
    }

    @Override
    public List<FotoEntrega> fotosEntregas(int limite) {
        // Se piden el doble de las que se muestran, por si algunas no tienen foto (no hay filtro "con foto" en
        // donaciones). Si faltan fotos, se muestran menos.
        return entregadasDesde(null, Math.max(limite, 0) * 2).stream()
                .filter(d -> d.fotoRecepcion() != null && !d.fotoRecepcion().isBlank())
                .limit(Math.max(limite, 0))
                .map(d -> new FotoEntrega(urlPublica + "/fotos/recepcion/" + d.fotoRecepcion(),
                        "Entrega de " + d.descripcionDonacion() + " a " + d.razonSocialEntidad(),
                        d.descripcionDonacion(), d.cantidadTotal(), d.unidad(), d.razonSocialEntidad(),
                        d.fechaEntrega()))
                .toList();
    }

    /**
     * Entidades con al menos una donación entregada, ubicadas por ciudad (ver {@link CoordenadasCiudades}). La última
     * entrega viene con cada entidad (donaciones la calcula), así que no se descargan donaciones.
     * Las entidades de una ciudad sin coordenadas conocidas no se muestran.
     */
    @Override
    public List<PuntoMapa> puntosMapa() {
        Map<String, Integer> porCiudad = new HashMap<>();
        List<PuntoMapa> puntos = new ArrayList<>();
        for (Entidad e : new EntidadesPublicasApiRest(donaciones).listar(null)) {
            if (e.donacionesRecibidas() <= 0 || e.direccion() == null) {
                continue;
            }
            var centro = CoordenadasCiudades.de(e.direccion().ciudad());
            if (centro.isEmpty()) {
                continue;
            }
            int k = porCiudad.merge(CoordenadasCiudades.normalizar(e.direccion().ciudad()), 1, Integer::sum) - 1;
            var c = CoordenadasCiudades.desplazada(centro.get(), k);
            LocalDate ultima = e.fechaUltimaEntrega();
            puntos.add(new PuntoMapa(e.id(), e.razonSocial(), e.tipoJuridico(), e.rubro(), e.direccion().ciudad(),
                    c.latitud(), c.longitud(), e.donacionesRecibidas(), ultima == null ? null : ultima.toString()));
        }
        return puntos;
    }

    /** Solo lo que muestra la landing (sin donante: tampoco lo vería, es una consulta pública). */
    private static final String Q_ENTREGADAS = "query PublicoEntregadas($filtro: FiltroDonaciones, $tamanio: Int) {"
            + " donaciones(filtro: $filtro, tamanio: $tamanio) { contenido { id descripcion categoria subcategoria"
            + " cantidadTotal fotoRecepcion bienes { unidad } asignacion { fecha entidad { id razonSocial } } } } }";

    private static DonacionEntregada entregada(JsonNode d) {
        JsonNode asignacion = d.path("asignacion");
        JsonNode entidad = asignacion.path("entidad");
        String unidad = texto(d.path("bienes").path(0), "unidad");
        String fechaAsignacion = texto(asignacion, "fecha");
        String idEntidad = texto(entidad, "id");
        return new DonacionEntregada(UUID.fromString(d.path("id").asText()), texto(d, "descripcion"),
                texto(d, "categoria"), texto(d, "subcategoria"),
                d.path("cantidadTotal").isNumber() ? d.path("cantidadTotal").floatValue() : null, unidad,
                fechaAsignacion == null ? null : LocalDate.parse(fechaAsignacion),
                idEntidad == null ? null : UUID.fromString(idEntidad), texto(entidad, "razonSocial"),
                texto(d, "fotoRecepcion"));
    }

    private static String texto(JsonNode n, String campo) {
        JsonNode v = n.path(campo);
        return v.isNull() || v.isMissingNode() ? null : v.asText();
    }

}
