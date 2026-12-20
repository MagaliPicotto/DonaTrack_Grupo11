package com.donatrack.cliente.web;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Camión y datos de entrega de una donación, como los informa logística (GET /entregas/donaciones/{id}/seguimiento
 * por el broker). Los muestran el admin, la entidad y el donante en el detalle. recorrido: SIN_INICIAR, EN_CAMINO,
 * LLEGO o FINALIZADO (null si la entrega no está en una ruta o ya terminó). chofer: nombre, solo para el admin.
 * ultimaSenal: texto de la última actualización mientras el camión está en camino.
 */
public record DatosEntrega(String camion, String idChofer, String chofer, LocalDate fecha, String direccion,
                           String recorrido, String ultimaSenal) {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** Lo que informa logística; null si la donación todavía no tiene entrega. */
    public static DatosEntrega de(JsonNode seguimiento) {
        if (seguimiento == null || !seguimiento.isObject()) {
            return null;
        }
        String fecha = texto(seguimiento, "fechaEntrega");
        return new DatosEntrega(texto(seguimiento, "patenteCamion"), texto(seguimiento, "idChofer"), null,
                fecha == null ? null : LocalDate.parse(fecha.substring(0, 10)), direccion(seguimiento.path("direccionEntrega")),
                texto(seguimiento, "recorrido"), null);
    }

    /** "Av. Calchaquí 3500, Quilmes"; null si no hay calle ni ciudad. */
    public static String direccion(JsonNode dir) {
        if (dir == null || !dir.isObject()) {
            return null;
        }
        String calle = ((texto(dir, "calle") == null ? "" : texto(dir, "calle")) + " "
                + (dir.path("numero").asInt(0) > 0 ? dir.path("numero").asText() : "")).trim();
        String ciudad = texto(dir, "ciudad");
        if (ciudad != null) {
            calle = calle.isBlank() ? ciudad : calle + ", " + ciudad;
        }
        return calle.isBlank() ? null : calle;
    }

    public DatosEntrega conChofer(String nombre) {
        return new DatosEntrega(camion, idChofer, nombre, fecha, direccion, recorrido, ultimaSenal);
    }

    public DatosEntrega conCamion(String patente) {
        return new DatosEntrega(patente, idChofer, chofer, fecha, direccion, recorrido, ultimaSenal);
    }

    public DatosEntrega conDireccion(String otra) {
        return new DatosEntrega(camion, idChofer, chofer, fecha, otra, recorrido, ultimaSenal);
    }

    public DatosEntrega conUltimaSenal(String texto) {
        return new DatosEntrega(camion, idChofer, chofer, fecha, direccion, recorrido, texto);
    }

    /** Sin datos de logística: solo el camión (por ejemplo, el del historial de una ya entregada). */
    public static DatosEntrega soloCamion(String patente) {
        return new DatosEntrega(patente, null, null, null, null, null, null);
    }

    public String fechaTexto() {
        return fecha == null ? null : fecha.format(FECHA);
    }

    public boolean sinIniciar() {
        return "SIN_INICIAR".equals(recorrido);
    }

    public boolean enCamino() {
        return "EN_CAMINO".equals(recorrido);
    }

    /** Ya llegó a la parada o terminó el recorrido: desde ahí se puede confirmar o informar la entrega. */
    public boolean llego() {
        return "LLEGO".equals(recorrido) || "FINALIZADO".equals(recorrido);
    }

    /** destino: cómo se nombra la entidad para quien mira ("tu entidad", "la entidad"). */
    public String recorridoTexto(String destino) {
        if (recorrido == null) {
            return null;
        }
        return switch (recorrido) {
            case "SIN_INICIAR" -> "Sin iniciar: el camión todavía no salió";
            case "EN_CAMINO" -> "En camino a otra parada: todavía no llegó a " + destino;
            case "LLEGO" -> "Llegó a " + destino;
            case "FINALIZADO" -> "Finalizado: el chofer terminó la ruta";
            default -> null;
        };
    }

    private static String texto(JsonNode n, String campo) {
        return n.hasNonNull(campo) && !n.get(campo).asText().isBlank() ? n.get(campo).asText() : null;
    }
}
