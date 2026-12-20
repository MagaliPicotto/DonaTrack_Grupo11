package com.donatrack.cliente.web;

import static com.donatrack.cliente.SeguridadDePrueba.como;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.thymeleaf.ThymeleafAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.donatrack.cliente.SeguridadDePrueba;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.web.admin.AdminDatos.ParadaRuta;
import com.donatrack.cliente.web.admin.AdminDatos.RutaDetalle;
import com.donatrack.cliente.web.chofer.ChoferApi;
import com.donatrack.cliente.web.chofer.ChoferController;

/** Panel y hoja de ruta del chofer con sus camiones reales (ChoferApi simulada). */
@WebMvcTest(controllers = ChoferController.class)
@Import({ThymeleafAutoConfiguration.class, SeguridadDePrueba.class})
class ChoferVistasTest {

    private static final String YO = "u-chofer";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChoferApi api;

    private static RutaDetalle ruta(String idChofer, LocalDateTime inicio) {
        return new RutaDetalle("AB123CD", LocalDate.now(), List.of(
                new ParadaRuta(1, "Corrientes 1234, CABA", "—", "ENTREGADA", 2, -34.6, -58.4),
                new ParadaRuta(2, "Belgrano 200, CABA", "—", "EN_TRASLADO", 1, -34.61, -58.39),
                new ParadaRuta(3, "Mitre 50, Avellaneda", "—", "EN_TRASLADO", 1, null, null)),
                -34.6, -58.4, idChofer, inicio);
    }

    /** Ruta iniciada por mí, en la parada {@code actual}; {@code fin} = cuándo terminé el recorrido. */
    private static RutaDetalle enCurso(int actual, LocalDateTime fin) {
        RutaDetalle r = ruta(YO, LocalDateTime.of(2026, 12, 2, 8, 15));
        return new RutaDetalle(r.patente(), r.fecha(), r.paradas(), r.latitud(), r.longitud(), r.idChofer(), r.fechaInicio(),
                actual, fin);
    }

    @BeforeEach
    void datos() {
        when(api.idChofer()).thenReturn(YO);
        when(api.patentes()).thenReturn(List.of("AB123CD"));
        when(api.rutaDeHoy("AB123CD")).thenReturn(Optional.of(ruta(null, null)));
    }

