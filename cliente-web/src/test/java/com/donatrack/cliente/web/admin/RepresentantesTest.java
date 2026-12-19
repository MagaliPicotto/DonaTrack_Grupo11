package com.donatrack.cliente.web.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

import com.donatrack.cliente.web.admin.AdminDatos.Representante;
import com.fasterxml.jackson.databind.JsonNode;

/** Representantes de una persona jurídica: lo que se manda a donaciones y cómo se muestran (sin cargo ni correo). */
class RepresentantesTest {

    @Test
    void elRepresentanteSeMandaConDocumentoFechaYGenero() {
        JsonNode r = AdminApiRest.representante("Laura", "Gómez", "DNI", " 30111222 ", "1985-04-02", "FEMENINO");

        assertEquals("Laura", r.path("nombre").asText());
        assertEquals("Gómez", r.path("apellido").asText());
        assertEquals("DNI", r.path("documento").path("tipo").asText());
        assertEquals("30111222", r.path("documento").path("detalle").asText());
        assertEquals("1985-04-02", r.path("fechaNacimiento").asText());
        assertEquals("FEMENINO", r.path("genero").asText());
        assertFalse(r.has("cargo"));
        assertFalse(r.has("correo"));
    }

    @Test
    void loQueNoSeCargoNoSeManda() {
        JsonNode r = AdminApiRest.representante("Laura", "Gómez", null, "30111222", " ", null);

        assertEquals("DNI", r.path("documento").path("tipo").asText());
        assertFalse(r.has("fechaNacimiento"));
    }

    @Test
    void enElDetalleSeVeNombreCompletoYLosDatosCargados() {
        Representante r = new Representante("Laura", "Gómez", "DNI 30111222", "1985-04-02", "FEMENINO");

        assertEquals("Laura Gómez", r.nombreCompleto());
        assertEquals("DNI 30111222 · Nació el 02/04/1985 · Femenino", r.detalle());
        assertEquals("Sin documento cargado", new Representante("Laura", null, null, null, null).detalle());
    }
}
