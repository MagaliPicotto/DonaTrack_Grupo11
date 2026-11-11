package com.donaciones.serviciodonacionesydonantes.persona.repositories;

import java.util.Optional;

import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;

/** Acceso a {@code donaciones.persona} sin distinguir si es humana o jurídica (consultas polimórficas). */
public interface PersonaRepository extends BasePersonaRepository<Persona> {

    /** Persona que tiene un contacto de tipo MAIL con ese detalle (usado por la importación de donantes). */
    Optional<Persona> buscarPorEmail(String email);

    /** Persona vinculada a ese usuario de Keycloak (columna {@code id_usuario}, claim {@code sub}). */
    Optional<Persona> buscarPorUsuario(String idUsuario);
}
