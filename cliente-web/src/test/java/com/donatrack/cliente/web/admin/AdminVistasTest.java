package com.donatrack.cliente.web.admin;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.donatrack.cliente.seguridad.TokensSesion;
import com.donatrack.cliente.seguridad.UsuarioWeb;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.thymeleaf.ThymeleafAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static com.donatrack.cliente.web.admin.AdminApiDePrueba.DONANTE;
import static com.donatrack.cliente.web.admin.AdminApiDePrueba.DONANTE_BAJA;
import static com.donatrack.cliente.web.admin.AdminApiDePrueba.ENTIDAD_BAJA;
import static com.donatrack.cliente.web.admin.AdminApiDePrueba.ENTIDAD;
import static com.donatrack.cliente.web.admin.AdminApiDePrueba.FALLIDA;
import static com.donatrack.cliente.web.admin.AdminApiDePrueba.PENDIENTE;

@WebMvcTest(controllers = {
        AdminPanelController.class, AdminDonacionesController.class, AdminAsignacionController.class,
        AdminDonantesController.class, AdminEntidadesController.class, AdminCamionesController.class,
        AdminRankingController.class, AdminRutasController.class, AdminCategoriasController.class})
@Import({ThymeleafAutoConfiguration.class, AdminApiDePrueba.class})
class AdminVistasTest {

    @Autowired
    private WebApplicationContext contexto;

    private MockMvc mockMvc;

    @Autowired
    private AdminApiDePrueba api;

