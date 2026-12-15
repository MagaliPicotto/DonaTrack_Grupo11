package com.donatrack.cliente.conexiones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.donatrack.cliente.conexiones.errores.AvisosConexion;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.conexiones.errores.MensajesError;
import com.fasterxml.jackson.databind.JsonNode;

/** Conexion#graphqlRequest: devuelve "data" y convierte los "errors" de GraphQL en la falla HTTP equivalente. */
class ConexionGraphQlTest {

    private static final String QUERY = "query Prueba { donaciones { totalElementos } }";

    private ServidorDePrueba servidor;
    private ConexionDePrueba conexion;
    private MockHttpServletRequest request;

    @BeforeEach
    void iniciar() throws IOException {
        servidor = ServidorDePrueba.iniciar();
        conexion = new ConexionDePrueba(servidor.url(), Duration.ofSeconds(5));
        request = new MockHttpServletRequest();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @AfterEach
    void cerrar() {
        RequestContextHolder.resetRequestAttributes();
        servidor.close();
    }

    @Test
    void devuelveDataYMandaQueryYVariablesPorPost() {
        servidor.responderGraphQl("Prueba", "{\"donaciones\":{\"totalElementos\":7}}");

        JsonNode data = conexion.graphqlRequest(QUERY, Map.of("filtro", Map.of("estado", "ENTREGADO")));

        assertEquals(7, data.path("donaciones").path("totalElementos").asInt());
        String cuerpo = servidor.ultima().cuerpo();
        assertTrue(cuerpo.contains("\"query\":\"query Prueba"), cuerpo);
        assertTrue(cuerpo.contains("\"variables\":{\"filtro\":{\"estado\":\"ENTREGADO\"}}"), cuerpo);
        assertTrue(servidor.ultima().contentType().startsWith("application/json"), servidor.ultima().contentType());
    }

    @ParameterizedTest
    @CsvSource({"BAD_REQUEST,400", "ValidationError,400", "InvalidSyntax,400", "UNAUTHORIZED,401", "FORBIDDEN,403",
        "NOT_FOUND,404", "INTERNAL_ERROR,500"})
    void unErrorGraphQlFallaComoElEstadoHttpEquivalente(String clasificacion, int estado) {
        servidor.responderGraphQlCrudo("Prueba", "{\"errors\":[{\"message\":\"detalle del servicio\","
                + "\"extensions\":{\"classification\":\"" + clasificacion + "\"}}],\"data\":null}");

        ConexionException e = assertThrows(ConexionException.class, () -> conexion.graphqlRequest(QUERY, Map.of()));

        assertEquals(estado, e.getEstado());
        assertEquals(MensajesError.paraEstado(estado, "detalle del servicio"), e.getMessage());
        assertEquals(List.of(e.getMessage()), request.getAttribute(AvisosConexion.ATRIBUTO));
    }

    @Test
    void unErrorInternoNoMuestraElMensajeDelServicio() {
        servidor.responderGraphQlCrudo("Prueba", "{\"errors\":[{\"message\":\"INTERNAL_ERROR for 123\","
                + "\"extensions\":{\"classification\":\"INTERNAL_ERROR\"}}],\"data\":null}");

        ConexionException e = assertThrows(ConexionException.class, () -> conexion.graphqlRequest(QUERY, Map.of()));

        assertEquals("Ocurrió un error en el servidor. Intentá de nuevo en unos minutos.", e.getMessage());
    }

    @Test
    void sinAvisoNoDejaAviso() {
        servidor.responderGraphQlCrudo("Prueba", "{\"errors\":[{\"message\":\"x\","
                + "\"extensions\":{\"classification\":\"BAD_REQUEST\"}}]}");

        assertThrows(ConexionException.class, () -> conexion.sinAviso().graphqlRequest(QUERY, Map.of()));

        assertNull(request.getAttribute(AvisosConexion.ATRIBUTO));
    }

    @Test
    void unErrorHttpDelEndpointSeManejaComoEnCualquierPedido() {
        servidor.responder("POST", "/api/graphql", 502, null, "");

        ConexionException e = assertThrows(ConexionException.class, () -> conexion.graphqlRequest(QUERY, Map.of()));

        assertEquals(502, e.getEstado());
    }
}
