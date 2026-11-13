package com.donatrack.cliente.web.admin;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.thymeleaf.ThymeleafAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(controllers = {
        AdminPanelController.class, AdminDonacionesController.class, AdminAsignacionController.class,
        AdminDonantesController.class, AdminCamionesController.class, AdminRankingController.class})
@Import(ThymeleafAutoConfiguration.class)
class AdminVistasTest {

    @Autowired
    private MockMvc mockMvc;

    /** Renderiza la página y verifica que no quedaron expresiones de Thymeleaf sin resolver. */
    private ResultActions pagina(MockHttpServletRequestBuilder pedido) throws Exception {
        return mockMvc.perform(pedido)
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("dt-nav__link is-active")))
                .andExpect(content().string(not(containsString(" th:"))))
                .andExpect(content().string(not(containsString("${"))))
                .andExpect(content().string(not(containsString("~{"))));
    }

    private ResultActions pagina(String url) throws Exception {
        return pagina(get(url));
    }

    // ------------------------------------------------------------ panel

    @Test
    void panelMuestraKpisAccesosYEvolucion() throws Exception {
        pagina("/admin")
                .andExpect(content().string(containsString("Panel de administración")))
                .andExpect(content().string(containsString("Pendientes de asignar")))
                .andExpect(content().string(containsString("/admin/asignacion?donacion=DON-2045")))
                .andExpect(content().string(containsString("Evolución general")))
                .andExpect(content().string(containsString("dt-progress__fill")));
    }

    // ------------------------------------------------------------ donaciones

    @Test
    void listadoDeDonacionesConAccionesPorFila() throws Exception {
        pagina("/admin/donaciones")
                .andExpect(content().string(containsString("Mostrando 11 de 11 donaciones")))
                .andExpect(content().string(containsString("Marcar vencida")))
                .andExpect(content().string(containsString("/admin/donaciones/DON-2041#entrega-fallida")))
                .andExpect(content().string(containsString("dt-badge--orange")));
    }

    @Test
    void filtrosCombinadosYEstadoVacio() throws Exception {
        pagina("/admin/donaciones?estado=ENTREGADO&categoria=Alimentos")
                .andExpect(content().string(containsString("Mostrando 1 de 11 donaciones")))
                .andExpect(content().string(containsString("DON-2029")))
                .andExpect(content().string(containsString("Limpiar filtros")));
        pagina("/admin/donaciones?estado=VENCIDO&categoria=Mobiliario")
                .andExpect(content().string(containsString("No hay donaciones con esos filtros")));
    }

    @Test
    void registroDeDonacionEnTresPasos() throws Exception {
        pagina("/admin/donaciones/nueva")
                .andExpect(content().string(containsString("¿Quién dona?")));
        pagina("/admin/donaciones/nueva?donante=arcos-plateados")
                .andExpect(content().string(containsString("Representante que entrega")))
                .andExpect(content().string(containsString("multipart/form-data")));

        mockMvc.perform(multipart("/admin/donaciones/nueva")
                        .param("donante", "ana-perez")
                        .param("subcategoria", "Alimentos|Arroz")
                        .param("descripcion", "Arroz largo fino")
                        .param("cantidad", "120")
                        .param("unidad", "UNIDAD")
                        .param("vencimiento", LocalDate.now().plusMonths(3).toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/donaciones/nueva/resultado"))
                .andExpect(flash().attributeExists("lotes"));
    }

    @Test
    void registroRechazaAlimentoQueVencePronto() throws Exception {
        pagina(multipart("/admin/donaciones/nueva")
                .param("donante", "ana-perez")
                .param("subcategoria", "Alimentos|Arroz")
                .param("descripcion", "Arroz")
                .param("cantidad", "10")
                .param("vencimiento", LocalDate.now().plusDays(2).toString()))
                .andExpect(content().string(containsString("tienen que vencer en 7 días o más")))
                .andExpect(content().string(containsString("dt-callout--danger")));
    }

    @Test
    void resultadoDeSegmentacionMuestraLotes() throws Exception {
        pagina(get("/admin/donaciones/nueva/resultado").flashAttr("lotes", java.util.List.of(
                        java.util.Map.of("codigo", "DON-2049", "bien", "Alimentos · Arroz", "detalle", "50 unidades")))
                .flashAttr("donanteRegistrado", "Ana Pérez"))
                .andExpect(content().string(containsString("Donaciones independientes generadas")))
                .andExpect(content().string(containsString("DON-2049")));
    }

    @Test
    void detalleConHistorialYEntregaFallida() throws Exception {
        pagina("/admin/donaciones/DON-2041")
                .andExpect(content().string(containsString("Historial de estados")))
                .andExpect(content().string(containsString("En traslado")))
                .andExpect(content().string(containsString("Registrar entrega fallida")));

        pagina(post("/admin/donaciones/DON-2041/entrega-fallida").param("justificacion", ""))
                .andExpect(content().string(containsString("La justificación es obligatoria")));

        mockMvc.perform(post("/admin/donaciones/DON-2041/entrega-fallida").param("justificacion", "Nadie respondió"))
                .andExpect(redirectedUrl("/admin/donaciones/DON-2041"))
                .andExpect(flash().attribute("avisoTono", "success"));
    }

    @Test
    void donacionInexistenteDa404() throws Exception {
        mockMvc.perform(get("/admin/donaciones/DON-9999")).andExpect(status().isNotFound());
    }

    @Test
    void entregasFallidasDistingueReasignablesDeVencidas() throws Exception {
        pagina("/admin/entregas-fallidas")
                .andExpect(content().string(containsString("Devolver al depósito")))
                .andExpect(content().string(containsString("No reasignable: alimento vencido")))
                .andExpect(content().string(containsString("id=\"caso-DON-2031\"")));
        mockMvc.perform(post("/admin/entregas-fallidas/DON-2031/devolver"))
                .andExpect(redirectedUrl("/admin/entregas-fallidas"));
    }

    // ------------------------------------------------------------ asignación

    @Test
    void asignacionConPropuestaYSinOpciones() throws Exception {
        pagina("/admin/asignacion")
                .andExpect(content().string(containsString("Donación a asignar")));
        pagina("/admin/asignacion?donacion=DON-2045")
                .andExpect(content().string(containsString("Ranking por necesidad insatisfecha")))
                .andExpect(content().string(containsString("Asignación propuesta")))
                .andExpect(content().string(containsString("Asignación manual")));
        pagina("/admin/asignacion?donacion=DON-2048")
                .andExpect(content().string(containsString("Sin necesidades compatibles.")));
        mockMvc.perform(post("/admin/asignacion").param("donacion", "DON-2045").param("entidad", "Merendero Los Pibes"))
                .andExpect(redirectedUrl("/admin/asignacion"))
                .andExpect(flash().attribute("avisoTitulo", "Asignación confirmada."));
    }

    // ------------------------------------------------------------ donantes

    @Test
    void donantesListadoDetalleYBaja() throws Exception {
        pagina("/admin/donantes")
                .andExpect(content().string(containsString("Donantes registrados (6)")))
                .andExpect(content().string(containsString("Importar CSV")));
        pagina("/admin/donantes/arcos-plateados")
                .andExpect(content().string(containsString("Representantes")))
                .andExpect(content().string(containsString("Puesto #1")));
        pagina("/admin/donantes/lucas-fernandez/baja")
                .andExpect(content().string(containsString("Confirmar baja")));
        mockMvc.perform(post("/admin/donantes/lucas-fernandez/baja"))
                .andExpect(redirectedUrl("/admin/donantes"));
    }

    @Test
    void altaDeDonanteHumanaYJuridica() throws Exception {
        pagina("/admin/donantes/nuevo")
                .andExpect(content().string(containsString("Datos personales")))
                .andExpect(content().string(containsString("dt-tab is-active")));
        pagina("/admin/donantes/nuevo?tipo=juridica")
                .andExpect(content().string(containsString("Representantes designados")));

        pagina(post("/admin/donantes/nuevo").param("tipo", "juridica").param("accion", "agregar-representante"))
                .andExpect(content().string(containsString("Representante 2")));

        pagina(post("/admin/donantes/nuevo").param("tipo", "humana").param("correo", "mal"))
                .andExpect(content().string(containsString("Ingresá el nombre.")))
                .andExpect(content().string(containsString("Ingresá un correo válido")));

        mockMvc.perform(post("/admin/donantes/nuevo")
                        .param("tipo", "humana").param("nombre", "Sofía").param("apellido", "Ramírez")
                        .param("numeroDocumento", "27123456").param("calle", "Mitre").param("altura", "100")
                        .param("ciudad", "Lanús").param("correo", "sofia@mail.com").param("contactoPredeterminado", "MAIL"))
                .andExpect(redirectedUrl("/admin/donantes"))
                .andExpect(flash().attribute("avisoTitulo", "Donante dado de alta."));
    }

    @Test
    void edicionPrecargaYBloqueaElTipo() throws Exception {
        pagina("/admin/donantes/arcos-plateados/editar")
                .andExpect(content().string(containsString("value=\"Arcos Plateados S.A.\"")))
                .andExpect(content().string(containsString("El tipo de persona no se puede cambiar")))
                .andExpect(content().string(not(containsString("dt-tab is-active"))));
    }

    @Test
    void importacionCsv() throws Exception {
        pagina("/admin/importar")
                .andExpect(content().string(containsString("Procesar archivo")));

        pagina(multipart("/admin/importar").file(new MockMultipartFile("archivo", "donantes.txt", "text/plain", "x".getBytes())))
                .andExpect(content().string(containsString("Elegí un archivo .csv")));

        mockMvc.perform(multipart("/admin/importar")
                        .file(new MockMultipartFile("archivo", "donantes.csv", "text/csv", "TipoPersona,Nombre\nHUMANA,Ana".getBytes())))
                .andExpect(redirectedUrl("/admin/importar"))
                .andExpect(flash().attributeExists("filasImportacion"));
    }

    @Test
    void resultadoDeImportacion() throws Exception {
        pagina(get("/admin/importar")
                .flashAttr("filasImportacion", AdminDatos.resultadoImportacion())
                .flashAttr("resumenImportacion", java.util.Map.of("procesadas", "8.240", "creados", "7.912", "actualizados", "323", "rechazados", "5")))
                .andExpect(content().string(containsString("Resultado de la importación")))
                .andExpect(content().string(containsString("Formato de correo electrónico inválido.")));
    }

    // ------------------------------------------------------------ camiones

    @Test
    void camionesAbm() throws Exception {
        pagina("/admin/camiones")
                .andExpect(content().string(containsString("EF 456 GH")))
                .andExpect(content().string(containsString("No disponible")));
        pagina("/admin/camiones/nuevo")
                .andExpect(content().string(containsString("Nuevo camión")));
        pagina(post("/admin/camiones/nuevo").param("patente", "AB 123 CD").param("volumen", "0").param("altura", "2").param("peso", "100"))
                .andExpect(content().string(containsString("Ya hay un camión con la patente")))
                .andExpect(content().string(containsString("El volumen tiene que ser un número mayor a cero.")));
        mockMvc.perform(post("/admin/camiones/nuevo").param("patente", "MN 012 OP").param("volumen", "16")
                        .param("altura", "2,3").param("peso", "3000").param("disponible", "true"))
                .andExpect(redirectedUrl("/admin/camiones"));
        pagina("/admin/camiones/EF 456 GH/editar")
                .andExpect(content().string(containsString("La patente no se puede modificar.")));
        pagina("/admin/camiones/EF 456 GH/baja")
                .andExpect(content().string(containsString("Confirmar baja")));
    }

    // ------------------------------------------------------------ ranking

    @Test
    void rankingActualEHistorial() throws Exception {
        pagina("/admin/ranking")
                .andExpect(content().string(containsString("Top 3 del mes")))
                .andExpect(content().string(containsString("1.240 kg")));
        pagina("/admin/ranking/historial")
                .andExpect(content().string(containsString("Arcos Plateados S.A.")));
        pagina("/admin/ranking/historial?mes=1&anio=2025")
                .andExpect(content().string(containsString("No hay datos para Enero 2025")));
    }

}
