package com.donatrack.cliente.publico.api.mock;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.donatrack.cliente.publico.api.DonacionesPublicasApi;
import com.donatrack.cliente.publico.api.dto.DonacionEntregada;
import com.donatrack.cliente.publico.api.dto.EstadisticasSistema;
import com.donatrack.cliente.publico.api.dto.FotoEntrega;
import com.donatrack.cliente.publico.api.dto.PuntoMapa;

/** Mock de DonacionesPublicasApi. Es el valor por defecto; con app.publico.donaciones=rest lo reemplaza la versión REST. */
@Component
@ConditionalOnProperty(name = "app.publico.donaciones", havingValue = "mock", matchIfMissing = true)
public class DonacionesPublicasApiMock implements DonacionesPublicasApi {

    private static final String RUTA_FOTOS = "/img/publico/";

    @Override
    public EstadisticasSistema estadisticas() {
        return new EstadisticasSistema(new EstadisticasSistema.Totales(2847, 15400, 156, 1230));
    }

    @Override
    public List<DonacionEntregada> entregadasDesde(LocalDate desde) {
        return DatosDemo.donacionesEntregadas().stream()
                .filter(d -> desde == null || !d.fechaEntrega().isBefore(desde))
                .sorted(Comparator.comparing(DonacionEntregada::fechaEntrega).reversed())
                .toList();
    }

    @Override
    public List<FotoEntrega> fotosEntregas(int limite) {
        return DatosDemo.donacionesEntregadas().stream()
                .filter(d -> d.fotoRecepcion() != null)
                .sorted(Comparator.comparing(DonacionEntregada::fechaEntrega).reversed())
                .limit(Math.max(limite, 0))
                .map(d -> new FotoEntrega(RUTA_FOTOS + d.fotoRecepcion(),
                        textoAlternativo(d), d.descripcionDonacion(), d.cantidadTotal(), d.unidad(),
                        d.razonSocialEntidad(), d.fechaEntrega()))
                .toList();
    }

    @Override
    public List<PuntoMapa> puntosMapa() {
        Map<UUID, LocalDate> ultimaEntrega = DatosDemo.donacionesEntregadas().stream()
                .collect(Collectors.toMap(DonacionEntregada::idEntidad, DonacionEntregada::fechaEntrega,
                        (a, b) -> a.isAfter(b) ? a : b));
        return DatosDemo.ENTIDADES.stream()
                .filter(e -> e.donacionesRecibidas() > 0 && DatosDemo.COORDENADAS.containsKey(e.id()))
                .map(e -> {
                    double[] coord = DatosDemo.COORDENADAS.get(e.id());
                    LocalDate ultima = ultimaEntrega.get(e.id());
                    return new PuntoMapa(e.id(), e.razonSocial(), e.tipoJuridico(), e.rubro(), e.direccion().ciudad(),
                            coord[0], coord[1], e.donacionesRecibidas(), Objects.toString(ultima, null));
                })
                .toList();
    }

    private static String textoAlternativo(DonacionEntregada d) {
        String cantidad = d.cantidadTotal() % 1 == 0
                ? String.valueOf(d.cantidadTotal().intValue())
                : String.valueOf(d.cantidadTotal());
        String unidad = switch (Objects.toString(d.unidad(), "UNIDAD")) {
            case "KILOGRAMO" -> " kg de ";
            case "LITRO" -> " litros de ";
            default -> " ";
        };
        Function<String, String> minuscula = s -> s.isEmpty() ? s : Character.toLowerCase(s.charAt(0)) + s.substring(1);
        return "Entrega de " + cantidad + unidad + minuscula.apply(d.descripcionDonacion()) + " a " + d.razonSocialEntidad();
    }

}
