package com.donatrack.incentivos.perfil.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.donatrack.incentivos.misiones.dominio.CategoriaDonante;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;
import com.donatrack.incentivos.perfil.repository.PerfilIncentivoRepository;

@Service
public class GestorPerfilesIncentivoService {

    private final PerfilIncentivoRepository perfiles;

    public GestorPerfilesIncentivoService(PerfilIncentivoRepository perfiles) {
        this.perfiles = perfiles;
    }

    /** Si la persona ya tiene perfil se devuelve el existente (donaciones puede reintentar la creación). */
    public PerfilIncentivo crearPerfilIncentivo(UUID idPersona, CategoriaDonante categoriaInicial, Mision misionInicial) {
        return perfiles.findById(idPersona)
            .orElseGet(() -> perfiles.save(new PerfilIncentivo(idPersona, categoriaInicial, misionInicial, true)));
    }

    public PerfilIncentivo guardar(PerfilIncentivo perfil) {
        return perfiles.save(perfil);
    }

    public void eliminarPerfilIncentivo(UUID idPersona) {
        perfiles.deleteById(idPersona);
    }

    public PerfilIncentivo getPerfilIncentivo(UUID idPersona) {
        return perfiles.findById(idPersona)
            .orElseThrow(() -> new IllegalArgumentException("No existe un perfil incentivo para la persona " + idPersona));
    }

    public List<PerfilIncentivo> getPerfilesIncentivos() {
        return perfiles.findAll();
    }

    public PerfilIncentivo configurarVisibilidadInsignias(UUID idPersona, boolean visible) {
        PerfilIncentivo perfil = getPerfilIncentivo(idPersona);
        perfil.configurarVisibilidadInsignias(visible);
        return perfiles.save(perfil);
    }

    public List<String> getInsignias(UUID idPersona) {
        PerfilIncentivo perfil = getPerfilIncentivo(idPersona);
        return perfil.getInsigniasObtenidas().stream()
            .map(insignia -> insignia.getTextoDescriptivo())
            .toList();
    }
}
