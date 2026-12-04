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
        AdminRankingController.class, AdminRutasController.class, AdminCategoriasController.class,
        AdminUsuariosController.class})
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
                        .param("descripcion", "Alimentos del mes")
                        .param("bienes[0].subcategoria", "Alimentos|Arroz").param("bienes[0].descripcion", "Arroz 1 kg")
                        .param("bienes[0].cantidad", "10").param("bienes[0].vencimiento", java.time.LocalDate.now().plusDays(60).toString()))
                .andExpect(redirectedUrl("/admin/donaciones/nueva/resultado"));
    }

    @Test
    void registrarDonacion_esUnCarritoQueSabeQuePideCadaSubcategoria() throws Exception {
        pagina(get("/admin/donaciones/nueva?donante=" + DONANTE))
                .andExpect(content().string(containsString("data-carrito-agregar")))
                .andExpect(content().string(containsString("id=\"dialogo-bien\"")))
                .andExpect(content().string(containsString("Arrastrá la foto acá")))
                // Lo que pide cada subcategoría: el pop-up muestra solo esos campos.
                .andExpect(content().string(containsString("\"Alimentos|Arroz\":{")))
                .andExpect(content().string(containsString("\"dato\":\"VENCIMIENTO\"")))
                .andExpect(content().string(containsString("\"dato\":\"ESTADO\"")))
                .andExpect(content().string(containsString("\"dato\":\"NINGUNO\"")));
    }

    @Test
    void registrarDonacion_mandaTodosLosBienesConSuFotoYSoloElDatoQuePideCadaUno() throws Exception {
        String vence = java.time.LocalDate.now().plusDays(60).toString();
        MockMultipartFile foto = new MockMultipartFile("foto1", "campera.jpg", "image/jpeg", new byte[] {1, 2, 3});
        mockMvc.perform(multipart("/admin/donaciones/nueva").file(foto).param("donante", DONANTE).param("representante", "30111222")
                        .param("descripcion", "Mudanza de la oficina")
                        .param("bienes[0].subcategoria", "Alimentos|Arroz").param("bienes[0].descripcion", "Arroz 1 kg")
                        .param("bienes[0].cantidad", "120").param("bienes[0].vencimiento", vence).param("bienes[0].usado", "true")
                        .param("bienes[1].subcategoria", "Ropa|Abrigo").param("bienes[1].descripcion", "Camperas")
                        .param("bienes[1].cantidad", "30").param("bienes[1].usado", "true")
                        .param("bienes[2].subcategoria", "Higiene|Jabón").param("bienes[2].descripcion", "Jabón en barra")
                        .param("bienes[2].cantidad", "12").param("bienes[2].usado", "false"))
                .andExpect(redirectedUrl("/admin/donaciones/nueva/resultado"));

        AdminApi.NuevaDonacion donacion = api.ultimaDonacion;
        org.junit.jupiter.api.Assertions.assertEquals("Mudanza de la oficina", donacion.descripcion());
        org.junit.jupiter.api.Assertions.assertEquals(3, donacion.bienes().size());
        AdminApi.NuevoBien arroz = donacion.bienes().get(0);
        org.junit.jupiter.api.Assertions.assertEquals(vence, arroz.vencimiento());
        org.junit.jupiter.api.Assertions.assertNull(arroz.usado());
        org.junit.jupiter.api.Assertions.assertEquals("KILOGRAMO", arroz.unidad());
        org.junit.jupiter.api.Assertions.assertNull(arroz.foto());
        AdminApi.NuevoBien camperas = donacion.bienes().get(1);
        org.junit.jupiter.api.Assertions.assertEquals(Boolean.TRUE, camperas.usado());
        org.junit.jupiter.api.Assertions.assertNull(camperas.vencimiento());
        org.junit.jupiter.api.Assertions.assertEquals("campera.jpg", camperas.foto().nombre());
        AdminApi.NuevoBien jabon = donacion.bienes().get(2);
        org.junit.jupiter.api.Assertions.assertNull(jabon.usado());
        org.junit.jupiter.api.Assertions.assertNull(jabon.vencimiento());
    }

    @Test
    void registrarDonacion_conErrores_vuelveAlCarritoConLosBienesYDiceCualFalla() throws Exception {
        pagina(multipart("/admin/donaciones/nueva").param("donante", DONANTE).param("representante", "30111222")
                        .param("descripcion", "Alimentos")
                        .param("bienes[0].subcategoria", "Alimentos|Arroz").param("bienes[0].descripcion", "Arroz sin fecha")
                        .param("bienes[0].cantidad", "10")
                        .param("bienes[1].subcategoria", "Ropa|Abrigo").param("bienes[1].descripcion", "Camperas")
                        .param("bienes[1].cantidad", "3").param("bienes[1].usado", "false"))
                .andExpect(content().string(containsString("Bien 1 (Arroz sin fecha): falta la fecha de vencimiento.")))
                .andExpect(content().string(not(containsString("Bien 2"))))
                .andExpect(content().string(containsString("\"descripcion\":\"Camperas\"")));
        org.junit.jupiter.api.Assertions.assertNull(api.ultimaDonacion);
    }

    @Test
    void registrarDonacion_sinBienes_noSeRegistra() throws Exception {
        pagina(multipart("/admin/donaciones/nueva").param("donante", DONANTE).param("representante", "30111222")
                        .param("descripcion", "Vacía"))
                .andExpect(content().string(containsString("Agregá al menos un bien a la donación.")));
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
        // La baja se confirma en una ventana emergente del listado y del detalle, no en una página aparte.
        pagina("/admin/donantes")
                .andExpect(content().string(containsString("data-dt-dialog-open=\"baja-" + DONANTE + "\"")))
                .andExpect(content().string(containsString("action=\"/admin/donantes/" + DONANTE + "/baja\"")))
                .andExpect(content().string(containsString("¿Dar de baja a Arcos Plateados S.A.?")))
                .andExpect(content().string(containsString("Confirmar baja")));
        pagina("/admin/donantes/" + DONANTE)
                .andExpect(content().string(containsString("data-dt-dialog-open=\"baja-donante\"")))
                .andExpect(content().string(containsString("Se conserva el historial: sus 3 donaciones siguen visibles.")));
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
        pagina("/admin/entidades")
                .andExpect(content().string(containsString("data-dt-dialog-open=\"baja-" + ENTIDAD + "\"")))
                .andExpect(content().string(containsString("action=\"/admin/entidades/" + ENTIDAD + "/baja\"")));
        pagina("/admin/entidades/" + ENTIDAD)
                .andExpect(content().string(containsString("data-dt-dialog-open=\"baja-entidad\"")))
                .andExpect(content().string(containsString("Tiene 1 necesidad vigente que deja de considerarse en la asignación.")));
        mockMvc.perform(post("/admin/entidades/" + ENTIDAD + "/baja")).andExpect(redirectedUrl("/admin/entidades"));
        mockMvc.perform(get("/admin/entidades/no-existe")).andExpect(status().isNotFound());
    }

    @Test
    void elAvisoDeErrorFlotaPeroNoSeCierraSolo() throws Exception {
        // El contenedor programa el cierre; el JS no cierra los de error (dt-toast--danger), quedan hasta tocar la X.
        pagina(get("/admin/donantes").flashAttr("avisoTono", "danger").flashAttr("avisoTitulo", "No se dio de baja."))
                .andExpect(content().string(containsString("dt-toasts dt-toasts--arriba")))
                .andExpect(content().string(containsString("dt-toast dt-toast--danger")))
                .andExpect(content().string(containsString("role=\"alert\"")))
                .andExpect(content().string(containsString("aria-label=\"Cerrar aviso\"")));
    }

    @Test
    void registrarDonacionBuscaSubcategoriaEnUnSoloCampo() throws Exception {
        pagina("/admin/donaciones/nueva?donante=" + DONANTE)
                .andExpect(content().string(containsString("data-dt-con-buscador=\"true\"")));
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
        pagina("/admin/camiones")
                .andExpect(content().string(containsString("data-dt-dialog-open=\"baja-AB123CD\"")))
                .andExpect(content().string(containsString("action=\"/admin/camiones/AB123CD/baja\"")))
                .andExpect(content().string(containsString("Borrar definitivamente")))
                .andExpect(content().string(containsString("Mejor usá «Marcar no disponible»")));
    }

    @Test
    void rutasConBotonParaVerUnaSolaYVolverATodas() throws Exception {
        // Cada tarjeta tiene su "Ver en el mapa"; "Ver todas las rutas" arranca oculto y lo muestra el JS al filtrar.
        pagina("/admin/rutas")
                .andExpect(content().string(containsString("data-rutas-ver=\"AB123CD\"")))
                .andExpect(content().string(containsString("data-rutas-tarjeta=\"AB123CD\"")))
                .andExpect(content().string(containsString("Ver en el mapa")))
                .andExpect(content().string(containsString("data-rutas-ver-todas=\"true\"")))
                .andExpect(content().string(containsString("Ver todas las rutas")));
    }

    @Test
    void rutasSeFiltranPorPatenteYEstadoYSePaginan() throws Exception {
        pagina("/admin/rutas")
                .andExpect(content().string(containsString("aria-label=\"Filtrar rutas\"")))
                .andExpect(content().string(containsString("Estado de la ruta")))
                .andExpect(content().string(containsString("Página 1 de 1 · 1 resultado")));
        pagina("/admin/rutas?q=ab123")
                .andExpect(content().string(containsString("data-rutas-tarjeta=\"AB123CD\"")));
        pagina("/admin/rutas?q=ZZ999")
                .andExpect(content().string(containsString("Ninguna ruta coincide con el filtro")))
                .andExpect(content().string(not(containsString("data-rutas-tarjeta=\"AB123CD\""))))
                // El resumen sigue siendo del día completo, aunque el filtro no deje ninguna.
                .andExpect(content().string(containsString("Camiones con ruta")));
        pagina("/admin/rutas?estado=terminada")
                .andExpect(content().string(containsString("Ninguna ruta coincide con el filtro")));
    }

    @Test
    void usuariosInternosChoferesConSusCamiones() throws Exception {
        pagina("/admin/usuarios")
                .andExpect(content().string(containsString("Usuarios internos")))
                .andExpect(content().string(containsString("Juan Pérez")))
                .andExpect(content().string(containsString("AB123CD")))
                .andExpect(content().string(containsString("Ninguno todavía")))
                .andExpect(content().string(containsString("Agregar chofer")))
                .andExpect(content().string(containsString("data-dt-dialog-open=\"baja-" + AdminApiDePrueba.JUAN + "\"")));
        pagina("/admin/usuarios?q=gomez")
                .andExpect(content().string(containsString("Ana Gómez")))
                .andExpect(content().string(not(containsString("Juan Pérez"))));
    }

    @Test
    void usuariosInternosAdministradoresSinPoderDarseDeBajaASiMismo() throws Exception {
        pagina("/admin/usuarios?tipo=admins")
                .andExpect(content().string(containsString("Carla Méndez")))
                .andExpect(content().string(containsString("Agregar administrador")))
                .andExpect(content().string(containsString("data-dt-dialog-open=\"baja-u-otro-admin\"")))
                .andExpect(content().string(not(containsString("data-dt-dialog-open=\"baja-u-admin\""))));
        mockMvc.perform(post("/admin/usuarios/admins/u-admin/baja"))
                .andExpect(redirectedUrl("/admin/usuarios?tipo=admins"));
        org.junit.jupiter.api.Assertions.assertFalse(api.acciones.contains("baja admins u-admin"));
        mockMvc.perform(post("/admin/usuarios/admins/u-otro-admin/baja"))
                .andExpect(redirectedUrl("/admin/usuarios?tipo=admins"));
        org.junit.jupiter.api.Assertions.assertTrue(api.acciones.contains("baja admins u-otro-admin"));
    }

    @Test
    void altaDeChoferYDeAdminSinContrasena() throws Exception {
        pagina("/admin/usuarios/nuevo?tipo=choferes")
                .andExpect(content().string(containsString("Nuevo chofer")))
                .andExpect(content().string(containsString("contraseña temporal")))
                .andExpect(content().string(not(containsString("name=\"contrasena\""))));
        mockMvc.perform(post("/admin/usuarios/nuevo").param("tipo", "choferes").param("nombre", "Pedro")
                        .param("apellido", "Ruiz").param("email", "pedro2@donatrack.com"))
                .andExpect(redirectedUrl("/admin/usuarios?tipo=choferes"));
        org.junit.jupiter.api.Assertions.assertTrue(api.acciones.contains("crear chofer Pedro Ruiz pedro2@donatrack.com"));

        // Al admin tampoco se le pide contraseña: le llega una temporal por mail.
        pagina("/admin/usuarios/nuevo?tipo=admins")
                .andExpect(content().string(containsString("Nuevo administrador")))
                .andExpect(content().string(not(containsString("name=\"contrasena\""))));
        mockMvc.perform(post("/admin/usuarios/nuevo").param("tipo", "admins").param("nombre", "Lía").param("apellido", "Paz")
                        .param("email", "lia@donatrack.com"))
                .andExpect(redirectedUrl("/admin/usuarios?tipo=admins"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash()
                        .attribute("avisoTexto", "Le enviamos a lia@donatrack.com una contraseña temporal; la cambia al entrar."));
        org.junit.jupiter.api.Assertions.assertTrue(api.acciones.contains("crear admin lia@donatrack.com"));
    }

    @Test
    void altaConEmailRepetidoOInvalidoVuelveAlFormulario() throws Exception {
        pagina(post("/admin/usuarios/nuevo").param("tipo", "choferes").param("nombre", "Pedro").param("apellido", "Ruiz")
                        .param("email", "repetido@donatrack.com"))
                .andExpect(content().string(containsString("Ya hay un usuario con ese email.")));
        pagina(post("/admin/usuarios/nuevo").param("tipo", "choferes").param("nombre", "").param("apellido", "Ruiz")
                        .param("email", "no-es-email"))
                .andExpect(content().string(containsString("Ingresá el nombre.")))
                .andExpect(content().string(containsString("Ingresá un email válido")));
    }

    @Test
    void usuariosDadosDeBajaEnSuPestanaConReactivar() throws Exception {
        pagina("/admin/usuarios?tipo=choferes&estado=bajas")
                .andExpect(content().string(containsString("Dados de baja")))
                .andExpect(content().string(containsString("Luis Vega")))
                .andExpect(content().string(containsString("action=\"/admin/usuarios/choferes/u-chofer-baja/reactivar\"")))
                .andExpect(content().string(not(containsString("/admin/usuarios/choferes/u-chofer-baja/editar"))))
                .andExpect(content().string(not(containsString("Juan Pérez"))));
        mockMvc.perform(post("/admin/usuarios/choferes/u-chofer-baja/reactivar"))
                .andExpect(redirectedUrl("/admin/usuarios?tipo=choferes"));
        org.junit.jupiter.api.Assertions.assertTrue(api.acciones.contains("reactivar choferes u-chofer-baja"));
        pagina("/admin/usuarios?tipo=admins&estado=bajas")
                .andExpect(content().string(containsString("No hay usuarios dados de baja")));
    }

    @Test
    void edicionDeUnUsuarioInterno() throws Exception {
        pagina("/admin/usuarios/choferes/" + AdminApiDePrueba.ANA + "/editar")
                .andExpect(content().string(containsString("Editar a Ana Gómez")))
                .andExpect(content().string(containsString("value=\"ana@donatrack.com\"")));
        mockMvc.perform(post("/admin/usuarios/choferes/" + AdminApiDePrueba.ANA + "/editar").param("nombre", "Ana")
                        .param("apellido", "Gómez").param("email", "ana.gomez@donatrack.com"))
                .andExpect(redirectedUrl("/admin/usuarios?tipo=choferes"));
        org.junit.jupiter.api.Assertions.assertTrue(api.acciones.contains("modificar choferes " + AdminApiDePrueba.ANA + " ana.gomez@donatrack.com"));
        mockMvc.perform(get("/admin/usuarios/choferes/no-existe/editar")).andExpect(status().isNotFound());
    }

    @Test
    void camionesConSusChoferesHabilitados() throws Exception {
        pagina("/admin/camiones")
                .andExpect(content().string(containsString("Juan Pérez, ")))
                .andExpect(content().string(containsString("Ana Gómez")));
        // El formulario lista los choferes y marca los habilitados.
        pagina("/admin/camiones/AB123CD/editar")
                .andExpect(content().string(containsString("Choferes habilitados")))
                .andExpect(content().string(containsString("name=\"conChoferes\"")))
                .andExpect(content().string(containsString("value=\"" + AdminApiDePrueba.ANA + "\" checked=\"checked\"")));

        mockMvc.perform(post("/admin/camiones/AB123CD/editar").param("volumen", "16").param("altura", "2.5")
                        .param("peso", "3000").param("disponible", "true")
                        .param("conChoferes", "true").param("choferes", AdminApiDePrueba.ANA))
                .andExpect(redirectedUrl("/admin/camiones"));
        org.junit.jupiter.api.Assertions.assertTrue(api.acciones.contains(
                "modificar camion AB123CD disponible=true choferes=[" + AdminApiDePrueba.ANA + "]"));

        // Sin la lista en el formulario (por ejemplo, autenticación no respondió), los choferes no se tocan.
        mockMvc.perform(post("/admin/camiones/AB123CD/editar").param("volumen", "16").param("altura", "2.5")
                        .param("peso", "3000").param("disponible", "true"))
                .andExpect(redirectedUrl("/admin/camiones"));
        org.junit.jupiter.api.Assertions.assertTrue(api.acciones.contains("modificar camion AB123CD disponible=true"));
    }

    @Test
    void rutasMuestranQuienLasInicioYSePuedenReasignar() throws Exception {
        pagina("/admin/rutas")
                .andExpect(content().string(containsString("Iniciada por Juan Pérez a las 08:15.")))
                .andExpect(content().string(containsString("action=\"/admin/rutas/reasignar\"")))
                // Solo se ofrece pasarla a los otros choferes habilitados del camión.
                .andExpect(content().string(containsString(">Ana Gómez</option>")))
                .andExpect(content().string(not(containsString(">Juan Pérez</option>"))));

        mockMvc.perform(post("/admin/rutas/reasignar").param("patente", "AB123CD").param("fecha", "2026-12-02")
                        .param("idChofer", AdminApiDePrueba.ANA))
                .andExpect(redirectedUrl("/admin/rutas?fecha=2026-12-02"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash()
                        .attribute("avisoTitulo", "La ruta del camión AB123CD pasó a Ana Gómez."));
        org.junit.jupiter.api.Assertions.assertTrue(api.acciones.contains("reasignar AB123CD 2026-12-02 " + AdminApiDePrueba.ANA));
    }

    @Test
    void camionesAccionRapidaDeDisponibilidad() throws Exception {
        // En la fila: un botón para cambiar la disponibilidad sin entrar a editar.
        pagina("/admin/camiones")
                .andExpect(content().string(containsString("action=\"/admin/camiones/AB123CD/disponibilidad\"")))
                .andExpect(content().string(containsString("Marcar no disponible")))
                .andExpect(content().string(containsString("name=\"disponible\" value=\"false\"")));

        mockMvc.perform(post("/admin/camiones/AB123CD/disponibilidad").param("disponible", "false"))
                .andExpect(redirectedUrl("/admin/camiones?vista=no-disponibles"));
        org.junit.jupiter.api.Assertions.assertTrue(api.acciones.contains("modificar camion AB123CD disponible=false"));

        mockMvc.perform(post("/admin/camiones/AB123CD/disponibilidad").param("disponible", "true"))
                .andExpect(redirectedUrl("/admin/camiones"));
        org.junit.jupiter.api.Assertions.assertTrue(api.acciones.contains("modificar camion AB123CD disponible=true"));

        mockMvc.perform(post("/admin/camiones/NOEXISTE/disponibilidad").param("disponible", "true"))
                .andExpect(status().isNotFound());
    }

    @Test
    void camionesRutasRankingYCategorias() throws Exception {
        pagina("/admin/camiones");
        pagina("/admin/camiones/nuevo");
        mockMvc.perform(post("/admin/camiones/nuevo").param("patente", "MN012OP").param("volumen", "16")
                        .param("altura", "2.5").param("peso", "3000").param("disponible", "true"))
                .andExpect(redirectedUrl("/admin/camiones"));
        pagina("/admin/camiones/AB123CD/editar");
        pagina("/admin/rutas");
        pagina("/admin/ranking");
        pagina("/admin/ranking/historial?mes=1&anio=2025");
        pagina("/admin/categorias");
    }

    @Test
    void categorias_alCrearUnaSubcategoriaSeEligeQuePideAlDonar() throws Exception {
        pagina("/admin/categorias").andExpect(content().string(containsString("Al donar, pedir")))
                .andExpect(content().string(containsString("Fecha de vencimiento")))
                .andExpect(content().string(containsString("Nuevo o usado")));
        mockMvc.perform(post("/admin/categorias/Alimentos/subcategorias").param("subcategoria", "Legumbres").param("dato", "VENCIMIENTO"))
                .andExpect(redirectedUrl("/admin/categorias"));
        org.junit.jupiter.api.Assertions.assertTrue(api.acciones.contains("subcategoria Legumbres pide VENCIMIENTO"));
    }

    @Test
    void categorias_cadaSubcategoriaMuestraSuUnidadYQueSePideAlDonar() throws Exception {
        pagina("/admin/categorias")
                .andExpect(content().string(containsString("kg · Fecha de vencimiento")))
                .andExpect(content().string(containsString("unidades · Nuevo o usado")))
                .andExpect(content().string(containsString("dialogo-subcategoria")))
                .andExpect(content().string(containsString("data-categoria=\"Ropa\"")))
                .andExpect(content().string(containsString("href=\"/admin/categorias\"")))
                .andExpect(content().string(not(containsString("Primera subcategoría"))));
    }

    @Test
    void categorias_desdeElPopUpSeAgregaALaCategoriaElegida() throws Exception {
        mockMvc.perform(post("/admin/categorias/subcategorias").param("categoria", "Ropa").param("subcategoria", "Zapatillas")
                        .param("unidad", "UNIDAD").param("dato", "ESTADO"))
                .andExpect(redirectedUrl("/admin/categorias"))
                .andExpect(flash().attribute("avisoTono", "success"));
        org.junit.jupiter.api.Assertions.assertTrue(api.acciones.contains("subcategoria Zapatillas pide ESTADO"));
    }

    @Test
    void categorias_unNombreDeOtraCategoriaNoSeRepiteYSeExplica() throws Exception {
        mockMvc.perform(post("/admin/categorias/subcategorias").param("categoria", "Ropa").param("subcategoria", "arroz"))
                .andExpect(flash().attribute("avisoTono", "danger"))
                .andExpect(flash().attribute("avisoTitulo", "«arroz» ya existe en Alimentos."));
        org.junit.jupiter.api.Assertions.assertFalse(api.acciones.stream().anyMatch(a -> a.startsWith("subcategoria arroz")));
    }

    @Test
    void categorias_unaCategoriaQueNoExisteNoSeUsa() throws Exception {
        mockMvc.perform(post("/admin/categorias/subcategorias").param("categoria", "Inventada").param("subcategoria", "Algo"))
                .andExpect(flash().attribute("avisoTono", "danger"));
    }

    @Test
    void detalle_muestraLosBienesSeparadosPorSubcategoria() throws Exception {
        pagina("/admin/donaciones/" + PENDIENTE)
                .andExpect(content().string(containsString("Bienes de la donación")))
                .andExpect(content().string(containsString("Se separó en 2 donaciones independientes")))
                .andExpect(content().string(containsString("Arroz largo fino")))
                .andExpect(content().string(containsString("20 kg")))
                .andExpect(content().string(containsString("Vence el 10/01/2027")))
                .andExpect(content().string(containsString("Abrigo de lana")))
                .andExpect(content().string(containsString("Usado")))
                .andExpect(content().string(containsString("/fotos/bienes/abrigo.jpg")));
    }

    @Test
    void rankingHistorial_soloOfreceLosMesesYAniosQueTienenRanking() throws Exception {
        pagina("/admin/ranking/historial?mes=10&anio=2026")
                .andExpect(content().string(containsString("<option value=\"2026\"")))
                .andExpect(content().string(containsString("<option value=\"2025\"")))
                .andExpect(content().string(not(containsString("<option value=\"2024\""))))
                .andExpect(content().string(containsString("Noviembre")))
                .andExpect(content().string(containsString("Octubre")))
                .andExpect(content().string(not(containsString("Marzo"))));
    }

    @Test
    void rankingHistorial_unMesSinRanking_muestraElMasReciente() throws Exception {
        pagina("/admin/ranking/historial?mes=3&anio=2024")
                .andExpect(content().string(containsString("No hay ranking de ese mes.")))
                .andExpect(content().string(containsString("Ranking de Noviembre 2026")));
    }

    @Test
    void rutas_cadaParadaMuestraSusDonaciones() throws Exception {
        pagina("/admin/rutas")
                .andExpect(content().string(containsString("Ver las 2 donaciones")))
                .andExpect(content().string(containsString("href=\"/admin/donaciones/" + PENDIENTE + "\"")))
                .andExpect(content().string(containsString("D-11111111")))
                .andExpect(content().string(containsString("Alimentos › Arroz")))
                .andExpect(content().string(containsString("Donación sin-dato")));
    }

    @Test
    void camiones_seBuscanPorPatente() throws Exception {
        pagina("/admin/camiones?q=ab 123-cd")
                .andExpect(content().string(containsString("Buscar por patente")))
                .andExpect(content().string(containsString("AB123CD")));
        pagina("/admin/camiones?q=ZZ999")
                .andExpect(content().string(containsString("No hay camiones con la patente ZZ999")))
                .andExpect(content().string(not(containsString("<td>AB123CD"))));
    }
}
