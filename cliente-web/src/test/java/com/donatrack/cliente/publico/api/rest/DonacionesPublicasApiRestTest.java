package com.donatrack.cliente.publico.api.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.donatrack.cliente.conexiones.ConexionDonaciones;
import com.donatrack.cliente.conexiones.ConexionIncentivos;
import com.donatrack.cliente.conexiones.FabricaClientes;
import com.donatrack.cliente.conexiones.ServidorDePrueba;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.publico.api.dto.DonacionEntregada;
import com.donatrack.cliente.publico.api.dto.EstadisticasSistema;
import com.donatrack.cliente.publico.api.dto.FotoEntrega;
import com.donatrack.cliente.publico.api.dto.PuntoMapa;

class DonacionesPublicasApiRestTest {

    private static final String JSON = "application/json";
    private static final String PUBLICA = "http://localhost:8080/api";
    private static final Clock HOY = Clock.fixed(Instant.parse("2026-11-13T12:00:00Z"), ZoneOffset.UTC);

    private static final String DONACION_VIEJA = """
            {"idDonacion":"a0000000-0000-4000-8000-000000000001","descripcionDonacion":"Leche","categoria":"Alimentos",
             "subcategoria":"Lacteos","cantidadTotal":20.0,"estado":"ENTREGADO","fecha":"2026-10-01",
             "fechaAsignacion":"2026-10-20","idEntidad":"b0000000-0000-4000-8000-000000000001",
             "razonSocialEntidad":"Comedor Sol","fotoRecepcion":"vieja.jpg","bienes":[{"unidad":"litros","cantidad":20.0}]}""";
    private static final String DONACION_NUEVA = """
            {"idDonacion":"a0000000-0000-4000-8000-000000000002","descripcionDonacion":"Arroz","categoria":"Alimentos",
             "subcategoria":"Secos","cantidadTotal":5.0,"estado":"ENTREGADO","fecha":"2026-10-05",
             "fechaAsignacion":"2026-11-05","idEntidad":"b0000000-0000-4000-8000-000000000002",
             "razonSocialEntidad":"Hogar Luz","fotoRecepcion":"nueva.jpg","bienes":[{"unidad":"kg","cantidad":5.0}]}""";
    private static final String DONACION_SIN_FOTO = """
            {"idDonacion":"a0000000-0000-4000-8000-000000000003","descripcionDonacion":"Mantas","categoria":"Ropa",
             "subcategoria":"Abrigo","cantidadTotal":3.0,"estado":"ENTREGADO","fecha":"2026-10-06",
             "fechaAsignacion":"2026-11-06","idEntidad":"b0000000-0000-4000-8000-000000000003",
             "razonSocialEntidad":"Escuela Rural","fotoRecepcion":null,"bienes":[]}""";

    private ServidorDePrueba servidor;
    private DonacionesPublicasApiRest api;

    @BeforeEach
    void iniciar() throws IOException {
        servidor = ServidorDePrueba.iniciar();
        FabricaClientes fabrica = new FabricaClientes(Duration.ofSeconds(5));
        api = new DonacionesPublicasApiRest(new ConexionDonaciones(fabrica, servidor.url()),
                new ConexionIncentivos(fabrica, servidor.url()), PUBLICA, LocalDate.of(2020, 1, 1), HOY);
        String pagina = "{\"contenido\":[" + DONACION_VIEJA + "," + DONACION_NUEVA + "," + DONACION_SIN_FOTO
                + "],\"pagina\":0,\"tamanio\":100,\"totalElementos\":3,\"totalPaginas\":1}";
        servidor.responder("GET", "/api/donaciones-independientes", 200, JSON, pagina);
    }

    @AfterEach
    void cerrar() {
        servidor.close();
    }

    @Test
    void estadisticasPideDesdeElPisoHastaHoy() {
        servidor.responder("GET", "/api/estadisticas/sistema", 200, JSON,
                "{\"totales\":{\"donaciones\":12,\"bienesDonados\":34,\"organizacionesAyudadas\":5,\"donantesActivos\":7},\"evolucion\":[]}");

        EstadisticasSistema estadisticas = api.estadisticas();

        assertEquals(new EstadisticasSistema.Totales(12, 34, 5, 7), estadisticas.totales());
        assertTrue(servidor.ultima().consulta().contains("desde=2020-01-01"), servidor.ultima().consulta());
        assertTrue(servidor.ultima().consulta().contains("hasta=2026-11-13"), servidor.ultima().consulta());
    }

