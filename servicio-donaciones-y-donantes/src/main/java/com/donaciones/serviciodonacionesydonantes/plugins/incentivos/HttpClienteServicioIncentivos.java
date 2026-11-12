package com.donaciones.serviciodonacionesydonantes.plugins.incentivos;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.donaciones.serviciodonacionesydonantes.config.ServicioIncentivosProperties;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.InterceptorTokenInterno;

@Service
public class HttpClienteServicioIncentivos implements ClienteServicioIncentivos {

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
            throw new RuntimeException("No se pudo dar de baja el perfil incentivo del donante", e);
        }
    }
}
