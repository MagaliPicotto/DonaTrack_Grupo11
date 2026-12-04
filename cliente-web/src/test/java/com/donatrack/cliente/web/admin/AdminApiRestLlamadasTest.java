package com.donatrack.cliente.web.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.donatrack.cliente.conexiones.ConexionAutenticacion;
import com.donatrack.cliente.conexiones.ConexionBroker;
import com.donatrack.cliente.conexiones.ConexionDonaciones;
import com.donatrack.cliente.conexiones.ConexionIncentivos;
import com.donatrack.cliente.conexiones.FabricaClientes;
import com.donatrack.cliente.conexiones.ServidorDePrueba;
import com.donatrack.cliente.ui.Ui.Opcion;
import com.donatrack.cliente.web.admin.AdminDatos.Donacion;
import com.donatrack.cliente.web.admin.AdminDatos.MesCantidad;
import com.donatrack.cliente.web.entidad.EntidadApi;

/** Cantidad de llamadas de las pantallas que antes hacían una por elemento (y la forma anterior como respaldo). */
class AdminApiRestLlamadasTest {

    private static final String JSON = "application/json";

    private ServidorDePrueba servidor;
    private AdminApiRest api;
    private EntidadApi entidadApi;

    @BeforeEach
    void iniciar() throws IOException {
        servidor = ServidorDePrueba.iniciar();
        FabricaClientes fabrica = new FabricaClientes(Duration.ofSeconds(5));
        ConexionDonaciones donaciones = new ConexionDonaciones(fabrica, servidor.url());
        ConexionBroker broker = new ConexionBroker(fabrica, servidor.url());
        api = new AdminApiRest(donaciones, new ConexionIncentivos(fabrica, servidor.url()), broker,
                new ConexionAutenticacion(fabrica, servidor.url()));
        entidadApi = new EntidadApi(donaciones, broker, "http://localhost:8080/api");
    }

    @AfterEach
    void cerrar() {
        servidor.close();
    }

    /** Una donación como la devuelve la query GraphQL del admin. */
    private static String fallida(String id, String motivo) {
        return "{\"id\":\"" + id + "\",\"descripcion\":\"Camperas\",\"estado\":\"ENTREGA_FALLIDA\","
                + "\"fecha\":\"2026-11-01\",\"donante\":{\"id\":\"d1\",\"nombre\":\"Ana Pérez\"},"
                + "\"asignacion\":{\"entidad\":{\"razonSocial\":\"Comedor Norte\"}},"
                + "\"motivoEntregaFallida\":" + (motivo == null ? "null" : "\"" + motivo + "\"") + "}";
    }

    private static String pagina(int totalPaginas, int totalElementos, String... donaciones) {
        return "{\"donaciones\":{\"totalPaginas\":" + totalPaginas + ",\"totalElementos\":" + totalElementos
                + ",\"contenido\":[" + String.join(",", donaciones) + "]}}";
    }

    // ------------------------------------------------------------ entregas fallidas

    @Test
    void entregaFallidaDelAdmin_vaPorElMismoCaminoQueLaEntidad() {
        String id = "11111111-1111-1111-1111-111111111111";
        servidor.responder("POST", "/api/donaciones-independientes/" + id + "/no-recibida", 200, JSON, "[\"" + id + "\"]");

        api.registrarEntregaFallida(id, "Nadie respondió");

        // Así la entrega queda NO_RECIBIDA en logística y después se la puede devolver al depósito.
        assertEquals(1, servidor.cantidad("POST", "/api/donaciones-independientes/" + id + "/no-recibida"));
        assertTrue(servidor.ultima().cuerpo().contains("\"justificacion\":\"Nadie respondió\""), servidor.ultima().cuerpo());
    }

    @Test
    void fallidas_elMotivoVieneEnElListado_unSoloPedido() {
        servidor.responderGraphQl("AdminEntregasFallidas", pagina(1, 2,
                fallida("11111111-1111-1111-1111-111111111111", "Nadie respondió"),
                fallida("22222222-2222-2222-2222-222222222222", "Dirección incorrecta")));

        List<Donacion> fallidas = api.entregasFallidas();

        assertEquals(List.of("Nadie respondió", "Dirección incorrecta"),
                fallidas.stream().map(Donacion::justificacion).toList());
        assertEquals("Comedor Norte", fallidas.get(0).entidad());
        assertEquals("Ana Pérez", fallidas.get(0).donante());
        assertEquals(1, servidor.cantidad("POST", "/api/graphql"));
        assertTrue(servidor.ultima().cuerpo().contains("\"estado\":\"ENTREGA_FALLIDA\""), servidor.ultima().cuerpo());
    }