    @Test
    void entregadasDesdeFiltraPorEstadoYFechaYOrdenaLasMasRecientesPrimero() {
        List<DonacionEntregada> entregadas = api.entregadasDesde(LocalDate.of(2026, 10, 14));

        assertTrue(servidor.ultima().consulta().contains("estado=ENTREGADO"), servidor.ultima().consulta());
        assertTrue(servidor.ultima().consulta().contains("entregadaDesde=2026-10-14"), servidor.ultima().consulta());
        assertTrue(servidor.ultima().consulta().contains("tamanio=100"), servidor.ultima().consulta());
        assertEquals(List.of("Mantas", "Arroz", "Leche"),
                entregadas.stream().map(DonacionEntregada::descripcionDonacion).toList());
        DonacionEntregada arroz = entregadas.get(1);
        assertEquals("kg", arroz.unidad());
        assertEquals(LocalDate.of(2026, 11, 5), arroz.fechaEntrega());
        assertEquals("Hogar Luz", arroz.razonSocialEntidad());
        assertEquals("nueva.jpg", arroz.fotoRecepcion());
        assertEquals(5.0f, arroz.cantidadTotal());
    }

    @Test
    void fotosEntregasSoloTomaLasQueTienenFotoYArmaLaUrlPublica() {
        List<FotoEntrega> fotos = api.fotosEntregas(1);

        assertEquals(1, fotos.size());
        FotoEntrega foto = fotos.get(0);
        assertEquals(PUBLICA + "/fotos/recepcion/nueva.jpg", foto.urlFoto());
        assertEquals("Arroz", foto.bien());
        assertEquals("kg", foto.unidad());
        assertEquals("Hogar Luz", foto.razonSocialEntidad());
        assertEquals(LocalDate.of(2026, 11, 5), foto.fecha());
        assertTrue(foto.textoAlternativo().contains("Hogar Luz"), foto.textoAlternativo());
    }

    @Test
    void fotosEntregasSinLimiteDevuelveTodasLasQueTienenFoto() {
        assertEquals(2, api.fotosEntregas(10).size());
    }

    @Test
    void puntosMapaUbicaPorCiudadLasEntidadesConDonacionesRecibidas() {
        String entidades = """
                {"contenido":[
                 {"id":"b0000000-0000-4000-8000-000000000001","razonSocial":"Comedor Sol","tipoJuridico":"ONG","rubro":"Comedor",
                  "direccion":{"ciudad":"Córdoba"},"necesidadesVigentes":1,"donacionesRecibidas":2,"fechaUltimaEntrega":"2026-10-20"},
                 {"id":"b0000000-0000-4000-8000-000000000002","razonSocial":"Hogar Luz","tipoJuridico":"ONG","rubro":"Hogar",
                  "direccion":{"ciudad":"cordoba"},"necesidadesVigentes":0,"donacionesRecibidas":1},
                 {"id":"b0000000-0000-4000-8000-000000000003","razonSocial":"Sin entregas","tipoJuridico":"ONG","rubro":"Otro",
                  "direccion":{"ciudad":"Rosario"},"necesidadesVigentes":0,"donacionesRecibidas":0},
                 {"id":"b0000000-0000-4000-8000-000000000004","razonSocial":"Ciudad desconocida","tipoJuridico":"ONG","rubro":"Otro",
                  "direccion":{"ciudad":"Ushuaia"},"necesidadesVigentes":0,"donacionesRecibidas":4}
                ],"pagina":0,"tamanio":100,"totalElementos":4,"totalPaginas":1}""";
        servidor.responder("GET", "/api/entidades", 200, JSON, entidades);

        List<PuntoMapa> puntos = api.puntosMapa();

        assertEquals(2, puntos.size());
        assertEquals("Comedor Sol", puntos.get(0).razonSocial());
        assertEquals(-31.4201, puntos.get(0).latitud(), 0.0001);
        assertEquals("2026-10-20", puntos.get(0).ultimaEntrega());
        assertEquals("Hogar Luz", puntos.get(1).razonSocial());
        // misma ciudad: el segundo marcador se corre para no taparse con el primero
        assertNotEquals(puntos.get(0).latitud(), puntos.get(1).latitud());
        // Sin fecha en la respuesta (Hogar Luz) no se muestra; y el mapa ya no descarga donaciones.
        assertEquals(null, puntos.get(1).ultimaEntrega());
        assertEquals(0, servidor.cantidad("GET", "/api/donaciones-independientes"));
    }

    @Test
    void fotosPideSoloElDobleDeLasQueMuestra() {
        api.fotosEntregas(4);

        assertTrue(servidor.ultima().consulta().contains("tamanio=8"), servidor.ultima().consulta());
        assertEquals(1, servidor.cantidad("GET", "/api/donaciones-independientes"));
    }

    @Test
    void destacadasPideSoloLasQueMuestra() {
        api.entregadasDesde(LocalDate.of(2026, 11, 1), 6);

        assertTrue(servidor.ultima().consulta().contains("tamanio=6"), servidor.ultima().consulta());
        assertTrue(servidor.ultima().consulta().contains("entregadaDesde=2026-11-01"), servidor.ultima().consulta());
    }

    @Test
    void unaFallaDelServicioSeLanzaComoConexionException() {
        servidor.responder("GET", "/api/estadisticas/sistema", 500, JSON, "{}");

        ConexionException error = assertThrows(ConexionException.class, api::estadisticas);

        assertEquals(500, error.getEstado());
    }
}
