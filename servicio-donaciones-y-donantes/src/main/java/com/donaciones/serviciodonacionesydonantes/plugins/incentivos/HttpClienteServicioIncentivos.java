package com.donaciones.serviciodonacionesydonantes.plugins.incentivos;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.donaciones.serviciodonacionesydonantes.plugins.InterceptorTokenInterno;

@Service
public class HttpClienteServicioIncentivos implements ClienteServicioIncentivos {

    private static final Logger log = LoggerFactory.getLogger(HttpClienteServicioIncentivos.class);

    private final RestClient restClient;

    public HttpClienteServicioIncentivos(
            RestClient.Builder restClientBuilder,
            ServicioIncentivosProperties properties,
            InterceptorTokenInterno tokenInterno) {
        this.restClient = restClientBuilder.baseUrl(properties.getUrl()).requestInterceptor(tokenInterno).build();
    }

    @Override
    public void crearPerfilIncentivo(UUID idPersona) {
        try {
            restClient.post()
                .uri("/perfiles-incentivos/{idPersona}", idPersona)
                .retrieve()
                .toBodilessEntity();
        } catch (Exception e) {
            log.warn("Falló la llamada al servicio de incentivos: operación=crearPerfilIncentivo, persona={}, estado={}", idPersona, estado(e));
            throw new RuntimeException("No se pudo crear el perfil incentivo del donante", e);
        }
    }

    @Override
    public void actualizarProgresoMision(UUID idPersona) {
        try {
            restClient.patch()
                .uri("/perfiles-incentivos/{idPersona}/mision-actual", idPersona)
                .retrieve()
                .toBodilessEntity();
        } catch (Exception e) {
            log.warn("Falló la llamada al servicio de incentivos: operación=actualizarProgresoMision, persona={}, estado={}", idPersona, estado(e));
            throw new RuntimeException("No se pudo actualizar el progreso de la mision del donante", e);
        }
    }

    @Override
    public void darDeBajaPerfil(UUID idPersona) {
        try {
            restClient.delete()
                .uri("/perfiles-incentivos/{idPersona}", idPersona)
                .retrieve()
                .toBodilessEntity();
        } catch (Exception e) {
            log.warn("Falló la llamada al servicio de incentivos: operación=darDeBajaPerfil, persona={}, estado={}", idPersona, estado(e));
            throw new RuntimeException("No se pudo dar de baja el perfil incentivo del donante", e);
        }
    }

    /** Estado HTTP de la respuesta de incentivos, o "sin respuesta" si no se pudo conectar. */
    private static String estado(Exception e) {
        return e instanceof RestClientResponseException respuesta
            ? String.valueOf(respuesta.getStatusCode().value())
            : "sin respuesta (" + e.getClass().getSimpleName() + ")";
    }
}
