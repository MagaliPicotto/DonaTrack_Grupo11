package com.donatrack.integracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.extension.TestWatcher;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@EnabledIfEnvironmentVariable(named = "DONATRACK_E2E", matches = "true")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class CicloEstadosDonacionTest {
    private static final String DONACIONES = System.getenv().getOrDefault("DONACIONES_URL", "http://localhost:8080/api");
    private static final String LOGISTICA = System.getenv().getOrDefault("LOGISTICA_URL", "http://localhost:8083/api");

    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @RegisterExtension
    final TestWatcher resultado = new TestWatcher() {
        @Override
        public void testSuccessful(ExtensionContext context) {
            traza("OK  " + context.getDisplayName());
        }

        @Override
        public void testFailed(ExtensionContext context, Throwable cause) {
            traza("FALLO  " + context.getDisplayName() + " — " + cause.getMessage());
        }
    };

    private String sufijo;
    private String subcategoria;
    private int idDonante;
    private String cuitEntidad;
    private int idVencida;
    private int idEntregada;
    private int idFallida;
    private String patenteEntregada;
    private String patenteFallida;
    private LocalDate fechaEntregada;
    private LocalDate fechaFallida;

    @BeforeAll
    void prepararDatos() throws Exception {
        traza("Preparando categoría, donante, entidad y necesidad");
        sufijo = String.valueOf(System.currentTimeMillis() % 100_000_000L);
        subcategoria = "Leche" + sufijo;
        String dni = dniDe(sufijo);
        cuitEntidad = cuitDe(sufijo);

        exigir(enviar("POST", DONACIONES + "/categorias", """
                {"nombre":"Alimentos%s"}
                """.formatted(sufijo)), 201);
        exigir(enviar("POST", DONACIONES + "/categorias/Alimentos" + sufijo + "/subcategorias", """
                {"nombre":"%s","unidadMedida":"LITRO"}
                """.formatted(subcategoria)), 201);

        Respuesta donante = exigir(enviar("POST", DONACIONES + "/donantes", """
                {
                  "tipoPersona": "HUMANA",
                  "personaHumana": {
                    "nombre": "Ana",
                    "apellido": "Perez",
                    "fechaNacimiento": "1995-04-12",
                    "genero": "FEMENINO"
                  },
                  "personaJuridica": null,
                  "personaGenerica": {
                    "contactos": [
                      {"tipo": "MAIL", "detalle": "ana%s@mail.com", "esPredeterminado": true}
                    ],
                    "direccion": {
                      "calle": "Av. Corrientes",
                      "numero": 1234,
                      "ciudad": "CABA",
                      "provincia": "Buenos Aires",
                      "pais": "Argentina",
                      "departamento": "3A",
                      "codigoPostal": "C1043"
                    },
                    "documento": {"tipo": "DNI", "detalle": "%s"}
                  }
                }
                """.formatted(sufijo, dni)), 201);
        idDonante = Integer.parseInt(donante.cuerpo.trim());

        exigir(enviar("POST", DONACIONES + "/entidades", """
                {
                  "razonSocial": "Comedor Los Amigos %s",
                  "tipoJuridico": "ONG",
                  "rubro": "Asistencia alimentaria",
                  "contactos": [
                    {"tipo": "MAIL", "detalle": "contacto%s@comedor.org", "esPredeterminado": true}
                  ],
                  "direccion": {
                    "calle": "Av. Rivadavia",
                    "numero": 2100,
                    "ciudad": "CABA",
                    "provincia": "Buenos Aires",
                    "pais": "Argentina",
                    "departamento": null,
                    "codigoPostal": "C1406"
                  },
                  "documento": {"tipo": "CUIT", "detalle": "%s"}
                }
                """.formatted(sufijo, sufijo, cuitEntidad)), 201);

        exigir(enviar("POST", DONACIONES + "/necesidades/extraordinaria/" + cuitEntidad, """
                {
                  "id": %s,
                  "subcategoria": "%s",
                  "descripcion": "Leche para el desayuno",
                  "cantidadSolicitada": 50,
                  "situacion": "Demanda del comedor"
                }
                """.formatted(sufijo, subcategoria)), 201);
        traza("Datos listos. Donante " + idDonante + ", entidad " + cuitEntidad);
    }

    @BeforeEach
    void anunciar(TestInfo info) {
        traza("== " + info.getDisplayName() + " ==");
    }

    @Test
    @Order(1)
    void altaQuedaEnDepositoYSePuedeVencerAMano() throws Exception {
        idVencida = registrarDonacion();
        assertEquals("EnDeposito", estadoDonacion(idVencida));

        exigir(enviar("PATCH", DONACIONES + "/donaciones-independientes/" + idVencida + "/vencida", null), 200);
        assertEquals("Vencido", estadoDonacion(idVencida));
    }

    @Test
    @Order(2)
    void asignarPasaAAsignadoYLogisticaAceptaLaDonacion() throws Exception {
        idEntregada = registrarDonacion();
        exigir(enviar("POST", DONACIONES + "/asignaciones/generar-posibles", null), 200);
        exigir(enviar("POST", DONACIONES + "/asignaciones/asignar", """
                {"idDonacion":%d,"documentoEntidad":"%s"}
                """.formatted(idEntregada, cuitEntidad)), 200);

        assertEquals("Asignado", estadoDonacion(idEntregada));
    }

    @Test
    @Order(3)
    void cronDeRutasListasPasaAListoParaEntregar() throws Exception {
        exigir(enviar("POST", LOGISTICA + "/donaciones/cargar-periodico", null), 200);
        patenteEntregada = "A" + sufijo.substring(0, Math.min(6, sufijo.length()));
        dejarSoloEsteCamion(patenteEntregada);
        exigir(enviar("POST", LOGISTICA + "/ruta/generar-periodico", null), 200);
        fechaEntregada = fechaDeRuta(patenteEntregada);

        exigir(enviar("POST", DONACIONES + "/donaciones-independientes/consultar-rutas-listas", null), 200);
        assertEquals("ListoParaEntregar", estadoDonacion(idEntregada));
    }

    @Test
    @Order(4)
    void inicioDeRutaYEnTrasladoSeMarcanJuntos() throws Exception {
        exigir(enviar("POST", LOGISTICA + "/ruta/iniciar?patente=" + patenteEntregada + "&fecha=" + fechaEntregada, null), 200);
        exigir(enviar("PATCH", DONACIONES + "/donaciones-independientes/en-traslado", """
                {"ids":[%d]}
                """.formatted(idEntregada)), 200);

        assertEquals("EnTraslado", estadoDonacion(idEntregada));
    }

    @Test
    @Order(5)
    void recibidaYEntregadoSeMarcanJuntos() throws Exception {
        int idEntrega = idEntregaDe(patenteEntregada, fechaEntregada);
        exigir(enviar("POST", LOGISTICA + "/entrega/" + idEntrega + "/recibida", """
                {"foto":"confirmacion-%s.jpg"}
                """.formatted(sufijo)), 200);
        exigir(enviar("PATCH", DONACIONES + "/donaciones-independientes/entregadas", """
                {"ids":[%d],"patenteCamion":"%s"}
                """.formatted(idEntregada, patenteEntregada)), 200);

        JsonNode entrega = siguienteEntrega(patenteEntregada, fechaEntregada);
        assertTrue(contieneEstado(entrega, "EN_TRASLADO"));
        assertEquals("ENTREGADA", ultimoEstado(entrega));
        assertEquals("Entregado", estadoDonacion(idEntregada));
    }

    @Test
    @Order(6)
    void noRecibidaYEntregaFallidaSeMarcanJuntos() throws Exception {
        idFallida = registrarDonacion();
        exigir(enviar("POST", DONACIONES + "/asignaciones/generar-posibles", null), 200);
        exigir(enviar("POST", DONACIONES + "/asignaciones/asignar", """
                {"idDonacion":%d,"documentoEntidad":"%s"}
                """.formatted(idFallida, cuitEntidad)), 200);
        assertEquals("Asignado", estadoDonacion(idFallida));

        exigir(enviar("POST", LOGISTICA + "/donaciones/cargar-periodico", null), 200);
        patenteFallida = "B" + sufijo.substring(0, Math.min(6, sufijo.length()));
        dejarSoloEsteCamion(patenteFallida);
        exigir(enviar("POST", LOGISTICA + "/ruta/generar-periodico", null), 200);
        fechaFallida = fechaDeRuta(patenteFallida);

        exigir(enviar("POST", DONACIONES + "/donaciones-independientes/consultar-rutas-listas", null), 200);
        assertEquals("ListoParaEntregar", estadoDonacion(idFallida));

        exigir(enviar("POST", LOGISTICA + "/ruta/iniciar?patente=" + patenteFallida + "&fecha=" + fechaFallida, null), 200);
        exigir(enviar("PATCH", DONACIONES + "/donaciones-independientes/en-traslado", """
                {"ids":[%d]}
                """.formatted(idFallida)), 200);
        assertEquals("EnTraslado", estadoDonacion(idFallida));

        int idEntrega = idEntregaDe(patenteFallida, fechaFallida);
        exigir(enviar("POST", LOGISTICA + "/entrega/" + idEntrega + "/no-recibida", null), 200);
        exigir(enviar("PATCH", DONACIONES + "/donaciones-independientes/entrega-fallida", """
                {"ids":[%d],"justificacion":"Nadie respondio"}
                """.formatted(idFallida)), 200);

        JsonNode entrega = siguienteEntrega(patenteFallida, fechaFallida);
        assertTrue(contieneEstado(entrega, "EN_TRASLADO"));
        assertEquals("NO_RECIBIDA", ultimoEstado(entrega));
        assertEquals("EntregaFallida", estadoDonacion(idFallida));
    }

    private int registrarDonacion() throws Exception {
        Respuesta respuesta = exigir(enviar("POST", DONACIONES + "/donantes/" + idDonante + "/donaciones", """
                {
                  "descripcion": "Leche %s",
                  "bienes": [
                    {
                      "tipoBien": "PERECEDERO",
                      "subcategoria": "%s",
                      "unidad": "LITRO",
                      "descripcion": "Leche entera",
                      "cantidad": 2,
                      "rutaFoto": "https://ejemplo.com/leche.jpg",
                      "fechaVencimiento": "2026-12-31"
                    }
                  ]
                }
                """.formatted(sufijo, subcategoria)), 201);
        return respuesta.arbol.get("donacionesIndependientes").get(0).get("idDonacion").asInt();
    }

    private String estadoDonacion(int id) throws Exception {
        Respuesta respuesta = exigir(enviar("GET", DONACIONES + "/donaciones-independientes/" + id, null), 200);
        String estado = respuesta.arbol.get("estado").asText();
        traza("Donación " + id + " está en " + estado);
        return estado;
    }

    private void dejarSoloEsteCamion(String patente) throws Exception {
        Respuesta disponibles = exigir(enviar("GET", LOGISTICA + "/camiones/disponible", null), 200);
        if (disponibles.arbol != null) {
            for (JsonNode camion : disponibles.arbol) {
                String otra = camion.get("patente").asText();
                exigir(enviar("PATCH", LOGISTICA + "/camiones/" + otra + "/disponibilidad", null), 200);
            }
        }

        exigir(enviar("POST", LOGISTICA + "/camiones/", """
                {"patente":"%s","volumen":1000,"altura":200,"peso":1000,"disponible":true}
                """.formatted(patente)), 200);
    }

    private LocalDate fechaDeRuta(String patente) throws Exception {
        for (LocalDate fecha : List.of(LocalDate.now(), LocalDate.now(ZoneOffset.UTC))) {
            Respuesta ruta = enviar("GET", LOGISTICA + "/ruta/?patente=" + patente + "&fecha=" + fecha, null);
            if (ruta.estado == 200) {
                return fecha;
            }
        }
        throw new AssertionError("No hay ruta para el camión " + patente);
    }

    private int idEntregaDe(String patente, LocalDate fecha) throws Exception {
        Respuesta ruta = exigir(enviar("GET", LOGISTICA + "/ruta/?patente=" + patente + "&fecha=" + fecha, null), 200);
        JsonNode ids = ruta.arbol.get("idEntregas");
        assertTrue(ids != null && ids.size() > 0, "La ruta no tiene entregas: " + ruta.cuerpo);
        return Integer.parseInt(ids.get(0).asText());
    }

    private JsonNode siguienteEntrega(String patente, LocalDate fecha) throws Exception {
        Respuesta entrega = exigir(enviar(
                "GET",
                LOGISTICA + "/ruta/siguiente?patente=" + patente + "&fecha=" + fecha,
                null), 200);
        return entrega.arbol;
    }

    private boolean contieneEstado(JsonNode entrega, String estado) {
        for (JsonNode cambio : entrega.get("estadosEntrega")) {
            if (estado.equals(cambio.get("estado").asText())) {
                return true;
            }
        }
        return false;
    }

    private String ultimoEstado(JsonNode entrega) {
        JsonNode cambios = entrega.get("estadosEntrega");
        return cambios.get(cambios.size() - 1).get("estado").asText();
    }

    private Respuesta exigir(Respuesta respuesta, int estadoEsperado) {
        assertEquals(estadoEsperado, respuesta.estado, respuesta.cuerpo);
        return respuesta;
    }

    private Respuesta enviar(String metodo, String url, String cuerpo) throws Exception {
        HttpRequest.Builder pedido = HttpRequest.newBuilder(URI.create(url));
        if (cuerpo != null) {
            pedido.header("Content-Type", "application/json");
            pedido.method(metodo, HttpRequest.BodyPublishers.ofString(cuerpo));
        } else if ("GET".equals(metodo)) {
            pedido.GET();
        } else {
            pedido.method(metodo, HttpRequest.BodyPublishers.noBody());
        }

        traza("--> " + metodo + " " + url);
        HttpResponse<String> respuesta = http.send(pedido.build(), HttpResponse.BodyHandlers.ofString());
        String texto = respuesta.body() == null ? "" : respuesta.body();
        JsonNode arbol = null;
        if (!texto.isBlank()) {
            try {
                arbol = json.readTree(texto);
            } catch (Exception ignorado) {
                arbol = null;
            }
        }
        System.out.println("[e2e] <-- " + respuesta.statusCode() + (texto.isBlank() ? " (sin cuerpo)" : ""));
        if (!texto.isBlank()) {
            System.out.println(textoParaLog(texto, arbol));
        }
        System.out.println();
        System.out.flush();
        return new Respuesta(respuesta.statusCode(), texto, arbol);
    }

    private String textoParaLog(String texto, JsonNode arbol) throws Exception {
        if (arbol == null) {
            return texto;
        }
        return json.writerWithDefaultPrettyPrinter().writeValueAsString(arbol);
    }

    private void traza(String mensaje) {
        System.out.println();
        for (String linea : mensaje.split("\\R", -1)) {
            System.out.println("[e2e] " + linea);
        }
        System.out.flush();
    }

    private static String dniDe(String sufijo) {
        String base = sufijo.length() >= 8 ? sufijo.substring(sufijo.length() - 8) : String.format("%8s", sufijo).replace(' ', '0');
        return base;
    }

    private static String cuitDe(String sufijo) {
        String base = sufijo.length() >= 9 ? sufijo.substring(sufijo.length() - 9) : String.format("%9s", sufijo).replace(' ', '0');
        return "30" + base;
    }

    private record Respuesta(int estado, String cuerpo, JsonNode arbol) {
    }
}
