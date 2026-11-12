package com.donaciones.serviciodonacionesydonantes.seguridad;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.donaciones.serviciodonacionesydonantes.asignacion.repositories.AsignacionRepository;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoEncontradoException;
import com.donaciones.serviciodonacionesydonantes.necesidad.services.GestorNecesidades;
import com.donaciones.serviciodonacionesydonantes.usuario.dto.PersonaUsuarioResponse;
import com.donaciones.serviciodonacionesydonantes.usuario.service.GestorPersonasUsuario;

class AutorizacionTest {

    private final GestorPersonasUsuario personas = mock(GestorPersonasUsuario.class);
    private final GestorDonaciones gestorDonaciones = mock(GestorDonaciones.class);
    private final Autorizacion autorizacion = new Autorizacion(personas, gestorDonaciones,
        mock(AsignacionRepository.class), mock(GestorNecesidades.class));

    private final UUID idPropio = UUID.randomUUID();

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void donantePuedeOperarSobreSiMismo_peroNoSobreOtro() {
        logueado("u-1", "DONANTE");
        when(personas.porUsuario("u-1"))
            .thenReturn(Optional.of(new PersonaUsuarioResponse(idPropio, "u-1", "FISICA", idPropio, null)));

        assertTrue(autorizacion.esDonante(idPropio));
        assertFalse(autorizacion.esDonante(UUID.randomUUID()));
    }

    @Test
    void usuarioSinPersona_noEsDuenioDeNada() {
        logueado("u-admin", "ADMIN");
        when(personas.porUsuario("u-admin")).thenReturn(Optional.empty());

        assertFalse(autorizacion.esDonante(idPropio));
        assertFalse(autorizacion.esEntidad(idPropio));
    }

    @Test
    void recursoInexistente_devuelveFalseEnLugarDe404() {
        logueado("u-1", "DONANTE");
        UUID idDonacion = UUID.randomUUID();
        when(gestorDonaciones.buscarDonacionIndependiente(idDonacion)).thenThrow(new NoEncontradoException("no"));

        assertFalse(autorizacion.esDonanteDeDonacionIndependiente(idDonacion));
    }

    @Test
    void anonimo_noEsDuenioDeNada() {
        assertFalse(autorizacion.esDonante(idPropio));
    }

    private static void logueado(String idUsuario, String rol) {
        UsuarioAutenticado usuario = new UsuarioAutenticado(idUsuario, idUsuario + "@mail.com", rol);
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(usuario, null, List.of()));
    }
}