    @Test
    void fallidas_masDeUnaPagina_lasPideTodas() {
        servidor.responderGraphQl("\"pagina\":0", pagina(2, 2, fallida("11111111-1111-1111-1111-111111111111", "a")));
        servidor.responderGraphQl("\"pagina\":1", pagina(2, 2, fallida("22222222-2222-2222-2222-222222222222", "b")));

        assertEquals(2, api.entregasFallidas().size());
        assertEquals(2, servidor.cantidad("POST", "/api/graphql"));
    }

    @Test
    void panel_unaSolaPaginaDeFallidasConElTotal() {
        servidor.responderGraphQl("AdminEntregasFallidas",
                pagina(30, 30, fallida("11111111-1111-1111-1111-111111111111", "Nadie respondió")));

        AdminApi.Pagina<Donacion> pagina = api.entregasFallidas(5);

        assertEquals(30, pagina.totalElementos());
        assertEquals(1, pagina.contenido().size());
        assertEquals(1, servidor.cantidad("POST", "/api/graphql"));
        assertTrue(servidor.ultima().cuerpo().contains("\"tamanio\":5"), servidor.ultima().cuerpo());
    }

    @Test
    void panel_unaSolaPaginaDePendientesConElTotal_sinPedirLaEntidad() {
        servidor.responderGraphQl("AdminPendientesDeAsignar", pagina(12, 57,
                "{\"id\":\"33333333-3333-3333-3333-333333333333\",\"descripcion\":\"Arroz\",\"estado\":\"EN_DEPOSITO\",\"fecha\":\"2026-11-20\"}"));

        AdminApi.Pagina<Donacion> pagina = api.pendientesDeAsignar(5);

        assertEquals(57, pagina.totalElementos());
        assertEquals(1, pagina.contenido().size());
        String cuerpo = servidor.ultima().cuerpo();
        assertTrue(cuerpo.contains("\"estado\":\"EN_DEPOSITO\""), cuerpo);
        // Las pendientes no tienen entidad: sin pedirla, donaciones no busca las asignaciones.
        assertTrue(!cuerpo.contains("asignacion"), cuerpo);
    }

    @Test
    void cantidadDeFallidas_soloPideElTotal() {
        servidor.responderGraphQl("AdminCantidadDonaciones", "{\"donaciones\":{\"totalElementos\":4}}");

        assertEquals(4, api.cantidadEntregasFallidas());
        assertTrue(!servidor.ultima().cuerpo().contains("contenido"), servidor.ultima().cuerpo());
    }

    // ------------------------------------------------------------ listado y detalle

    @Test
    void listado_mandaLosFiltrosYElOrdenComoVariables() {
        servidor.responderGraphQl("AdminDonaciones", pagina(3, 41, fallida("11111111-1111-1111-1111-111111111111", null)));

        AdminApi.Pagina<Donacion> pagina = api.donaciones(
                new AdminApi.FiltroDonaciones("EN_DEPOSITO", "Ropa", "sin-vencimiento"),
                new AdminApi.Orden("vencimiento", "desc"), 2, 20);

        assertEquals(41, pagina.totalElementos());
        assertEquals(3, pagina.totalPaginas());
        assertEquals(2, pagina.numero());
        String cuerpo = servidor.ultima().cuerpo();
        assertTrue(cuerpo.contains("\"estado\":\"EN_DEPOSITO\""), cuerpo);
        assertTrue(cuerpo.contains("\"categoria\":\"Ropa\""), cuerpo);
        assertTrue(cuerpo.contains("\"sinVencimiento\":true"), cuerpo);
        assertTrue(cuerpo.contains("\"campo\":\"VENCIMIENTO\""), cuerpo);
        assertTrue(cuerpo.contains("\"direccion\":\"DESC\""), cuerpo);
        assertTrue(cuerpo.contains("\"pagina\":2"), cuerpo);
    }

    @Test
    void detalle_laDonacionYSuHistorialEnUnSoloPedido() {
        String id = "11111111-1111-1111-1111-111111111111";
        servidor.responderGraphQl("AdminDetalleDonacion", "{\"donacion\":{\"id\":\"" + id + "\",\"descripcion\":\"Camperas\","
                + "\"estado\":\"ENTREGA_FALLIDA\",\"fecha\":\"2026-11-01\",\"historial\":["
                + "{\"estado\":\"EN_DEPOSITO\",\"fecha\":\"2026-11-01T10:00:00\"},"
                + "{\"estado\":\"ENTREGADO\",\"fecha\":\"2026-11-03T15:30:00\",\"patenteCamion\":\"AB123CD\"},"
                + "{\"estado\":\"ENTREGA_FALLIDA\",\"fecha\":\"2026-11-04T09:00:00\",\"justificacion\":\"Nadie respondió\"}]}}");

        AdminApi.DetalleDonacion detalle = api.detalle(id).orElseThrow();

        assertEquals("Camperas", detalle.donacion().descripcion());
        assertEquals(3, detalle.historial().size());
        assertEquals("Camión AB123CD", detalle.historial().get(1).detalle());
        assertEquals("Nadie respondió", detalle.historial().get(2).detalle());
        assertEquals("04/11/2026 09:00", detalle.historial().get(2).fecha());
        assertEquals(1, servidor.cantidad("POST", "/api/graphql"));
    }

