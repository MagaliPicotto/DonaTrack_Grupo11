package com.donatrack.cliente.web.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.donatrack.cliente.conexiones.ConexionAutenticacion;
import com.donatrack.cliente.conexiones.ConexionBroker;
import com.donatrack.cliente.conexiones.ConexionDonaciones;
import com.donatrack.cliente.conexiones.ConexionIncentivos;
import com.donatrack.cliente.conexiones.FabricaClientes;
import com.donatrack.cliente.conexiones.ServidorDePrueba;
import com.donatrack.cliente.web.admin.AdminDatos.RutaDetalle;

/** Rutas del día: dos llamadas (broker y donaciones) y, si el broker todavía no tiene la consulta, la forma anterior. */
class AdminApiRestRutasTest {

    private static final String JSON = "application/json";
    private static final LocalDate HOY = LocalDate.of(2026, 12, 1);

    private static final String RUTAS_DEL_DIA = """
            [{"patenteCamion":"AB123CD","fecha":"2026-12-01","latitudCamion":-34.61,"longitudCamion":-58.38,
              "paradas":[
                {"orden":1,"idEntrega":"e1","estado":"ENTREGADA",
                 "direccionEntrega":{"calle":"Corrientes","numero":1234,"ciudad":"CABA","latitud":-34.60,"longitud":-58.38},
                 "idsDonaciones":["d0000000-0000-4000-8000-000000000001","d0000000-0000-4000-8000-000000000002"]},
                {"orden":2,"idEntrega":"e2","estado":"EN_TRASLADO",
                 "direccionEntrega":{"calle":"Belgrano","numero":200,"ciudad":"CABA","latitud":-34.62,"longitud":-58.39},
                 "idsDonaciones":["d0000000-0000-4000-8000-000000000003"]}]},
             {"patenteCamion":"ZZ999ZZ","fecha":"2026-12-01","latitudCamion":-34.65,"longitudCamion":-58.46,"paradas":[]}]""";

    /** Respuesta de la query AdminEntidadesDeDonaciones (solo el id y la razón social). */
    private static final String ENTIDADES = """
            {"donaciones":{"contenido":[
              {"id":"d0000000-0000-4000-8000-000000000001","asignacion":{"entidad":{"razonSocial":"Comedor Los Amigos"}}},
              {"id":"d0000000-0000-4000-8000-000000000002","asignacion":{"entidad":{"razonSocial":"Comedor Los Amigos"}}},
              {"id":"d0000000-0000-4000-8000-000000000003","asignacion":{"entidad":{"razonSocial":"Hogar San José"}}}]}}""";

    private ServidorDePrueba servidor;
    private AdminApiRest api;

    @BeforeEach
    void iniciar() throws IOException {
        servidor = ServidorDePrueba.iniciar();
        FabricaClientes fabrica = new FabricaClientes(Duration.ofSeconds(5));
        api = new AdminApiRest(new ConexionDonaciones(fabrica, servidor.url()), new ConexionIncentivos(fabrica, servidor.url()),
                new ConexionBroker(fabrica, servidor.url()), new ConexionAutenticacion(fabrica, servidor.url()));
    }

    @AfterEach
    void cerrar() {
        servidor.close();
    }

