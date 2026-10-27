package com.donaciones.serviciodonacionesydonantes.persona.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;

/** Acceso a {@code donaciones.persona} sin distinguir si es humana o jurídica (consultas polimórficas). */
public interface PersonaRepository extends JpaRepository<Persona, Integer> {

    Optional<Persona> findByDocumentoTipoAndDocumentoDetalle(TipoDocumento tipo, String detalle);

    boolean existsByDocumentoTipoAndDocumentoDetalle(TipoDocumento tipo, String detalle);
}
