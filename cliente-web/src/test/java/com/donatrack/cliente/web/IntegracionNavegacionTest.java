package com.donatrack.cliente.web;

import static com.donatrack.cliente.SeguridadDePrueba.como;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import com.donatrack.cliente.publico.api.mock.DonacionesPublicasApiMock;
import com.donatrack.cliente.publico.api.mock.EntidadesPublicasApiMock;
import com.donatrack.cliente.publico.api.mock.RankingPublicoApiMock;
import com.donatrack.cliente.web.donante.DonanteApi;
import com.donatrack.cliente.web.entidad.EntidadApi;

/**
 * Integración de las áreas con la aplicación completa (seguridad real incluida): público, donante, entidad,
 * administración y chofer. Si dos controllers declararan el mismo endpoint, el contexto no levantaría.
 */
@SpringBootTest
@Import({DonacionesPublicasApiMock.class, RankingPublicoApiMock.class, EntidadesPublicasApiMock.class,
        com.donatrack.cliente.web.admin.AdminApiDePrueba.class})
@AutoConfigureMockMvc
class IntegracionNavegacionTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping mappings;

    @MockitoBean
    private DonanteApi donanteApi;

    @MockitoBean
    private EntidadApi entidadApi;

    @MockitoBean
    private com.donatrack.cliente.web.chofer.ChoferApi choferApi;

    /** Páginas públicas que se abren por GET sin sesión. */
    private static final List<String> PUBLICAS = List.of(
            "/", "/mapa", "/galeria", "/legal", "/entidades", "/entidades/6f1c2a10-1d4e-4c51-9a10-000000000010",
            "/sesion-expirada", "/login", "/registro", "/recuperar-contrasena", "/componentes");

    /** Páginas de cada área, abiertas con un usuario de ese rol. */
    private static final Map<String, List<String>> POR_ROL = Map.of(
            "DONANTE", List.of("/donante", "/donante/donaciones", "/donante/seguimiento", "/donante/incentivos",
                    "/donante/entidades",
                    "/donante/perfil", "/donante/impacto"),
            "ENTIDAD_BENEFICIARIA", List.of("/entidad", "/entidad/necesidades", "/entidad/necesidades?vista=inactivas", "/entidad/necesidades/nueva",
                    "/entidad/donaciones", "/entidad/seguimiento"),
            "ADMIN", List.of("/admin", "/admin/donaciones", "/admin/donaciones/nueva",
                    "/admin/donaciones/11111111-1111-1111-1111-111111111111", "/admin/entregas-fallidas",
                    "/admin/asignacion", "/admin/donantes", "/admin/donantes?estado=bajas", "/admin/donantes/nuevo",
                    "/admin/donantes/aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa", "/admin/importar", "/admin/entidades",
                    "/admin/entidades?estado=bajas", "/admin/entidades/bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb",
                    "/admin/entidades/bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb/editar", "/admin/camiones",
                    "/admin/camiones?vista=no-disponibles", "/admin/camiones/nuevo", "/admin/ranking",
                    "/admin/ranking/historial", "/admin/rutas", "/admin/categorias"),
            "CHOFER", List.of("/chofer", "/chofer/hoja-de-ruta"));

    @BeforeEach
    void apisDeDonanteYEntidad() {
        when(donanteApi.donaciones(null, null, null)).thenReturn(List.of());
        when(donanteApi.incentivos()).thenReturn(new DonanteApi.Incentivos("Colaborador", true, null, List.of(),
                List.of(), List.of()));
        when(donanteApi.ranking()).thenReturn(new DonanteApi.Ranking("noviembre 2026", null, List.of()));
        when(donanteApi.analitica()).thenReturn(DonanteApi.Analitica.VACIA);
        when(donanteApi.evolucion(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any())).thenReturn(List.of());
        when(entidadApi.necesidades(true)).thenReturn(List.of());
        when(entidadApi.necesidades(false)).thenReturn(List.of());
        when(entidadApi.donaciones()).thenReturn(List.of());
        when(entidadApi.subcategorias()).thenReturn(List.of());
        when(choferApi.idChofer()).thenReturn("u-chofer");
        when(choferApi.patentes()).thenReturn(List.of("AB123CD"));
        when(choferApi.rutaDeHoy("AB123CD")).thenReturn(java.util.Optional.empty());
        when(entidadApi.datosEntidad()).thenReturn(new EntidadApi.DatosEntidad("Comedor Norte", null, null, null));
    }

    @Test
    void ningunEndpointSeRepiteEntreAreas() {
        Map<String, List<String>> porRuta = new HashMap<>();
        mappings.getHandlerMethods().forEach((info, metodo) -> {
            for (String ruta : rutas(info)) {
                for (Object verbo : info.getMethodsCondition().getMethods()) {
                    porRuta.computeIfAbsent(verbo + " " + ruta, k -> new ArrayList<>()).add(metodo.toString());
                }
            }
        });
        porRuta.forEach((ruta, metodos) -> assertThat(metodos).as(ruta).hasSize(1));
        assertThat(porRuta).containsKeys("GET /", "GET /donante", "GET /entidad", "GET /admin", "GET /chofer");
    }

    @Test
    void lasPaginasPublicasRenderizanSinSesion() throws Exception {
        for (String pagina : PUBLICAS) {
            mockMvc.perform(get(pagina))
                    .andExpect(status().isOk())
                    .andExpect(content().string(not(containsString("${"))));
        }
    }

    @Test
    void cadaAreaRenderizaConSuRolYPideLoginSinSesion() throws Exception {
        for (Map.Entry<String, List<String>> area : POR_ROL.entrySet()) {
            for (String pagina : area.getValue()) {
                mockMvc.perform(get(pagina).with(como(area.getKey())))
                        .andExpect(status().isOk())
                        .andExpect(content().string(not(containsString("${"))))
                        // El modal de cuenta cierra la sesión de verdad (POST /logout con CSRF).
                        .andExpect(content().string(containsString("action=\"/logout\"")))
                        // Desde cualquier área se puede volver a la página principal del sitio.
                        .andExpect(content().string(containsString("aria-label=\"Ir a la página principal de DonaTrack\"")));
                mockMvc.perform(get(pagina))
                        .andExpect(status().is3xxRedirection())
                        .andExpect(redirectedUrlPattern("**/login"));
            }
        }
    }

    @Test
    void unRolNoEntraAlAreaDeOtro() throws Exception {
        mockMvc.perform(get("/admin").with(como("DONANTE"))).andExpect(status().isForbidden());
        mockMvc.perform(get("/donante").with(como("ENTIDAD_BENEFICIARIA"))).andExpect(status().isForbidden());
        mockMvc.perform(get("/entidad").with(como("CHOFER"))).andExpect(status().isForbidden());
        mockMvc.perform(get("/chofer").with(como("ADMIN"))).andExpect(status().isForbidden());
    }

    @Test
    void elRegistroPublicoEstaDisponible() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(content().string(containsString("href=\"/registro\"")));
        mockMvc.perform(get("/registro"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/registro/donante\"")))
                .andExpect(content().string(containsString("href=\"/registro/entidad\"")));
    }

    @Test
    void donanteYEntidadNoTienenCampanaDeNotificaciones() throws Exception {
        for (String[] p : new String[][] {{"/donante", "DONANTE"}, {"/entidad", "ENTIDAD_BENEFICIARIA"}}) {
            mockMvc.perform(get(p[0]).with(como(p[1])))
                    .andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("dt-bell"))));
        }
    }

    @Test
    void elInicioDeLaEntidadDaAccesoASusPantallas() throws Exception {
        mockMvc.perform(get("/entidad").with(como("ENTIDAD_BENEFICIARIA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/entidad/necesidades\"")))
                .andExpect(content().string(containsString("href=\"/entidad/donaciones\"")));
    }

    @Test
    void invitadoLlegaAlInicioSinLoguearse() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Iniciar Sesión")))
                .andExpect(content().string(containsString("href=\"/login\"")));
    }

    private static Iterable<String> rutas(RequestMappingInfo info) {
        return info.getPathPatternsCondition() != null
                ? info.getPathPatternsCondition().getPatternValues()
                : info.getPatternValues();
    }

}
