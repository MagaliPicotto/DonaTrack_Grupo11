package com.donatrack.incentivos.perfil.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.donatrack.incentivos.excepciones.NoEncontradoException;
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

    /** Baja lógica: el perfil deja de usarse pero se conserva para los rankings y publicaciones anteriores. */
    public void eliminarPerfilIncentivo(UUID idPersona) {
        perfiles.findById(idPersona)
            .filter(PerfilIncentivo::estaActivo)
            .ifPresent(perfil -> {
                perfil.darDeBaja(LocalDateTime.now());
                perfiles.save(perfil);
            });
    }

    /** Solo perfiles activos: uno dado de baja se trata como inexistente. */
    public PerfilIncentivo getPerfilIncentivo(UUID idPersona) {
        return perfiles.findById(idPersona)
            .filter(PerfilIncentivo::estaActivo)
            .orElseThrow(() -> new NoEncontradoException("No existe un perfil incentivo para la persona " + idPersona));
    }

    /** Perfiles activos (los que participan del job de progreso y de los rankings). */
    public List<PerfilIncentivo> getPerfilesIncentivos() {
        return perfiles.findAll().stream()
            .filter(PerfilIncentivo::estaActivo)
            .toList();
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
