package com.donaciones.serviciodonacionesydonantes.entidad.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.autorizacion.services.GestorUsuarioActual;
import com.donaciones.serviciodonacionesydonantes.autorizacion.services.VerificadorPropiedad;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.DonacionResponseMapper;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.EntregasDeEntidad;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.entidad.dto.EntidadResponse;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.necesidad.services.GestorNecesidades;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.registro.services.GestorRegistro;

/** El listado de entidades trae las entregas (cantidad y última fecha) de toda la página en una sola consulta. */
class ListadoEntidadesTest {

    private final GestorEntidadesBeneficiarias entidades = mock(GestorEntidadesBeneficiarias.class);
    private final GestorDonaciones donaciones = mock(GestorDonaciones.class);
    private final GestorNecesidades necesidades = mock(GestorNecesidades.class);
    private final EntidadBeneficiariaController controller = new EntidadBeneficiariaController(entidades,
            necesidades, donaciones, mock(DonacionResponseMapper.class), mock(VerificadorPropiedad.class),
            mock(GestorRegistro.class), mock(GestorUsuarioActual.class));

    private static EntidadBeneficiaria entidad(String razonSocial) {
        UUID id = UUID.randomUUID();
        PersonaJuridica persona = mock(PersonaJuridica.class);
        when(persona.getRazonSocial()).thenReturn(razonSocial);
        EntidadBeneficiaria entidad = mock(EntidadBeneficiaria.class);
        when(entidad.getId()).thenReturn(id);
        when(entidad.getPersonaJuridica()).thenReturn(persona);
        return entidad;
    }

    @Test
    void lasEntregasDeTodaLaPaginaSalenDeUnaSolaConsulta() {
        EntidadBeneficiaria comedor = entidad("Comedor Norte");
        EntidadBeneficiaria hogar = entidad("Hogar Sur");
        EntidadBeneficiaria sinEntregas = entidad("Merendero Sol");
        when(entidades.buscarPagina(any(), any(), any(), anyInt(), anyInt())).thenReturn(List.of(comedor, hogar, sinEntregas));
        when(entidades.contar(any(), any())).thenReturn(3L);
        UUID idComedor = comedor.getId();
        UUID idHogar = hogar.getId();
        UUID idSinEntregas = sinEntregas.getId();
        when(donaciones.entregasPorEntidad(any())).thenReturn(Map.of(
                idComedor, new EntregasDeEntidad(5, LocalDate.of(2026, 11, 20)),
                idHogar, new EntregasDeEntidad(1, LocalDate.of(2026, 10, 3))));

        when(necesidades.contarVigentesPorEntidad(any())).thenReturn(Map.of(idHogar, 2L));

        List<EntidadResponse> contenido = controller.obtenerTodas(null, null, null, null, 0, 20).contenido();

        assertEquals(0, contenido.get(0).necesidadesVigentes());
        assertEquals(2, contenido.get(1).necesidadesVigentes());
        verify(necesidades, times(1)).contarVigentesPorEntidad(eq(List.of(idComedor, idHogar, idSinEntregas)));
        verify(necesidades, never()).listarNecesidadesDeEntidad(any(), any(), any());

        assertEquals(5, contenido.get(0).donacionesRecibidas());
        assertEquals(LocalDate.of(2026, 11, 20), contenido.get(0).fechaUltimaEntrega());
        assertEquals(LocalDate.of(2026, 10, 3), contenido.get(1).fechaUltimaEntrega());
        assertEquals(0, contenido.get(2).donacionesRecibidas());
        assertNull(contenido.get(2).fechaUltimaEntrega());
        verify(donaciones, times(1)).entregasPorEntidad(eq(List.of(idComedor, idHogar, idSinEntregas)));
        verify(donaciones, never()).contarDonacionesIndependientes(any());
    }
}
