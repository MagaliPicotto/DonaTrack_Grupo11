package com.donatrack.autenticacion.usuario.service;

import java.security.SecureRandom;

import org.springframework.stereotype.Component;

/** Contraseñas temporales aleatorias (sin caracteres que se confunden al leerlos, como 0/O o 1/l). */
@Component
public class GeneradorContrasenas {

    private static final String MAYUSCULAS = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String MINUSCULAS = "abcdefghijkmnpqrstuvwxyz";
    private static final String DIGITOS = "23456789";
    private static final String TODOS = MAYUSCULAS + MINUSCULAS + DIGITOS;
    private static final int LONGITUD = 12;

    private final SecureRandom aleatorio = new SecureRandom();

    public String generar() {
        char[] contrasena = new char[LONGITUD];
        // Al menos una mayúscula, una minúscula y un dígito.
        contrasena[0] = elegir(MAYUSCULAS);
        contrasena[1] = elegir(MINUSCULAS);
        contrasena[2] = elegir(DIGITOS);
        for (int i = 3; i < LONGITUD; i++) {
            contrasena[i] = elegir(TODOS);
        }
        for (int i = LONGITUD - 1; i > 0; i--) {
            int j = aleatorio.nextInt(i + 1);
            char aux = contrasena[i];
            contrasena[i] = contrasena[j];
            contrasena[j] = aux;
        }
        return new String(contrasena);
    }

    private char elegir(String caracteres) {
        return caracteres.charAt(aleatorio.nextInt(caracteres.length()));
    }
}
