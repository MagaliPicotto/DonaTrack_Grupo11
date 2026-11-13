package com.donaciones.serviciodonacionesydonantes.autorizacion.services;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.asignacion.repositories.AsignacionRepository;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.Rol;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.UsuarioLogueado;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.excepciones.SinPermisoException;
import com.donaciones.serviciodonacionesydonantes.necesidad.services.GestorNecesidades;
import com.donaciones.serviciodonacionesydonantes.persona.dto.PersonaUsuarioResponse;
import com.donaciones.serviciodonacionesydonantes.persona.services.GestorPersonas;

class VerificadorPropiedadTest {

    private final GestorUsuarioActual usuarioActual = mock(GestorUsuarioActual.class);
    private final GestorPersonas personas = mock(GestorPersonas.class);
    private final GestorDonaciones gestorDonaciones = mock(GestorDonaciones.class);
    private final VerificadorPropiedad verificador = new VerificadorPropiedad(usuarioActual, personas, gestorDonaciones,
        mock(AsignacionRepository.class), mock(GestorNecesidades.class));

    private final UUID ana = UUID.randomUUID();
    private final UUID otro = UUID.randomUUID();

    @Test
    void admin_pasaSiempre() {
        logueado("u-admin", Rol.ADMIN);

        assertDoesNotThrow(() -> verificador.exigirDonante(otro));
    }

    @Test
    void servicio_pasaSiempre() {
        logueado(null, Rol.SERVICIO);

        assertDoesNotThrow(() -> verificador.exigirDonante(otro));
    }

    @Test
    void donanteSobreSiMismo_pasa() {
        logueado("u-ana", Rol.DONANTE);
        when(personas.porUsuario("u-ana")).thenReturn(Optional.of(new PersonaUsuarioResponse(ana, "u-ana", "HUMANA", ana, null)));

        assertDoesNotThrow(() -> verificador.exigirDonante(ana));
    }

    @Test
    void donanteSobreOtro_403() {
        logueado("u-ana", Rol.DONANTE);
        when(personas.porUsuario("u-ana")).thenReturn(Optional.of(new PersonaUsuarioResponse(ana, "u-ana", "HUMANA", ana, null)));

        assertThrows(SinPermisoException.class, () -> verificador.exigirDonante(otro));
    }

    @Test
    void entidadSobreUnDonante_403() {
        UUID comedor = UUID.randomUUID();
        logueado("u-comedor", Rol.ENTIDAD_BENEFICIARIA);
        when(personas.porUsuario("u-comedor"))
            .thenReturn(Optional.of(new PersonaUsuarioResponse(comedor, "u-comedor", "JURIDICA", null, comedor)));

        assertThrows(SinPermisoException.class, () -> verificador.exigirDonante(comedor));
    }

    @Test
    void donacionInexistente_403() {
        logueado("u-ana", Rol.DONANTE);
        when(personas.porUsuario("u-ana")).thenReturn(Optional.of(new PersonaUsuarioResponse(ana, "u-ana", "HUMANA", ana, null)));
        when(gestorDonaciones.buscarDonacionIndependiente(otro)).thenThrow(new RuntimeException("no existe"));

        assertThrows(SinPermisoException.class, () -> verificador.exigirParticipanteDeDonacionIndependiente(otro));
    }

    private void logueado(String idUsuario, Rol rol) {
        when(usuarioActual.obtener()).thenReturn(new UsuarioLogueado(idUsuario, null, rol));
    }
}
