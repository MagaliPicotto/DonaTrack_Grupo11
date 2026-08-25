package com.donatrack.incentivos.donaciones.client;

import com.donatrack.incentivos.config.ServicioDonacionesProperties;
import com.donatrack.incentivos.donaciones.client.dto.DonacionHistorialItem;
import com.donatrack.incentivos.donaciones.client.dto.PersonaHumanaResponse;
import com.donatrack.incentivos.donaciones.dominio.ContactoDonante;
import com.donatrack.incentivos.donaciones.dominio.DonacionResumen;
import com.donatrack.incentivos.donaciones.dominio.EstadoDonacion;
import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.donaciones.dominio.PersonaDonante;
import com.donatrack.incentivos.donaciones.dominio.TipoContacto;
import com.donatrack.incentivos.perfil.dominio.Documento;
import com.donatrack.incentivos.perfil.dominio.TipoDocumento;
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
    public HistorialDonaciones obtenerDonacionesPersona(Documento documento, LocalDate desde, LocalDate hasta) {
        List<DonacionHistorialItem> historial = restClient.get()
            .uri(uriBuilder -> {
                var builder = uriBuilder.path("/personas/{tipoDocumento}/{documento}/donaciones-independientes");

                if (desde != null) {
                    builder.queryParam("fechaDesde", desde);
                }
                if (hasta != null) {
                    builder.queryParam("fechaHasta", hasta);
                }

                return builder.build(documento.getTipo(), documento.getDetalle());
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
    public PersonaDonante obtenerPersona(Documento documento) {
        PersonaHumanaResponse persona = restClient.get()
            .uri(uriBuilder -> uriBuilder.path("/donantes/personas-humanas")
                .queryParam("tipoDocumento", documento.getTipo())
                .queryParam("documento", documento.getDetalle())
                .build())
            .retrieve()
            .body(PersonaHumanaResponse.class);

        if (persona == null || persona.documento() == null || persona.documento().tipo() == null) {
            throw new IllegalArgumentException(
                "No se pudo obtener la persona para el documento " + documento.getTipo() + " " + documento.getDetalle()
            );
        }

        List<ContactoDonante> contactos = persona.contactos() == null
            ? List.of()
            : persona.contactos().stream()
                .filter(contacto -> contacto != null && contacto.tipo() != null)
                .map(contacto -> new ContactoDonante(
                    TipoContacto.valueOf(contacto.tipo()),
                    contacto.detalle(),
                    contacto.esPredeterminado()
                ))
                .toList();

        return new PersonaDonante(
            new Documento(TipoDocumento.valueOf(persona.documento().tipo()), persona.documento().detalle()),
            persona.nombre(),
            persona.apellido(),
            contactos
        );
    }

    private DonacionResumen mapearDonacion(DonacionHistorialItem item) {
        Documento documentoEntidad = item.organizacionCuit() == null
            ? null
            : new Documento(TipoDocumento.CUIT, item.organizacionCuit());

        return new DonacionResumen(
            item.subcategoria(),
            item.cantidadTotal() == null ? 0 : Math.round(item.cantidadTotal()),
            item.fechaAsignacion(),
            mapearEstado(item.estado()),
            documentoEntidad
        );
    }

    private EstadoDonacion mapearEstado(String estado) {
        if (estado == null) {
            return EstadoDonacion.EN_DEPOSITO;
        }

        return switch (estado) {
            case "Asignado" -> EstadoDonacion.ASIGNACION_REALIZADA;
            case "ListoParaEntregar" -> EstadoDonacion.LISTA_PARA_ENTREGAR;
            case "EnTraslado" -> EstadoDonacion.EN_TRASLADO;
            case "Entregado" -> EstadoDonacion.ENTREGADA;
            case "EntregaFallida" -> EstadoDonacion.ENTREGA_FALLIDA;
            case "Vencido" -> EstadoDonacion.VENCIDA;
            default -> EstadoDonacion.EN_DEPOSITO;
        };
    }
}
