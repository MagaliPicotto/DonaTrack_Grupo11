package com.donatrack.cliente.web;

import static com.donatrack.cliente.SeguridadDePrueba.como;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.thymeleaf.ThymeleafAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.server.ResponseStatusException;

import com.donatrack.cliente.SeguridadDePrueba;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.ui.Ui.Opcion;
import com.donatrack.cliente.web.entidad.EntidadApi;
import com.donatrack.cliente.web.entidad.EntidadApi.DatosEntidad;
import com.donatrack.cliente.web.entidad.EntidadApi.DonacionAsignada;
import com.donatrack.cliente.web.entidad.EntidadApi.Necesidad;
import com.donatrack.cliente.web.entidad.EntidadApi.Periodo;
import com.donatrack.cliente.web.entidad.EntidadApi.Seguimiento;
import com.donatrack.cliente.web.entidad.EntidadController;
import com.donatrack.cliente.web.entidad.EntidadNecesidadesController;

/** Necesidades (pestañas vigentes / inactivas, alta, edición, baja, reactivación) y donaciones de la entidad (R10-R14). */
@WebMvcTest(controllers = {EntidadController.class, EntidadNecesidadesController.class,
        com.donatrack.cliente.web.entidad.EntidadDonacionesController.class,
        com.donatrack.cliente.web.entidad.EntidadInicioController.class})
@Import({ThymeleafAutoConfiguration.class, SeguridadDePrueba.class})
class EntidadVistasTest {

    private static final Necesidad DESPENSA = new Necesidad("n-1", "N-11111111", "Abastecimiento de la despensa", "Arroz",
            "kg", 50, 32, "Recurrente", "Mensual", "MENSUAL", "info");
    private static final Necesidad KITS = new Necesidad("n-2", "N-22222222", "Kits para higiene personal", "Higiene",
            "unidades", 20, 5, "Extraordinaria", "Inundación", null, "warning");
    private static final Necesidad CAMPERAS = new Necesidad("n-3", "N-33333333", "Camperas de abrigo", "Abrigo",
            "unidades", 30, 30, "Extraordinaria", "Invierno", null, "warning");

    private static final DonacionAsignada EN_CAMINO = new DonacionAsignada("d-1", "D-11111111", "Artículos de higiene",
            "Higiene", "Kits", "12/11/2026", "transito", "En tránsito", "info", "25", "kits", null, null,
            LocalDate.of(2026, 11, 12));
    private static final DonacionAsignada ENTREGADA = new DonacionAsignada("d-2", "D-22222222", "Leche", "Alimentos",
            "Leche", "01/11/2026", "entregada", "Entregada", "success", "40", "litros", null, null,
            LocalDate.of(2026, 11, 1));

    private static final DonacionAsignada FALLIDA = new DonacionAsignada("d-3", "D-33333333", "Sillas", "Mobiliario",
            "Sillas", "20/10/2026", "fallida", "Entrega fallida", "danger", "10", "unidades", null, null,
            LocalDate.of(2026, 10, 20));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EntidadApi api;

