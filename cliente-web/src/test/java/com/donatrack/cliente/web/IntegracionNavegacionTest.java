package com.donatrack.cliente.web;

import org.springframework.context.annotation.Import;
import com.donatrack.cliente.publico.api.mock.DonacionesPublicasApiMock;
import com.donatrack.cliente.publico.api.mock.EntidadesPublicasApiMock;
import com.donatrack.cliente.publico.api.mock.RankingPublicoApiMock;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Integración de las cuatro áreas con la aplicación completa: público, donante, entidad y administración.
 * Si dos controllers declararan el mismo endpoint, el contexto no levantaría y este test fallaría.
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

    /** Páginas que se abren por GET sin datos previos (una por pantalla). */
    private static final List<String> PAGINAS = List.of(
            "/", "/mapa", "/galeria", "/legal", "/entidades", "/entidades/6f1c2a10-1d4e-4c51-9a10-000000000010",
            "/sesion-expirada",
            "/donante", "/donante/donaciones", "/donante/donaciones/DT-2026-041", "/donante/seguimiento/DT-2026-033",
            "/donante/incentivos", "/donante/perfil",
            "/entidad", "/entidad/necesidades", "/entidad/donaciones", "/entidad/donaciones/DT-2026-033/recepcion",
            "/entidad/seguimiento/DT-2026-033",
            "/admin", "/admin/donaciones", "/admin/donaciones/nueva", "/admin/donaciones/11111111-1111-1111-1111-111111111111",
            "/admin/entregas-fallidas", "/admin/asignacion", "/admin/donantes", "/admin/donantes/nuevo",
            "/admin/donantes/aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa", "/admin/importar",
            "/admin/entidades", "/admin/entidades/bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb", "/admin/entidades/bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb/editar", "/admin/camiones", "/admin/camiones/nuevo",
            "/admin/ranking", "/admin/ranking/historial",
            "/admin/rutas", "/admin/categorias",
            "/donante/notificaciones", "/donante/impacto", "/entidad/notificaciones", "/entidad/donaciones/DT-2026-025",
            "/entidad/necesidades/NEC-001/editar", "/chofer", "/chofer/hoja-de-ruta",
            "/componentes");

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
        assertThat(porRuta).containsKeys("GET /", "GET /donante", "GET /entidad", "GET /admin");
    }

    @Test
    void noHayRegistroPublico() throws Exception {
        for (String ruta : List.of("/registro", "/registro/donante-humano", "/registro/donante-juridico", "/registro/entidad")) {
            mockMvc.perform(get(ruta)).andExpect(status().isNotFound());
        }
        mockMvc.perform(get("/"))
                .andExpect(content().string(not(containsString("Registrarse"))))
                .andExpect(content().string(not(containsString("href=\"/registro"))));
    }

    @Test
    void todasLasPaginasRenderizan() throws Exception {
        for (String pagina : PAGINAS) {
            mockMvc.perform(get(pagina))
                    .andExpect(status().isOk())
                    .andExpect(content().string(not(containsString("${"))));
        }
    }

    @Test
    void elInicioDeLaEntidadDaAccesoASusPantallas() throws Exception {
        mockMvc.perform(get("/entidad"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Entregas en camino")))
                .andExpect(content().string(containsString("href=\"/entidad/necesidades\"")))
                .andExpect(content().string(containsString("href=\"/entidad/seguimiento/DT-2026-033\"")))
                .andExpect(content().string(containsString("href=\"/entidad/donaciones/DT-2026-033/recepcion\"")));
    }

    @Test
    void sinSesionElModalDeCuentaOfreceIniciarSesion() throws Exception {
        mockMvc.perform(get("/admin"))
                .andExpect(content().string(containsString("<dialog")))
                .andExpect(content().string(containsString("data-dt-dialog-open=")))
                .andExpect(content().string(containsString("Modo demostración.")))
                .andExpect(content().string(containsString("href=\"/login\"")))
                .andExpect(content().string(not(containsString("action=\"/logout-demo\""))));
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
