package com.donatrack.cliente.web;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

/** Las tablas se ven como tarjetas en el celular: el script copia el título de cada columna sin romperlo. */
class TablasEnCelularTest {

    private static String recurso(String ruta) throws IOException {
        return new ClassPathResource(ruta).getContentAsString(StandardCharsets.UTF_8);
    }

    @Test
    void elTituloDeLaColumnaSoloJuntaEspaciosYNoBorraLetras() throws IOException {
        String js = recurso("static/js/donatrack.js");
        assertTrue(js.contains("textContent.replace(/\\s+/g, \" \")"),
                "La expresión tiene que ser /\\s+/ (espacios); /s+/ borra las letras s de los títulos");
    }

    @Test
    void enElCelularCadaFilaEsUnaTarjeta() throws IOException {
        String css = recurso("static/css/donatrack.css");
        assertTrue(css.contains(".dt-table--tarjetas td[data-label]::before { content: attr(data-label);"));
    }
}
