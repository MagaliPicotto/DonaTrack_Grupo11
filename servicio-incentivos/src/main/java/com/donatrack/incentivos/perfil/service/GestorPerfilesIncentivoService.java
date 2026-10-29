package com.donatrack.incentivos.perfil.service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.donatrack.incentivos.misiones.dominio.CategoriaDonante;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;

@Service
public class GestorPerfilesIncentivoService {

    private final List<PerfilIncentivo> perfiles = new ArrayList<>();

    public PerfilIncentivo crearPerfilIncentivo(UUID idPersona, CategoriaDonante categoriaInicial, Mision misionInicial) {
        PerfilIncentivo perfil = new PerfilIncentivo(
            idPersona,
            categoriaInicial,
            misionInicial,
            true,
            new ArrayList<>()
        );
        perfiles.add(perfil);

        return perfil;
    }

    public void eliminarPerfilIncentivo(UUID idPersona) {
        perfiles.removeIf(perfil -> perfil.getIdPersona().equals(idPersona));
    }

    public PerfilIncentivo getPerfilIncentivo(UUID idPersona) {
        PerfilIncentivo perfil = perfiles.stream()
            .filter(perfilActual -> perfilActual.getIdPersona().equals(idPersona))
            .findFirst()
            .orElse(null);
        if (perfil == null) {
            throw new IllegalArgumentException("No existe un perfil incentivo para la persona " + idPersona);
        }
        return perfil;
    }

    public List<PerfilIncentivo> getPerfilesIncentivos() {
        return perfiles;
    }

    public PerfilIncentivo configurarVisibilidadInsignias(UUID idPersona, boolean visible) {
        PerfilIncentivo perfil = getPerfilIncentivo(idPersona);
        perfil.configurarVisibilidadInsignias(visible);
        return perfil;
    }

    public List<String> getInsignias(UUID idPersona) {
        PerfilIncentivo perfil = getPerfilIncentivo(idPersona);
        return perfil.getInsigniasObtenidas().stream()
            .map(insignia -> insignia.getTextoDescriptivo())
            .toList();
    }
}

