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

    private static String fallida(String id, String motivo) {
        return "{\"idDonacion\":\"" + id + "\",\"descripcionDonacion\":\"Camperas\",\"estado\":\"ENTREGA_FALLIDA\","
                + "\"fecha\":\"2026-11-01\",\"razonSocialEntidad\":\"Comedor Norte\""
                + (motivo == null ? "" : ",\"motivoEntregaFallida\":\"" + motivo + "\"") + "}";
    }

    // ------------------------------------------------------------ entregas fallidas

    @Test
    void fallidas_elMotivoVieneEnElListado_sinPedirElHistorialDeCadaUna() {
        servidor.responder("GET", "/api/donaciones-independientes", 200, JSON, "{\"contenido\":["
                + fallida("11111111-1111-1111-1111-111111111111", "Nadie respondió") + ","
                + fallida("22222222-2222-2222-2222-222222222222", "Dirección incorrecta")
                + "],\"totalPaginas\":1,\"totalElementos\":2}");

        List<Donacion> fallidas = api.entregasFallidas();

        assertEquals(List.of("Nadie respondió", "Dirección incorrecta"),
                fallidas.stream().map(Donacion::justificacion).toList());
        assertEquals(1, servidor.cantidad("GET", "/api/donaciones-independientes"));
        assertEquals(0, servidor.cantidad("GET", "/api/donaciones-independientes/11111111-1111-1111-1111-111111111111/historial"));
    }

    @Test
    void fallidas_conDonacionesAnteriorSinElCampo_buscaElMotivoEnElHistorial() {
        String id = "11111111-1111-1111-1111-111111111111";
        servidor.responder("GET", "/api/donaciones-independientes", 200, JSON,
                "{\"contenido\":[" + fallida(id, null) + "],\"totalPaginas\":1,\"totalElementos\":1}");
        servidor.responder("GET", "/api/donaciones-independientes/" + id + "/historial", 200, JSON, "[]");

        api.entregasFallidas();

        assertEquals(1, servidor.cantidad("GET", "/api/donaciones-independientes/" + id + "/historial"));
    }

    @Test
    void panel_unaSolaPaginaDeFallidasConElTotal() {
        servidor.responder("GET", "/api/donaciones-independientes", 200, JSON, "{\"contenido\":["
                + fallida("11111111-1111-1111-1111-111111111111", "Nadie respondió")
                + "],\"totalPaginas\":30,\"totalElementos\":30}");

        AdminApi.Pagina<Donacion> pagina = api.entregasFallidas(5);

        assertEquals(30, pagina.totalElementos());
        assertEquals(1, pagina.contenido().size());
        assertEquals(1, servidor.cantidad("GET", "/api/donaciones-independientes"));
        assertTrue(servidor.ultima().consulta().contains("tamanio=5"));
    }

    @Test
    void panel_unaSolaPaginaDePendientesConElTotal() {
        servidor.responder("GET", "/api/donaciones-independientes", 200, JSON, "{\"contenido\":["
                + "{\"idDonacion\":\"33333333-3333-3333-3333-333333333333\",\"descripcionDonacion\":\"Arroz\",\"estado\":\"EN_DEPOSITO\",\"fecha\":\"2026-11-20\"}"
                + "],\"totalPaginas\":12,\"totalElementos\":57}");

        AdminApi.Pagina<Donacion> pagina = api.pendientesDeAsignar(5);

        assertEquals(57, pagina.totalElementos());
        assertEquals(1, pagina.contenido().size());
        assertEquals(1, servidor.cantidad("GET", "/api/donaciones-independientes"));
        assertTrue(servidor.ultima().consulta().contains("estado=EN_DEPOSITO"));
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
        assertEquals(0, servidor.cantidad("GET", "/api/donaciones-independientes"));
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
