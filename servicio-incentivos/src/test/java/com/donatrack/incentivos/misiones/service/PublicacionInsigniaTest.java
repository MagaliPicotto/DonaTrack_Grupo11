package com.donatrack.incentivos.misiones.service;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executor;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.donatrack.incentivos.config.ServicioDifusionesProperties;
import com.donatrack.incentivos.difusiones.client.HttpClienteServicioDifusiones;
import com.donatrack.incentivos.difusiones.dominio.EstadoPublicacionHito;
import com.donatrack.incentivos.difusiones.dominio.PublicacionHito;
import com.donatrack.incentivos.difusiones.repository.PublicacionHitoRepositoryEnMemoria;
import com.donatrack.incentivos.difusiones.service.GestorDifusiones;
import com.donatrack.incentivos.donaciones.client.ClienteServicioDonaciones;
import com.donatrack.incentivos.donaciones.dominio.ContactoDonante;
import com.donatrack.incentivos.donaciones.dominio.DonacionResumen;
import com.donatrack.incentivos.donaciones.dominio.EstadoDonacion;
import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.donaciones.dominio.PersonaDonante;
import com.donatrack.incentivos.donaciones.dominio.TipoContacto;
import com.donatrack.incentivos.misiones.dominio.CatalogoMisiones;
import com.donatrack.incentivos.misiones.dominio.CatalogoMisionesDePrueba;
import com.donatrack.incentivos.perfil.dominio.Documento;
import com.donatrack.incentivos.perfil.dominio.TipoDocumento;
import com.donatrack.incentivos.perfil.repository.PerfilIncentivoRepositoryEnMemoria;
import com.donatrack.incentivos.perfil.service.GestorPerfilesIncentivoService;

// Verifica que al obtener una insignia se publique el hito en n8n con el pedido HTTP correcto.
// n8n se reemplaza por un servidor simulado (MockRestServiceServer) que valida lo que recibe.
class PublicacionInsigniaTest {

    private static final String WEBHOOK_N8N = "http://n8n.test/webhook/difusion-hito";

    private final UUID idPersona = new UUID(0, 30111222);
    private MockRestServiceServer n8n;
    private GestorPerfilesIncentivoService perfiles;
    private GestorDifusiones gestorDifusiones;

    private final ClienteServicioDonaciones donanteQueCompletaLaPrimeraMision = new ClienteServicioDonaciones() {
        @Override
        public HistorialDonaciones obtenerDonacionesPersona(UUID idPersona, LocalDate desde, LocalDate hasta) {
            YearMonth mesAnterior = YearMonth.now().minusMonths(1);
            YearMonth mesActual = YearMonth.now();
            return new HistorialDonaciones(List.of(
                new DonacionResumen("Ropa", 5, mesAnterior.atDay(10), EstadoDonacion.ENTREGADA, new Documento(TipoDocumento.CUIT, "10")),
                new DonacionResumen("Alimentos", 3, mesActual.atDay(10), EstadoDonacion.ENTREGADA, new Documento(TipoDocumento.CUIT, "11"))
            ));
        }

        @Override
        public PersonaDonante obtenerPersona(UUID idPersona) {
            return new PersonaDonante(
                idPersona,
                "Juan",
                "Perez",
                null,
                List.of(new ContactoDonante(TipoContacto.MAIL, "juan@mail.com", true))
            );
        }
    };

    private final ClienteServicioDonaciones donanteSinDonaciones = new ClienteServicioDonaciones() {
        @Override
        public HistorialDonaciones obtenerDonacionesPersona(UUID idPersona, LocalDate desde, LocalDate hasta) {
            return new HistorialDonaciones(List.of());
        }

        @Override
        public PersonaDonante obtenerPersona(UUID idPersona) {
            return new PersonaDonante(idPersona, "Juan", "Perez");
        }
    };

    @BeforeEach
    void setUp() {
        perfiles = new GestorPerfilesIncentivoService(new PerfilIncentivoRepositoryEnMemoria());
    }

    @Test
    void alObtenerLaInsigniaSePublicaElHitoEnN8N() {
        GestorMisionesService service = crearServicio(donanteQueCompletaLaPrimeraMision);

        n8n.expect(requestTo(WEBHOOK_N8N))
            .andExpect(method(HttpMethod.POST))
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.numeroPublicacion").isString())
            .andExpect(jsonPath("$.redSocial").value("INSTAGRAM"))
            .andExpect(jsonPath("$.textoPromptImagen").value(containsString("Juan Perez")))
            .andExpect(jsonPath("$.textoPromptImagen").value(containsString("Manos generosas")))
            .andExpect(jsonPath("$.descripcionPublicacion").value(
                "Felicitamos a Juan Perez por completar Primer gran aporte y alcanzar Manos generosas."))
            .andRespond(withSuccess());

        service.actualizarProgresoMisionActual(idPersona);

        n8n.verify();
        assertEquals(List.of("Manos generosas"), perfiles.getInsignias(idPersona));

        PublicacionHito publicacion = gestorDifusiones.buscarPublicacion(idPrimeraPublicacion());
        assertEquals(EstadoPublicacionHito.ENVIADA_A_N8N, publicacion.getEstado());
        assertEquals("Manos generosas", publicacion.getInsignia().getTextoDescriptivo());
    }