    private ResultActions pagina(String url, MockHttpSession sesion) throws Exception {
        return mockMvc.perform(get(url).session(sesion).with(como("CHOFER")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("${"))))
                .andExpect(content().string(not(containsString(" th:"))));
    }

    @Test
    void conUnSoloCamionVaDirectoASuRutaDeHoy() throws Exception {
        pagina("/chofer", new MockHttpSession())
                .andExpect(content().string(containsString("Camión AB123CD")))
                .andExpect(content().string(containsString("Sin iniciar")))
                .andExpect(content().string(containsString("href=\"/chofer/hoja-de-ruta\"")))
                .andExpect(content().string(not(containsString("¿Con qué camión salís hoy?"))));
    }

    @Test
    void sinCamionesLePideAlAdminQueLoHabilite() throws Exception {
        when(api.patentes()).thenReturn(List.of());
        pagina("/chofer", new MockHttpSession())
                .andExpect(content().string(containsString("Todavía no tenés camiones asignados")));
        mockMvc.perform(get("/chofer/hoja-de-ruta").with(como("CHOFER"))).andExpect(redirectedUrl("/chofer"));
    }

    @Test
    void conVariosCamionesEligeSoloEntreLosSuyos() throws Exception {
        when(api.patentes()).thenReturn(List.of("AB123CD", "CD456EF"));
        MockHttpSession sesion = new MockHttpSession();
        pagina("/chofer", sesion)
                .andExpect(content().string(containsString("¿Con qué camión salís hoy?")))
                .andExpect(content().string(containsString("CD456EF")));

        mockMvc.perform(post("/chofer/camion").session(sesion).with(como("CHOFER")).param("patente", "ZZ999ZZ"))
                .andExpect(flash().attribute("avisoTono", "danger"));
        mockMvc.perform(post("/chofer/camion").session(sesion).with(como("CHOFER")).param("patente", "AB123CD"))
                .andExpect(redirectedUrl("/chofer"));
        pagina("/chofer", sesion)
                .andExpect(content().string(containsString("Camión AB123CD")))
                .andExpect(content().string(containsString("Cambiar de camión")));
    }

    @Test
    void sinRutaHoyLoAvisa() throws Exception {
        when(api.rutaDeHoy("AB123CD")).thenReturn(Optional.empty());
        pagina("/chofer", new MockHttpSession())
                .andExpect(content().string(containsString("Este camión no tiene ruta para hoy.")));
        pagina("/chofer/hoja-de-ruta", new MockHttpSession())
                .andExpect(content().string(containsString("no tiene ruta para hoy")));
    }

    @Test
    void antesDeIniciarMuestraLasParadasYLaPrimera() throws Exception {
        pagina("/chofer/hoja-de-ruta", new MockHttpSession())
                .andExpect(content().string(containsString("Corrientes 1234, CABA")))
                .andExpect(content().string(containsString("Mitre 50, Avellaneda")))
                .andExpect(content().string(containsString("Primera parada")))
                .andExpect(content().string(containsString("1 de 3 paradas recorridas")))
                .andExpect(content().string(containsString("1 de 3 entregas confirmadas")))
                .andExpect(content().string(containsString("action=\"/chofer/hoja-de-ruta/iniciar\"")))
                .andExpect(content().string(containsString("La entidad confirma cada entrega")))
                .andExpect(content().string(not(containsString("action=\"/chofer/hoja-de-ruta/siguiente\""))));
    }

    @Test
    void enCursoMuestraLaParadaActualLaProximaConMostrarDestinosLlegueYElRecorrido() throws Exception {
        when(api.rutaDeHoy("AB123CD")).thenReturn(Optional.of(enCurso(1, null)));
        pagina("/chofer/hoja-de-ruta", new MockHttpSession())
                .andExpect(content().string(containsString("Estás en la parada 1 · próxima: parada 2 de 3")))
                .andExpect(content().string(not(containsString("Pendiente de confirmación de entrega"))))
                .andExpect(content().string(containsString("Estás acá")))
                .andExpect(content().string(containsString("Próxima parada")))
                .andExpect(content().string(containsString("Mostrar destinos")))
                .andExpect(content().string(not(containsString("google.com/maps"))))
                .andExpect(content().string(containsString("action=\"/chofer/hoja-de-ruta/siguiente\"")))
                .andExpect(content().string(containsString("name=\"desde\" value=\"1\"")))
                .andExpect(content().string(containsString(">Llegué a la parada 2<")))
                .andExpect(content().string(containsString("id=\"mapa-rutas\"")))
                .andExpect(content().string(containsString("\"patente\":\"AB123CD\"")))
                .andExpect(content().string(containsString("/js/admin/rutas.js")));
    }

    @Test
    void enLaUltimaParadaElBotonEsFinalizarRecorrido() throws Exception {
        when(api.rutaDeHoy("AB123CD")).thenReturn(Optional.of(enCurso(3, null)));
        pagina("/chofer/hoja-de-ruta", new MockHttpSession())
                .andExpect(content().string(containsString("Estás en la última parada (3 de 3)")))
                .andExpect(content().string(containsString("Pendiente de confirmación de entrega")))
                .andExpect(content().string(containsString("action=\"/chofer/hoja-de-ruta/finalizar\"")))
                .andExpect(content().string(containsString("Finalizar recorrido")))
                .andExpect(content().string(not(containsString("action=\"/chofer/hoja-de-ruta/siguiente\""))));
    }

    @Test
    void iniciadaSinLlegarANingunaOfreceLlegarALaPrimera() throws Exception {
        when(api.rutaDeHoy("AB123CD")).thenReturn(Optional.of(ruta(YO, LocalDateTime.of(2026, 12, 2, 8, 15))));
        pagina("/chofer/hoja-de-ruta", new MockHttpSession())
                .andExpect(content().string(containsString("Saliste del depósito · próxima: parada 1 de 3")))
                .andExpect(content().string(containsString(">Llegué a la parada 1<")))
                .andExpect(content().string(containsString("name=\"desde\" value=\"0\"")));
    }

    @Test
    void conElRecorridoTerminadoLoMuestraSinBotones() throws Exception {
        when(api.rutaDeHoy("AB123CD")).thenReturn(Optional.of(enCurso(3, LocalDateTime.of(2026, 12, 2, 13, 40))));
        pagina("/chofer/hoja-de-ruta", new MockHttpSession())
                .andExpect(content().string(containsString("Recorrido terminado a las 13:40.")))
                .andExpect(content().string(containsString("3 de 3 paradas recorridas")))
                .andExpect(content().string(containsString("1 de 3 entregas confirmadas")))
                .andExpect(content().string(not(containsString("action=\"/chofer/hoja-de-ruta/finalizar\""))))
                .andExpect(content().string(not(containsString("Estás acá"))));
    }

    @Test
    void enCursoLasParadasALasQueLlegoCuentanComoRecorridasAunqueNoEstenConfirmadas() throws Exception {
        when(api.rutaDeHoy("AB123CD")).thenReturn(Optional.of(enCurso(2, null)));
        pagina("/chofer/hoja-de-ruta", new MockHttpSession())
                .andExpect(content().string(containsString("2 de 3 paradas recorridas")))
                .andExpect(content().string(containsString("1 de 3 entregas confirmadas")));
    }

    @Test
    void siLaInicioOtroChoferNoLeDejaAvanzar() throws Exception {
        when(api.rutaDeHoy("AB123CD")).thenReturn(Optional.of(ruta("otro-chofer", LocalDateTime.of(2026, 12, 2, 8, 15))));
        pagina("/chofer/hoja-de-ruta", new MockHttpSession())
                .andExpect(content().string(not(containsString("hoja-de-ruta/siguiente"))))
                .andExpect(content().string(not(containsString("action=\"/chofer/hoja-de-ruta/finalizar\""))));
    }

    @Test
    void iniciarLaRutaSaleDelDepositoSinLlegarALaPrimera() throws Exception {
        mockMvc.perform(post("/chofer/hoja-de-ruta/iniciar").with(como("CHOFER")))
                .andExpect(redirectedUrl("/chofer/hoja-de-ruta"))
                .andExpect(flash().attribute("avisoTitulo", "Ruta del camión AB123CD iniciada."));
        verify(api).iniciar("AB123CD");
        verify(api, never()).siguiente("AB123CD");
    }

    @Test
    void siguienteAvanzaUnaSolaVezAunqueSeMandeDosVeces() throws Exception {
        when(api.rutaDeHoy("AB123CD")).thenReturn(Optional.of(enCurso(1, null)));
        mockMvc.perform(post("/chofer/hoja-de-ruta/siguiente").with(como("CHOFER")).param("desde", "1"))
                .andExpect(redirectedUrl("/chofer/hoja-de-ruta"));
        when(api.rutaDeHoy("AB123CD")).thenReturn(Optional.of(enCurso(2, null)));
        mockMvc.perform(post("/chofer/hoja-de-ruta/siguiente").with(como("CHOFER")).param("desde", "1"))
                .andExpect(redirectedUrl("/chofer/hoja-de-ruta"));
        verify(api, times(1)).siguiente("AB123CD");
    }

    @Test
    void enLaUltimaSiguienteNoAvanza() throws Exception {
        when(api.rutaDeHoy("AB123CD")).thenReturn(Optional.of(enCurso(3, null)));
        mockMvc.perform(post("/chofer/hoja-de-ruta/siguiente").with(como("CHOFER")).param("desde", "3"));
        verify(api, never()).siguiente("AB123CD");
    }

    @Test
    void siguienteDeUnaRutaDeOtroChoferLoAvisa() throws Exception {
        when(api.rutaDeHoy("AB123CD")).thenReturn(Optional.of(enCurso(1, null)));
        doThrow(new ConexionException("broker", 409, "La ruta la sigue otro chofer.", null)).when(api).siguiente("AB123CD");
        mockMvc.perform(post("/chofer/hoja-de-ruta/siguiente").with(como("CHOFER")).param("desde", "1"))
                .andExpect(flash().attribute("avisoTitulo", "Esta ruta la sigue otro chofer."));
    }

    @Test
    void finalizarElRecorrido() throws Exception {
        mockMvc.perform(post("/chofer/hoja-de-ruta/finalizar").with(como("CHOFER")))
                .andExpect(redirectedUrl("/chofer/hoja-de-ruta"))
                .andExpect(flash().attribute("avisoTitulo", "Recorrido terminado."));
        verify(api).finalizar("AB123CD");

        doThrow(new ConexionException("broker", 409, "Todavía quedan paradas por recorrer.", null)).when(api).finalizar("AB123CD");
        mockMvc.perform(post("/chofer/hoja-de-ruta/finalizar").with(como("CHOFER")))
                .andExpect(flash().attribute("avisoTitulo", "Todavía no se puede finalizar el recorrido."));
    }

    @Test
    void siYaLaInicioOtroChoferLoExplicaYNoLaDejaOperar() throws Exception {
        doThrow(new ConexionException("broker", 409, "La ruta ya la inició otro chofer.", null)).when(api).iniciar("AB123CD");
        mockMvc.perform(post("/chofer/hoja-de-ruta/iniciar").with(como("CHOFER")))
                .andExpect(flash().attribute("avisoTitulo", "Esta ruta ya la inició otro chofer."));

        when(api.rutaDeHoy("AB123CD")).thenReturn(Optional.of(ruta("otro-chofer", LocalDateTime.of(2026, 12, 2, 8, 15))));
        pagina("/chofer/hoja-de-ruta", new MockHttpSession())
                .andExpect(content().string(containsString("Esta ruta la inició otro chofer.")))
                .andExpect(content().string(containsString("iniciada a las 08:15")))
                .andExpect(content().string(not(containsString("action=\"/chofer/hoja-de-ruta/iniciar\""))));
    }

    @Test
    void laRutaQueInicioElMismoChoferNoMuestraElAviso() throws Exception {
        when(api.rutaDeHoy("AB123CD")).thenReturn(Optional.of(ruta(YO, LocalDateTime.of(2026, 12, 2, 8, 15))));
        pagina("/chofer/hoja-de-ruta", new MockHttpSession())
                .andExpect(content().string(not(containsString("Esta ruta la inició otro chofer."))));
        verify(api, never()).iniciar("AB123CD");
    }

    @Test
    void soloParaChoferes() throws Exception {
        mockMvc.perform(get("/chofer").with(como("DONANTE"))).andExpect(status().isForbidden());
    }
}
