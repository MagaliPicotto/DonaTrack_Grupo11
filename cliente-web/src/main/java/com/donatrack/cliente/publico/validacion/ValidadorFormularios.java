package com.donatrack.cliente.publico.validacion;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

import com.donatrack.cliente.publico.formularios.LoginForm;
import com.donatrack.cliente.publico.formularios.RecuperarForm;

/**
 * Validación de formato de los formularios del área pública: login y recuperación de contraseña
 * (el pom todavía no incluye Bean Validation). Devuelve un mapa ordenado "campo" → mensaje.
 * No hay registro público: las altas de donantes y entidades las hace la persona administradora.
 */
public final class ValidadorFormularios {

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private ValidadorFormularios() {
    }

    public static Map<String, String> validarLogin(LoginForm form) {
        Map<String, String> errores = new LinkedHashMap<>();
        email(errores, form.getEmail(), "Ingresá tu correo electrónico.");
        if (vacio(form.getContrasena())) {
            errores.put("contrasena", "Ingresá tu contraseña.");
        }
        return errores;
    }

    public static Map<String, String> validarRecuperacion(RecuperarForm form) {
        Map<String, String> errores = new LinkedHashMap<>();
        email(errores, form.getEmail(), "Ingresá el correo de tu cuenta.");
        return errores;
    }

    private static void email(Map<String, String> errores, String valor, String mensajeVacio) {
        if (vacio(valor)) {
            errores.put("email", mensajeVacio);
        } else if (!EMAIL.matcher(valor.trim()).matches()) {
            errores.put("email", "Ingresá un correo válido, por ejemplo nombre@correo.com.");
        }
    }

    private static boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }

}
