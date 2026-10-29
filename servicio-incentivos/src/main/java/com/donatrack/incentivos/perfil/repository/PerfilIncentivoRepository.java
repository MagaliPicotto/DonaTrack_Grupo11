package com.donatrack.incentivos.perfil.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.repository.Repository;

import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;

/** Solo los métodos que se usan, para poder reemplazarlo por uno en memoria en los tests. */
public interface PerfilIncentivoRepository extends Repository<PerfilIncentivo, UUID> {

    PerfilIncentivo save(PerfilIncentivo perfil);

    Optional<PerfilIncentivo> findById(UUID idPersona);

    List<PerfilIncentivo> findAll();

    void deleteById(UUID idPersona);
}
