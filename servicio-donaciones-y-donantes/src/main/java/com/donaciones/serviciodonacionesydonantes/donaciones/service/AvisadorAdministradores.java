package com.donaciones.serviciodonacionesydonantes.donaciones.service;

import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.ClienteAutenticacion;
import com.donaciones.serviciodonacionesydonantes.plugins.notificaciones.NotificacionClient;

/**
 * Avisos por mail a las personas administradoras (sus emails los tiene autenticación). Si falla, solo queda en el
 * log: no frena la operación que lo dispara.
 */
@Service
public class AvisadorAdministradores {

    private static final Logger log = LoggerFactory.getLogger(AvisadorAdministradores.class);

    private final ClienteAutenticacion autenticacion;
    private final NotificacionClient notificaciones;

    public AvisadorAdministradores(ClienteAutenticacion autenticacion, NotificacionClient notificaciones) {
        this.autenticacion = autenticacion;
        this.notificaciones = notificaciones;
    }

    /** Entrega no satisfactoria: se avisa a la entidad, al donante y a las personas administradoras (TP, E3). */
    public void alFallarEntrega(List<UUID> idsDonaciones, String justificacion) {
        if (idsDonaciones == null || idsDonaciones.isEmpty()) {
            return;
        }
        String cuales = idsDonaciones.size() == 1
            ? "la donación " + idsDonaciones.get(0)
            : idsDonaciones.size() + " donaciones (" + String.join(", ", idsDonaciones.stream().map(UUID::toString).toList()) + ")";
        String mensaje = "Entrega fallida: no se pudo concretar la entrega de " + cuales + ". Motivo: " + justificacion
            + ". Revisala en Entregas fallidas para devolverla al depósito.";

        List<String> emails = autenticacion.emailsDeAdmins();
        int avisados = 0;
        for (String email : emails) {
            try {
                notificaciones.enviarMail(email, mensaje);
                avisados++;
            } catch (RuntimeException e) {
                log.warn("No se pudo avisar a un administrador de la entrega fallida: {}", e.getClass().getSimpleName());
            }
        }
        log.info("Entrega fallida de {} donaciones avisada a {} de {} administradores", idsDonaciones.size(), avisados,
            emails.size());
    }
}
