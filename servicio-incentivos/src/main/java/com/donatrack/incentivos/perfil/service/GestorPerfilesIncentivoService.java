package com.donatrack.incentivos.perfil.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.donatrack.incentivos.misiones.dominio.CategoriaDonante;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivoDonante;

@Service
public class GestorPerfilesIncentivoService {

    private final List<PerfilIncentivoDonante> perfiles = new ArrayList<>();

    public PerfilIncentivoDonante crearPerfilIncentivo(Long idDonante, CategoriaDonante categoriaInicial, Mision misionInicial) {
        PerfilIncentivoDonante perfil = new PerfilIncentivoDonante(
            idDonante,
            categoriaInicial,
            misionInicial,
            true,
            new ArrayList<>()
        );
        perfiles.add(perfil);

        return perfil;
    }

    public void eliminarPerfilIncentivo(Long idDonante) {
        perfiles.removeIf(perfil -> perfil.getIdDonante().equals(idDonante));
    }

    public PerfilIncentivoDonante getPerfilIncentivo(Long idDonante) {
        PerfilIncentivoDonante perfil = perfiles.stream()
            .filter(perfilActual -> perfilActual.getIdDonante().equals(idDonante))
            .findFirst()
            .orElse(null);
        if (perfil == null) {
            throw new IllegalArgumentException("No existe un perfil incentivo para el donante " + idDonante);
        }
        return perfil;
    }

    public List<PerfilIncentivoDonante> getPerfilesIncentivos() {
        return perfiles;
    }

    public PerfilIncentivoDonante configurarVisibilidadInsignias(Long idDonante, boolean visible) {
        PerfilIncentivoDonante perfil = getPerfilIncentivo(idDonante);
        perfil.configurarVisibilidadInsignias(visible);
        return perfil;
    }

    public List<String> getInsignias(Long idDonante) {
        PerfilIncentivoDonante perfil = getPerfilIncentivo(idDonante);
        return perfil.getInsigniasObtenidas().stream()
            .map(insignia -> insignia.getTextoDescriptivo())
            .toList();
    }
}
