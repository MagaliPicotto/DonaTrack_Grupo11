package com.donatrack.autenticacion.donaciones.dto;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Lo que el usuario de Keycloak necesita de los datos de una persona de donaciones: email (su contacto MAIL, que
 * pasa a ser el usuario de ingreso), nombre y apellido (o razón social).
 */
public record DatosPersona(String email, String nombre, String apellido) {

    /** Datos con el formato de POST /donantes de donaciones (persona humana o jurídica). */
    public static DatosPersona deDonante(JsonNode datos) {
        exigirObjeto(datos);
        String email = emailDe(datos.path("personaGenerica").path("contactos"));
        String tipo = datos.path("tipoPersona").asText("");
        if ("JURIDICA".equalsIgnoreCase(tipo)) {
            return new DatosPersona(email, texto(datos.path("personaJuridica").path("razonSocial")), "");
        }
        JsonNode humana = datos.path("personaHumana");
        return new DatosPersona(email, texto(humana.path("nombre")), texto(humana.path("apellido")));
    }

    /** Datos con el formato de POST /entidades de donaciones. */
    public static DatosPersona deEntidad(JsonNode datos) {
        exigirObjeto(datos);
        return new DatosPersona(emailDe(datos.path("contactos")), texto(datos.path("razonSocial")), "");
    }

    private static String emailDe(JsonNode contactos) {
        if (contactos.isArray()) {
            for (JsonNode contacto : contactos) {
                if ("MAIL".equalsIgnoreCase(contacto.path("tipo").asText()) && !texto(contacto.path("detalle")).isBlank()) {
                    return texto(contacto.path("detalle")).trim();
                }
            }
        }
        throw new IllegalArgumentException("Los datos deben incluir un contacto de tipo MAIL: es el usuario para ingresar.");
    }

    private static void exigirObjeto(JsonNode datos) {
        if (datos == null || !datos.isObject()) {
            throw new IllegalArgumentException("Faltan los datos de la persona.");
        }
    }

    private static String texto(JsonNode nodo) {
        return nodo == null || nodo.isMissingNode() || nodo.isNull() ? "" : nodo.asText();
    }
}
