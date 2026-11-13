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
        AdminDonantesController.class, AdminEntidadesController.class, AdminCamionesController.class, AdminRankingController.class})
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
                .andExpect(content().string(containsString("dt-toast dt-toast--danger")));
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

    // ------------------------------------------------------------ entidades

    @Test
    void entidadesListadoDetalleYBaja() throws Exception {
        pagina("/admin/entidades")
                .andExpect(content().string(containsString("Entidades beneficiarias (5)")))
                .andExpect(content().string(containsString("Comedor infantil")))
                .andExpect(content().string(containsString("href=\"/admin/entidades/nueva\"")));
        pagina("/admin/entidades/escuela-rural-10")
                .andExpect(content().string(containsString("Necesidades vigentes (3)")))
                .andExpect(content().string(containsString("Laura Domínguez")))
                .andExpect(content().string(containsString("20 de 30 unidades (66%)")));
        pagina("/admin/entidades/comedor-norte")
                .andExpect(content().string(containsString("Sin necesidades vigentes")));
        pagina("/admin/entidades/hogar-gandulfo/baja")
                .andExpect(content().string(containsString("Tiene necesidades vigentes.")));
        mockMvc.perform(post("/admin/entidades/hogar-gandulfo/baja"))
                .andExpect(redirectedUrl("/admin/entidades"));
        mockMvc.perform(get("/admin/entidades/no-existe")).andExpect(status().isNotFound());
    }

    @Test
    void altaDeEntidadValidaYAgregaRepresentantes() throws Exception {
        pagina("/admin/entidades/nueva")
                .andExpect(content().string(containsString("Nueva entidad")))
                .andExpect(content().string(containsString("Representantes designados")));

        pagina(post("/admin/entidades/nueva").param("accion", "agregar-representante"))
                .andExpect(content().string(containsString("Representante 2")));

        pagina(post("/admin/entidades/nueva").param("razonSocial", "Escuela Rural N°10").param("cuit", "123")
                        .param("correo", "mal").param("representantes[0].nombre", "Ana"))
                .andExpect(content().string(containsString("Ya hay una entidad con ese nombre.")))
                .andExpect(content().string(containsString("Ingresá un CUIT válido")))
                .andExpect(content().string(containsString("Ingresá un correo institucional válido")))
                .andExpect(content().string(containsString("Completá nombre, documento y un correo válido del representante.")));

        mockMvc.perform(post("/admin/entidades/nueva")
                        .param("razonSocial", "Asociación Civil Manos Unidas").param("cuit", "30-71456321-7")
                        .param("tipoJuridico", "ONG").param("rubro", "Comedor infantil")
                        .param("calle", "Belgrano 1550").param("localidad", "Avellaneda").param("telefono", "+54 11 4555-1234")
                        .param("correo", "contacto@manosunidas.org.ar")
                        .param("representantes[0].nombre", "Laura Domínguez").param("representantes[0].documento", "DNI 28.450.112")
                        .param("representantes[0].correo", "laura@manosunidas.org.ar"))
                .andExpect(redirectedUrl("/admin/entidades"))
                .andExpect(flash().attribute("avisoTitulo", "Entidad dada de alta."));
    }

    @Test
    void edicionDeEntidadPrecargaLosDatos() throws Exception {
        pagina("/admin/entidades/escuela-rural-10/editar")
                .andExpect(content().string(containsString("value=\"Escuela Rural N°10\"")))
                .andExpect(content().string(containsString("value=\"Laura Domínguez\"")))
                .andExpect(content().string(containsString("Guardar cambios")));
        mockMvc.perform(post("/admin/entidades/escuela-rural-10/editar")
                        .param("razonSocial", "Escuela Rural N°10").param("cuit", "30-71234567-1")
                        .param("tipoJuridico", "INSTITUCION").param("rubro", "Escuela rural")
                        .param("calle", "Ruta 6 km 82").param("localidad", "Zárate").param("telefono", "+54 3487 42-1188")
                        .param("correo", "direccion@escuelarural10.edu.ar")
                        .param("representantes[0].nombre", "Laura Domínguez").param("representantes[0].documento", "DNI 28.450.112")
                        .param("representantes[0].correo", "laura@escuelarural10.edu.ar"))
                .andExpect(redirectedUrl("/admin/entidades/escuela-rural-10"));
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
