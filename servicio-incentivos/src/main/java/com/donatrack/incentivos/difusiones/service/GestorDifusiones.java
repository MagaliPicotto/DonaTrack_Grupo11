package com.donatrack.incentivos.difusiones.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.donatrack.incentivos.difusiones.client.ClienteServicioDifusiones;
import com.donatrack.incentivos.difusiones.dominio.EstadoPublicacionHito;
import com.donatrack.incentivos.difusiones.dominio.PublicacionHito;
import com.donatrack.incentivos.difusiones.dominio.RedSocial;
import com.donatrack.incentivos.difusiones.repository.PublicacionHitoRepository;
import com.donatrack.incentivos.donaciones.client.ClienteServicioDonaciones;
import com.donatrack.incentivos.donaciones.dominio.PersonaDonante;
import com.donatrack.incentivos.misiones.dominio.Insignia;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;

@Service
public class GestorDifusiones {

    private static final Logger log = LoggerFactory.getLogger(GestorDifusiones.class);

    private final PublicacionHitoRepository hitos;
    private final ClienteServicioDonaciones clienteServicioDonaciones;
    private final ClienteServicioDifusiones clienteServicioDifusiones;

    public GestorDifusiones(
        PublicacionHitoRepository hitos,
        ClienteServicioDonaciones clienteServicioDonaciones,
        ClienteServicioDifusiones clienteServicioDifusiones
    ) {
        this.hitos = hitos;
        this.clienteServicioDonaciones = clienteServicioDonaciones;
        this.clienteServicioDifusiones = clienteServicioDifusiones;
    }

    PublicacionHito crearPublicacionHito(PerfilIncentivo perfil, Mision mision, Insignia insignia, RedSocial redSocial) {
        PublicacionHito publicacion = new PublicacionHito(
            perfil,
            mision,
            insignia,
            null,
            null,
            null,
            null,
            EstadoPublicacionHito.PENDIENTE,
            LocalDateTime.now(),
            null,
            null,
            redSocial
        );
        PersonaDonante persona = perfil == null || perfil.getIdPersona() == null
            ? null
            : clienteServicioDonaciones.obtenerPersona(perfil.getIdPersona());
        String nombreDonante = persona == null ? null : persona.getNombreVisible();
        publicacion.generarPromptImagen(nombreDonante);
        publicacion.generarDescripcionPublicacion(nombreDonante);
        return hitos.save(publicacion);
    }

    public PublicacionHito publicarHito(PerfilIncentivo perfil, Mision mision, RedSocial redSocial) {
        if (mision == null || mision.getInsignia() == null) {
            return null;
        }

        PublicacionHito publicacion = crearPublicacionHito(
            perfil,
            mision,
            mision.getInsignia(),
            redSocial
        );

        // Si n8n falla, la insignia ya se ganó igual: la publicación queda en ERROR para reintentarla.
        EstadoPublicacionHito estadoTrasEnvio = EstadoPublicacionHito.ENVIADA_A_N8N;
        String mensajeError = null;
        try {
            clienteServicioDifusiones.enviarN8NHito(publicacion);
            log.info("Difusión del hito {} (misión {}, red {}) enviada a n8n", publicacion.getId(), mision.getId(), redSocial);
        } catch (RuntimeException e) {
            estadoTrasEnvio = EstadoPublicacionHito.ERROR;
            mensajeError = "No se pudo enviar a n8n: " + e.getMessage();
            log.error("No se pudo enviar a n8n la difusión del hito {}: {}", publicacion.getId(), e.getClass().getSimpleName());
        }

        // n8n responde al webhook recién al final de su flujo, después de llamar a los callbacks
        // (imagen y resultado). Se relee la publicación para no pisar con esta copia lo que ya guardaron.
        PublicacionHito actual = buscarPublicacion(publicacion.getId());
        // Si n8n falló después de subir la imagen, el callback del resultado nunca llega.
        boolean quedaSinResultado = mensajeError != null && actual.getEstado() == EstadoPublicacionHito.IMAGEN_GENERADA;
        if (actual.getEstado() != EstadoPublicacionHito.PENDIENTE && !quedaSinResultado) {
            return actual;
        }
        actual.setEstado(estadoTrasEnvio);
        actual.setMensajeError(mensajeError);
        return hitos.save(actual);
    }

    public PublicacionHito registrarImagenGenerada(UUID idHito, String imagenUrl) {
        PublicacionHito publicacion = buscarPublicacion(idHito);
        publicacion.registrarImagenGenerada(imagenUrl);
        return hitos.save(publicacion);
    }

    public PublicacionHito registrarResultadoPublicacion(
        UUID idHito,
        String urlPublicacion,
        EstadoPublicacionHito estado,
        String mensajeError
    ) {
        PublicacionHito publicacion = buscarPublicacion(idHito);
        publicacion.registrarResultadoPublicacion(estado, mensajeError, urlPublicacion);
        log.info("Resultado de la publicación del hito {}: {}", idHito, estado);
        return hitos.save(publicacion);
    }

    public PublicacionHito buscarPublicacion(UUID idHito) {
        return hitos.findById(idHito)
            .orElseThrow(() -> new IllegalArgumentException("No existe una publicacion con id " + idHito));
    }

    public List<PublicacionHito> getHitos() {
        return hitos.findAllByOrderByFechaCreacionAsc();
    }
}