    @Test
    void donacionInexistente_vacio() {
        servidor.responderGraphQl("AdminDonacion", "{\"donacion\":null}");

        assertTrue(api.donacion("11111111-1111-1111-1111-111111111111").isEmpty());
    }

    // ------------------------------------------------------------ categorías

    @Test
    void categorias_dosLlamadasSinImportarCuantasCategoriasHaya() {
        servidor.responder("GET", "/api/categorias", 200, JSON,
                "[{\"nombre\":\"Ropa\"},{\"nombre\":\"Alimentos\"},{\"nombre\":\"Útiles\"}]");
        servidor.responder("GET", "/api/subcategorias", 200, JSON, "["
                + "{\"nombre\":\"Leche\",\"categoria\":\"Alimentos\",\"unidadMedida\":\"LITRO\"},"
                + "{\"nombre\":\"Arroz\",\"categoria\":\"Alimentos\",\"unidadMedida\":\"KILOGRAMO\"},"
                + "{\"nombre\":\"Abrigo\",\"categoria\":\"Ropa\",\"unidadMedida\":\"UNIDAD\"}]");

        Map<String, List<String>> categorias = api.categorias();

        // Ordenadas, con sus subcategorías ordenadas; la que no tiene ninguna aparece vacía.
        assertEquals(List.of("Alimentos", "Ropa", "Útiles"), List.copyOf(categorias.keySet()));
        assertEquals(List.of("Arroz", "Leche"), categorias.get("Alimentos"));
        assertEquals(List.of(), categorias.get("Útiles"));
        assertEquals(1, servidor.cantidad("GET", "/api/categorias"));
        assertEquals(1, servidor.cantidad("GET", "/api/subcategorias"));
        assertEquals(0, servidor.cantidad("GET", "/api/categorias/Alimentos/subcategorias"));
    }

    @Test
    void categorias_conDonacionesAnterior_sePidenCategoriaPorCategoria() {
        servidor.responder("GET", "/api/categorias", 200, JSON, "[{\"nombre\":\"Alimentos\"}]");
        servidor.responder("GET", "/api/categorias/Alimentos/subcategorias", 200, JSON, "[{\"nombre\":\"Arroz\"}]");

        assertEquals(List.of("Arroz"), api.categorias().get("Alimentos"));
        assertEquals(1, servidor.cantidad("GET", "/api/categorias/Alimentos/subcategorias"));
    }

    @Test
    void subcategoriasDeLaEntidad_unaSolaLlamada() {
        servidor.responder("GET", "/api/subcategorias", 200, JSON, "["
                + "{\"nombre\":\"Leche\",\"categoria\":\"Alimentos\"},{\"nombre\":\"Abrigo\",\"categoria\":\"Ropa\"}]");

        List<Opcion> opciones = entidadApi.subcategorias();

        assertEquals(List.of("Alimentos › Leche", "Ropa › Abrigo"), opciones.stream().map(Opcion::etiqueta).toList());
        assertEquals(0, servidor.cantidad("GET", "/api/categorias"));
    }

    // ------------------------------------------------------------ usuarios internos

    @Test
    void altasSinContrasenaYReactivacion() {
        servidor.responder("POST", "/api/choferes", 201, JSON, "{\"id\":\"u-1\"}");
        api.crearChofer("Juan", "Pérez", "juan@donatrack.com");
        assertTrue(servidor.ultima().cuerpo().contains("\"email\":\"juan@donatrack.com\""), servidor.ultima().cuerpo());
        assertTrue(!servidor.ultima().cuerpo().contains("contrasena"), servidor.ultima().cuerpo());

        servidor.responder("POST", "/api/admins", 201, JSON, "{\"id\":\"u-2\"}");
        api.crearAdmin("Carla", "Méndez", "carla@donatrack.com");
        assertTrue(!servidor.ultima().cuerpo().contains("contrasena"), servidor.ultima().cuerpo());

        servidor.responder("PATCH", "/api/choferes/u-1/reactivar", 200, JSON, "{\"id\":\"u-1\"}");
        api.reactivarUsuarioInterno("choferes", "u-1");
        assertEquals("PATCH", servidor.ultima().metodo());

        servidor.responder("GET", "/api/admins", 200, JSON, "[]");
        api.usuariosInternos("admins", true);
        assertTrue(servidor.ultima().consulta().contains("estado=bajas"), servidor.ultima().consulta());
    }