    /** Todos los pedidos van con un administrador logueado y con el token CSRF (como en la app real). */
    @BeforeEach
    void comoAdministrador() {
        TokensSesion tokens = new TokensSesion("access", "refresh", Instant.now().plusSeconds(300), Instant.now().plusSeconds(1800));
        UsuarioWeb admin = new UsuarioWeb("u-admin", "admin@donatrack.com", "ADMIN", null, null, false, tokens);
        mockMvc = MockMvcBuilders.webAppContextSetup(contexto)
                .apply(springSecurity())
                .defaultRequest(get("/").with(authentication(UsernamePasswordAuthenticationToken.authenticated(admin, null,
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))))).with(csrf()))
                .build();
    }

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

    @Test
    void panelMuestraDatosDeLosServicios() throws Exception {
        pagina("/admin")
                .andExpect(content().string(containsString("Panel de administración")))
                .andExpect(content().string(containsString("/admin/asignacion?donacion=" + PENDIENTE)));
    }

    @Test
    void listadoYFiltrosDeDonaciones() throws Exception {
        pagina("/admin/donaciones")
                .andExpect(content().string(containsString("Mostrando 3 de 3 donaciones")))
                .andExpect(content().string(containsString("/admin/donaciones/" + FALLIDA)));
        pagina("/admin/donaciones?estado=ENTREGADO&categoria=Alimentos")
                // Con filtros, el total es el de los resultados filtrados (puede haber varias páginas).
                .andExpect(content().string(containsString("Mostrando 1 de 1 donaciones")));
        pagina("/admin/donaciones?estado=VENCIDO")
                .andExpect(content().string(containsString("No hay donaciones con esos filtros")));
    }

    @Test
    void registroManualDeDonacion() throws Exception {
        pagina("/admin/donaciones/nueva");
        pagina("/admin/donaciones/nueva?donante=" + DONANTE);
        mockMvc.perform(multipart("/admin/donaciones/nueva").param("donante", DONANTE).param("representante", "30111222")
                        .param("subcategoria", "Alimentos|Arroz").param("descripcion", "Arroz 1 kg").param("cantidad", "10")
                        .param("unidad", "KILOGRAMO").param("vencimiento", java.time.LocalDate.now().plusDays(60).toString()))
                .andExpect(redirectedUrl("/admin/donaciones/nueva/resultado"));
    }

    @Test
    void detalleEntregaFallidaYDevolucion() throws Exception {
        pagina("/admin/donaciones/" + PENDIENTE);
        pagina(post("/admin/donaciones/" + PENDIENTE + "/entrega-fallida").param("justificacion", ""));
        mockMvc.perform(post("/admin/donaciones/" + PENDIENTE + "/entrega-fallida").param("justificacion", "Nadie respondió"))
                .andExpect(redirectedUrl("/admin/donaciones/" + PENDIENTE));
        mockMvc.perform(get("/admin/donaciones/no-existe")).andExpect(status().isNotFound());
        pagina("/admin/entregas-fallidas").andExpect(content().string(containsString("Nadie respondió")));
        mockMvc.perform(post("/admin/entregas-fallidas/" + FALLIDA + "/devolver"))
                .andExpect(redirectedUrl("/admin/entregas-fallidas"));
    }

    @Test
    void asignacionPorNecesidad() throws Exception {
        pagina("/admin/asignacion");
        pagina("/admin/asignacion?donacion=" + PENDIENTE).andExpect(content().string(containsString("Comedor Norte")));
        mockMvc.perform(post("/admin/asignacion").param("donacion", PENDIENTE).param("necesidad", "nec-1"))
                .andExpect(redirectedUrl("/admin/asignacion"));
    }

    @Test
    void donantes() throws Exception {
        pagina("/admin/donantes").andExpect(content().string(containsString("Arcos Plateados S.A.")));
        pagina("/admin/donantes/" + DONANTE);
        pagina("/admin/donantes/" + DONANTE + "/editar");
        pagina("/admin/donantes/" + DONANTE + "/baja");
        pagina("/admin/donantes/nuevo?tipo=juridica");
        mockMvc.perform(post("/admin/donantes/" + DONANTE + "/baja")).andExpect(redirectedUrl("/admin/donantes"));
        mockMvc.perform(get("/admin/donantes/no-existe")).andExpect(status().isNotFound());
        pagina(post("/admin/donantes/nuevo").param("tipo", "humana").param("correo", "mal"));
    }

    @Test
    void importacionCsv() throws Exception {
        pagina("/admin/importar");
        pagina(multipart("/admin/importar").file(new MockMultipartFile("archivo", "donantes.txt", "text/plain", "x".getBytes())));
        mockMvc.perform(multipart("/admin/importar").file(new MockMultipartFile("archivo", "donantes.csv", "text/csv", "x".getBytes())))
                .andExpect(redirectedUrl("/admin/importar"));
    }

    @Test
    void entidades() throws Exception {
        // El admin puede dar de alta entidades (con usuario y contraseña temporal por mail).
        pagina("/admin/entidades").andExpect(content().string(containsString("/admin/entidades/nueva")));
        pagina("/admin/entidades/" + ENTIDAD);
        pagina("/admin/entidades/" + ENTIDAD + "/editar");
        pagina("/admin/entidades/" + ENTIDAD + "/baja");
        mockMvc.perform(post("/admin/entidades/" + ENTIDAD + "/baja")).andExpect(redirectedUrl("/admin/entidades"));
        mockMvc.perform(get("/admin/entidades/no-existe")).andExpect(status().isNotFound());
    }

    @Test
    void donantesPestanasDeBajaYReactivacion() throws Exception {
        // Pestaña por defecto: activos, con el contador de la otra pestaña.
        pagina("/admin/donantes")
                .andExpect(content().string(containsString("Activos (1)")))
                .andExpect(content().string(containsString("Dados de baja (1)")))
                .andExpect(content().string(containsString("Arcos Plateados S.A.")))
                .andExpect(content().string(not(containsString("Lucía Gómez"))));
        // Pestaña de bajas: muestra la fecha y el botón Reactivar; no ofrece Editar ni Baja.
        pagina("/admin/donantes?estado=bajas")
                .andExpect(content().string(containsString("Lucía Gómez")))
                .andExpect(content().string(containsString("Dado de baja el 20/11/2026")))
                .andExpect(content().string(containsString("/admin/donantes/" + DONANTE_BAJA + "/reactivar")))
                .andExpect(content().string(not(containsString("/admin/donantes/" + DONANTE_BAJA + "/baja"))))
                .andExpect(content().string(not(containsString("Arcos Plateados S.A."))));
        pagina("/admin/donantes/" + DONANTE_BAJA)
                .andExpect(content().string(containsString("Reactivar donante")))
                .andExpect(content().string(not(containsString("/admin/donantes/" + DONANTE_BAJA + "/editar"))));
        // Un donante activo no ofrece reactivar.
        pagina("/admin/donantes/" + DONANTE)
                .andExpect(content().string(not(containsString("Reactivar donante"))));

        mockMvc.perform(post("/admin/donantes/" + DONANTE_BAJA + "/reactivar"))
                .andExpect(redirectedUrl("/admin/donantes/" + DONANTE_BAJA));
        org.junit.jupiter.api.Assertions.assertTrue(api.acciones.contains("reactivar donante " + DONANTE_BAJA));
        mockMvc.perform(post("/admin/donantes/no-existe/reactivar")).andExpect(status().isNotFound());
    }

    @Test
    void entidadesPestanasDeBajaYReactivacion() throws Exception {
        pagina("/admin/entidades")
                .andExpect(content().string(containsString("Activas (1)")))
                .andExpect(content().string(containsString("Dadas de baja (1)")))
                .andExpect(content().string(not(containsString("Hogar del Sur"))));
        pagina("/admin/entidades?estado=bajas")
                .andExpect(content().string(containsString("Hogar del Sur")))
                .andExpect(content().string(containsString("Dada de baja el 21/11/2026")))
                .andExpect(content().string(containsString("/admin/entidades/" + ENTIDAD_BAJA + "/reactivar")))
                .andExpect(content().string(not(containsString("Comedor Norte"))));
        pagina("/admin/entidades/" + ENTIDAD_BAJA)
                .andExpect(content().string(containsString("Reactivar entidad")));

        mockMvc.perform(post("/admin/entidades/" + ENTIDAD_BAJA + "/reactivar"))
                .andExpect(redirectedUrl("/admin/entidades/" + ENTIDAD_BAJA));
        org.junit.jupiter.api.Assertions.assertTrue(api.acciones.contains("reactivar entidad " + ENTIDAD_BAJA));
    }

    @Test
    void camionesPestanasPorDisponibilidad() throws Exception {
        pagina("/admin/camiones")
                .andExpect(content().string(containsString("Disponibles (1)")))
                .andExpect(content().string(containsString("No disponibles (0)")))
                .andExpect(content().string(containsString("AB123CD")));
        pagina("/admin/camiones?vista=no-disponibles")
                .andExpect(content().string(not(containsString("AB123CD/editar"))));
        pagina("/admin/camiones/AB123CD/baja")
                .andExpect(content().string(containsString("Borrar definitivamente")));
    }

    @Test
    void camionesRutasRankingYCategorias() throws Exception {
        pagina("/admin/camiones");
        pagina("/admin/camiones/nuevo");
        mockMvc.perform(post("/admin/camiones/nuevo").param("patente", "MN012OP").param("volumen", "16")
                        .param("altura", "2.5").param("peso", "3000").param("disponible", "true"))
                .andExpect(redirectedUrl("/admin/camiones"));
        pagina("/admin/camiones/AB123CD/editar");
        pagina("/admin/camiones/AB123CD/baja");
        pagina("/admin/rutas");
        pagina("/admin/ranking");
        pagina("/admin/ranking/historial?mes=1&anio=2025");
        pagina("/admin/categorias");
    }
}
