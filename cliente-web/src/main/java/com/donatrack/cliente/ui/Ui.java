package com.donatrack.cliente.ui;

/**
 * Modelos simples que usan los fragmentos de componentes (templates/fragments).
 * Son records para que Thymeleaf los lea como item.etiqueta, item.href, etc.
 */
public final class Ui {

    private Ui() {
    }

    /** Pestaña o chip de filtro. {@code valor} identifica la opción activa. */
    public record ItemTab(String valor, String etiqueta, String icono, String href) {
    }

    /** Enlace de la barra de navegación. */
    public record EnlaceNav(String etiqueta, String href, boolean activo) {
    }

    /** Opción de una lista desplegable. */
    public record Opcion(String valor, String etiqueta) {
    }

    /** Columna de la tabla de datos; {@code clave} es la clave de cada fila. */
    public record Columna(String clave, String etiqueta, String ancho) {
    }

    /**
     * Datos básicos del usuario para el modal "Mi cuenta" (fragments/user-modal).
     * {@code sesionIniciada} = false cuando se navega un panel sin haber iniciado sesión (modo demostración).
     */
    public record Cuenta(String nombre, String email, String rolEtiqueta, String panel, boolean sesionIniciada) {

        /** Iniciales para el avatar (hasta dos letras). */
        public String iniciales() {
            StringBuilder iniciales = new StringBuilder();
            for (String parte : nombre.trim().split("\\s+")) {
                if (!parte.isEmpty() && Character.isLetter(parte.charAt(0)) && iniciales.length() < 2) {
                    iniciales.append(Character.toUpperCase(parte.charAt(0)));
                }
            }
            return iniciales.toString();
        }
    }

}
