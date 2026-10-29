package com.donatrack.incentivos.perfil.repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;

/** Doble del repositorio para tests sin base de datos. */
public class PerfilIncentivoRepositoryEnMemoria implements PerfilIncentivoRepository {

    private final Map<UUID, PerfilIncentivo> perfiles = new LinkedHashMap<>();

    @Override
    public PerfilIncentivo save(PerfilIncentivo perfil) {
        perfiles.put(perfil.getIdPersona(), perfil);
        return perfil;
    }

    @Override
    public Optional<PerfilIncentivo> findById(UUID idPersona) {
        return Optional.ofNullable(perfiles.get(idPersona));
    }

    @Override
    public List<PerfilIncentivo> findAll() {
        return new ArrayList<>(perfiles.values());
    }

    @Override
    public void deleteById(UUID idPersona) {
        perfiles.remove(idPersona);
    }
}
