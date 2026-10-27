package com.donaciones.serviciodonacionesydonantes.persona.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;

/** Acceso a {@code donaciones.persona_humana}. */
public interface PersonaHumanaRepository extends JpaRepository<PersonaHumana, Integer> {

    Optional<PersonaHumana> findByDocumentoTipoAndDocumentoDetalle(TipoDocumento tipo, String detalle);

    boolean existsByDocumentoTipoAndDocumentoDetalle(TipoDocumento tipo, String detalle);
}