    @Test
    void conLaConsultaNuevaSonDosLlamadasSinImportarCuantosCamionesHaya() {
        servidor.responder("GET", "/api/rutas", 200, JSON, RUTAS_DEL_DIA);
        servidor.responderGraphQl("AdminEntidadesDeDonaciones", ENTIDADES);

        List<RutaDetalle> rutas = api.rutas(HOY);

        assertEquals(1, servidor.cantidad("GET", "/api/rutas"));
        assertEquals(1, servidor.cantidadGraphQl("AdminEntidadesDeDonaciones"));
        String cuerpo = servidor.ultima().cuerpo();
        assertTrue(cuerpo.contains("\"ids\":[\"d0000000-0000-4000-8000-000000000001\""), cuerpo);
        // Solo la razón social: ni el donante ni los bienes.
        assertTrue(!cuerpo.contains("donante") && !cuerpo.contains("bienes"), cuerpo);
        assertEquals(0, servidor.cantidad("GET", "/api/camiones"));
        assertEquals(0, servidor.cantidad("GET", "/api/entregas"));

        // Un camión sin paradas no aparece.
        assertEquals(1, rutas.size());
        RutaDetalle ruta = rutas.get(0);
        assertEquals("AB123CD", ruta.patente());
        assertEquals(-34.61, ruta.latitud());
        assertEquals(2, ruta.total());
        assertEquals(1, ruta.paradas().get(0).orden());
        assertEquals("Corrientes 1234, CABA", ruta.paradas().get(0).direccion());
        assertEquals("Comedor Los Amigos", ruta.paradas().get(0).entidad());
        assertEquals(2, ruta.paradas().get(0).donaciones());
        assertEquals(-34.60, ruta.paradas().get(0).latitud());
        assertEquals("Hogar San José", ruta.paradas().get(1).entidad());
        assertEquals(1, ruta.entregadas());
    }

    @Test
    void traeLaParadaActualYElFinDelRecorridoComoLaHojaDelChofer() {
        String terminada = RUTAS_DEL_DIA.replace("\"latitudCamion\":-34.61,",
                "\"latitudCamion\":-34.61,\"idChofer\":\"ch1\",\"fechaInicio\":\"2026-12-01T08:15:00\",\"paradaActual\":2,\"fechaFin\":\"2026-12-01T13:40:00\",");
        servidor.responder("GET", "/api/rutas", 200, JSON, terminada);
        servidor.responder("GET", "/api/donaciones-independientes", 200, JSON, ENTIDADES);

        RutaDetalle ruta = api.rutas(HOY).get(0);

        assertEquals(2, ruta.paradaActual());
        assertEquals("13:40", ruta.horaFin());
        assertEquals(2, ruta.recorridas());
        assertEquals(null, ruta.proxima());
        assertEquals("Pendiente de confirmación de entrega", ruta.etiquetaPara(ruta.paradas().get(1)));
        assertEquals("warning", ruta.tonoPara(ruta.paradas().get(1)));
    }

    @Test
    void sinNombresDeEntidadesLasParadasSeMuestranIgual() {
        servidor.responder("GET", "/api/rutas", 200, JSON, RUTAS_DEL_DIA);
        servidor.responder("POST", "/api/graphql", 500, JSON, "{}");

        RutaDetalle ruta = api.rutas(HOY).get(0);

        assertEquals("—", ruta.paradas().get(0).entidad());
        assertEquals("Corrientes 1234, CABA", ruta.paradas().get(0).direccion());
    }

    @Test
    void siElBrokerTodaviaNoTieneLaConsultaSeArmaComoAntes() {
        // Broker anterior: /rutas sin patente responde 400. Se cae a la forma de antes (camión por camión).
        servidor.responder("GET", "/api/rutas", 400, JSON, "{}");
        servidor.responder("GET", "/api/entregas", 200, JSON, "[]");
        servidor.responder("GET", "/api/camiones", 200, JSON, "[]");

        List<RutaDetalle> rutas = api.rutas(HOY);

        assertTrue(rutas.isEmpty());
        assertEquals(1, servidor.cantidad("GET", "/api/camiones"));
    }

    @Test
    void paradaSinDireccionQuedaConGuiones() {
        servidor.responder("GET", "/api/rutas", 200, JSON, """
                [{"patenteCamion":"AB123CD","latitudCamion":-34.6,"longitudCamion":-58.4,
                  "paradas":[{"orden":1,"idEntrega":"borrada","direccionEntrega":null,"estado":null,"idsDonaciones":[]}]}]""");

        RutaDetalle ruta = api.rutas(HOY).get(0);

        assertEquals("—", ruta.paradas().get(0).direccion());
        assertNull(ruta.paradas().get(0).latitud());
    }
}
