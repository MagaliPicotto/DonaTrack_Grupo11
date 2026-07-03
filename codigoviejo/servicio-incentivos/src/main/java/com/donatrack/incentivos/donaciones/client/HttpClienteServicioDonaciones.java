package com.donatrack.incentivos.donaciones.client;

import com.donatrack.incentivos.donaciones.client.dto.ContactoDonanteItem;
import com.donatrack.incentivos.donaciones.client.dto.DonacionHistorialItem;
import com.donatrack.incentivos.donaciones.dominio.ContactoDonante;
import com.donatrack.incentivos.donaciones.dominio.DonacionResumen;
import com.donatrack.incentivos.donaciones.dominio.EstadoDonacion;
import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.config.ServicioDonacionesProperties;
import java.time.LocalDate;
import java.util.List;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class HttpClienteServicioDonaciones implements ClienteServicioDonaciones {

    private static final ParameterizedTypeReference<List<DonacionHistorialItem>> HISTORIAL_RESPONSE =
        new ParameterizedTypeReference<>() {
        };

    private final RestClient restClient;

    public HttpClienteServicioDonaciones(RestClient.Builder restClientBuilder, ServicioDonacionesProperties properties) {
        this.restClient = restClientBuilder.baseUrl(properties.getUrl()).build();
    }

    @Override
    public HistorialDonaciones obtenerDonacionesDonante(Long idDonante, LocalDate desde, LocalDate hasta) {
        List<DonacionHistorialItem> historial = restClient.get()
            .uri(uriBuilder -> {
                var builder = uriBuilder.path("/api/donaciones/donantes/{idDonante}/historial");

                if (desde != null) {
                    builder.queryParam("desde", desde);
                }
                if (hasta != null) {
                    builder.queryParam("hasta", hasta);
                }

                return builder.build(idDonante);
            })
            .retrieve()
            .body(HISTORIAL_RESPONSE);

        List<DonacionResumen> donaciones = historial == null
            ? List.of()
            : historial.stream()
                .map(this::mapearDonacion)
                .toList();

        return new HistorialDonaciones(donaciones);
    }

    @Override
    public ContactoDonante obtenerContactoPredeterminado(Long idDonante) {
        ContactoDonanteItem contacto = restClient.get()
            .uri("/donantes/{idDonante}/contacto-predeterminado", idDonante)
            .retrieve()
            .body(ContactoDonanteItem.class);

        if (contacto == null) {
            throw new IllegalStateException("No se pudo obtener el contacto del donante " + idDonante);
        }

        return new ContactoDonante(contacto.tipo(), contacto.detalle());
    }

    private DonacionResumen mapearDonacion(DonacionHistorialItem item) {
        return new DonacionResumen(
            null,
            item.cantidadBienesDonados(),
            item.fecha(),
            item.exitosa() ? EstadoDonacion.ENTREGADA : EstadoDonacion.EN_DEPOSITO,
            item.organizacionId()
        );
    }
}
