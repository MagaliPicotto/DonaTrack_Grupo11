package com.donatrack.cliente.publico.api.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.donatrack.cliente.conexiones.ConexionIncentivos;
import com.donatrack.cliente.conexiones.FabricaClientes;
import com.donatrack.cliente.conexiones.ServidorDePrueba;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.publico.api.dto.PosicionRanking;

class RankingPublicoApiRestTest {

    private static final String JSON = "application/json";
    private static final Clock HOY = Clock.fixed(Instant.parse("2026-11-13T12:00:00Z"), ZoneOffset.UTC);

    private ServidorDePrueba servidor;
    private RankingPublicoApiRest api;

    @BeforeEach
    void iniciar() throws IOException {
        servidor = ServidorDePrueba.iniciar();
        api = new RankingPublicoApiRest(new ConexionIncentivos(new FabricaClientes(Duration.ofSeconds(5)), servidor.url()), HOY);
    }

    @AfterEach
    void cerrar() {
        servidor.close();
    }

    @Test
    void top3PideElMesAnteriorConTresPosiciones() {
        servidor.responder("GET", "/api/ranking", 200, JSON, """
                {"mes":11,"anio":2026,"posiciones":[
                 {"idPersona":"c0000000-0000-4000-8000-000000000001","nombre":"Lucia","categoria":"TRANSFORMADOR","posicion":1,"misionesCompletadas":7},
                 {"idPersona":"c0000000-0000-4000-8000-000000000002","nombre":"Ana","categoria":"SOSTENEDOR","posicion":2,"misionesCompletadas":5}]}""");

        List<PosicionRanking> top3 = api.top3DelMesAnterior();

        assertTrue(servidor.ultima().consulta().contains("mes=10"), servidor.ultima().consulta());
        assertTrue(servidor.ultima().consulta().contains("anio=2026"), servidor.ultima().consulta());
        assertTrue(servidor.ultima().consulta().contains("cantidadPosiciones=3"), servidor.ultima().consulta());
        assertEquals(2, top3.size());
        assertEquals("Lucia", top3.get(0).nombre());
        assertEquals(1, top3.get(0).posicion());
        assertEquals(5, top3.get(1).misionesCompletadas());
    }

    @Test
    void sinRankingGeneradoEnElMesDevuelveListaVacia() {
        // /api/ranking sin registrar => el servidor de prueba responde 404.
        assertTrue(api.top3DelMesAnterior().isEmpty());
    }

    @Test
    void otraFallaDelServicioSeLanzaComoConexionException() {
        servidor.responder("GET", "/api/ranking", 500, JSON, "{}");

        assertEquals(500, assertThrows(ConexionException.class, api::top3DelMesAnterior).getEstado());
    }
}
