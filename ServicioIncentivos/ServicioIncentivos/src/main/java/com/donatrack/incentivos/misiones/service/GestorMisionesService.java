package com.donatrack.incentivos.misiones.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;

import com.donatrack.incentivos.estadisticas.dominio.HistorialDonaciones;
import com.donatrack.incentivos.misiones.dominio.CatalogoMisiones;
import com.donatrack.incentivos.misiones.dominio.CategoriaDonante;
import com.donatrack.incentivos.misiones.dominio.EstadoMisionActual;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivoDonante;
import com.donatrack.incentivos.perfil.service.GestorPerfilesIncentivoService;
import com.donatrack.incentivos.shared.client.ClienteDonaciones;

@Service
public class GestorMisionesService {

    private final CatalogoMisiones catalogoMisiones;
    private final GestorPerfilesIncentivoService gestorPerfilesIncentivoService;
    private final ClienteDonaciones clienteDonaciones;

    public GestorMisionesService(
        CatalogoMisiones catalogoMisiones,
        GestorPerfilesIncentivoService gestorPerfilesIncentivoService,
        ClienteDonaciones clienteDonaciones
    ) {
        this.catalogoMisiones = catalogoMisiones;
        this.gestorPerfilesIncentivoService = gestorPerfilesIncentivoService;
        this.clienteDonaciones = clienteDonaciones;
    }

    public EstadoMisionActual actualizarEstadoMisionActual(Long idDonante) {
        PerfilIncentivoDonante perfil = gestorPerfilesIncentivoService.getPerfilIncentivo(idDonante);
        HistorialDonaciones historial = clienteDonaciones.obtenerDonacionesDonante(idDonante, null, null);
        Mision mision = perfil.getMisionActual();

        if (mision.estaCompleta(historial)) {
            perfil.completarMisionActual(LocalDate.now());
            avanzarPerfil(perfil);
        }

        return new EstadoMisionActual(
            mision,
            mision.medirProgreso(historial),
            mision.objetivo(),
            mision.estaCompleta(historial)
        );
    }

    public List<Mision> getMisionesDisponibles(Long idDonante) {
        PerfilIncentivoDonante perfil = gestorPerfilesIncentivoService.getPerfilIncentivo(idDonante);

        return perfil.getCategoria().getMisiones().stream()
            .filter(mision -> perfil.getMisionesCompletadas().stream()
                .noneMatch(completada -> completada.getMision().equals(mision)))
            .toList();
    }

    public EstadoMisionActual getEstadoMisionActual(Long idDonante) {
        PerfilIncentivoDonante perfil = gestorPerfilesIncentivoService.getPerfilIncentivo(idDonante);
        HistorialDonaciones historial = clienteDonaciones.obtenerDonacionesDonante(idDonante, null, null);
        Mision mision = perfil.getMisionActual();

        return new EstadoMisionActual(
            mision,
            mision.medirProgreso(historial),
            mision.objetivo(),
            mision.estaCompleta(historial)
        );
    }

    private void avanzarPerfil(PerfilIncentivoDonante perfil) {
        Mision siguienteMision = perfil.getCategoria().siguienteMision(perfil.getMisionActual());
        if (siguienteMision != null) {
            perfil.asignarNuevaMision(siguienteMision);
            return;
        }

        if (perfil.getCategoria().categoriaCompleta(perfil.getMisionesCompletadas())) {
            CategoriaDonante siguienteCategoria = catalogoMisiones.siguienteCategoria(perfil.getCategoria().getNombre());
            if (siguienteCategoria != null) {
                perfil.pasarCategoria(siguienteCategoria);
                perfil.asignarNuevaMision(siguienteCategoria.getMisiones().get(0));
                return;
            }
        }

        perfil.asignarNuevaMision(null);
    }
}
