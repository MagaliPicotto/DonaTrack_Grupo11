package com.donatrack.cliente.publico.validacion;

import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import com.donatrack.cliente.publico.formularios.ContactosForm;
import com.donatrack.cliente.publico.formularios.DireccionForm;
import com.donatrack.cliente.publico.formularios.LoginForm;
import com.donatrack.cliente.publico.formularios.RecuperarForm;
import com.donatrack.cliente.publico.formularios.RegistroBaseForm;
import com.donatrack.cliente.publico.formularios.RegistroConRepresentantesForm;
import com.donatrack.cliente.publico.formularios.RegistroEntidadForm;
import com.donatrack.cliente.publico.formularios.RegistroHumanoForm;
import com.donatrack.cliente.publico.formularios.RegistroJuridicoForm;
import com.donatrack.cliente.publico.formularios.RepresentanteForm;

/**
 * Validación de formato de los formularios del área pública (el pom todavía no incluye Bean Validation).
 * Devuelve un mapa ordenado "ruta del campo" → mensaje. Las reglas de negocio siguen en el backend.
 */
public final class ValidadorFormularios {

    public static final int EDAD_MINIMA = 18;
    public static final int LARGO_MINIMO_CONTRASENA = 8;

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern DNI = Pattern.compile("^\\d{7,8}$");
    private static final Pattern PASAPORTE = Pattern.compile("^[A-Za-z0-9]{6,9}$");
    private static final Pattern CUIT = Pattern.compile("^\\d{2}-\\d{8}-\\d$");
    private static final Pattern TELEFONO = Pattern.compile("^\\+?[\\d\\s-]{8,20}$");
    private static final Pattern NUMERO_CALLE = Pattern.compile("^\\d{1,6}$");
    private static final Pattern CODIGO_POSTAL = Pattern.compile("^[A-Za-z]?\\d{4}[A-Za-z]{0,3}$");

    private static final Set<String> GENEROS = Set.of("FEMENINO", "MASCULINO", "OTRO");
    private static final Set<String> TIPOS_JURIDICOS = Set.of("GUBERNAMENTAL", "ONG", "EMPRESA", "INSTITUCION");
    private static final Set<String> DOCUMENTOS_PERSONA = Set.of("DNI", "PASAPORTE");
    private static final Set<String> MEDIOS_CONTACTO = Set.of("MAIL", "SMS", "WHATSAPP");

    private ValidadorFormularios() {
    }

