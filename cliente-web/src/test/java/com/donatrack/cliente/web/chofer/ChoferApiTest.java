package com.donatrack.cliente.web.chofer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.donatrack.cliente.SeguridadDePrueba;
import com.donatrack.cliente.conexiones.ConexionBroker;
import com.donatrack.cliente.conexiones.ConexionDonaciones;
import com.donatrack.cliente.conexiones.FabricaClientes;
import com.donatrack.cliente.conexiones.ServidorDePrueba;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.web.admin.AdminDatos.RutaDetalle;

/** El chofer pide sus camiones con su propio id y lee la hoja de ruta del broker. */
class ChoferApiTest {

    private static final String JSON = "application/json";

    private ServidorDePrueba servidor;
    private ChoferApi api;

    @BeforeEach
    void iniciar() throws IOException {
        servidor = ServidorDePrueba.iniciar();
        FabricaClientes fabrica = new FabricaClientes(Duration.ofSeconds(5));
        api = new ChoferApi(new ConexionBroker(fabrica, servidor.url()), new ConexionDonaciones(fabrica, servidor.url()));
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                SeguridadDePrueba.usuario("CHOFER"), null, List.of()));
    }

    @AfterEach
    void cerrar() {
        servidor.close();
        SecurityContextHolder.clearContext();
    }

    @Test
    void pideSusCamionesConSuPropioId() {
        // SeguridadDePrueba.usuario("CHOFER") tiene id de usuario "u-chofer".
        servidor.responder("GET", "/api/choferes/u-chofer/camiones", 200, JSON,
                "[{\"patente\":\"AB123CD\",\"idsChoferes\":[\"u-chofer\"]},{\"patente\":\"CD456EF\"}]");

        assertEquals(List.of("AB123CD", "CD456EF"), api.patentes());
    }

    @Test
    void leeLaHojaDeRutaConQuienLaInicio() {
        servidor.responder("GET", "/api/rutas/detalle", 200, JSON, """
                {"patenteCamion":"AB123CD","latitudCamion":-34.6,"longitudCamion":-58.4,
                 "idChofer":"u-chofer","fechaInicio":"2026-12-02T08:15:00",
                 "paradas":[{"orden":1,"estado":"ENTREGADA","idsDonaciones":["d1","d2"],
                             "direccionEntrega":{"calle":"Corrientes","numero":1234,"ciudad":"CABA","latitud":-34.6,"longitud":-58.4}},
                            {"orden":2,"estado":"EN_TRASLADO","idsDonaciones":["d3"],
                             "direccionEntrega":{"calle":"Belgrano","numero":200,"ciudad":"CABA"}}]}""");

        RutaDetalle ruta = api.rutaDeHoy("AB123CD").orElseThrow();

        assertEquals("u-chofer", ruta.idChofer());
        assertEquals(LocalDateTime.of(2026, 12, 2, 8, 15), ruta.fechaInicio());
        assertEquals("08:15", ruta.horaInicio());
        assertEquals("Corrientes 1234, CABA", ruta.paradas().get(0).direccion());
        assertEquals(2, ruta.paradas().get(0).donaciones());
        assertEquals("Belgrano 200, CABA", ruta.proxima().direccion());
        assertNull(ruta.paradas().get(1).latitud());
        assertTrue(servidor.ultima().consulta().contains("patente=AB123CD"), servidor.ultima().consulta());
    }

    @Test
    void sinRutaHoyVieneVacio() {
        servidor.responder("GET", "/api/rutas/detalle", 404, JSON, "{}");

        assertTrue(api.rutaDeHoy("AB123CD").isEmpty());
    }

    @Test
    void iniciarYSiYaLaInicioOtroLlegaElConflicto() {
        servidor.responder("POST", "/api/rutas/iniciar", 200, "text/plain", "Ruta iniciada correctamente.");
        api.iniciar("AB123CD");
        assertEquals(1, servidor.cantidad("POST", "/api/rutas/iniciar"));

        servidor.responder("POST", "/api/rutas/iniciar", 409, "text/plain", "La ruta ya la inició otro chofer.");
        ConexionException error = assertThrows(ConexionException.class, () -> api.iniciar("AB123CD"));
        assertEquals(409, error.getEstado());
    }

    @Test
    void iniciar_soloLeAvisaADonacionesQueOrquestaElRestoConElBroker() {
        servidor.responder("POST", "/api/rutas/iniciar", 200, "text/plain", "");

        api.iniciar("AB123CD");

        assertEquals(1, servidor.cantidad("POST", "/api/rutas/iniciar"));
        assertEquals(0, servidor.cantidad("GET", "/api/rutas/detalle"));
        assertEquals(0, servidor.cantidad("PATCH", "/api/donaciones-independientes/en-traslado"));
    }
}
