package com.donaciones.serviciodonacionesydonantes.persona.repositories;

import java.util.List;

import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;

/** Acceso a {@code donaciones.persona_juridica}. */
public interface PersonaJuridicaRepository extends BasePersonaRepository<PersonaJuridica> {

    /** La razón social no es única en la base, por eso devuelve una lista. */
    List<PersonaJuridica> buscarPorRazonSocial(String razonSocial);
}