    public static Map<String, String> validarLogin(LoginForm form) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (vacio(form.getEmail())) {
            errores.put("email", "Ingresá tu correo electrónico.");
        } else if (!EMAIL.matcher(form.getEmail().trim()).matches()) {
            errores.put("email", "Ingresá un correo válido, por ejemplo nombre@correo.com.");
        }
        if (vacio(form.getContrasena())) {
            errores.put("contrasena", "Ingresá tu contraseña.");
        }
        return errores;
    }

    public static Map<String, String> validarRecuperacion(RecuperarForm form) {
        Map<String, String> errores = new LinkedHashMap<>();
        email(errores, "email", form.getEmail(), true, "Ingresá el correo con el que te registraste.");
        return errores;
    }

    public static Map<String, String> validarHumano(RegistroHumanoForm form) {
        Map<String, String> errores = new LinkedHashMap<>();
        obligatorio(errores, "nombre", form.getNombre(), "Ingresá tu nombre.");
        obligatorio(errores, "apellido", form.getApellido(), "Ingresá tu apellido.");
        fechaNacimiento(errores, "fechaNacimiento", form.getFechaNacimiento(), "Ingresá tu fecha de nacimiento.",
                "Para registrarte tenés que ser mayor de " + EDAD_MINIMA + " años.");
        opcional(errores, "genero", form.getGenero(), GENEROS, "Elegí una opción de la lista.");
        documento(errores, form.getTipoDocumento(), form.getNumeroDocumento());
        direccion(errores, form.getDireccion());
        contactos(errores, form.getContacto(), false);
        cuenta(errores, form);
        return errores;
    }

    public static Map<String, String> validarJuridico(RegistroJuridicoForm form) {
        Map<String, String> errores = new LinkedHashMap<>();
        organizacion(errores, form);
        direccion(errores, form.getDireccion());
        contactos(errores, form.getContacto(), false);
        representantes(errores, form.getRepresentantes(), true);
        cuenta(errores, form);
        return errores;
    }

    public static Map<String, String> validarEntidad(RegistroEntidadForm form) {
        Map<String, String> errores = new LinkedHashMap<>();
        organizacion(errores, form);
        direccion(errores, form.getDireccion());
        contactos(errores, form.getContacto(), true);
        representantes(errores, form.getRepresentantes(), false);
        cuenta(errores, form);
        return errores;
    }

    // ---------------------------------------------------------------- bloques

    private static void organizacion(Map<String, String> errores, RegistroConRepresentantesForm form) {
        obligatorio(errores, "razonSocial", form.getRazonSocial(), "Ingresá la razón social.");
        if (vacio(form.getTipoJuridico())) {
            errores.put("tipoJuridico", "Elegí el tipo jurídico.");
        } else {
            opcional(errores, "tipoJuridico", form.getTipoJuridico(), TIPOS_JURIDICOS, "Elegí una opción de la lista.");
        }
        obligatorio(errores, "rubro", form.getRubro(), "Ingresá el rubro, por ejemplo «Comedor comunitario».");
        if (vacio(form.getCuit())) {
            errores.put("cuit", "Ingresá el CUIT.");
        } else if (!CUIT.matcher(form.getCuit().trim()).matches()) {
            errores.put("cuit", "Ingresá el CUIT con el formato XX-XXXXXXXX-X.");
        }
    }

    /** Contraseña, confirmación y términos: el último bloque de los tres formularios. */
    private static void cuenta(Map<String, String> errores, RegistroBaseForm form) {
        contrasenas(errores, form);
        terminos(errores, form);
    }

    private static void direccion(Map<String, String> errores, DireccionForm d) {
        DireccionForm direccion = d == null ? new DireccionForm() : d;
        obligatorio(errores, "direccion.calle", direccion.getCalle(), "Ingresá la calle.");
        if (vacio(direccion.getNumero())) {
            errores.put("direccion.numero", "Ingresá el número.");
        } else if (!NUMERO_CALLE.matcher(direccion.getNumero().trim()).matches()) {
            errores.put("direccion.numero", "Ingresá solo números, sin letras ni espacios.");
        }
        obligatorio(errores, "direccion.ciudad", direccion.getCiudad(), "Ingresá la ciudad o localidad.");
        obligatorio(errores, "direccion.provincia", direccion.getProvincia(), "Ingresá la provincia.");
        if (vacio(direccion.getCodigoPostal())) {
            errores.put("direccion.codigoPostal", "Ingresá el código postal.");
        } else if (!CODIGO_POSTAL.matcher(direccion.getCodigoPostal().trim()).matches()) {
            errores.put("direccion.codigoPostal", "Ingresá un código postal válido, por ejemplo 1625 o B1625.");
        }
        obligatorio(errores, "direccion.pais", direccion.getPais(), "Ingresá el país.");
    }

    /** El correo es siempre obligatorio (es el usuario de la cuenta); el teléfono, solo para entidades. */
    private static void contactos(Map<String, String> errores, ContactosForm c, boolean telefonoObligatorio) {
        ContactosForm contacto = c == null ? new ContactosForm() : c;
        email(errores, "contacto.email", contacto.getEmail(), true, "Ingresá un correo electrónico.");
        telefono(errores, "contacto.telefono", contacto.getTelefono(), telefonoObligatorio);
        telefono(errores, "contacto.whatsapp", contacto.getWhatsapp(), false);
        String preferido = contacto.getPreferido();
        if (vacio(preferido) || !MEDIOS_CONTACTO.contains(preferido)) {
            errores.put("contacto.preferido", "Elegí tu medio de contacto preferido.");
        } else if (("SMS".equals(preferido) && vacio(contacto.getTelefono()))
                || ("WHATSAPP".equals(preferido) && vacio(contacto.getWhatsapp()))) {
            errores.put("contacto.preferido", "El medio preferido tiene que ser uno de los que cargaste.");
        }
    }

    private static void contrasenas(Map<String, String> errores, RegistroBaseForm form) {
        if (vacio(form.getContrasena())) {
            errores.put("contrasena", "Creá una contraseña.");
        } else if (form.getContrasena().length() < LARGO_MINIMO_CONTRASENA) {
            errores.put("contrasena", "La contraseña tiene que tener al menos " + LARGO_MINIMO_CONTRASENA + " caracteres.");
        }
        if (vacio(form.getConfirmacion())) {
            errores.put("confirmacion", "Repetí la contraseña.");
        } else if (!form.getConfirmacion().equals(form.getContrasena())) {
            errores.put("confirmacion", "Las contraseñas no coinciden.");
        }
    }

    private static void terminos(Map<String, String> errores, RegistroBaseForm form) {
        if (!form.isAceptaTerminos()) {
            errores.put("aceptaTerminos", "Para crear la cuenta tenés que aceptar los términos y la política de privacidad.");
        }
    }

    private static void representantes(Map<String, String> errores, List<RepresentanteForm> lista, boolean datosPersonales) {
        if (lista == null || lista.isEmpty()) {
            errores.put("representantes[0].nombre", "Agregá al menos una persona representante.");
            return;
        }
        for (int i = 0; i < lista.size(); i++) {
            RepresentanteForm r = lista.get(i) == null ? new RepresentanteForm() : lista.get(i);
            String prefijo = "representantes[" + i + "].";
            String quien = " de la persona representante " + (i + 1) + ".";
            obligatorio(errores, prefijo + "nombre", r.getNombre(), "Ingresá el nombre" + quien);
            if (datosPersonales) {
                obligatorio(errores, prefijo + "apellido", r.getApellido(), "Ingresá el apellido" + quien);
                fechaNacimiento(errores, prefijo + "fechaNacimiento", r.getFechaNacimiento(),
                        "Ingresá la fecha de nacimiento" + quien,
                        "La persona representante " + (i + 1) + " tiene que ser mayor de " + EDAD_MINIMA + " años.");
                opcional(errores, prefijo + "genero", r.getGenero(), GENEROS, "Elegí una opción de la lista.");
            }
            email(errores, prefijo + "email", r.getEmail(), true, "Ingresá el correo" + quien);
        }
    }

    // ---------------------------------------------------------------- reglas

    private static void documento(Map<String, String> errores, String tipo, String numero) {
        if (vacio(tipo) || !DOCUMENTOS_PERSONA.contains(tipo)) {
            errores.put("tipoDocumento", "Elegí DNI o pasaporte.");
            return;
        }
        if (vacio(numero)) {
            errores.put("numeroDocumento", "Ingresá el número de documento.");
        } else if ("DNI".equals(tipo) && !DNI.matcher(numero.trim()).matches()) {
            errores.put("numeroDocumento", "El DNI tiene que tener 7 u 8 dígitos, sin puntos.");
        } else if ("PASAPORTE".equals(tipo) && !PASAPORTE.matcher(numero.trim()).matches()) {
            errores.put("numeroDocumento", "El pasaporte tiene que tener entre 6 y 9 letras o números.");
        }
    }

    private static void fechaNacimiento(Map<String, String> errores, String campo, String valor,
                                        String mensajeVacio, String mensajeMenor) {
        if (vacio(valor)) {
            errores.put(campo, mensajeVacio);
            return;
        }
        try {
            LocalDate fecha = LocalDate.parse(valor.trim());
            LocalDate hoy = LocalDate.now();
            if (fecha.isAfter(hoy)) {
                errores.put(campo, "La fecha de nacimiento no puede ser futura.");
            } else if (Period.between(fecha, hoy).getYears() < EDAD_MINIMA) {
                errores.put(campo, mensajeMenor);
            }
        } catch (DateTimeParseException e) {
            errores.put(campo, "Ingresá una fecha válida (día, mes y año).");
        }
    }

    private static void email(Map<String, String> errores, String campo, String valor, boolean obligatorio,
                              String mensajeVacio) {
        if (vacio(valor)) {
            if (obligatorio) {
                errores.put(campo, mensajeVacio);
            }
        } else if (!EMAIL.matcher(valor.trim()).matches()) {
            errores.put(campo, "Ingresá un correo válido, por ejemplo nombre@correo.com.");
        }
    }

    private static void telefono(Map<String, String> errores, String campo, String valor, boolean obligatorio) {
        if (vacio(valor)) {
            if (obligatorio) {
                errores.put(campo, "Ingresá un teléfono de contacto.");
            }
        } else if (!TELEFONO.matcher(valor.trim()).matches()) {
            errores.put(campo, "Ingresá un teléfono válido, por ejemplo +54 11 5555-1234.");
        }
    }

    private static void obligatorio(Map<String, String> errores, String campo, String valor, String mensaje) {
        if (vacio(valor)) {
            errores.put(campo, mensaje);
        }
    }

    private static void opcional(Map<String, String> errores, String campo, String valor, Set<String> validos,
                                 String mensaje) {
        if (!vacio(valor) && !validos.contains(valor)) {
            errores.put(campo, mensaje);
        }
    }

    private static boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }

}
