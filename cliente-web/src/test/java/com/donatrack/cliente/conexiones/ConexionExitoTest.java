package com.donatrack.cliente.conexiones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;

class ConexionExitoTest {

    private static final String JSON = "application/json";

    private ServidorDePrueba servidor;
    private ConexionDePrueba conexion;

    @BeforeEach
    void iniciar() throws IOException {
        servidor = ServidorDePrueba.iniciar();
        conexion = new ConexionDePrueba(servidor.url(), Duration.ofSeconds(5));
    }

    @AfterEach
    void cerrar() {
        servidor.close();
    }

    @Test
    void getRequestDevuelveElCuerpoDeserializado() {
        servidor.responder("GET", "/api/entidades/5", 200, JSON, "{\"id\":5,\"razonSocial\":\"Escuela Rural\"}");

        EntidadDto entidad = conexion.getRequest("/entidades/5", Map.of(), EntidadDto.class);

        assertEquals(new EntidadDto(5, "Escuela Rural"), entidad);
    }

    @Test
    void getRequestConListaUsaParameterizedTypeReference() {
        servidor.responder("GET", "/api/entidades", 200, JSON,
                "[{\"id\":1,\"razonSocial\":\"A\"},{\"id\":2,\"razonSocial\":\"B\"}]");

        List<EntidadDto> entidades = conexion.getRequest("/entidades", Map.of(),
                new ParameterizedTypeReference<List<EntidadDto>>() { });

        assertEquals(List.of(new EntidadDto(1, "A"), new EntidadDto(2, "B")), entidades);
    }

    @Test
    void queryParamsLlegaCodificados() {
        servidor.responder("GET", "/api/entidades", 200, JSON, "[]");
        Map<String, String> params = new LinkedHashMap<>();
        params.put("texto", "pan & leche ñ+1");
        params.put("activa", "true");

        conexion.getRequest("/entidades", params, new ParameterizedTypeReference<List<EntidadDto>>() { });

        assertEquals(params, decodificar(servidor.ultima().consulta()));
    }

    @Test
    void queryParamsNulosOVaciosSeOmiten() {
        servidor.responder("GET", "/api/entidades", 200, JSON, "[]");
        ParameterizedTypeReference<List<EntidadDto>> tipo = new ParameterizedTypeReference<>() { };
        Map<String, String> conValorNulo = new HashMap<>();
        conValorNulo.put("texto", null);

        conexion.getRequest("/entidades", null, tipo);
        assertEquals("", servidor.ultima().consulta());
        conexion.getRequest("/entidades", Map.of(), tipo);
        assertEquals("", servidor.ultima().consulta());
        conexion.getRequest("/entidades", conValorNulo, tipo);
        assertEquals("", servidor.ultima().consulta());
    }

    @Test
    void urlSinBarraInicialYBaseConBarraFinal() {
        servidor.responder("GET", "/api/entidades", 200, JSON, "[]");
        ParameterizedTypeReference<List<EntidadDto>> tipo = new ParameterizedTypeReference<>() { };

        conexion.getRequest("entidades", Map.of(), tipo);
        assertEquals("/api/entidades", servidor.ultima().ruta());

        ConexionDePrueba conBarraFinal = new ConexionDePrueba(servidor.url() + "/", Duration.ofSeconds(5));
        conBarraFinal.getRequest("/entidades", Map.of(), tipo);
        assertEquals("/api/entidades", servidor.ultima().ruta());
        conBarraFinal.getRequest("entidades", Map.of(), tipo);
        assertEquals("/api/entidades", servidor.ultima().ruta());
    }

    @Test
    void postRequestEnviaElBodyComoJson() {
        servidor.responder("POST", "/api/entidades", 201, JSON, "{\"id\":7,\"razonSocial\":\"Hogar\"}");

        EntidadDto creada = conexion.postRequest("/entidades", Map.of(), new EntidadDto(7, "Hogar"), EntidadDto.class);

        assertEquals(new EntidadDto(7, "Hogar"), creada);
        assertEquals("POST", servidor.ultima().metodo());
        assertEquals(JSON, servidor.ultima().contentType());
        assertEquals("{\"id\":7,\"razonSocial\":\"Hogar\"}", servidor.ultima().cuerpo());
    }

    @Test
    void putRequestYPatchRequestUsanSuMetodo() {
        servidor.responder("PUT", "/api/entidades/1", 200, JSON, "{\"id\":1,\"razonSocial\":\"x\"}");
        servidor.responder("PATCH", "/api/entidades/1", 200, JSON, "{\"id\":1,\"razonSocial\":\"x\"}");

        conexion.putRequest("/entidades/1", Map.of(), new EntidadDto(1, "x"), EntidadDto.class);
        assertEquals("PUT", servidor.ultima().metodo());
        conexion.patchRequest("/entidades/1", Map.of(), null, EntidadDto.class);
        assertEquals("PATCH", servidor.ultima().metodo());
    }

    @Test
    void deleteRequestConRespuestaSinCuerpoDevuelveNull() {
        servidor.responder("DELETE", "/api/entidades/5", 204, null, "");

        Void resultado = conexion.deleteRequest("/entidades/5", Map.of(), Void.class);

        assertNull(resultado);
        assertEquals("DELETE", servidor.ultima().metodo());
    }

    private static Map<String, String> decodificar(String consulta) {
        Map<String, String> valores = new LinkedHashMap<>();
        for (String par : consulta.split("&")) {
            String[] partes = par.split("=", 2);
            valores.put(URLDecoder.decode(partes[0], StandardCharsets.UTF_8),
                    URLDecoder.decode(partes[1], StandardCharsets.UTF_8));
        }
        return valores;
    }

}
