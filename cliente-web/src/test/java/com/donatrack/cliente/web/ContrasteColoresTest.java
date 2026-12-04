package com.donatrack.cliente.web;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

/** Contraste de los tokens de color de donatrack.css según WCAG 2.1 (texto 4.5:1, controles 3:1). */
class ContrasteColoresTest {

    private static String css() throws IOException {
        return new ClassPathResource("static/css/donatrack.css").getContentAsString(StandardCharsets.UTF_8);
    }

    private static String token(String css, String nombre) {
        Matcher m = Pattern.compile("--" + nombre + ":\\s*(#[0-9a-fA-F]{6})").matcher(css);
        assertTrue(m.find(), "Falta el token --" + nombre);
        return m.group(1);
    }

    private static double luminancia(String hex) {
        double[] c = new double[3];
        for (int i = 0; i < 3; i++) {
            double v = Integer.parseInt(hex.substring(1 + 2 * i, 3 + 2 * i), 16) / 255.0;
            c[i] = v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2];
    }

    private static double contraste(String a, String b) {
        double x = luminancia(a);
        double y = luminancia(b);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }

    @Test
    void elBordeDeLosControlesSeDistingueDelFondo() throws IOException {
        String css = css();
        String borde = token(css, "border-strong");
        assertTrue(contraste(borde, token(css, "surface")) >= 3, "borde sobre blanco");
        assertTrue(contraste(borde, token(css, "bg")) >= 3, "borde sobre el fondo de página");
    }

    @Test
    void losTextosSecundariosSeLeen() throws IOException {
        String css = css();
        for (String fondo : new String[] {"surface", "bg", "surface-muted"}) {
            assertTrue(contraste(token(css, "ink-muted"), token(css, fondo)) >= 4.5, "ink-muted sobre " + fondo);
            assertTrue(contraste(token(css, "primary-strong"), token(css, fondo)) >= 4.5, "primary-strong sobre " + fondo);
        }
        // Encabezado de las tablas: verde oscuro sobre verde suave.
        assertTrue(contraste(token(css, "primary-strong"), token(css, "primary-soft")) >= 4.5, "encabezado de tabla");
    }

    @Test
    void losBotonesClarosTienenBordeVisible() throws IOException {
        String css = css();
        for (String variante : new String[] {"outline", "secondary", "ghost"}) {
            Matcher m = Pattern.compile("\\.dt-btn--" + variante + " \\{[^}]*}").matcher(css);
            assertTrue(m.find(), variante);
            assertTrue(m.group().contains("var(--border-strong)"), "El botón " + variante + " no tiene borde visible");
        }
    }

    @Test
    void lasFlechasDeOrdenNoSeAtenuan() throws IOException {
        Matcher m = Pattern.compile("\\.dt-th-orden__flecha \\{[^}]*}").matcher(css());
        assertTrue(m.find());
        assertFalse(m.group().contains("opacity"), "La flecha con opacidad queda por debajo de 3:1");
    }
}