    @BeforeEach
    void datos() {
        when(api.necesidades(true)).thenReturn(List.of(DESPENSA, KITS));
        when(api.necesidades(false)).thenReturn(List.of(CAMPERAS));
        when(api.necesidad("N-11111111")).thenReturn(DESPENSA);
        when(api.necesidad("N-22222222")).thenReturn(KITS);
        when(api.necesidad("N-33333333")).thenReturn(CAMPERAS);
        when(api.periodos(DESPENSA)).thenReturn(List.of(new Periodo("Octubre 2026", 50, 50, 100)));
        when(api.subcategorias()).thenReturn(List.of(new Opcion("Arroz", "Arroz (kg)")));
        when(api.datosEntidad()).thenReturn(new DatosEntidad("Comedor Norte", "Belgrano 200, Rosario", -32.9, -60.6));
        when(api.donaciones()).thenReturn(List.of(EN_CAMINO, ENTREGADA));
        when(api.donacion("D-11111111")).thenReturn(EN_CAMINO);
        when(api.donacion("D-22222222")).thenReturn(ENTREGADA);
        when(api.donacion("D-33333333")).thenReturn(FALLIDA);
        List<EntidadApi.Evento> historial = List.of(
                new EntidadApi.Evento("20/10/2026 09:00", "Asignada", null, "neutral"),
                new EntidadApi.Evento("21/10/2026 15:40", "Entrega fallida", "Nadie respondió en la dirección", "danger"));
        when(api.historial(any())).thenReturn(historial);
        when(api.detalle("D-22222222")).thenReturn(new EntidadApi.Detalle(ENTREGADA, historial));
        when(api.detalle("D-33333333")).thenReturn(new EntidadApi.Detalle(FALLIDA, historial));
        when(api.detalle("no-existe")).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "No encontrada"));
        when(api.urlFoto(any())).thenReturn("http://fotos/recepcion/d-2.jpg");
        when(api.donacion("no-existe")).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "No encontrada"));
        when(api.seguimientos(any())).thenReturn(List.of(
                new Seguimiento("D-11111111", "Artículos de higiene", "AB123CD", -34.6, -58.4, "12/11/2026 14:32")));
    }

    private ResultActions pagina(String url) throws Exception {
        return mockMvc.perform(get(url).with(como("ENTIDAD_BENEFICIARIA")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("${"))))
                .andExpect(content().string(not(containsString(" th:"))));
    }

    @Test
    void inicioConLaGuiaDePrimerosPasos() throws Exception {
        pagina("/entidad")
                .andExpect(content().string(containsString("Cómo recibir donaciones")))
                .andExpect(content().string(containsString("data-dt-guia=\"entidad\"")))
                .andExpect(content().string(containsString("Abastecimiento de la despensa")));
    }

    // ------------------------------------------------------------ necesidades

    @Test
    void necesidadesVigentesConProgresoPeriodosYFormularioDeAlta() throws Exception {
        pagina("/entidad/necesidades")
                .andExpect(content().string(containsString("Vigentes (2)")))
                .andExpect(content().string(containsString("Inactivas (1)")))
                .andExpect(content().string(containsString("vista=inactivas")))
                .andExpect(content().string(containsString("32 de 50 kg")))
                .andExpect(content().string(containsString("data-dt-dialog-open=\"baja-N-22222222\"")))
                .andExpect(content().string(containsString("Historial de períodos · Abastecimiento de la despensa")))
                // El alta está en su propia página: el listado solo tiene el botón que lleva ahí.
                .andExpect(content().string(containsString("href=\"/entidad/necesidades/nueva\"")))
                .andExpect(content().string(not(containsString("method=\"post\" action=\"/entidad/necesidades\""))))
                .andExpect(content().string(not(containsString("Camperas de abrigo"))));
    }

    @Test
    void misNecesidadesDeA10YElInicioMuestraLasPrimeras10() throws Exception {
        List<Necesidad> muchas = new java.util.ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            muchas.add(new Necesidad("n-" + i, "N-" + i, "Necesidad número " + i, "Arroz", "kg", 10, 0, "Extraordinaria", "", null, "orange"));
        }
        when(api.necesidades(true)).thenReturn(muchas);
        pagina("/entidad/necesidades")
                .andExpect(content().string(containsString("Página 1 de 2 · 12 resultados")))
                .andExpect(content().string(containsString("Necesidad número 10<")))
                .andExpect(content().string(not(containsString("Necesidad número 11<"))));
        pagina("/entidad/necesidades?pagina=1")
                .andExpect(content().string(containsString("Necesidad número 12<")));
        pagina("/entidad")
                .andExpect(content().string(containsString("Ver todas (12)")))
                .andExpect(content().string(not(containsString("Necesidad número 11<"))));
    }

    @Test
    void necesidadesSeFiltranYOrdenan() throws Exception {
        pagina("/entidad/necesidades?q=despensa&orden=menos-cubiertas")
                .andExpect(content().string(containsString("Filtrar y ordenar necesidades")))
                .andExpect(content().string(containsString("1 de 2 necesidades")))
                .andExpect(content().string(containsString("Abastecimiento de la despensa")))
                .andExpect(content().string(containsString("Limpiar filtros")));
        pagina("/entidad/necesidades?q=nada-que-coincida")
                .andExpect(content().string(containsString("Ninguna necesidad coincide con el filtro")));
    }

    @Test
    void elFormularioMuestraFrecuenciaOSituacionSegunElTipoYBuscaSubcategorias() throws Exception {
        pagina("/entidad/necesidades/nueva")
                .andExpect(content().string(containsString("Nueva necesidad")))
                .andExpect(content().string(containsString("Mis necesidades")))
                .andExpect(content().string(containsString("action=\"/entidad/necesidades\"")))
                .andExpect(content().string(containsString("Arroz (kg)")))
                // Frecuencia solo para recurrentes y Situación solo para extraordinarias (las muestra el JS al elegir el tipo).
                .andExpect(content().string(containsString("data-dt-mostrar-si=\"tipo=RECURRENTE\"")))
                .andExpect(content().string(containsString("data-dt-mostrar-si=\"tipo=EXTRAORDINARIA\"")))
                // Subcategoría: un solo campo donde se escribe para buscar.
                .andExpect(content().string(containsString("data-dt-con-buscador=\"true\"")))
                .andExpect(content().string(containsString("Escribí o elegí la subcategoría")));
    }

    @Test
    void laCantidadMuestraLaUnidadDeLaSubcategoriaPegadaAlInput() throws Exception {
        when(api.unidadesSubcategoriasJson()).thenReturn("{\"Arroz\":\"kg\"}");
        pagina("/entidad/necesidades/nueva")
                .andExpect(content().string(containsString("class=\"dt-inputwrap__unidad\"")))
                .andExpect(content().string(containsString("data-dt-unidad-de=\"subcategoria-necesidad\"")))
                .andExpect(content().string(containsString("data-dt-unidades=\"{&quot;Arroz&quot;:&quot;kg&quot;}\"")));
    }

    @Test
    void elAvisoDelResultadoFlotaYSeCierraSolo() throws Exception {
        mockMvc.perform(get("/entidad/necesidades").with(como("ENTIDAD_BENEFICIARIA"))
                        .flashAttr("avisoTono", "success").flashAttr("avisoTitulo", "Necesidad «Mesas» registrada."))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("dt-toasts dt-toasts--arriba")))
                .andExpect(content().string(containsString("data-dt-autocierre=\"6000\"")))
                .andExpect(content().string(containsString("Necesidad «Mesas» registrada.")));
    }

    @Test
    void necesidadesInactivasEnSuPestanaConReactivarYSinFormulario() throws Exception {
        pagina("/entidad/necesidades?vista=inactivas")
                .andExpect(content().string(containsString("Necesidades inactivas")))
                .andExpect(content().string(containsString("Camperas de abrigo")))
                .andExpect(content().string(containsString("Reactivar Camperas de abrigo")))
                .andExpect(content().string(containsString("action=\"/entidad/necesidades/N-33333333/reactivar\"")))
                .andExpect(content().string(not(containsString("method=\"post\" action=\"/entidad/necesidades\""))))
                .andExpect(content().string(not(containsString("Abastecimiento de la despensa"))));
    }

    @Test
    void sinInactivasMuestraElEstadoVacio() throws Exception {
        when(api.necesidades(false)).thenReturn(List.of());
        pagina("/entidad/necesidades?vista=inactivas")
                .andExpect(content().string(containsString("Inactivas (0)")))
                .andExpect(content().string(not(containsString("Camperas de abrigo"))));
    }

    @Test
    void altaDeNecesidadValidaYRegistra() throws Exception {
        mockMvc.perform(post("/entidad/necesidades").with(como("ENTIDAD_BENEFICIARIA")).param("tipo", "EXTRAORDINARIA")
                        .param("descripcion", "Mesas").param("subcategoria", "Mobiliario").param("cantidad", "10")
                        .param("situacion", "Inundación"))
                .andExpect(redirectedUrl("/entidad/necesidades"))
                .andExpect(flash().attribute("avisoTitulo", "Necesidad «Mesas» registrada."));
        verify(api).crearExtraordinaria("Mobiliario", "Mesas", 10f, "Inundación");

        // Recurrente sin frecuencia: no se crea y vuelve al formulario con el error.
        mockMvc.perform(post("/entidad/necesidades").with(como("ENTIDAD_BENEFICIARIA")).param("tipo", "RECURRENTE")
                        .param("descripcion", "Leche").param("subcategoria", "Lácteos").param("cantidad", "5"))
                .andExpect(redirectedUrl("/entidad/necesidades/nueva"))
                .andExpect(flash().attribute("avisoTono", "danger"));
        verify(api, never()).crearRecurrente(anyString(), eq("Leche"), anyFloat(), any());
    }

    @Test
    void siElServicioRechazaElAltaSeMuestraElMotivo() throws Exception {
        doThrow(new ConexionException("donaciones", 409, "Ya existe un registro con esos datos.", null))
                .when(api).crearExtraordinaria(anyString(), anyString(), anyFloat(), anyString());
        mockMvc.perform(post("/entidad/necesidades").with(como("ENTIDAD_BENEFICIARIA")).param("tipo", "EXTRAORDINARIA")
                        .param("descripcion", "Mesas").param("subcategoria", "Mobiliario").param("cantidad", "10")
                        .param("situacion", "Inundación"))
                .andExpect(redirectedUrl("/entidad/necesidades/nueva"))
                .andExpect(flash().attribute("avisoTono", "danger"));
    }

    @Test
    void edicionBajaYReactivacion() throws Exception {
        pagina("/entidad/necesidades/N-11111111/editar")
                .andExpect(content().string(containsString("value=\"Abastecimiento de la despensa\"")))
                .andExpect(content().string(containsString("Frecuencia")));
        mockMvc.perform(post("/entidad/necesidades/N-11111111/editar").with(como("ENTIDAD_BENEFICIARIA"))
                        .param("descripcion", "Despensa del mes").param("cantidad", "60").param("periodo", "MENSUAL"))
                .andExpect(redirectedUrl("/entidad/necesidades"));
        verify(api).modificar(DESPENSA, "Despensa del mes", 60f, "MENSUAL");

        mockMvc.perform(post("/entidad/necesidades/N-22222222/baja").with(como("ENTIDAD_BENEFICIARIA")))
                .andExpect(redirectedUrl("/entidad/necesidades"))
                .andExpect(flash().attribute("avisoTitulo", "«Kits para higiene personal» pasó a necesidades inactivas."));
        verify(api).darDeBaja(KITS);

        mockMvc.perform(post("/entidad/necesidades/N-33333333/reactivar").with(como("ENTIDAD_BENEFICIARIA")))
                .andExpect(redirectedUrl("/entidad/necesidades"))
                .andExpect(flash().attribute("avisoTitulo", "«Camperas de abrigo» volvió a estar vigente."));
        verify(api).reactivar(CAMPERAS);
    }

    // ------------------------------------------------------------ donaciones

    @Test
    void donacionesAsignadasConAccionesSoloParaLasQueEstanEnCamino() throws Exception {
        pagina("/entidad/donaciones")
                .andExpect(content().string(containsString("Artículos de higiene")))
                .andExpect(content().string(containsString("Leche")))
                .andExpect(content().string(containsString("/entidad/seguimiento/D-11111111")))
                .andExpect(content().string(containsString("/entidad/donaciones/D-11111111/recepcion")))
                .andExpect(content().string(not(containsString("/entidad/donaciones/D-22222222/recepcion"))));
    }

    @Test
    void recepcionPideFotoYSoloSiEstaEnCamino() throws Exception {
        pagina("/entidad/donaciones/D-11111111/recepcion")
                .andExpect(content().string(containsString("Adjuntá una foto de recepción")))
                .andExpect(content().string(containsString("type=\"file\"")))
                // Vista previa al elegir o arrastrar la foto, como en donaciones.
                .andExpect(content().string(containsString("data-carga-foto=\"true\"")))
                .andExpect(content().string(containsString("name=\"archivo\"")))
                .andExpect(content().string(containsString("/js/carga-foto.js")));
        pagina("/entidad/donaciones/D-11111111/recepcion?modo=no-recibida")
                .andExpect(content().string(containsString("No la recibimos")));
        mockMvc.perform(get("/entidad/donaciones/D-22222222/recepcion").with(como("ENTIDAD_BENEFICIARIA")))
                .andExpect(status().isNotFound());
    }

    @Test
    void seguimientoDeLaEntregaEnCamino() throws Exception {
        pagina("/entidad/seguimiento/D-11111111")
                .andExpect(content().string(containsString("Seguimiento de entregas")))
                .andExpect(content().string(containsString("Camión: AB123CD")));
        pagina("/entidad/seguimiento")
                .andExpect(content().string(containsString("Camiones en camino hacia Comedor Norte")));
        mockMvc.perform(get("/entidad/seguimiento/D-22222222").with(como("ENTIDAD_BENEFICIARIA")))
                .andExpect(status().isNotFound());
    }

    @Test
    void detalleDeUnaDonacionEntregadaYDeUnaFallida() throws Exception {
        pagina("/entidad/donaciones/D-22222222")
                .andExpect(content().string(containsString("Datos de la donación")))
                .andExpect(content().string(containsString("Comprobante de recepción")))
                .andExpect(content().string(containsString("Historial de estados")));
        pagina("/entidad/donaciones/D-33333333")
                .andExpect(content().string(containsString("Entrega no recibida")))
                .andExpect(content().string(containsString("Nadie respondió en la dirección")))
                .andExpect(content().string(containsString("21/10/2026 15:40")));
        mockMvc.perform(get("/entidad/donaciones/no-existe").with(como("ENTIDAD_BENEFICIARIA")))
                .andExpect(status().isNotFound());
    }

    @Test
    void confirmarRecepcionPideLaFoto() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .multipart("/entidad/donaciones/D-11111111/recepcion").with(como("ENTIDAD_BENEFICIARIA")))
                .andExpect(redirectedUrl("/entidad/donaciones/D-11111111/recepcion"))
                .andExpect(flash().attribute("avisoTono", "danger"));
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .multipart("/entidad/donaciones/D-11111111/recepcion")
                        .file(new org.springframework.mock.web.MockMultipartFile("archivo", "foto.jpg", "image/jpeg", new byte[] {1}))
                        .with(como("ENTIDAD_BENEFICIARIA")))
                .andExpect(redirectedUrl("/entidad/donaciones"))
                .andExpect(flash().attribute("avisoTono", "success"));
        verify(api).confirmarRecepcion(eq(EN_CAMINO), any());
    }

    @Test
    void informarNoRecibidaPideJustificacion() throws Exception {
        mockMvc.perform(post("/entidad/donaciones/D-11111111/no-recibida").with(como("ENTIDAD_BENEFICIARIA"))
                        .param("justificacion", " "))
                .andExpect(redirectedUrl("/entidad/donaciones/D-11111111/recepcion?modo=no-recibida"));
        verify(api, never()).informarNoRecibida(any(), anyString());
        mockMvc.perform(post("/entidad/donaciones/D-11111111/no-recibida").with(como("ENTIDAD_BENEFICIARIA"))
                        .param("justificacion", "No llegó"))
                .andExpect(redirectedUrl("/entidad/donaciones"))
                .andExpect(flash().attribute("noRecibida", "D-11111111"));
        verify(api).informarNoRecibida(EN_CAMINO, "No llegó");
    }

    @Test
    void unDonanteNoEntraAlAreaDeEntidad() throws Exception {
        mockMvc.perform(get("/entidad/necesidades").with(como("DONANTE"))).andExpect(status().isForbidden());
    }
}
