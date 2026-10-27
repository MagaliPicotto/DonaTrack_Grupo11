package com.donaciones.serviciodonacionesydonantes.persona.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;

/** Acceso a {@code donaciones.persona_juridica}. */
public interface PersonaJuridicaRepository extends JpaRepository<PersonaJuridica, Integer> {

    Optional<PersonaJuridica> findByDocumentoTipoAndDocumentoDetalle(TipoDocumento tipo, String detalle);

    boolean existsByDocumentoTipoAndDocumentoDetalle(TipoDocumento tipo, String detalle);

    Optional<PersonaJuridica> findByRazonSocialIgnoreCase(String razonSocial);
}
