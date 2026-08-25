package com.donatrack.incentivos.difusiones.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.donatrack.incentivos.difusiones.client.ClienteServicioDifusiones;
import com.donatrack.incentivos.difusiones.dominio.EstadoPublicacionHito;
import com.donatrack.incentivos.difusiones.dominio.PublicacionHito;
import com.donatrack.incentivos.difusiones.dominio.RedSocial;
import com.donatrack.incentivos.donaciones.client.ClienteServicioDonaciones;
import com.donatrack.incentivos.donaciones.dominio.PersonaDonante;
import com.donatrack.incentivos.misiones.dominio.Insignia;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;

@Service
public class GestorDifusiones {

    private final List<PublicacionHito> hitos = new ArrayList<>();
    private final ClienteServicioDonaciones clienteServicioDonaciones;
    private final ClienteServicioDifusiones clienteServicioDifusiones;

    public GestorDifusiones(
        ClienteServicioDonaciones clienteServicioDonaciones,
        ClienteServicioDifusiones clienteServicioDifusiones
    ) {
        this.clienteServicioDonaciones = clienteServicioDonaciones;
        this.clienteServicioDifusiones = clienteServicioDifusiones;
    }

    private PublicacionHito crearPublicacionHito(PerfilIncentivo perfil, Mision mision, Insignia insignia, RedSocial redSocial) {
        PublicacionHito publicacion = new PublicacionHito(
            siguienteNumero(),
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
        PersonaDonante persona = perfil == null || perfil.getDocumento() == null
            ? null
            : clienteServicioDonaciones.obtenerPersona(perfil.getDocumento());
        String nombre = persona == null ? null : persona.getNombre();
        String apellido = persona == null ? null : persona.getApellido();
        publicacion.generarPromptImagen(nombre, apellido);
        publicacion.generarDescripcionPublicacion(nombre, apellido);
        hitos.add(publicacion);
        return publicacion;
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
        clienteServicioDifusiones.enviarN8NHito(publicacion);
        return publicacion;
    }

    public PublicacionHito registrarImagenGenerada(int numeroHito, String imagenUrl) {
        PublicacionHito publicacion = buscarPublicacion(numeroHito);
        publicacion.setImagenGeneradaUrl(imagenUrl);
        publicacion.setEstado(EstadoPublicacionHito.IMAGEN_GENERADA);
        publicacion.setMensajeError(null);
        return publicacion;
    }

    public PublicacionHito registrarResultadoPublicacion(
        int numeroHito,
        String urlPublicacion,
        EstadoPublicacionHito estado,
        String mensajeError
    ) {
        PublicacionHito publicacion = buscarPublicacion(numeroHito);
        publicacion.setUrlPublicacion(urlPublicacion);
        publicacion.setEstado(estado);
        publicacion.setMensajeError(mensajeError);

        if (EstadoPublicacionHito.PUBLICADA.equals(estado)) {
            publicacion.setFechaPublicacion(LocalDateTime.now());
            publicacion.setMensajeError(null);
        }

        return publicacion;
    }

    public PublicacionHito buscarPublicacion(int numeroHito) {
        return hitos.stream()
            .filter(hito -> hito.getNumero() == numeroHito)
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("No existe una publicacion con numero " + numeroHito));
    }

    public List<PublicacionHito> getHitos() {
        return List.copyOf(hitos);
    }

    private int siguienteNumero() {
        return hitos.size() + 1;
    }
}
