package com.donatrack.incentivos.donaciones.client;

import com.donatrack.incentivos.config.ServicioDonacionesProperties;
import com.donatrack.incentivos.donaciones.client.dto.DonacionHistorialItem;
import com.donatrack.incentivos.donaciones.client.dto.PaginaDonacionesResponse;
import com.donatrack.incentivos.donaciones.client.dto.PersonaDeUsuarioResponse;
import com.donatrack.incentivos.donaciones.client.dto.PersonaDonanteResponse;
import com.donatrack.incentivos.donaciones.dominio.ContactoDonante;
import com.donatrack.incentivos.donaciones.dominio.DonacionResumen;
import com.donatrack.incentivos.donaciones.dominio.EstadoDonacion;
import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.donaciones.dominio.PersonaDonante;
import com.donatrack.incentivos.donaciones.dominio.TipoContacto;
import com.donatrack.incentivos.perfil.dominio.Documento;
import com.donatrack.incentivos.perfil.dominio.TipoDocumento;
import com.donatrack.incentivos.config.InterceptorTokenInterno;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Component
public class HttpClienteServicioDonaciones implements ClienteServicioDonaciones {

    private static final Logger log = LoggerFactory.getLogger(HttpClienteServicioDonaciones.class);

    // Máximo que acepta donaciones por página.
    private static final int TAMANIO_PAGINA_SISTEMA = 100;

    private static final ParameterizedTypeReference<List<DonacionHistorialItem>> HISTORIAL_RESPONSE =
        new ParameterizedTypeReference<>() {
        };

    private final RestClient restClient;

    public HttpClienteServicioDonaciones(RestClient.Builder restClientBuilder, ServicioDonacionesProperties properties,
            InterceptorTokenInterno tokenInterno) {
        // clone(): el builder es compartido; el token interno solo va a donaciones (no, por ejemplo, a n8n).
        this.restClient = restClientBuilder.clone()
            .baseUrl(properties.getUrl())
            .requestInterceptor(tokenInterno)
            .requestInterceptor(HttpClienteServicioDonaciones::registrarFallas)
            .build();
    }

    /** Deja en el log las llamadas a donaciones que fallan (sin cambiar la respuesta ni la excepción). */
    private static ClientHttpResponse registrarFallas(HttpRequest pedido, byte[] cuerpo,
            ClientHttpRequestExecution ejecucion) throws IOException {
        try {
            ClientHttpResponse respuesta = ejecucion.execute(pedido, cuerpo);
            int estado = respuesta.getStatusCode().value();
            if (estado >= 500) {
                log.warn("Donaciones respondió {} a {} {}", estado, pedido.getMethod(), pedido.getURI().getPath());
            } else if (estado >= 400) {
                log.debug("Donaciones respondió {} a {} {}", estado, pedido.getMethod(), pedido.getURI().getPath());
            }
            return respuesta;
        } catch (IOException e) {
            log.error("Donaciones no respondió a {} {}: {}", pedido.getMethod(), pedido.getURI().getPath(),
                e.getClass().getSimpleName());
            throw e;
        }
    }

    @Override
    public HistorialDonaciones obtenerDonacionesPersona(UUID idPersona, LocalDate desde, LocalDate hasta) {
        List<DonacionHistorialItem> historial = restClient.get()
            .uri(uriBuilder -> {
                var builder = uriBuilder.path("/donantes/{idPersona}/donaciones-independientes");

                if (desde != null) {
                    builder.queryParam("fechaDesde", desde);
                }
                if (hasta != null) {
                    builder.queryParam("fechaHasta", hasta);
                }

                return builder.build(idPersona);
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
    public PersonaDonante obtenerPersona(UUID idPersona) {
        PersonaDonanteResponse persona = restClient.get()
            .uri("/donantes/{idPersona}/persona", idPersona)
            .retrieve()
            .body(PersonaDonanteResponse.class);

        if (persona == null) {
            throw new IllegalArgumentException("No se pudo obtener la persona con id " + idPersona);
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
            persona.idPersona(),
            persona.nombre(),
            persona.apellido(),
            persona.razonSocial(),
            contactos
        );
    }

    @Override
    public Optional<PersonaDeUsuarioResponse> obtenerPersonaDeUsuario(String idUsuario) {
        try {
            return Optional.ofNullable(restClient.get()
                .uri("/personas/por-usuario/{idUsuario}", idUsuario)
                .retrieve()
                .body(PersonaDeUsuarioResponse.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }
    }

    /** Recorre todas las páginas del listado general de donaciones (registradas entre desde y hasta). */
    @Override
    public HistorialDonaciones obtenerDonacionesSistema(LocalDate desde, LocalDate hasta) {
        List<DonacionResumen> donaciones = new ArrayList<>();
        int pagina = 0;
        PaginaDonacionesResponse respuesta;
        do {
            int paginaActual = pagina;
            respuesta = restClient.get()
                .uri(uriBuilder -> {
                    var builder = uriBuilder.path("/donaciones-independientes")
                        .queryParam("pagina", paginaActual)
                        .queryParam("tamanio", TAMANIO_PAGINA_SISTEMA);
                    if (desde != null) {
                        builder.queryParam("fechaDesde", desde);
                    }
                    if (hasta != null) {
                        builder.queryParam("fechaHasta", hasta);
                    }
                    return builder.build();
                })
                .retrieve()
                .body(PaginaDonacionesResponse.class);
            if (respuesta == null || respuesta.contenido() == null) {
                break;
            }
            respuesta.contenido().stream().map(this::mapearDonacion).forEach(donaciones::add);
            pagina++;
        } while (pagina < respuesta.totalPaginas());

        return new HistorialDonaciones(donaciones);
    }

    private DonacionResumen mapearDonacion(DonacionHistorialItem item) {
        Documento documentoEntidad = item.organizacionCuit() == null
            ? null
            : new Documento(TipoDocumento.CUIT, item.organizacionCuit());

        return new DonacionResumen(
            item.subcategoria(),
            item.cantidadTotal() == null ? 0 : Math.round(item.cantidadTotal()),
            item.fecha(),
            mapearEstado(item.estado()),
            documentoEntidad,
            item.idDonante()
        );
    }

    private EstadoDonacion mapearEstado(String estado) {
        if (estado == null) {
            return EstadoDonacion.EN_DEPOSITO;
        }

        return switch (estado) {
            case "ASIGNADO" -> EstadoDonacion.ASIGNACION_REALIZADA;
            case "LISTO_PARA_ENTREGAR" -> EstadoDonacion.LISTA_PARA_ENTREGAR;
            case "EN_TRASLADO" -> EstadoDonacion.EN_TRASLADO;
            case "ENTREGADO" -> EstadoDonacion.ENTREGADA;
            case "ENTREGA_FALLIDA" -> EstadoDonacion.ENTREGA_FALLIDA;
            case "VENCIDO" -> EstadoDonacion.VENCIDA;
            default -> EstadoDonacion.EN_DEPOSITO;
        };
    }
}
