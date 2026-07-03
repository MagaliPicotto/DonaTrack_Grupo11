package com.donatrack.incentivos.misiones.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;

import com.donatrack.incentivos.donaciones.client.ClienteServicioDonaciones;
import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.misiones.dominio.CatalogoMisiones;
import com.donatrack.incentivos.misiones.dominio.CategoriaDonante;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.misiones.dto.EstadoMisionActualResponse;
import com.donatrack.incentivos.notificaciones.client.ClienteServicioNotificaciones;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivoDonante;
import com.donatrack.incentivos.perfil.service.GestorPerfilesIncentivoService;

@Service
public class GestorMisionesService {

    private final CatalogoMisiones catalogoMisiones;
    private final GestorPerfilesIncentivoService gestorPerfilesIncentivoService;
    private final ClienteServicioDonaciones clienteDonaciones;
    private final ClienteServicioNotificaciones clienteServicioNotificaciones;

    public GestorMisionesService(
        CatalogoMisiones catalogoMisiones,
        GestorPerfilesIncentivoService gestorPerfilesIncentivoService,
        ClienteServicioDonaciones clienteDonaciones,
        ClienteServicioNotificaciones clienteServicioNotificaciones
    ) {
        this.catalogoMisiones = catalogoMisiones;
        this.gestorPerfilesIncentivoService = gestorPerfilesIncentivoService;
        this.clienteDonaciones = clienteDonaciones;
        this.clienteServicioNotificaciones = clienteServicioNotificaciones;
    }

    public EstadoMisionActualResponse actualizarEstadoMisionActual(Long idDonante) {
        PerfilIncentivoDonante perfil = gestorPerfilesIncentivoService.getPerfilIncentivo(idDonante);
        HistorialDonaciones historial = clienteDonaciones.obtenerDonacionesDonante(idDonante, null, null);
        Mision mision = perfil.getMisionActual();

        if (mision.estaCompleta(historial)) {
            CategoriaDonante categoriaAnterior = perfil.getCategoria();
            perfil.completarMisionActual(LocalDate.now());
            notificarDonante(
                idDonante,
                "Completaste la mision " + mision.getDescripcion()
                    + " y ganaste la insignia " + mision.getInsignia().getTextoDescriptivo()
            );
            avanzarMision(perfil);

            if (!perfil.getCategoria().getNombre().equals(categoriaAnterior.getNombre())) {
                notificarDonante(
                    idDonante,
                    "Cambiaste a la categoria: " + perfil.getCategoria().getNombre().name()
                );
            }
        }

        return construirEstadoMisionActual(mision, historial);
    }

    public List<Mision> getMisionesDisponibles(Long idDonante) {
        PerfilIncentivoDonante perfil = gestorPerfilesIncentivoService.getPerfilIncentivo(idDonante);

        return perfil.getCategoria().getMisiones().stream()
            .filter(mision -> perfil.getMisionesCompletadas().stream()
                .noneMatch(completada -> completada.getMision().equals(mision)))
            .toList();
    }

    public EstadoMisionActualResponse getEstadoMisionActual(Long idDonante) {
        PerfilIncentivoDonante perfil = gestorPerfilesIncentivoService.getPerfilIncentivo(idDonante);
        HistorialDonaciones historial = clienteDonaciones.obtenerDonacionesDonante(idDonante, null, null);
        Mision mision = perfil.getMisionActual();

        return construirEstadoMisionActual(mision, historial);
    }

    private EstadoMisionActualResponse construirEstadoMisionActual(Mision mision, HistorialDonaciones historial) {
        return new EstadoMisionActualResponse(
            mision.getDescripcion(),
            mision.getInsignia().getTextoDescriptivo(),
            mision.objetivo(),
            mision.medirProgreso(historial),
            mision.estaCompleta(historial)
        );
    }

    private void avanzarMision(PerfilIncentivoDonante perfil) {
        Mision siguienteMision = perfil.getCategoria().siguienteMision(perfil.getMisionActual());
        if (siguienteMision != null) {
            perfil.asignarNuevaMision(siguienteMision);
            return;
        }

        if (perfil.getCategoria().categoriaCompleta(perfil.getMisionesCompletadas())) {
            CategoriaDonante siguienteCategoria = catalogoMisiones.siguienteCategoria(perfil.getCategoria());
            if (siguienteCategoria != null) {
                perfil.pasarCategoria(siguienteCategoria);
                perfil.asignarNuevaMision(siguienteCategoria.primeraMision());
                return;
            }
        }

        perfil.asignarNuevaMision(null);
    }

    private void notificarDonante(Long idDonante, String mensaje) {
        var contacto = clienteDonaciones.obtenerContactoPredeterminado(idDonante);
        clienteServicioNotificaciones.enviarNotificacion(contacto.tipo(), contacto.detalle(), mensaje);
    }
}
