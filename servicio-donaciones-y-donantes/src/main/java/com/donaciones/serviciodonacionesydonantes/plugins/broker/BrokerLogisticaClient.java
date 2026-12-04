package com.donaciones.serviciodonacionesydonantes.plugins.broker;

import java.util.Arrays;
import java.util.UUID;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import com.donaciones.serviciodonacionesydonantes.plugins.InterceptorTokenInterno;
import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.ServicioExternoException;
import com.donaciones.serviciodonacionesydonantes.plugins.broker.dto.CargarAsignacionDTO;
import com.donaciones.serviciodonacionesydonantes.plugins.broker.dto.EntregaDeDonacionDTO;

@Service
public class BrokerLogisticaClient {
    private static final Logger log = LoggerFactory.getLogger(BrokerLogisticaClient.class);

    private final RestTemplate restTemplate;

    @Value("${app.broker.url}")
    private String url;

    public BrokerLogisticaClient(InterceptorTokenInterno tokenInterno) {
        this.restTemplate = new RestTemplate();
        this.restTemplate.getInterceptors().add(tokenInterno);
    }

    public void cargarAsignacion(UUID id, float volumen, float altura, float peso, Direccion direccion) {
        String endpoint = url + "/donaciones";
        CargarAsignacionDTO body = CargarAsignacionDTO.de(id, volumen, altura, peso, direccion);

        try {
            restTemplate.postForEntity(endpoint, body, Void.class);
        } catch (RestClientException e) {
            log.error("Falló la llamada al broker de logística: operación=cargarAsignacion, donación={}, estado={}", id, estado(e));
            throw new RuntimeException("No se pudo enviar la asignación a logística", e);
        }
    }

    /**
     * Entrega en ese estado de logística (EN_TRASLADO, NO_RECIBIDA, ...) que lleva la donación, o vacío si no hay.
     * Usa el listado por estado del broker, que trae todas las donaciones de cada entrega.
     */
    public Optional<EntregaDeDonacionDTO> buscarEntregaPorDonacion(UUID idDonacion, String estadoEntrega) {
        try {
            EntregaDeDonacionDTO[] entregas = restTemplate.getForObject(
                url + "/entregas?estado={estado}", EntregaDeDonacionDTO[].class, estadoEntrega);
            if (entregas == null) {
                return Optional.empty();
            }
            return Arrays.stream(entregas)
                .filter(entrega -> entrega.idsDonaciones() != null && entrega.idsDonaciones().contains(idDonacion))
                .findFirst();
        } catch (RestClientException e) {
            log.error("Falló la llamada al broker de logística: operación=buscarEntregaPorDonacion, donación={}, estado={}", idDonacion, estado(e));
            throw new ServicioExternoException("No se pudo consultar la entrega en logística", e);
        }
    }

    /** Marca la entrega como recibida en logística, con el nombre de la foto de recepción. */
    public void confirmarRecepcion(String idEntrega, String foto) {
        try {
            restTemplate.postForEntity(url + "/entregas/" + idEntrega + "/recibida", Map.of("foto", foto), String.class);
        } catch (RestClientException e) {
            log.error("Falló la llamada al broker de logística: operación=confirmarRecepcion, entrega={}, estado={}", idEntrega, estado(e));
            throw new ServicioExternoException("No se pudo confirmar la recepción en logística", e);
        }
    }

    /** Vuelve a pendiente una entrega no recibida, para que entre en una nueva ruta. */
    public void marcarPendiente(String idEntrega) {
        try {
            restTemplate.postForEntity(url + "/entregas/" + idEntrega + "/pendiente", null, String.class);
        } catch (RestClientException e) {
            log.error("Falló la llamada al broker de logística: operación=marcarPendiente, entrega={}, estado={}", idEntrega, estado(e));
            throw new ServicioExternoException("No se pudo devolver la entrega a pendiente en logística", e);
        }
    }

    /** Marca la entrega como no recibida en logística (queda así hasta que la revise un administrador). */
    public void marcarNoRecibida(String idEntrega) {
        try {
            restTemplate.postForEntity(url + "/entregas/" + idEntrega + "/no-recibida", null, String.class);
        } catch (HttpClientErrorException.Conflict e) {
            // Por ejemplo, el camión todavía no pasó por esa entidad: el mensaje de logística le sirve a quien informa.
            String motivo = e.getResponseBodyAsString();
            throw new ConflictoException(motivo == null || motivo.isBlank()
                ? "Logística no permite marcar la entrega como no recibida." : motivo);
        } catch (RestClientException e) {
            log.error("Falló la llamada al broker de logística: operación=marcarNoRecibida, entrega={}, estado={}", idEntrega, estado(e));
            throw new ServicioExternoException("No se pudo marcar la entrega como no recibida en logística", e);
        }
    }

    public List<UUID> buscarDonacionesListasParaEntrega() {
        String endpoint = url + "/donaciones/listas-para-entrega";

        try {
            UUID[] ids = restTemplate.getForObject(endpoint, UUID[].class);
            return ids == null ? List.of() : List.of(ids);
        } catch (RestClientException e) {
            log.error("Falló la llamada al broker de logística: operación=buscarDonacionesListasParaEntrega, estado={}", estado(e));
            throw new RuntimeException("No se pudo consultar las donaciones listas para entrega", e);
        }
    }

    /** Estado HTTP de la respuesta del broker, o "sin respuesta" si no se pudo conectar. */
    private static String estado(RestClientException e) {
        return e instanceof RestClientResponseException respuesta
            ? String.valueOf(respuesta.getStatusCode().value())
            : "sin respuesta (" + e.getClass().getSimpleName() + ")";
    }
}
