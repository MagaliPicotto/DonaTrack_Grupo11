package com.donatrack.cliente.web;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Un bien de una donación independiente, como lo ven el admin, la entidad y el donante en el detalle. foto: nombre del
 * archivo en donaciones (GET /fotos/bienes/{nombre}, público) o null.
 */
public record BienDonado(String descripcion, float cantidad, String unidad, LocalDate vencimiento, Boolean usado, String foto) {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** Los bienes de la respuesta de donaciones (GET /donaciones-independientes/{id}); vacía si no trae. */
    public static List<BienDonado> de(JsonNode donacion) {
        List<BienDonado> bienes = new ArrayList<>();
        if (donacion == null) {
            return bienes;
        }
        donacion.path("bienes").forEach(b -> bienes.add(new BienDonado(texto(b, "descripcion"),
                (float) b.path("cantidad").asDouble(0), texto(b, "unidad"),
                b.hasNonNull("fechaVencimiento") ? LocalDate.parse(b.get("fechaVencimiento").asText().substring(0, 10)) : null,
                b.path("usado").isBoolean() ? b.path("usado").asBoolean() : null, texto(b, "rutaFoto"))));
        return bienes;
    }

    /** Ej.: "20 kg", "1,5 l", "3 unidades". */
    public String cantidadTexto() {
        String numero = cantidad == Math.floor(cantidad) ? String.valueOf((long) cantidad) : String.valueOf(cantidad).replace('.', ',');
        return numero + " " + unidadEtiqueta(unidad);
    }

    /** "Vence el 10/12/2026", "Nuevo", "Usado" o null si la subcategoría no pide nada. */
    public String extraTexto() {
        if (vencimiento != null) {
            return "Vence el " + vencimiento.format(FECHA);
        }
        return usado == null ? null : (usado ? "Usado" : "Nuevo");
    }

    /** Etiqueta corta de la unidad para mostrar junto a una cantidad (kg, l, unidades...). */
    public static String unidadEtiqueta(String unidad) {
        return switch (unidad == null ? "" : unidad) {
            case "KILOGRAMO" -> "kg";
            case "GRAMO" -> "g";
            case "LITRO" -> "l";
            case "MILILITRO" -> "ml";
            case "METRO" -> "m";
            case "CENTIMETRO" -> "cm";
            default -> "unidades";
        };
    }

    private static String texto(JsonNode n, String campo) {
        return n.hasNonNull(campo) && !n.get(campo).asText().isBlank() ? n.get(campo).asText() : null;
    }
}
