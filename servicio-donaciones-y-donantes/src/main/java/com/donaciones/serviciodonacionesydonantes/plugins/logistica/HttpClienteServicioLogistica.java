package com.donaciones.serviciodonacionesydonantes.plugins.logistica;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import com.donaciones.serviciodonacionesydonantes.plugins.logistica.dto.AgregarDonacionesAsignadasRequest;
import com.donaciones.serviciodonacionesydonantes.plugins.logistica.dto.DonacionAsignadaLogisticaDto;
import com.donaciones.serviciodonacionesydonantes.plugins.logistica.dto.EntregaLogisticaDto;

@Service
public class HttpClienteServicioLogistica implements ClienteServicioLogistica {

    private final RestTemplate restTemplate;
    private final String url;

    public HttpClienteServicioLogistica(@Value("${app.logistica.url}") String url) {
        this.restTemplate = new RestTemplate();
        this.url = url;
    }

    @Override
    public void compartirDonacionesAsignadas(List<DonacionAsignadaLogisticaDto> donacionesAsignadas) {
        String endpoint = url + "/entregas/donaciones-asignadas";
        AgregarDonacionesAsignadasRequest request = new AgregarDonacionesAsignadasRequest(donacionesAsignadas);

        try {
            restTemplate.postForEntity(endpoint, request, Void.class);
        } catch (Exception e) {
            throw new RuntimeException("No se pudieron compartir las donaciones asignadas con logística", e);
        }
    }

    @Override
    public List<EntregaLogisticaDto> obtenerEstadoEntrega(List<Long> idsDonaciones) {
        List<EntregaLogisticaDto> entregas = new ArrayList<>();

        for (Long idDonacion : idsDonaciones) {
            EntregaLogisticaDto entrega = consultarEntregaPorDonacion(idDonacion);
            if (entrega != null) {
                entregas.add(entrega);
            }
        }

        return entregas;
    }

    private EntregaLogisticaDto consultarEntregaPorDonacion(Long idDonacion) {
        String endpoint = url + "/entregas/donaciones/" + idDonacion;

        try {
            EntregaLogisticaDto entrega = restTemplate.getForObject(endpoint, EntregaLogisticaDto.class);
            if (entrega != null) {
                entrega.setIdDonacion(idDonacion);
            }
            return entrega;
        } catch (HttpClientErrorException.NotFound e) {
            return null;
        } catch (Exception e) {
            throw new RuntimeException(
                "No se pudo consultar la entrega de la donación " + idDonacion + " en logística", e);
        }
    }
}
