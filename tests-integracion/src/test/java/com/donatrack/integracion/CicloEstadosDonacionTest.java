package com.donatrack.integracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;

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
    private static final String DONACIONES = Entorno.url("DONACIONES_URL", "http://localhost:8080/api");
    private static final String LOGISTICA = Entorno.get("LOGISTICA_URL", "http://localhost:8083/api");
    private static final String BROKER = Entorno.url("BROKER_URL", "http://localhost:8084/api");
    private static final String MAIL_NOTIFICACIONES = Entorno.get("E2E_MAIL_NOTIFICACIONES", "danmedina@frba.utn.edu.ar");

    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @RegisterExtension
    final TestWatcher resultado = new TestWatcher() {
        @Override
        public void testSuccessful(ExtensionContext context) {
            traza("=========== Fin Test: OK  " + context.getDisplayName()+ " ===========");
        }

        @Override
        public void testFailed(ExtensionContext context, Throwable cause) {
            traza("=========== Fin Test: FALLO  " + context.getDisplayName() + " — " + cause.getMessage() + " ===========");
        }
    };

    private String sufijo;
    private String subcategoria;
    private String idDonante;
    private String cuitEntidad;
    private String idEntidad;
    private String idNecesidad;
    private String idVencida;
    private String idEntregada;
    private String idFallida;
    private String idEntregaEntregada;
    private String patenteEntregada;
    private String patenteFallida;
    private String patenteReintento;
    private LocalDate fechaEntregada;
    private LocalDate fechaFallida;
    private LocalDate fechaReintento;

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
                {"nombre":"%s","unidadMedida":"LITRO","datoRequerido":"VENCIMIENTO"}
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
                      {"tipo": "MAIL", "detalle": "%s", "esPredeterminado": true}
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
                """.formatted(MAIL_NOTIFICACIONES, dni)), 201);
        idDonante = donante.cuerpo.trim().replace("\"", "");

        idEntidad = exigir(enviar("POST", DONACIONES + "/entidades", """
                {
                  "razonSocial": "Comedor Los Amigos %s",
                  "tipoJuridico": "ONG",
                  "rubro": "Asistencia alimentaria",
                  "contactos": [
                    {"tipo": "MAIL", "detalle": "%s", "esPredeterminado": true}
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
                """.formatted(sufijo, MAIL_NOTIFICACIONES, cuitEntidad)), 201).arbol().get("id").asText();

        idNecesidad = exigir(enviar("POST", DONACIONES + "/necesidades/extraordinaria/" + idEntidad, """
                {
                  "subcategoria": "%s",
                  "descripcion": "Leche para el desayuno",
                  "cantidadSolicitada": 50,
                  "situacion": "Demanda del comedor"
                }
                """.formatted(subcategoria)), 201).arbol().get("id").asText();
        traza("Datos listos. Donante " + idDonante + ", entidad " + idEntidad + ", necesidad " + idNecesidad);
    }

    @BeforeEach
    void anunciar(TestInfo info) {
        traza("=========== Inicio Test: " + info.getDisplayName() + " ===========");
    }

    @Test
    @Order(1)
    void altaQuedaEnDepositoYSePuedeVencerAMano() throws Exception {
        idVencida = registrarDonacion();
        assertEquals("EN_DEPOSITO", estadoDonacion(idVencida));

        exigir(enviar("PATCH", DONACIONES + "/donaciones-independientes/" + idVencida + "/vencida", null), 200);
        assertEquals("VENCIDO", estadoDonacion(idVencida));
    }

    @Test
    @Order(2)
    void asignarPasaAAsignadoYLogisticaAceptaLaDonacion() throws Exception {
        idEntregada = registrarDonacion();
        generarAsignacionesPosiblesPara(idEntregada);
        exigir(enviar("POST", DONACIONES + "/asignaciones/asignar", """
                {"idDonacion":"%s","idNecesidad":"%s"}
                """.formatted(idEntregada, idNecesidad)), 200);

        assertEquals("ASIGNADO", estadoDonacion(idEntregada));
        Respuesta necesidad = exigir(enviar("GET", DONACIONES + "/necesidades/" + idNecesidad, null), 200);
        assertTrue(necesidad.arbol().get("cantidadCubierta").asDouble() > 0,
                "La necesidad deberia reflejar la donacion asignada como cubierta");
    }

    @Test
    @Order(3)
    void cronDeRutasListasPasaAListoParaEntregar() throws Exception {
        generarEntregasCon(idEntregada);
        patenteEntregada = "A" + sufijo.substring(0, Math.min(6, sufijo.length()));
        dejarSoloEsteCamion(patenteEntregada);
        fechaEntregada = generarRutaPara(patenteEntregada);

        marcarListasParaEntregar(idEntregada);
        assertEquals("LISTO_PARA_ENTREGAR", estadoDonacion(idEntregada));
    }

    @Test
    @Order(4)
    void inicioDeRutaYEnTrasladoSeMarcanJuntos() throws Exception {
        exigir(enviar("POST", BROKER + "/rutas/iniciar?patente=" + patenteEntregada + "&fecha=" + fechaEntregada, null), 200);
        exigir(enviar("PATCH", DONACIONES + "/donaciones-independientes/en-traslado", """
                {"ids":["%s"]}
                """.formatted(idEntregada)), 200);
        assertEquals("EN_TRASLADO", estadoDonacion(idEntregada));

        JsonNode entrega = siguienteEntrega(patenteEntregada, fechaEntregada);
        assertEquals("EN_TRASLADO", ultimoEstado(entrega));
        assertTrue(contieneDonacion(entrega, idEntregada));
        idEntregaEntregada = entrega.get("id").asText();
    }

    @Test
    @Order(5)
    void recibidaYEntregadoSeMarcanJuntos() throws Exception {
        exigir(enviar("POST", BROKER + "/entregas/" + idEntregaEntregada + "/recibida", """
                {"foto":"confirmacion-%s.jpg"}
                """.formatted(sufijo)), 200);
        exigir(enviar("PATCH", DONACIONES + "/donaciones-independientes/entregadas", """
                {"ids":["%s"],"patenteCamion":"%s"}
                """.formatted(idEntregada, patenteEntregada)), 200);

        assertEquals("ENTREGADO", estadoDonacion(idEntregada));
    }

    @Test
    @Order(6)
    void noRecibidaYEntregaFallidaSeMarcanJuntos() throws Exception {
        idFallida = registrarDonacion();
        generarAsignacionesPosiblesPara(idFallida);
        exigir(enviar("POST", DONACIONES + "/asignaciones/asignar", """
                {"idDonacion":"%s","idNecesidad":"%s"}
                """.formatted(idFallida, idNecesidad)), 200);
        assertEquals("ASIGNADO", estadoDonacion(idFallida));

        generarEntregasCon(idFallida);
        patenteFallida = "B" + sufijo.substring(0, Math.min(6, sufijo.length()));
        dejarSoloEsteCamion(patenteFallida);
        fechaFallida = generarRutaPara(patenteFallida);

        marcarListasParaEntregar(idFallida);
        assertEquals("LISTO_PARA_ENTREGAR", estadoDonacion(idFallida));

        exigir(enviar("POST", BROKER + "/rutas/iniciar?patente=" + patenteFallida + "&fecha=" + fechaFallida, null), 200);
        exigir(enviar("PATCH", DONACIONES + "/donaciones-independientes/en-traslado", """
                {"ids":["%s"]}
                """.formatted(idFallida)), 200);
        assertEquals("EN_TRASLADO", estadoDonacion(idFallida));

        JsonNode entrega = siguienteEntrega(patenteFallida, fechaFallida);
        assertEquals("EN_TRASLADO", ultimoEstado(entrega));
        assertTrue(contieneDonacion(entrega, idFallida));

        // Logística acepta «no recibida» recién cuando el camión ya pasó por la parada: era la única, así que termina el recorrido.
        exigir(enviar("POST", BROKER + "/rutas/finalizar?patente=" + patenteFallida + "&fecha=" + fechaFallida, null), 200);
        exigir(enviar("POST", BROKER + "/entregas/" + entrega.get("id").asText() + "/no-recibida", null), 200);
        exigir(enviar("PATCH", DONACIONES + "/donaciones-independientes/entrega-fallida", """
                {"ids":["%s"],"justificacion":"Nadie respondio"}
                """.formatted(idFallida)), 200);

        // Queda en entrega fallida hasta que la revise una persona administradora (E3).
        assertEquals("ENTREGA_FALLIDA", estadoDonacion(idFallida));
    }

    @Test
    @Order(7)
    void elAdministradorDevuelveAlDepositoLaEntregaNoRecibida() throws Exception {
        Respuesta aRevisar = exigir(enviar("GET",
            DONACIONES + "/donaciones-independientes?estado=ENTREGA_FALLIDA&ids=" + idFallida, null), 200);
        assertEquals(1, aRevisar.arbol.get("totalElementos").asInt());

        exigir(enviar("POST", DONACIONES + "/donaciones-independientes/" + idFallida + "/devolver-al-deposito", null), 200);

        assertEquals("ASIGNADO", estadoDonacion(idFallida));
    }

    @Test
    @Order(8)
    void entregaFallidaSeReplanificaYSeTerminaEntregando() throws Exception {
        // El administrador la devolvió a PENDIENTE en logística: entra en la próxima generación de rutas.
        // Se usa un camión nuevo porque el camión B ya tiene una ruta para esta fecha.
        patenteReintento = "C" + sufijo.substring(0, Math.min(6, sufijo.length()));
        dejarSoloEsteCamion(patenteReintento);
        fechaReintento = generarRutaPara(patenteReintento);

        marcarListasParaEntregar(idFallida);
        assertEquals("LISTO_PARA_ENTREGAR", estadoDonacion(idFallida));

        exigir(enviar("POST", BROKER + "/rutas/iniciar?patente=" + patenteReintento + "&fecha=" + fechaReintento, null), 200);
        exigir(enviar("PATCH", DONACIONES + "/donaciones-independientes/en-traslado", """
                {"ids":["%s"]}
                """.formatted(idFallida)), 200);
        assertEquals("EN_TRASLADO", estadoDonacion(idFallida));

        JsonNode entrega = siguienteEntrega(patenteReintento, fechaReintento);
        assertEquals("EN_TRASLADO", ultimoEstado(entrega));
        assertTrue(contieneDonacion(entrega, idFallida));

        exigir(enviar("POST", BROKER + "/entregas/" + entrega.get("id").asText() + "/recibida", """
                {"foto":"reintento-%s.jpg"}
                """.formatted(sufijo)), 200);
        exigir(enviar("PATCH", DONACIONES + "/donaciones-independientes/entregadas", """
                {"ids":["%s"],"patenteCamion":"%s"}
                """.formatted(idFallida, patenteReintento)), 200);

        assertEquals("ENTREGADO", estadoDonacion(idFallida));
    }

    private String registrarDonacion() throws Exception {
        Respuesta respuesta = exigir(enviarDonacion(DONACIONES + "/donantes/" + idDonante + "/donaciones", """
                {
                  "descripcion": "Leche %s",
                  "bienes": [
                    {
                      "tipoBien": "PERECEDERO",
                      "subcategoria": "%s",
                      "unidad": "LITRO",
                      "descripcion": "Leche entera",
                      "cantidad": 2,
                      "fechaVencimiento": "2026-12-31"
                    }
                  ]
                }
                """.formatted(sufijo, subcategoria)), 201);
        return respuesta.arbol.get("donacionesIndependientes").get(0).get("idDonacion").asText();
    }

    private String estadoDonacion(String id) throws Exception {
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

    private void generarAsignacionesPosiblesPara(String idDonacion) throws Exception {
        Respuesta generadas = exigir(enviar("POST", DONACIONES + "/asignaciones/generar-posibles", null), 200);
        for (JsonNode generada : generadas.arbol) {
            if (idDonacion.equals(generada.get("idDonacion").asText())) {
                assertTrue(generada.get("opciones").size() > 0, "La donación " + idDonacion + " no tiene opciones: " + generadas.cuerpo);
                return;
            }
        }
        throw new AssertionError("No se generaron asignaciones posibles para la donación " + idDonacion + ": " + generadas.cuerpo);
    }

    private void generarEntregasCon(String idDonacion) throws Exception {
        Respuesta entregas = exigir(enviar("POST", LOGISTICA + "/donaciones/generar-entregas", null), 200);
        for (JsonNode entrega : entregas.arbol) {
            for (JsonNode id : entrega.get("idsDonaciones")) {
                if (idDonacion.equals(id.asText())) {
                    return;
                }
            }
        }
        throw new AssertionError("Ninguna entrega generada contiene la donación " + idDonacion + ": " + entregas.cuerpo);
    }

    // Devuelve la fecha de la ruta que se generó para el camión.
    private LocalDate generarRutaPara(String patente) throws Exception {
        Respuesta rutas = exigir(enviar("POST", LOGISTICA + "/ruta/generar", null), 200);
        for (JsonNode ruta : rutas.arbol) {
            if (patente.equals(ruta.get("patenteCamion").asText())) {
                return LocalDate.parse(ruta.get("fecha").asText());
            }
        }
        throw new AssertionError("No se generó ruta para el camión " + patente + ": " + rutas.cuerpo);
    }

    private void marcarListasParaEntregar(String idDonacion) throws Exception {
        Respuesta marcadas = exigir(enviar("POST", DONACIONES + "/donaciones-independientes/marcar-listas-para-entregar", null), 200);
        for (JsonNode id : marcadas.arbol) {
            if (idDonacion.equals(id.asText())) {
                return;
            }
        }
        throw new AssertionError("La donación " + idDonacion + " no pasó a ListoParaEntregar: " + marcadas.cuerpo);
    }

    private JsonNode siguienteEntrega(String patente, LocalDate fecha) throws Exception {
        Respuesta entrega = exigir(enviar(
                "GET",
                BROKER + "/rutas/siguiente?patente=" + patente + "&fecha=" + fecha,
                null), 200);
        return entrega.arbol;
    }

    private boolean contieneDonacion(JsonNode entrega, String idDonacion) {
        for (JsonNode donacion : entrega.get("carga")) {
            if (idDonacion.equals(donacion.get("id").asText())) {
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

    // Registrar donación es multipart: el JSON va en la parte "datos" (las fotos de los bienes son opcionales).
    private static final String FIN = "\r\n";

    private Respuesta enviarDonacion(String url, String datos) throws Exception {
        String limite = "e2e-" + System.nanoTime();
        String cuerpo = "--" + limite + FIN
            + "Content-Disposition: form-data; name=\"datos\"" + FIN
            + "Content-Type: application/json" + FIN + FIN
            + datos + FIN
            + "--" + limite + "--" + FIN;
        return enviar("POST", url, cuerpo, "multipart/form-data; boundary=" + limite);
    }

    private Respuesta enviar(String metodo, String url, String cuerpo) throws Exception {
        return enviar(metodo, url, cuerpo, "application/json");
    }

    private Respuesta enviar(String metodo, String url, String cuerpo, String tipoContenido) throws Exception {
        HttpRequest.Builder pedido = HttpRequest.newBuilder(URI.create(url))
            .header("Authorization", "Bearer " + Credenciales.para(metodo, url, LOGISTICA));
        if (cuerpo != null) {
            pedido.header("Content-Type", tipoContenido);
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
