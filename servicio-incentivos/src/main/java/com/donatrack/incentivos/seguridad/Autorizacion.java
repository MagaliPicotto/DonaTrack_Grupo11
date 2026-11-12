package com.donatrack.incentivos.seguridad;

import java.util.UUID;

import org.springframework.stereotype.Component;

/**
 * Chequeo de propiedad para {@code @PreAuthorize}: un donante solo ve y modifica su propio perfil de incentivos
 * ({@code idPersona} es el id del donante en donaciones).
 */
@Component("autorizacion")
public class Autorizacion {

    private final ResolvedorPersonas personas;

    public Autorizacion(ResolvedorPersonas personas) {
        this.personas = personas;
    }

    public boolean esPersona(UUID idPersona) {
        UsuarioAutenticado usuario = UsuarioActual.obtener();
        if (idPersona == null || usuario == null || usuario.idUsuario() == null) {
            return false;
        }
        return personas.personaDe(usuario.idUsuario())
            .map(persona -> idPersona.equals(persona.idDonante()))
            .orElse(false);
    }
}
