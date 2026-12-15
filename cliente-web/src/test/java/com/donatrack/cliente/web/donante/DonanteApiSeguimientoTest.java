package com.donatrack.cliente.web.donante;

import static org.junit.jupiter.api.Assertions.assertTrue;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import com.donatrack.cliente.seguridad.UsuarioWeb;
import com.donatrack.cliente.SeguridadDePrueba;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.donatrack.cliente.conexiones.ConexionBroker;
import com.donatrack.cliente.conexiones.ConexionDonaciones;
import com.donatrack.cliente.conexiones.ConexionIncentivos;
import com.donatrack.cliente.conexiones.FabricaClientes;
import com.donatrack.cliente.conexiones.ServidorDePrueba;
import com.donatrack.cliente.web.donante.DonanteApi.Donacion;
import com.donatrack.cliente.web.donante.DonanteApi.Seguimiento;

/** Seguimiento: la ubicación de cada camión se pide una sola vez aunque lleve varias donaciones. */
class DonanteApiSeguimientoTest {

    private static final String JSON = "application/json";
    private static final String D1 = "d0000000-0000-4000-8000-000000000001";
    private static final String D2 = "d0000000-0000-4000-8000-000000000002";
    private static final String D3 = "d0000000-0000-4000-8000-000000000003";

    private ServidorDePrueba servidor;
    private DonanteApi api;

    @BeforeEach
    void iniciar() throws IOException {
        servidor = ServidorDePrueba.iniciar();
        FabricaClientes fabrica = new FabricaClientes(Duration.ofSeconds(5));
        api = new DonanteApi(new ConexionDonaciones(fabrica, servidor.url()), new ConexionIncentivos(fabrica, servidor.url()),
                new ConexionBroker(fabrica, servidor.url()));
        UsuarioWeb donante = SeguridadDePrueba.usuario("DONANTE");
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(donante, null, List.of()));
    }

    @AfterEach
    void cerrar() {
        SecurityContextHolder.clearContext();
        servidor.close();
    }

    /** El historial de todas las donaciones en traslado llega en un solo pedido (query DonanteHistoriales). */
    private void conHistorial(String... ids) {
        StringBuilder contenido = new StringBuilder();
        for (String id : ids) {
            contenido.append(contenido.length() == 0 ? "" : ",").append("{\"id\":\"").append(id)
                    .append("\",\"historial\":[{\"estado\":\"EN_TRASLADO\",\"fecha\":\"2026-12-01T09:15:00\"}]}");
        }
        servidor.responderGraphQl("DonanteHistoriales",
                "{\"donaciones\":{\"totalPaginas\":1,\"contenido\":[" + contenido + "]}}");
    }

    private static Donacion enCamino(String id, String codigo) {
        return new Donacion(id, codigo, "Arroz", "Alimentos", "Arroz", "01/12/2026", "transito", "En tránsito", "info",
                "Comedor Norte", "10", "kg", List.of(), LocalDate.of(2026, 12, 1));
    }

    @Test
    void dosDonacionesEnElMismoCamionPidenSuUbicacionUnaSolaVez() {
        conHistorial(D1, D2, D3);
        servidor.responder("GET", "/api/entregas/donaciones/" + D1 + "/seguimiento", 200, JSON, "{\"patenteCamion\":\"AB123CD\"}");
        servidor.responder("GET", "/api/entregas/donaciones/" + D2 + "/seguimiento", 200, JSON, "{\"patenteCamion\":\"AB123CD\"}");
        servidor.responder("GET", "/api/entregas/donaciones/" + D3 + "/seguimiento", 200, JSON, "{\"patenteCamion\":\"CD456EF\"}");
        servidor.responder("GET", "/api/camiones/AB123CD/ubicacion", 200, JSON, "{\"latitud\":-34.6,\"longitud\":-58.4}");
        servidor.responder("GET", "/api/camiones/CD456EF/ubicacion", 200, JSON, "{\"latitud\":-34.7,\"longitud\":-58.5}");

        List<Seguimiento> seguimientos = api.seguimientos(List.of(enCamino(D1, "D-1"), enCamino(D2, "D-2"), enCamino(D3, "D-3")));

        assertEquals(1, servidor.cantidad("GET", "/api/camiones/AB123CD/ubicacion"));
        assertEquals(1, servidor.cantidad("GET", "/api/camiones/CD456EF/ubicacion"));
        assertEquals(List.of("D-1", "D-2", "D-3"), seguimientos.stream().map(Seguimiento::codigo).toList());
        assertEquals("AB123CD", seguimientos.get(1).patente());
        assertEquals(-34.6, seguimientos.get(1).latitud());
        assertEquals(-34.7, seguimientos.get(2).latitud());
        // La última actualización sale del historial, pedido una sola vez para las tres (antes, una por donación).
        assertEquals("01/12/2026 09:15", seguimientos.get(0).ultimaActualizacion());
        assertEquals(1, servidor.cantidadGraphQl("DonanteHistoriales"));
        String cuerpo = servidor.cuerposGraphQl().get(0);
        assertTrue(cuerpo.contains("\"idDonante\":\"" + SeguridadDePrueba.ID_DONANTE + "\""), cuerpo);
    }

    @Test
    void unaDonacionTodaviaSinCamionSeListaSinUbicacion() {
        conHistorial(D1);
        servidor.responder("GET", "/api/entregas/donaciones/" + D1 + "/seguimiento", 404, JSON, "{}");

        Seguimiento seguimiento = api.seguimientos(List.of(enCamino(D1, "D-1"))).get(0);

        assertNull(seguimiento.patente());
        assertNull(seguimiento.latitud());
        assertEquals(0, servidor.cantidad("GET", "/api/camiones/null/ubicacion"));
    }
}
