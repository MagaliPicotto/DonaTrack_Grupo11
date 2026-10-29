package com.donaciones.serviciodonacionesydonantes.persona.repositories;

import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;

/**
 * Acceso a {@code donaciones.persona_humana}. Incluye a los representantes de personas jurídicas,
 * que también son personas humanas.
 */
public interface PersonaHumanaRepository extends BasePersonaRepository<PersonaHumana> {
}
