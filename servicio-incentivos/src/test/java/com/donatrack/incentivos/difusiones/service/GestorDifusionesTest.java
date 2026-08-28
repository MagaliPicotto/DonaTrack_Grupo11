package com.donatrack.incentivos.difusiones.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;

import org.junit.jupiter.api.Test;

import com.donatrack.incentivos.difusiones.client.ClienteServicioDifusiones;
import com.donatrack.incentivos.difusiones.dominio.EstadoPublicacionHito;
import com.donatrack.incentivos.difusiones.dominio.RedSocial;
import com.donatrack.incentivos.donaciones.client.ClienteServicioDonaciones;
import com.donatrack.incentivos.donaciones.dominio.PersonaDonante;
import com.donatrack.incentivos.misiones.dominio.CatalogoMisiones;
import com.donatrack.incentivos.perfil.dominio.Documento;
import com.donatrack.incentivos.perfil.dominio.TipoDocumento;
import com.donatrack.incentivos.perfil.service.GestorPerfilesIncentivoService;

class GestorDifusionesTest {

    private final ClienteServicioDonaciones clienteServicioDonaciones = new ClienteServicioDonaciones() {
        @Override
        public com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones obtenerDonacionesPersona(
            Documento documento,
            java.time.LocalDate desde,
            java.time.LocalDate hasta
        ) {
            return new com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones(java.util.List.of());
        }

        @Override
        public PersonaDonante obtenerPersona(Documento documento) {
            return new PersonaDonante(documento, "Juan", "Perez");
        }
    };

    private final ClienteServicioDifusiones clienteServicioDifusiones = publicacion -> {
        publicacion.setEstado(EstadoPublicacionHito.ENVIADA_A_N8N);
        publicacion.setMensajeError(null);
    };

    @Test
    void debeCrearPublicacionConPromptYDescripcion() {
        CatalogoMisiones catalogoMisiones = new CatalogoMisiones();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService();
        var categoriaInicial = catalogoMisiones.primeraCategoria();
        var perfil = perfiles.crearPerfilIncentivo(
            new Documento(TipoDocumento.DNI, "10"),
            categoriaInicial,
            categoriaInicial.primeraMision()
        );
        perfil.setMisionesCompletadas(new ArrayList<>());

        GestorDifusiones service = new GestorDifusiones(clienteServicioDonaciones, clienteServicioDifusiones);

        var publicacion = service.crearPublicacionHito(
            perfil,
            perfil.getMisionActual().getMision(),
            perfil.getMisionActual().obtenerInsignia(),
            RedSocial.INSTAGRAM
        );

        assertEquals(1, publicacion.getNumero());
        assertEquals(EstadoPublicacionHito.PENDIENTE, publicacion.getEstado());
        assertEquals("INSTAGRAM", publicacion.getRedSocial().name());
        assertEquals(true, publicacion.getTextoPromptImagen().contains("Juan Perez"));
        assertEquals(true, publicacion.getDescripcionPublicacion().contains("Juan Perez"));
    }

    @Test
    void debeActualizarEstadosDeLaPublicacion() {
        CatalogoMisiones catalogoMisiones = new CatalogoMisiones();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService();
        var categoriaInicial = catalogoMisiones.primeraCategoria();
        var perfil = perfiles.crearPerfilIncentivo(
            new Documento(TipoDocumento.DNI, "11"),
            categoriaInicial,
            categoriaInicial.primeraMision()
        );

        GestorDifusiones service = new GestorDifusiones(clienteServicioDonaciones, clienteServicioDifusiones);
        var publicacion = service.crearPublicacionHito(
            perfil,
            perfil.getMisionActual().getMision(),
            perfil.getMisionActual().obtenerInsignia(),
            RedSocial.INSTAGRAM
        );

        service.registrarImagenGenerada(publicacion.getNumero(), "http://localhost/imagen.png");
        assertEquals(EstadoPublicacionHito.IMAGEN_GENERADA, service.buscarPublicacion(publicacion.getNumero()).getEstado());

        service.registrarResultadoPublicacion(
            publicacion.getNumero(),
            "http://instagram/post",
            EstadoPublicacionHito.PUBLICADA,
            null
        );

        var actualizada = service.buscarPublicacion(publicacion.getNumero());
        assertEquals(EstadoPublicacionHito.PUBLICADA, actualizada.getEstado());
        assertEquals("http://instagram/post", actualizada.getUrlPublicacion());
        assertNull(actualizada.getMensajeError());
    }
}
