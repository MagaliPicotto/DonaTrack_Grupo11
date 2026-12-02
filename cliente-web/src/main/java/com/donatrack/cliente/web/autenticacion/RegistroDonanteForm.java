package com.donatrack.cliente.web.autenticacion;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Formulario de registro de una persona donante humana. Arma los datos con el formato de POST /donantes. */
public record RegistroDonanteForm(
    String nombre,
    String apellido,
    String fechaNacimiento,
    String genero,
    String tipoDocumento,
    String documento,
    String email,
    String telefono,
    String calle,
    Integer numero,
    String ciudad,
    String provincia,
    String codigoPostal,
    String contrasena,
    String confirmacion
) {

    /** El mismo formulario con el email de la cuenta (al completar el registro no se puede cambiar). */
    public RegistroDonanteForm conEmail(String emailCuenta) {
        return new RegistroDonanteForm(nombre, apellido, fechaNacimiento, genero, tipoDocumento, documento, emailCuenta,
            telefono, calle, numero, ciudad, provincia, codigoPostal, null, null);
    }

    public Map<String, Object> datos() {
        Map<String, Object> humana = new HashMap<>();
        humana.put("nombre", nombre);
        humana.put("apellido", apellido);
        humana.put("fechaNacimiento", vacioANulo(fechaNacimiento));
        humana.put("genero", genero);

        Map<String, Object> generica = new HashMap<>();
        generica.put("contactos", Contactos.de(email, telefono));
        generica.put("direccion", Contactos.direccion(calle, numero, ciudad, provincia, codigoPostal));
        generica.put("documento", Map.of("tipo", tipoDocumento, "detalle", documento));

        Map<String, Object> datos = new HashMap<>();
        datos.put("tipoPersona", "HUMANA");
        datos.put("personaHumana", humana);
        datos.put("personaJuridica", null);
        datos.put("personaGenerica", generica);
        return datos;
    }

    private static String vacioANulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto;
    }

    /** Contactos y dirección con el formato de donaciones (compartido con el registro de entidades). */
    static final class Contactos {

        private Contactos() {
        }

        static List<Map<String, Object>> de(String email, String telefono) {
            List<Map<String, Object>> contactos = new ArrayList<>();
            contactos.add(Map.of("tipo", "MAIL", "detalle", email == null ? "" : email.trim(), "esPredeterminado", true));
            if (telefono != null && !telefono.isBlank()) {
                contactos.add(Map.of("tipo", "WHATSAPP", "detalle", telefono.trim(), "esPredeterminado", false));
            }
            return contactos;
        }

        static Map<String, Object> direccion(String calle, Integer numero, String ciudad, String provincia,
                String codigoPostal) {
            Map<String, Object> direccion = new HashMap<>();
            direccion.put("calle", calle);
            direccion.put("numero", numero);
            direccion.put("ciudad", ciudad);
            direccion.put("provincia", provincia);
            direccion.put("pais", "Argentina");
            direccion.put("departamento", null);
            direccion.put("codigoPostal", codigoPostal);
            return direccion;
        }
    }
}
