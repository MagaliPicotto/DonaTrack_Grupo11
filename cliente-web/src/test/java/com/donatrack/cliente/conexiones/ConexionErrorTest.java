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
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import com.donatrack.cliente.conexiones.errores.MensajesError;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.conexiones.errores.AvisosConexion;

class ConexionErrorTest {

    private static final String RUTA = "/api/entidades/5";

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

    private ConexionException falla(Conexion desde) {
        return assertThrows(ConexionException.class, () -> desde.getRequest("/entidades/5", Map.of(), EntidadDto.class));
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 401, 403, 404, 409, 429, 500, 503})
    void errorHttpLanzaExcepcionConMensajePorCodigo(int codigo) {
        servidor.responder("GET", RUTA, codigo, null, "");

        ConexionException e = falla(conexion);

        assertEquals(codigo, e.getEstado());
        assertEquals(MensajesError.paraEstado(codigo, null), e.getMessage());
        assertEquals("prueba", e.getServicio());
    }

    @Test
    void usaElDetalleDelBackendEn404() {
        servidor.responder("GET", RUTA, 404, "application/problem+json",
                "{\"title\":\"Not Found\",\"status\":404,\"detail\":\"La entidad 9 no existe\"}");

        assertEquals("La entidad 9 no existe", falla(conexion).getMessage());
    }

    @Test
    void cuerpoQueNoEsJsonUsaElTextoFijo() {
        servidor.responder("GET", RUTA, 502, "text/html", "<html>Bad Gateway</html>");
        assertEquals(MensajesError.paraEstado(502, null), falla(conexion).getMessage());

        servidor.responder("GET", RUTA, 400, "text/plain", "no es json");
        assertEquals(MensajesError.paraEstado(400, null), falla(conexion).getMessage());
    }

    @Test
    void errorRegistraElAvisoAntesDeLanzar() {
        servidor.responder("GET", RUTA, 500, null, "");

        ConexionException e = falla(conexion);

        assertEquals(List.of(e.getMessage()), request.getAttribute(AvisosConexion.ATRIBUTO));
    }

    @Test
    void sinAvisoLanzaPeroNoRegistra() {
        servidor.responder("GET", RUTA, 500, null, "");

        falla(conexion.sinAviso());

        assertNull(request.getAttribute(AvisosConexion.ATRIBUTO));
    }

    @Test
    void modificadoresNoAlteranElOriginal() {
        servidor.responder("GET", RUTA, 500, null, "");
        conexion.sinAviso();
        conexion.sinTimeout();

        falla(conexion);

        assertEquals(1, ((List<?>) request.getAttribute(AvisosConexion.ATRIBUTO)).size());
    }

    @Test
    void timeoutLanzaEstadoCeroYMensajeDeTimeout() {
        ConexionDePrueba corta = new ConexionDePrueba(servidor.url(), Duration.ofMillis(200));
        servidor.responderConDemora("GET", RUTA, 1000, 200, "{\"id\":5,\"razonSocial\":\"x\"}");

        ConexionException e = falla(corta);

        assertEquals(0, e.getEstado());
        assertTrue(e.getMessage().startsWith("El servicio tardó más de"), e.getMessage());
    }

    @Test
    void sinTimeoutEsperaLaRespuestaLenta() {
        ConexionDePrueba corta = new ConexionDePrueba(servidor.url(), Duration.ofMillis(200));
        servidor.responderConDemora("GET", RUTA, 600, 200, "{\"id\":5,\"razonSocial\":\"x\"}");

        EntidadDto entidad = corta.sinTimeout().getRequest("/entidades/5", Map.of(), EntidadDto.class);

        assertEquals(new EntidadDto(5, "x"), entidad);
    }

    @Test
    void servicioCaidoLanzaSinConexion() {
        String urlCaida = servidor.url();
        servidor.close();

        ConexionException e = falla(new ConexionDePrueba(urlCaida, Duration.ofSeconds(5)));

        assertEquals(0, e.getEstado());
        assertEquals(MensajesError.SIN_CONEXION, e.getMessage());
    }

    @Test
    void respuestaConFormatoInesperado() {
        servidor.responder("GET", RUTA, 200, "application/json", "no es json");

        assertEquals(MensajesError.RESPUESTA_INVALIDA, falla(conexion).getMessage());
    }

    @Test
    void urlBaseVaciaLanzaNoConfigurado() {
        ConexionException e = falla(new ConexionDePrueba("", Duration.ofSeconds(5)));

        assertEquals(MensajesError.noConfigurado("prueba"), e.getMessage());
        assertEquals(0, e.getEstado());
    }

    @Test
    void unaUrlQueNoSePuedeArmarLanzaConexionExceptionConAviso() {
        ConexionException conLlaves = assertThrows(ConexionException.class,
                () -> conexion.getRequest("/entidades/{id}", Map.of(), EntidadDto.class));
        ConexionException nula = assertThrows(ConexionException.class,
                () -> conexion.getRequest(null, Map.of(), EntidadDto.class));

        assertEquals(MensajesError.ERROR_INESPERADO, conLlaves.getMessage());
        assertEquals(MensajesError.ERROR_INESPERADO, nula.getMessage());
        assertEquals(List.of(MensajesError.ERROR_INESPERADO), request.getAttribute(AvisosConexion.ATRIBUTO));
    }

    @Test
    void funcionaFueraDeUnRequestWeb() {
        RequestContextHolder.resetRequestAttributes();
        servidor.responder("GET", RUTA, 500, null, "");

        assertEquals(MensajesError.paraEstado(500, null), falla(conexion).getMessage());
    }

}
