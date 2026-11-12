package com.donaciones.serviciodonacionesydonantes.usuario.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.donaciones.serviciodonacionesydonantes.persona.models.Genero;
import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.repositories.PersonaRepository;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.ClienteAutenticacion;

class SincronizadorUsuariosTest {

    private final ClienteAutenticacion autenticacion = mock(ClienteAutenticacion.class);
    private final PersonaRepository personaRepository = mock(PersonaRepository.class);
    private final SincronizadorUsuarios sincronizador = new SincronizadorUsuarios(autenticacion, personaRepository);

    @Test
    void bajaDePersonaConUsuario_deshabilitaElUsuario() {
        sincronizador.alDarDeBaja(persona("u-1"));

        verify(autenticacion).deshabilitarUsuario("u-1");
    }

    @Test
    void bajaDePersonaSinUsuario_noLlamaAAutenticacion() {
        sincronizador.alDarDeBaja(persona(null));

        verify(autenticacion, never()).deshabilitarUsuario(anyString());
    }

    @Test
    void cambioDeEmail_actualizaElEmailDeIngreso() {
        sincronizador.alCambiarEmail(persona("u-1"), "viejo@mail.com", "nuevo@mail.com");

        verify(autenticacion).cambiarEmail("u-1", "nuevo@mail.com");
    }

    @Test
    void mismoEmailConOtrasMayusculas_noLlamaAAutenticacion() {
        sincronizador.alCambiarEmail(persona("u-1"), "ana@mail.com", "ANA@mail.com");

        verify(autenticacion, never()).cambiarEmail(anyString(), anyString());
    }

    @Test
    void personaConUsuarioSinMail_400() {
        assertThrows(SolicitudInvalidaException.class,
            () -> sincronizador.alCambiarEmail(persona("u-1"), "ana@mail.com", null));
    }

    @Test
    void usuarioYaVinculadoAOtraPersona_409() {
        when(personaRepository.buscarPorIdUsuario("u-1")).thenReturn(Optional.of(persona("u-1")));

        assertThrows(ConflictoException.class, () -> sincronizador.validarUsuarioLibre("u-1"));
    }

    @Test
    void sinUsuario_noValidaNada() {
        sincronizador.validarUsuarioLibre(null);

        verify(personaRepository, never()).buscarPorIdUsuario(any());
    }

    private static Persona persona(String idUsuario) {
        PersonaHumana persona = new PersonaHumana(new ArrayList<>(), null, null, "Ana", "Pérez", null, Genero.FEMENINO);
        persona.setIdUsuario(idUsuario);
        return persona;
    }
}
