package com.donatrack.cliente.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.donatrack.cliente.SeguridadDePrueba;
import com.donatrack.cliente.conexiones.ConexionBroker;
import com.donatrack.cliente.conexiones.FabricaClientes;
import com.donatrack.cliente.conexiones.ServidorDePrueba;

/** El seguimiento de entidad y donante muestra la ruta completa de hoy del camión que lleva sus donaciones. */
class MapaRutasCamionesTest {

    private ServidorDePrueba servidor;
    private ConexionBroker broker;

    @BeforeEach
    void iniciar() throws IOException {
        servidor = ServidorDePrueba.iniciar();
        broker = new ConexionBroker(new FabricaClientes(Duration.ofSeconds(5)), servidor.url());
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                SeguridadDePrueba.usuario("ENTIDAD_BENEFICIARIA"), null, List.of()));
    }

    @AfterEach
    void cerrar() {
        SecurityContextHolder.clearContext();
        servidor.close();
    }

    @Test
    @SuppressWarnings("unchecked")
    void soloLaRutaDelCamionQueLlevaSusDonaciones_conTodasSusParadas() {
        servidor.responder("GET", "/api/rutas", 200, "application/json", """
                [{"patenteCamion":"AE123BC","latitudCamion":-34.6,"longitudCamion":-58.4,"paradaActual":1,
                  "fechaInicio":"2026-12-05T08:00:00","paradas":[
                   {"orden":1,"estado":"ENTREGADA","idsDonaciones":["a"],"direccionEntrega":{"calle":"Rivadavia","numero":2100,"ciudad":"CABA","latitud":-34.6,"longitud":-58.4}},
                   {"orden":2,"estado":"EN_TRASLADO","idsDonaciones":["b"],"direccionEntrega":{"calle":"Maipú","numero":1800,"ciudad":"Vicente López","latitud":-34.5,"longitud":-58.5}}]},
                 {"patenteCamion":"AF456DE","paradaActual":0,"paradas":[
                   {"orden":1,"estado":"PENDIENTE","idsDonaciones":["c"],"direccionEntrega":{"calle":"Mitre","numero":900,"ciudad":"Avellaneda","latitud":-34.66,"longitud":-58.36}}]}]""");

        List<Map<String, Object>> mapa = MapaRutasCamiones.de(broker, List.of("AE123BC"));

        assertEquals(1, mapa.size());
        assertEquals("AE123BC", mapa.get(0).get("patente"));
        List<Map<String, Object>> paradas = (List<Map<String, Object>>) mapa.get(0).get("paradas");
        assertEquals(2, paradas.size());
        assertEquals("Parada 2", paradas.get(1).get("entidad"));
        assertTrue(((String) paradas.get(1).get("direccion")).contains("Maipú 1800"));
    }

    @Test
    void sinCamionAsignado_noPideNada() {
        assertTrue(MapaRutasCamiones.de(broker, java.util.Arrays.asList((String) null)).isEmpty());
    }
}
