package com.donaciones.serviciodonacionesydonantes.donante.jobs;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.donante.services.DonanteService;
import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.Documento;
import com.donaciones.serviciodonacionesydonantes.persona.models.Genero;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoContacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;
import com.donaciones.serviciodonacionesydonantes.plugins.notificaciones.NotificacionClient;

class ValidadorInactividadTest {

    private final DonanteService donanteService = mock(DonanteService.class);
    private final GestorDonaciones gestorDonaciones = mock(GestorDonaciones.class);
    private final NotificacionClient notificaciones = mock(NotificacionClient.class);
    private final ValidadorInactividad validador = new ValidadorInactividad(donanteService, gestorDonaciones, notificaciones);

    @Test
    void validar_conDonacionesYContacto_avisaYMarcaNotificado() {
        Contacto contacto = new Contacto(TipoContacto.MAIL, "ana@mail.com", true);
        Donante donante = donante(List.of(contacto));
        when(donanteService.buscarInactivosSinNotificar(anyInt())).thenReturn(List.of(donante));
        when(gestorDonaciones.donanteTieneDonaciones(donante)).thenReturn(true);

        validador.validarDonantes();

        verify(notificaciones).enviarNotificacion(eq(contacto), any());
        verify(donanteService).guardar(donante);
        assertTrue(donante.isNotificadoPorInactividad());
    }

    @Test
    void validar_sinDonaciones_noAvisa() {
        Donante donante = donante(List.of(new Contacto(TipoContacto.MAIL, "ana@mail.com", true)));
        when(donanteService.buscarInactivosSinNotificar(anyInt())).thenReturn(List.of(donante));
        when(gestorDonaciones.donanteTieneDonaciones(donante)).thenReturn(false);

        validador.validarDonantes();

        verifyNoInteractions(notificaciones);
        verify(donanteService, never()).guardar(any());
        assertFalse(donante.isNotificadoPorInactividad());
    }

    @Test
    void validar_sinContacto_noAvisa() {
        Donante donante = donante(new ArrayList<>());
        when(donanteService.buscarInactivosSinNotificar(anyInt())).thenReturn(List.of(donante));
        when(gestorDonaciones.donanteTieneDonaciones(donante)).thenReturn(true);

        validador.validarDonantes();

        verifyNoInteractions(notificaciones);
        verify(donanteService, never()).guardar(any());
    }

    @Test
    void validar_siElEnvioFalla_noMarcaNotificado() {
        Contacto contacto = new Contacto(TipoContacto.MAIL, "ana@mail.com", true);
        Donante donante = donante(List.of(contacto));
        when(donanteService.buscarInactivosSinNotificar(anyInt())).thenReturn(List.of(donante));
        when(gestorDonaciones.donanteTieneDonaciones(donante)).thenReturn(true);
        doThrow(new RuntimeException("smtp")).when(notificaciones).enviarNotificacion(any(), any());

        validador.validarDonantes();

        assertFalse(donante.isNotificadoPorInactividad());
        verify(donanteService, never()).guardar(any());
    }

    private Donante donante(List<Contacto> contactos) {
        PersonaHumana persona = new PersonaHumana(
            contactos,
            null,
            new Documento(TipoDocumento.DNI, "12345678"),
            "Ana",
            "Perez",
            LocalDate.of(1990, 1, 1),
            Genero.FEMENINO
        );
        return new Donante(persona, UUID.randomUUID());
    }
}
