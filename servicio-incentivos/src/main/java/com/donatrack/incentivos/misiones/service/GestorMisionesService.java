package com.donatrack.incentivos.misiones.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;
import com.donatrack.incentivos.perfil.service.GestorPerfilesIncentivoService;

@Service
public class GestorMisionesService {

    private static final Logger log = LoggerFactory.getLogger(GestorMisionesService.class);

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
        long inicio = System.currentTimeMillis();
        List<PerfilIncentivo> perfiles = gestorPerfilesIncentivoService.getPerfilesIncentivos();
        log.info("Inicio de la actualización periódica de progreso de misiones: {} perfiles", perfiles.size());
        int fallidos = 0;
        for (PerfilIncentivo perfil : perfiles) {
            // Un perfil que falla (p. ej. su donante ya no existe en donaciones) no corta al resto.
            try {
                actualizarProgresoMisionActual(perfil.getIdPersona());
            } catch (RuntimeException e) {
                fallidos++;
                log.warn("No se pudo actualizar el progreso del perfil {}: {}", perfil.getIdPersona(), e.getMessage());
            }
        }
        log.info("Fin de la actualización periódica de progreso de misiones: {} perfiles, {} fallidos, {} ms",
            perfiles.size(), fallidos, System.currentTimeMillis() - inicio);
    }

    public EstadoMisionActualResponse actualizarProgresoMisionActual(UUID idPersona) {
        PerfilIncentivo perfil = gestorPerfilesIncentivoService.getPerfilIncentivo(idPersona);
        HistorialDonaciones historial = clienteDonaciones.obtenerDonacionesPersona(idPersona, null, null);
        MisionAsignada misionAsignada = perfil.getMisionActual();
        if (misionAsignada == null) {
            // Ya completó todas las misiones del catálogo.
            return null;
        }
        Mision mision = misionAsignada.getMision();
        int progresoAnterior = misionAsignada.getProgreso();
        int progresoNuevo = misionAsignada.medirProgreso(historial);
        List<String> mensajes = mision.mensajesPorCambioDeProgreso(progresoAnterior, progresoNuevo);
        if (!mensajes.isEmpty()) {
            // Se guarda antes de notificar: si falla el envío, el progreso nuevo queda persistido y no se avisa de nuevo.
            gestorPerfilesIncentivoService.guardar(perfil);
            mensajes.forEach(mensaje -> notificar(idPersona, mensaje));
        }

        if (!mision.estaCompleta(historial, misionAsignada)) {
            gestorPerfilesIncentivoService.guardar(perfil);
        } else {
            CategoriaDonante categoriaAnterior = perfil.getCategoria();
            perfil.completarMisionActual(LocalDateTime.now());
            avanzarMision(perfil, mision);
            // Se guarda antes de notificar: si falla una notificación, la misión igual queda completada.
            perfil = gestorPerfilesIncentivoService.guardar(perfil);
            log.info("Misión {} cumplida por la persona {}: insignia {} otorgada",
                mision.getId(), idPersona, mision.getInsignia().getId());

            notificar(
                idPersona,
                "Completaste la mision " + mision.getDescripcion()
                    + " y ganaste la insignia " + mision.getInsignia().getTextoDescriptivo()
            );
            difundirHito(perfil, mision);

            if (!perfil.getCategoria().getNombre().equals(categoriaAnterior.getNombre())) {
                log.info("La persona {} cambió de categoría: {} -> {}",
                    idPersona, categoriaAnterior.getNombre(), perfil.getCategoria().getNombre());
                notificar(
                    idPersona,
                    "Cambiaste a la categoria: " + perfil.getCategoria().getNombre().name()
                );
            }
        }

        return construirEstadoMisionActual(misionAsignada, historial);
    }

    public List<Mision> getMisionesDisponibles(UUID idPersona) {
        PerfilIncentivo perfil = gestorPerfilesIncentivoService.getPerfilIncentivo(idPersona);

        return perfil.getCategoria().getMisiones().stream()
            .filter(mision -> perfil.getMisionesCompletadas().stream()
                .noneMatch(completada -> completada.getMision().equals(mision)))
            .toList();
    }

    public EstadoMisionActualResponse getEstadoMisionActual(UUID idPersona) {
        PerfilIncentivo perfil = gestorPerfilesIncentivoService.getPerfilIncentivo(idPersona);
        HistorialDonaciones historial = clienteDonaciones.obtenerDonacionesPersona(idPersona, null, null);
        MisionAsignada misionAsignada = perfil.getMisionActual();

        return construirEstadoMisionActual(misionAsignada, historial);
    }

    private void notificar(UUID idPersona, String mensaje) {
        PersonaDonante persona = clienteDonaciones.obtenerPersona(idPersona);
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
        if (misionAsignada == null) {
            return null;
        }
        Mision mision = misionAsignada.getMision();
        return new EstadoMisionActualResponse(
            mision.getDescripcion(),
            mision.getInsignia().getTextoDescriptivo(),
            mision.objetivo(),
            mision.medirProgreso(historial, misionAsignada),
            mision.estaCompleta(historial, misionAsignada)
        );
    }

    private void avanzarMision(PerfilIncentivo perfil, Mision misionCompletada) {
        Mision siguienteMision = perfil.getCategoria().siguienteMision(misionCompletada);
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
