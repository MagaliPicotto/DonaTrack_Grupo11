package com.donaciones.serviciodonacionesydonantes.donaciones.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.repositories.AsignacionRepository;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.plugins.notificaciones.NotificacionClient;

/**
 * Al iniciar una ruta avisa a las entidades y a las personas donantes de esas donaciones que salieron, con el link al
 * mapa para seguir la entrega. Un mensaje por entidad y uno por donante (aunque tengan varias donaciones en el camión).
 */
@Service
public class AvisadorInicioRuta {

    private static final Logger log = LoggerFactory.getLogger(AvisadorInicioRuta.class);

    private final NotificacionClient notificaciones;
    private final AsignacionRepository asignaciones;
    private final String urlFront;

    public AvisadorInicioRuta(NotificacionClient notificaciones, AsignacionRepository asignaciones,
                              @Value("${app.front.url:http://localhost:8085}") String urlFront) {
        this.notificaciones = notificaciones;
        this.asignaciones = asignaciones;
        this.urlFront = urlFront.endsWith("/") ? urlFront.substring(0, urlFront.length() - 1) : urlFront;
    }

    @Transactional(readOnly = true)
    public void alIniciarRuta(List<UUID> idsDonaciones, String patente) {
        if (idsDonaciones.isEmpty()) {
            return;
        }
        Map<UUID, EntidadBeneficiaria> entidades = new LinkedHashMap<>();
        Map<UUID, List<String>> codigosPorEntidad = new LinkedHashMap<>();
        Map<UUID, Donante> donantes = new LinkedHashMap<>();
        Map<UUID, List<String>> codigosPorDonante = new LinkedHashMap<>();

        for (Asignacion asignacion : asignaciones.buscarPorDonaciones(idsDonaciones)) {
            String codigo = codigo(asignacion.getDonacion().getId());
            EntidadBeneficiaria entidad = asignacion.getEntidad();
            entidades.putIfAbsent(entidad.getId(), entidad);
            codigosPorEntidad.computeIfAbsent(entidad.getId(), k -> new ArrayList<>()).add(codigo);
            Donante donante = asignacion.getDonacion().getDonacion().getDonante();
            donantes.putIfAbsent(donante.getId(), donante);
            codigosPorDonante.computeIfAbsent(donante.getId(), k -> new ArrayList<>()).add(codigo);
        }

        entidades.forEach((id, entidad) -> avisar(() -> entidad.notificar(notificaciones,
                mensaje("Hay donaciones en camino hacia tu entidad", codigosPorEntidad.get(id), patente, "/entidad"))));
        donantes.forEach((id, donante) -> avisar(() -> donante.notificar(notificaciones,
                mensaje("Tu donación salió hacia la entidad", codigosPorDonante.get(id), patente, "/donante"))));
        log.info("Inicio de ruta {}: avisadas {} entidades y {} donantes.", patente, entidades.size(), donantes.size());
    }

    /** "… (D-1234ABCD, D-…) en el camión AB123CD. Seguí la entrega en el mapa: <link>". */
    String mensaje(String inicio, List<String> codigos, String patente, String panel) {
        String link = urlFront + panel + "/seguimiento" + (codigos.size() == 1 ? "/" + codigos.get(0) : "");
        return inicio + " (" + String.join(", ", codigos) + ") en el camión " + patente
                + ". Seguí la entrega en el mapa: " + link;
    }

    /** Código corto que muestran las pantallas: D- y los primeros 8 caracteres del id. */
    static String codigo(UUID id) {
        return "D-" + id.toString().substring(0, 8).toUpperCase();
    }

    /** Si falla un aviso, los demás salen igual y la ruta queda iniciada. */
    private void avisar(Runnable aviso) {
        try {
            aviso.run();
        } catch (RuntimeException e) {
            log.warn("No se pudo avisar el inicio de la ruta: {}", e.getMessage());
        }
    }
}
