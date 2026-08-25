package com.donatrack.incentivos.perfil.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.donatrack.incentivos.misiones.dominio.CategoriaDonante;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.perfil.dominio.Documento;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;

@Service
public class GestorPerfilesIncentivoService {

    private final List<PerfilIncentivo> perfiles = new ArrayList<>();

    public PerfilIncentivo crearPerfilIncentivo(Documento documento, CategoriaDonante categoriaInicial, Mision misionInicial) {
        PerfilIncentivo perfil = new PerfilIncentivo(
            documento,
            categoriaInicial,
            misionInicial,
            true,
            new ArrayList<>()
        );
        perfiles.add(perfil);

        return perfil;
    }

    public void eliminarPerfilIncentivo(Documento documento) {
        perfiles.removeIf(perfil -> perfil.getDocumento().equals(documento));
    }

    public PerfilIncentivo getPerfilIncentivo(Documento documento) {
        PerfilIncentivo perfil = perfiles.stream()
            .filter(perfilActual -> perfilActual.getDocumento().equals(documento))
            .findFirst()
            .orElse(null);
        if (perfil == null) {
            throw new IllegalArgumentException("No existe un perfil incentivo para el documento " + documento.getTipo() + " " + documento.getDetalle());
        }
        return perfil;
    }

    public List<PerfilIncentivo> getPerfilesIncentivos() {
        return perfiles;
    }

    public PerfilIncentivo configurarVisibilidadInsignias(Documento documento, boolean visible) {
        PerfilIncentivo perfil = getPerfilIncentivo(documento);
        perfil.configurarVisibilidadInsignias(visible);
        return perfil;
    }

    public List<String> getInsignias(Documento documento) {
        PerfilIncentivo perfil = getPerfilIncentivo(documento);
        return perfil.getInsigniasObtenidas().stream()
            .map(insignia -> insignia.getTextoDescriptivo())
            .toList();
    }
}

