package com.donatrack.incentivos.misiones.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.donatrack.incentivos.difusiones.dominio.RedSocial;
import com.donatrack.incentivos.difusiones.service.GestorDifusiones;
import com.donatrack.incentivos.donaciones.client.ClienteServicioDonaciones;
import com.donatrack.incentivos.donaciones.dominio.ContactoDonante;
import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.donaciones.dominio.PersonaDonante;
import com.donatrack.incentivos.misiones.dominio.CatalogoMisiones;
import com.donatrack.incentivos.misiones.dominio.CategoriaDonante;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.misiones.dominio.MisionAsignada;
import com.donatrack.incentivos.misiones.dto.EstadoMisionActualResponse;
import com.donatrack.incentivos.notificaciones.client.ClienteServicioNotificaciones;
import com.donatrack.incentivos.perfil.dominio.Documento;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;
import com.donatrack.incentivos.perfil.service.GestorPerfilesIncentivoService;

@Service
public class GestorMisionesService {

    private final CatalogoMisiones catalogoMisiones;
    private final GestorPerfilesIncentivoService gestorPerfilesIncentivoService;
    private final ClienteServicioDonaciones clienteDonaciones;
    private final ClienteServicioNotificaciones clienteServicioNotificaciones;
    private final GestorDifusiones gestorDifusiones;

    public GestorMisionesService(
        CatalogoMisiones catalogoMisiones,
        GestorPerfilesIncentivoService gestorPerfilesIncentivoService,
        ClienteServicioDonaciones clienteDonaciones,
        ClienteServicioNotificaciones clienteServicioNotificaciones,
        GestorDifusiones gestorDifusiones
    ) {
        this.catalogoMisiones = catalogoMisiones;
        this.gestorPerfilesIncentivoService = gestorPerfilesIncentivoService;
        this.clienteDonaciones = clienteDonaciones;
        this.clienteServicioNotificaciones = clienteServicioNotificaciones;
        this.gestorDifusiones = gestorDifusiones;
    }

    @Scheduled(cron = "${app.progreso.cron}")
    public void actualizarProgresoMisionesPeriodico() {
        for (PerfilIncentivo perfil : gestorPerfilesIncentivoService.getPerfilesIncentivos()) {
            actualizarProgresoMisionActual(perfil.getDocumento());
        }
    }

    public EstadoMisionActualResponse actualizarProgresoMisionActual(Documento documento) {
        PerfilIncentivo perfil = gestorPerfilesIncentivoService.getPerfilIncentivo(documento);
        HistorialDonaciones historial = clienteDonaciones.obtenerDonacionesPersona(documento, null, null);
        MisionAsignada misionAsignada = perfil.getMisionActual();
        Mision mision = misionAsignada.getMision();
        misionAsignada.medirProgreso(historial);

        if (mision.estaCompleta(historial, misionAsignada)) {
            CategoriaDonante categoriaAnterior = perfil.getCategoria();
            perfil.completarMisionActual(LocalDate.now());
            notificar(
                documento,
                "Completaste la mision " + mision.getDescripcion()
                    + " y ganaste la insignia " + mision.getInsignia().getTextoDescriptivo()
            );
            difundirHito(perfil, mision);
            avanzarMision(perfil);

            if (!perfil.getCategoria().getNombre().equals(categoriaAnterior.getNombre())) {
                notificar(
                    documento,
                    "Cambiaste a la categoria: " + perfil.getCategoria().getNombre().name()
                );
            }
        }

        return construirEstadoMisionActual(misionAsignada, historial);
    }

    public List<Mision> getMisionesDisponibles(Documento documento) {
        PerfilIncentivo perfil = gestorPerfilesIncentivoService.getPerfilIncentivo(documento);

        return perfil.getCategoria().getMisiones().stream()
            .filter(mision -> perfil.getMisionesCompletadas().stream()
                .noneMatch(completada -> completada.getMision().equals(mision)))
            .toList();
    }

    public EstadoMisionActualResponse getEstadoMisionActual(Documento documento) {
        PerfilIncentivo perfil = gestorPerfilesIncentivoService.getPerfilIncentivo(documento);
        HistorialDonaciones historial = clienteDonaciones.obtenerDonacionesPersona(documento, null, null);
        MisionAsignada misionAsignada = perfil.getMisionActual();

        return construirEstadoMisionActual(misionAsignada, historial);
    }

    private void notificar(Documento documento, String mensaje) {
        PersonaDonante persona = clienteDonaciones.obtenerPersona(documento);
        ContactoDonante contacto = obtenerContactoParaNotificacion(persona);

        if (contacto == null || contacto.getTipo() == null || contacto.getDetalle() == null || contacto.getDetalle().isBlank()) {
            return;
        }

        clienteServicioNotificaciones.enviarNotificacion(contacto.getTipo(), contacto.getDetalle(), mensaje);
    }

    private ContactoDonante obtenerContactoParaNotificacion(PersonaDonante persona) {
        if (persona == null || persona.getContactos() == null || persona.getContactos().isEmpty()) {
            return null;
        }

        return persona.getContactos().stream()
            .filter(contacto -> Boolean.TRUE.equals(contacto.getEsPredeterminado()))
            .findFirst()
            .orElse(persona.getContactos().get(0));
    }

    private void difundirHito(PerfilIncentivo perfil, Mision mision) {
        gestorDifusiones.publicarHito(perfil, mision, RedSocial.INSTAGRAM);
    }

    private EstadoMisionActualResponse construirEstadoMisionActual(MisionAsignada misionAsignada, HistorialDonaciones historial) {
        Mision mision = misionAsignada.getMision();
        return new EstadoMisionActualResponse(
            mision.getDescripcion(),
            mision.getInsignia().getTextoDescriptivo(),
            mision.objetivo(),
            mision.medirProgreso(historial, misionAsignada),
            mision.estaCompleta(historial, misionAsignada)
        );
    }

    private void avanzarMision(PerfilIncentivo perfil) {
        Mision siguienteMision = perfil.getCategoria().siguienteMision(perfil.getMisionActual().getMision());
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
}
