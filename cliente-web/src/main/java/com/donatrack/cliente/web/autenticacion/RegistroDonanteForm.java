package com.donatrack.cliente.web.autenticacion;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Formulario de registro de una persona donante, humana o jurídica (pestañas, como el alta del admin). Arma los datos
 * con el formato de POST /donantes. tipo: "humana" (por defecto) o "juridica". En la jurídica, nombre, apellido,
 * documento, fecha de nacimiento y género son los del representante (con su correoRepresentante).
 */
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
    String confirmacion,
    String tipo,
    String razonSocial,
    String tipoJuridico,
    String rubro,
    String cuit,
    String correoRepresentante
) {

    public static final String HUMANA = "humana";
    public static final String JURIDICA = "juridica";

    /** "juridica" si se eligió esa pestaña; cualquier otro valor es "humana". */
    public static String tipoValido(String tipo) {
        return JURIDICA.equalsIgnoreCase(tipo) ? JURIDICA : HUMANA;
    }

    public boolean esJuridica() {
        return JURIDICA.equals(tipoValido(tipo));
    }

    /** El mismo formulario con el email de la cuenta (al completar el registro no se puede cambiar). */
    public RegistroDonanteForm conEmail(String emailCuenta) {
        return new RegistroDonanteForm(nombre, apellido, fechaNacimiento, genero, tipoDocumento, documento, emailCuenta,
            telefono, calle, numero, ciudad, provincia, codigoPostal, null, null, tipo, razonSocial, tipoJuridico, rubro,
            cuit, correoRepresentante);
    }

    /** Lo que falta de la organización (donaciones no lo valida y respondería con un error genérico), o null. */
    public String faltanteJuridica() {
        if (!esJuridica()) {
            return null;
        }
        if (vacioANulo(razonSocial) == null) {
            return "Ingresá la razón social.";
        }
        if (vacioANulo(tipoJuridico) == null) {
            return "Elegí el tipo de organización.";
        }
        if (vacioANulo(cuit) == null) {
            return "Ingresá el CUIT.";
        }
        if (vacioANulo(nombre) == null || vacioANulo(apellido) == null || vacioANulo(documento) == null) {
            return "Completá nombre, apellido y documento del representante.";
        }
        return null;
    }

    public Map<String, Object> datos() {
        Map<String, Object> generica = new HashMap<>();
        generica.put("contactos", Contactos.de(email, telefono));
        generica.put("direccion", Contactos.direccion(calle, numero, ciudad, provincia, codigoPostal));

        Map<String, Object> datos = new HashMap<>();
        if (esJuridica()) {
            Map<String, Object> juridica = new HashMap<>();
            juridica.put("razonSocial", razonSocial == null ? null : razonSocial.trim());
            juridica.put("tipoJuridico", tipoJuridico);
            juridica.put("rubro", vacioANulo(rubro));
            juridica.put("representantes", List.of(representante()));
            generica.put("documento", Map.of("tipo", "CUIT", "detalle", cuit == null ? "" : cuit.trim()));
            datos.put("tipoPersona", "JURIDICA");
            datos.put("personaHumana", null);
            datos.put("personaJuridica", juridica);
        } else {
            Map<String, Object> humana = new HashMap<>();
            humana.put("nombre", nombre);
            humana.put("apellido", apellido);
            humana.put("fechaNacimiento", vacioANulo(fechaNacimiento));
            humana.put("genero", genero);
            Map<String, Object> documentoHumana = new HashMap<>();
            documentoHumana.put("tipo", tipoDocumento);
            documentoHumana.put("detalle", documento);
            generica.put("documento", documentoHumana);
            datos.put("tipoPersona", "HUMANA");
            datos.put("personaHumana", humana);
            datos.put("personaJuridica", null);
        }
        datos.put("personaGenerica", generica);
        return datos;
    }

    /** El representante de la jurídica, con el formato de PersonaHumanaRequestDTO (lo vacío no se manda). */
    private Map<String, Object> representante() {
        Map<String, Object> r = new HashMap<>();
        r.put("nombre", nombre == null ? null : nombre.trim());
        r.put("apellido", apellido == null ? null : apellido.trim());
        r.put("fechaNacimiento", vacioANulo(fechaNacimiento));
        r.put("genero", vacioANulo(genero));
        if (vacioANulo(documento) != null) {
            r.put("documento", Map.of("tipo", vacioANulo(tipoDocumento) == null ? "DNI" : tipoDocumento,
                "detalle", documento.trim()));
        }
        if (vacioANulo(correoRepresentante) != null) {
            r.put("correo", correoRepresentante.trim());
        }
        return r;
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
