package com.donaciones.serviciodonacionesydonantes.donante.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.repositories.PersonaRepository;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.ClienteAutenticacion;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.dto.ResultadoAltaLote;
import com.donaciones.serviciodonacionesydonantes.usuario.service.GestorPersonasUsuario;

class AsignadorUsuariosImportadosTest {

    private final PersonaRepository personaRepository = mock(PersonaRepository.class);
    private final ClienteAutenticacion autenticacion = mock(ClienteAutenticacion.class);
    private final GestorPersonasUsuario gestorPersonas = mock(GestorPersonasUsuario.class);
    private final AsignadorUsuariosImportados asignador =
        new AsignadorUsuariosImportados(personaRepository, autenticacion, gestorPersonas, 2);

    @Test
    void pideLosUsuariosEnLotesYVinculaCadaPersona() {
        List<UUID> ids = List.of(persona("a@mail.com", null), persona("b@mail.com", null), persona("c@mail.com", null));
        when(autenticacion.darUsuarios(any())).thenAnswer(invocacion -> {
            List<com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.dto.AltaUsuarioLote> lote =
                invocacion.getArgument(0);
            return lote.stream().map(p -> new ResultadoAltaLote(p.idPersona(), "u-" + p.email(), true, null)).toList();
        });

        int vinculados = asignador.asignar(ids);

        assertEquals(3, vinculados);
        verify(autenticacion, times(2)).darUsuarios(any());
        verify(gestorPersonas).vincular(ids.get(0), "u-a@mail.com");
    }

    @Test
    void ignoraALasPersonasQueYaTienenUsuario() {
        List<UUID> ids = List.of(persona("a@mail.com", "u-viejo"));

        assertEquals(0, asignador.asignar(ids));
        verify(autenticacion, never()).darUsuarios(any());
    }

    @Test
    void unLoteQueFallaNoCortaLosSiguientes() {
        List<UUID> ids = List.of(persona("a@mail.com", null), persona("b@mail.com", null), persona("c@mail.com", null));
        when(autenticacion.darUsuarios(any())).thenAnswer(invocacion -> {
            List<?> lote = invocacion.getArgument(0);
            if (lote.size() == 2) {
                throw new RuntimeException("caído");
            }
            return List.of(new ResultadoAltaLote(ids.get(2), "u-c", true, null));
        });

        assertEquals(1, asignador.asignar(ids));
    }

    private UUID persona(String email, String idUsuario) {
        UUID id = UUID.randomUUID();
        PersonaHumana persona = mock(PersonaHumana.class);
        when(persona.getId()).thenReturn(id);
        when(persona.tieneUsuario()).thenReturn(idUsuario != null);
        when(persona.emailDeContacto()).thenReturn(email);
        when(persona.getNombre()).thenReturn("Ana");
        when(persona.getApellido()).thenReturn("Pérez");
        when(personaRepository.buscarPorId(id)).thenReturn(Optional.of(persona));
        return id;
    }

}