    @Test
    void laPublicacionTerminaPublicadaCuandoN8NInformaElResultado() {
        GestorMisionesService service = crearServicio(donanteQueCompletaLaPrimeraMision);
        n8n.expect(requestTo(WEBHOOK_N8N)).andRespond(withSuccess());
        service.actualizarProgresoMisionActual(idPersona);

        // n8n sube la imagen generada y después informa el resultado de la publicación (callbacks).
        gestorDifusiones.registrarImagenGenerada(idPrimeraPublicacion(), "http://incentivos/difusiones/imagenes/publicacion-1.png");
        assertEquals(EstadoPublicacionHito.IMAGEN_GENERADA, gestorDifusiones.buscarPublicacion(idPrimeraPublicacion()).getEstado());

        gestorDifusiones.registrarResultadoPublicacion(
            idPrimeraPublicacion(),
            "https://www.instagram.com/p/hito-1",
            EstadoPublicacionHito.PUBLICADA,
            null
        );

        PublicacionHito publicacion = gestorDifusiones.buscarPublicacion(idPrimeraPublicacion());
        assertEquals(EstadoPublicacionHito.PUBLICADA, publicacion.getEstado());
        assertEquals("https://www.instagram.com/p/hito-1", publicacion.getUrlPublicacion());
        assertEquals("http://incentivos/difusiones/imagenes/publicacion-1.png", publicacion.getImagenGeneradaUrl());
    }

    @Test
    void siN8NFallaLaInsigniaSeGanaIgualYLaPublicacionQuedaEnError() {
        GestorMisionesService service = crearServicio(donanteQueCompletaLaPrimeraMision);
        n8n.expect(requestTo(WEBHOOK_N8N)).andRespond(withServerError());

        service.actualizarProgresoMisionActual(idPersona);

        n8n.verify();
        assertEquals(List.of("Manos generosas"), perfiles.getInsignias(idPersona));
        assertEquals(
            "Donante constante",
            perfiles.getPerfilIncentivo(idPersona).getMisionActual().getMision().getDescripcion()
        );

        PublicacionHito publicacion = gestorDifusiones.buscarPublicacion(idPrimeraPublicacion());
        assertEquals(EstadoPublicacionHito.ERROR, publicacion.getEstado());
        assertTrue(publicacion.getMensajeError().startsWith("No se pudo enviar a n8n"));
    }

    @Test
    void siN8NFallaDespuesDeSubirLaImagenLaPublicacionQuedaEnError() {
        GestorMisionesService service = crearServicio(donanteQueCompletaLaPrimeraMision);
        // n8n sube la imagen (callback) y después falla al publicar en Instagram.
        n8n.expect(requestTo(WEBHOOK_N8N)).andRespond(request -> {
            gestorDifusiones.registrarImagenGenerada(idPrimeraPublicacion(), "http://incentivos/difusiones/imagenes/publicacion-1.png");
            return withServerError().createResponse(request);
        });

        service.actualizarProgresoMisionActual(idPersona);

        n8n.verify();
        PublicacionHito publicacion = gestorDifusiones.buscarPublicacion(idPrimeraPublicacion());
        assertEquals(EstadoPublicacionHito.ERROR, publicacion.getEstado());
        assertEquals("http://incentivos/difusiones/imagenes/publicacion-1.png", publicacion.getImagenGeneradaUrl());
    }

    @Test
    void siNoObtieneLaInsigniaNoSePublicaNada() {
        GestorMisionesService service = crearServicio(donanteSinDonaciones);

        service.actualizarProgresoMisionActual(idPersona);

        // Sin expectativas cargadas: cualquier llamada a n8n haría fallar el test.
        n8n.verify();
        assertEquals(List.of(), gestorDifusiones.getHitos());
        assertEquals(List.of(), perfiles.getInsignias(idPersona));
    }

    @Test
    void elHitoSeDifundeAparteSinFrenarLaActualizacionDeLaMision() {
        List<Runnable> pendientes = new ArrayList<>();
        GestorMisionesService service = crearServicio(donanteQueCompletaLaPrimeraMision, pendientes::add);

        service.actualizarProgresoMisionActual(idPersona);

        // La insignia ya está otorgada y todavía no se habló con n8n.
        assertEquals(List.of("Manos generosas"), perfiles.getInsignias(idPersona));
        assertEquals(List.of(), gestorDifusiones.getHitos());
        assertEquals(1, pendientes.size());

        n8n.expect(requestTo(WEBHOOK_N8N)).andRespond(withSuccess());
        pendientes.forEach(Runnable::run);

        n8n.verify();
        assertEquals(EstadoPublicacionHito.ENVIADA_A_N8N,
            gestorDifusiones.buscarPublicacion(idPrimeraPublicacion()).getEstado());
    }

    private GestorMisionesService crearServicio(ClienteServicioDonaciones clienteDonaciones) {
        return crearServicio(clienteDonaciones, Runnable::run);
    }

    private GestorMisionesService crearServicio(ClienteServicioDonaciones clienteDonaciones, Executor ejecutorDifusiones) {
        RestClient.Builder builder = RestClient.builder();
        n8n = MockRestServiceServer.bindTo(builder).build();

        ServicioDifusionesProperties properties = new ServicioDifusionesProperties();
        properties.setWebhookUrl(WEBHOOK_N8N);

        gestorDifusiones = new GestorDifusiones(new PublicacionHitoRepositoryEnMemoria(), clienteDonaciones, new HttpClienteServicioDifusiones(builder, properties));

        CatalogoMisiones catalogoMisiones = CatalogoMisionesDePrueba.crear();
        var categoriaInicial = catalogoMisiones.primeraCategoria();
        perfiles.crearPerfilIncentivo(idPersona, categoriaInicial, categoriaInicial.primeraMision());

        return new GestorMisionesService(
            catalogoMisiones,
            perfiles,
            clienteDonaciones,
            (tipoContacto, detalleContacto, mensaje) -> { },
            gestorDifusiones,
            ejecutorDifusiones
        );
    }

    private UUID idPrimeraPublicacion() {
        return gestorDifusiones.getHitos().get(0).getId();
    }
}
