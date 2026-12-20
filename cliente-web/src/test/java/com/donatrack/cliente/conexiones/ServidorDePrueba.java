package com.donatrack.cliente.conexiones;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Servidor HTTP local (JDK) para probar {@link Conexion} sin dependencias nuevas. Atiende bajo {@code /api};
 * las rutas que se registran incluyen ese prefijo. Una ruta sin registrar responde 404 vacío.
 */
public final class ServidorDePrueba implements AutoCloseable {

    public record PeticionRecibida(String metodo, String ruta, String consulta, String contentType, String cuerpo) {
    }

    private record Respuesta(long demoraMs, int estado, String contentType, String cuerpo) {
    }

    private final HttpServer servidor;
    private final Map<String, Respuesta> respuestas = new ConcurrentHashMap<>();
    /** Respuestas de POST /api/graphql según un texto del cuerpo (el nombre de la query), en el orden en que se cargan. */
    private final java.util.List<Map.Entry<String, Respuesta>> graphql = new java.util.concurrent.CopyOnWriteArrayList<>();
    private volatile PeticionRecibida ultima;
    private final java.util.List<PeticionRecibida> recibidas = new java.util.concurrent.CopyOnWriteArrayList<>();

    private ServidorDePrueba() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        servidor.createContext("/api", this::atender);
        servidor.setExecutor(Executors.newCachedThreadPool());
        servidor.start();
    }

    public static ServidorDePrueba iniciar() throws IOException {
        return new ServidorDePrueba();
    }

    /** URL base del servicio simulado, por ejemplo {@code http://127.0.0.1:53211/api}. */
    public String url() {
        return "http://127.0.0.1:" + servidor.getAddress().getPort() + "/api";
    }

    public void responder(String metodo, String ruta, int estado, String contentType, String cuerpo) {
        respuestas.put(metodo + " " + ruta, new Respuesta(0, estado, contentType, cuerpo));
    }

    public void responderConDemora(String metodo, String ruta, long demoraMs, int estado, String cuerpo) {
        respuestas.put(metodo + " " + ruta, new Respuesta(demoraMs, estado, "application/json", cuerpo));
    }

    /**
     * POST /api/graphql cuyo cuerpo contiene {@code texto} (por ejemplo el nombre de la operación) responde 200 con
     * {@code {"data": data}}. Gana la primera que coincide.
     */
    public void responderGraphQl(String texto, String data) {
        graphql.add(Map.entry(texto, new Respuesta(0, 200, "application/json", "{\"data\":" + data + "}")));
    }

    /** POST /api/graphql cuyo cuerpo contiene {@code texto} responde 200 con ese cuerpo completo (por ejemplo, errors). */
    public void responderGraphQlCrudo(String texto, String cuerpo) {
        graphql.add(Map.entry(texto, new Respuesta(0, 200, "application/json", cuerpo)));
    }

    /** Cuántos POST /api/graphql llegaron con {@code texto} en el cuerpo. */
    public long cantidadGraphQl(String texto) {
        return recibidas.stream()
                .filter(p -> p.metodo().equals("POST") && p.ruta().equals("/api/graphql") && p.cuerpo().contains(texto))
                .count();
    }

    /** Cuerpos de los POST /api/graphql recibidos, en orden. */
    public java.util.List<String> cuerposGraphQl() {
        return recibidas.stream()
                .filter(p -> p.metodo().equals("POST") && p.ruta().equals("/api/graphql"))
                .map(PeticionRecibida::cuerpo)
                .toList();
    }

    /** Cuántos pedidos llegaron con ese método y esa ruta (sin la consulta). */
    public long cantidad(String metodo, String ruta) {
        return recibidas.stream().filter(p -> p.metodo().equals(metodo) && p.ruta().equals(ruta)).count();
    }

    public PeticionRecibida ultima() {
        return ultima;
    }

    @Override
    public void close() {
        servidor.stop(0);
    }

    private void atender(HttpExchange intercambio) throws IOException {
        try (intercambio) {
            String metodo = intercambio.getRequestMethod();
            String ruta = intercambio.getRequestURI().getPath();
            String consulta = intercambio.getRequestURI().getRawQuery();
            String cuerpo = new String(intercambio.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            // Variable local: con pedidos en paralelo, otro hilo puede pisar «ultima» antes de agregarla a la lista.
            PeticionRecibida peticion = new PeticionRecibida(metodo, ruta, consulta == null ? "" : consulta,
                    intercambio.getRequestHeaders().getFirst("Content-Type"), cuerpo);
            ultima = peticion;
            recibidas.add(peticion);

            Respuesta respuesta = respuestas.getOrDefault(metodo + " " + ruta, new Respuesta(0, 404, null, ""));
            if (metodo.equals("POST") && ruta.equals("/api/graphql")) {
                for (Map.Entry<String, Respuesta> r : graphql) {
                    if (cuerpo.contains(r.getKey())) {
                        respuesta = r.getValue();
                        break;
                    }
                }
            }
            if (respuesta.demoraMs() > 0) {
                try {
                    Thread.sleep(respuesta.demoraMs());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            if (respuesta.contentType() != null) {
                intercambio.getResponseHeaders().set("Content-Type", respuesta.contentType());
            }
            byte[] bytes = respuesta.cuerpo().getBytes(StandardCharsets.UTF_8);
            if (bytes.length == 0) {
                intercambio.sendResponseHeaders(respuesta.estado(), -1);
            } else {
                intercambio.sendResponseHeaders(respuesta.estado(), bytes.length);
                try (OutputStream salida = intercambio.getResponseBody()) {
                    salida.write(bytes);
                }
            }
        } catch (IOException e) {
            // El cliente cortó la conexión (por ejemplo, por timeout): no hay nada que responder.
        }
    }

}
