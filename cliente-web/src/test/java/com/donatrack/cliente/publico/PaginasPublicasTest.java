package com.donatrack.cliente.publico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesRegex;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import com.donatrack.cliente.publico.vista.Toast;

class PaginasPublicasTest extends PublicoMvcTestBase {

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest(name = "GET {0}")
    @CsvSource(delimiter = '|', value = {
            "/                                       | Conectamos donaciones con quienes más las necesitan",
            "/mapa                                   | Mapa de donaciones entregadas",
            "/galeria                                | Galería de entregas",
            "/entidades                              | Entidades beneficiarias",
            "/entidades/" + ESCUELA_RURAL + "        | Escuela Rural N°10",
            "/legal                                  | Términos y privacidad",
            "/login                                  | Bienvenido a DonaTrack",
            "/recuperar-contrasena                   | Recuperar contraseña",
            "/registro                               | Creá tu cuenta",
            "/registro/donante-humano                | Registro de donante: persona humana",
            "/registro/donante-juridico              | Registro de donante: organización",
            "/registro/entidad                       | Registro de entidad beneficiaria",
            "/sesion-expirada                        | Tu sesión expiró por inactividad"
    })
    void cadaPaginaRespondeConSuTituloYSinExpresionesSinResolver(String ruta, String h1) throws Exception {
        String html = mockMvc.perform(get(ruta))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(h1 + "</h1>")))
                .andExpect(content().string(containsString("href=\"/legal\"")))
                .andExpect(content().string(containsString("DonaTrack · UTN FRBA · Grupo 11")))
                .andExpect(content().string(containsString("Saltar al contenido")))
                .andExpect(content().string(not(containsString(" th:"))))
                .andExpect(content().string(not(containsString("${"))))
                .andExpect(content().string(not(containsString("*{"))))
                .andReturn().getResponse().getContentAsString();
        assertThat(ocurrencias(html, "<h1")).as("un solo <h1> en " + ruta).isEqualTo(1);
    }

    @Test
    void landingMuestraPropositoDestacadasTop3YGaleria() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nuestro propósito")))
                .andExpect(content().string(containsString("Donaciones destacadas del último mes")))
                .andExpect(content().string(containsString("30 sillas escolares")))
                .andExpect(content().string(containsString("Top 3 del mes")))
                .andExpect(content().string(containsString("#1 · Lucía Fernández")))
                .andExpect(content().string(containsString("Transformador")))
                .andExpect(content().string(containsString("Ver galería completa")))
                .andExpect(content().string(containsString("href=\"/registro\"")))
                .andExpect(content().string(containsString("href=\"/mapa\"")))
                .andExpect(content().string(not(containsString("href=\"#\""))));
    }

    @Test
    void navbarMarcaComoActivaLaSeccionActual() throws Exception {
        mockMvc.perform(get("/entidades/" + ESCUELA_RURAL))
                .andExpect(content().string(matchesRegex(
                        "(?s).*class=\"dt-nav__link is-active\"\\s+href=\"/entidades\"\\s+aria-current=\"page\".*")))
                .andExpect(content().string(matchesRegex("(?s).*class=\"dt-nav__link\"\\s+href=\"/mapa\"\\s*>.*")))
                .andExpect(content().string(containsString("href=\"/login\"")))
                .andExpect(content().string(containsString("href=\"/registro\"")));
    }

    @Test
    void mapaIncluyeElJsonDeLosPuntosYLaListaAlternativa() throws Exception {
        mockMvc.perform(get("/mapa"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("role=\"region\" aria-label=\"Mapa de donaciones entregadas\"")))
                .andExpect(content().string(containsString("\"idEntidad\":\"" + ESCUELA_RURAL + "\"")))
                .andExpect(content().string(containsString("\"latitud\":-34.3512")))
                .andExpect(content().string(containsString("\"donacionesRecibidas\":28")))
                .andExpect(content().string(containsString("Entidades que recibieron donaciones")))
                .andExpect(content().string(containsString("href=\"/entidades/" + ESCUELA_RURAL + "\"")))
                .andExpect(content().string(containsString("Cargando mapa")))
                .andExpect(content().string(containsString("/vendor/leaflet/leaflet.js")))
                .andExpect(content().string(containsString("/js/publico/mapa.js")));
    }

    @Test
    void galeriaMuestraFotosConAltYCargaDiferida() throws Exception {
        mockMvc.perform(get("/galeria"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("alt=\"Entrega de 30 sillas escolares a Escuela Rural N°10\"")))
                .andExpect(content().string(containsString("loading=\"lazy\"")))
                .andExpect(content().string(containsString("width=\"400\" height=\"300\"")))
                .andExpect(content().string(containsString("/img/publico/sillas.svg")));
    }

    @Test
    void buscadorDeEntidadesFiltraPorNombreOCiudad() throws Exception {
        mockMvc.perform(get("/entidades").param("q", "escobar"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Escuela Rural N°10")))
                .andExpect(content().string(containsString("Escobar Sonrisas")))
                .andExpect(content().string(containsString("2 entidades para «escobar»")))
                .andExpect(content().string(not(containsString("Hogar Gandulfo"))))
                .andExpect(content().string(not(containsString("Merendero Los Pibes"))));
    }

    @Test
    void busquedaSinResultadosMuestraEstadoVacio() throws Exception {
        mockMvc.perform(get("/entidades").param("q", "zzz"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No encontramos entidades para «zzz»")))
                .andExpect(content().string(containsString("Limpiar búsqueda")));
    }

    @Test
    void detalleDeEntidadMuestraNecesidadesConProgreso() throws Exception {
        mockMvc.perform(get("/entidades/" + ESCUELA_RURAL))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Necesidades vigentes (3)")))
                .andExpect(content().string(containsString("Extraordinaria · Inundación")))
                .andExpect(content().string(containsString("Recurrente · Mensual")))
                .andExpect(content().string(containsString("8 de 30 unidades")))
                .andExpect(content().string(containsString("role=\"progressbar\"")))
                .andExpect(content().string(containsString("Registrate como donante")))
                .andExpect(content().string(containsString("aria-label=\"Volver\"")));
    }

    @Test
    void entidadInexistenteResponde404ConPaginaAmigable() throws Exception {
        mockMvc.perform(get("/entidades/00000000-0000-4000-8000-000000000000"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("No encontramos esa entidad")));
        mockMvc.perform(get("/entidades/no-es-un-uuid"))
                .andExpect(status().isNotFound());
    }

    @Test
    void sinPermisoResponde403() throws Exception {
        mockMvc.perform(get("/sin-permiso"))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString("No tenés permiso para ver esta página</h1>")))
                .andExpect(content().string(containsString("Iniciar sesión con otra cuenta")))
                .andExpect(content().string(not(containsString(" th:"))));
    }

    @Test
    void legalCubreTerminosPrivacidadFotosYAccesibilidad() throws Exception {
        mockMvc.perform(get("/legal"))
                .andExpect(content().string(containsString("Ley 25.326")))
                .andExpect(content().string(containsString("Ley 26.653")))
                .andExpect(content().string(containsString("WCAG 2.1")))
                .andExpect(content().string(containsString("id=\"fotografias\"")))
                .andExpect(content().string(containsString("Proyecto académico.")));
    }

    @Test
    void googleMockVuelveAlLoginConAviso() throws Exception {
        mockMvc.perform(get("/oauth2/authorization/keycloak"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute(Toast.ATRIBUTO,
                        Toast.info("El inicio con Google se habilita cuando se integre el servicio de autenticación")));
    }

}