    @Test
    void listadoDeChoferesConFechaDeAlta() {
        servidor.responder("GET", "/api/choferes", 200, JSON,
                "[{\"id\":\"u-1\",\"email\":\"juan@donatrack.com\",\"nombre\":\"Juan\",\"apellido\":\"Pérez\",\"fechaAlta\":\"2026-11-02\",\"activo\":true}]");

        AdminDatos.UsuarioInterno juan = api.usuariosInternos("choferes").get(0);

        assertEquals("Juan Pérez", juan.nombreCompleto());
        assertEquals("02/11/2026", juan.fechaAltaTexto());
        assertEquals("choferes", juan.tipo());
    }

    // ------------------------------------------------------------ entregadas por mes

    @Test
    void entregadasPorMes_unaSolaLlamadaParaLosSeisMeses() {
        java.time.YearMonth actual = java.time.YearMonth.now();
        servidor.responder("GET", "/api/estadisticas/entregadas", 200, JSON,
                "[{\"mes\":\"" + actual + "\",\"cantidad\":7},{\"mes\":\"" + actual.minusMonths(1) + "\",\"cantidad\":3}]");

        List<MesCantidad> meses = api.entregadasPorMes();

        assertEquals(6, meses.size());
        assertEquals(7, meses.get(5).cantidad());
        assertEquals(3, meses.get(4).cantidad());
        assertEquals(0, meses.get(0).cantidad());
        assertEquals(1, servidor.cantidad("GET", "/api/estadisticas/entregadas"));
        assertEquals(0, servidor.cantidad("POST", "/api/graphql"));
    }

    @Test
    void entregadasPorMes_conDonacionesAnterior_cuentaMesPorMes() {
        servidor.responder("GET", "/api/donaciones-independientes", 200, JSON, "{\"contenido\":[],\"totalElementos\":2}");

        List<MesCantidad> meses = api.entregadasPorMes();

        assertEquals(6, meses.size());
        assertEquals(6, servidor.cantidad("GET", "/api/donaciones-independientes"));
    }

    // ------------------------------------------------------------ bienes segmentados de una donación

    private static String parte(String id, String subcategoria, String bienes) {
        return "{\"idDonacion\":\"" + id + "\",\"idDonacionOriginal\":\"99999999-9999-9999-9999-999999999999\","
                + "\"idDonante\":\"d1\",\"fecha\":\"2026-12-03\",\"categoria\":\"Alimentos\",\"subcategoria\":\"" + subcategoria
                + "\",\"estado\":\"EN_DEPOSITO\",\"bienes\":[" + bienes + "]}";
    }

    @Test
    void partesDeLaDonacion_traeLasDelMismoOriginalConSusBienes() {
        String id = "11111111-1111-1111-1111-111111111111";
        String arroz = parte(id, "Arroz", "{\"descripcion\":\"Arroz largo\",\"cantidad\":20,\"unidad\":\"KILOGRAMO\","
                + "\"fechaVencimiento\":\"2027-01-10\",\"rutaFoto\":\"a.jpg\"}");
        String leche = parte("22222222-2222-2222-2222-222222222222", "Leche",
                "{\"descripcion\":\"Leche entera\",\"cantidad\":1.5,\"unidad\":\"LITRO\",\"fechaVencimiento\":\"2027-01-05\"}");
        String otra = "{\"idDonacion\":\"33333333-3333-3333-3333-333333333333\",\"idDonacionOriginal\":\"otra\",\"subcategoria\":\"Fideos\"}";
        servidor.responder("GET", "/api/donaciones-independientes/" + id, 200, JSON, arroz);
        servidor.responder("GET", "/api/donaciones-independientes", 200, JSON,
                "{\"contenido\":[" + leche + "," + otra + "," + arroz + "],\"totalPaginas\":1,\"totalElementos\":3}");

        List<AdminApi.ParteDonacion> partes = api.partesDeLaDonacion(id);

        assertEquals(List.of("Arroz", "Leche"), partes.stream().map(AdminApi.ParteDonacion::subcategoria).toList());
        AdminApi.BienDonado bien = partes.get(0).bienes().get(0);
        assertEquals("20 kg", bien.cantidadTexto());
        assertEquals("Vence el 10/01/2027", bien.extraTexto());
        assertEquals("a.jpg", bien.foto());
        assertEquals("1,5 l", partes.get(1).bienes().get(0).cantidadTexto());
    }
}
