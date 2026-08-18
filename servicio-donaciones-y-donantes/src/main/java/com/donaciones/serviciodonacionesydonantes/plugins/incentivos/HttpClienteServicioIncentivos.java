package com.donaciones.serviciodonacionesydonantes.plugins.incentivos;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.donaciones.serviciodonacionesydonantes.config.ServicioIncentivosProperties;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;

@Service
public class HttpClienteServicioIncentivos implements ClienteServicioIncentivos {

    private final RestClient restClient;

    public HttpClienteServicioIncentivos(
            RestClient.Builder restClientBuilder,
            ServicioIncentivosProperties properties) {
        this.restClient = restClientBuilder.baseUrl(properties.getUrl()).build();
    }

    @Override
    public void crearPerfilIncentivo(TipoDocumento tipoDocumento, String documento) {
        try {
            restClient.post()
                .uri(uriBuilder -> uriBuilder.path("/perfil-incentivo")
                    .queryParam("tipoDocumento", tipoDocumento)
                    .queryParam("documento", documento)
                    .build())
                .retrieve()
                .toBodilessEntity();
        } catch (Exception e) {
            throw new RuntimeException("No se pudo crear el perfil incentivo del donante", e);
        }
    }
}
