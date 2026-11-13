package com.donatrack.cliente.publico.vista;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import com.donatrack.cliente.publico.api.dto.Direccion;
import com.donatrack.cliente.ui.Ui.Opcion;

/**
 * Textos legibles para los enums del backend y formatos es-AR. Solo presentación: se usa desde las vistas
 * como {@code ${etiquetas.tipoJuridico(e.tipoJuridico)}} (el modelo lo recibe de NavegacionPublica).
 */
public class Etiquetas {

    private static final Locale ES_AR = Locale.forLanguageTag("es-AR");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy", ES_AR);

    private static final Map<String, String> TIPOS_JURIDICOS = Map.of(
            "GUBERNAMENTAL", "Gubernamental", "ONG", "ONG", "EMPRESA", "Empresa", "INSTITUCION", "Institución");
    private static final Map<String, String> GENEROS = Map.of(
            "FEMENINO", "Femenino", "MASCULINO", "Masculino", "OTRO", "Otro");
    private static final Map<String, String> DOCUMENTOS = Map.of(
            "DNI", "DNI", "CUIT", "CUIT", "PASAPORTE", "Pasaporte");
    private static final Map<String, String> CONTACTOS = Map.of(
            "MAIL", "Correo electrónico", "SMS", "Teléfono (SMS)", "WHATSAPP", "WhatsApp");
    private static final Map<String, String> UNIDADES = Map.of(
            "KILOGRAMO", "Kilogramos", "GRAMO", "Gramos", "LITRO", "Litros", "MILILITRO", "Mililitros",
            "METRO", "Metros", "CENTIMETRO", "Centímetros", "UNIDAD", "Unidades");
    private static final Map<String, String> UNIDADES_CORTAS = Map.of(
            "KILOGRAMO", "kg", "GRAMO", "g", "LITRO", "litros", "MILILITRO", "ml",
            "METRO", "metros", "CENTIMETRO", "cm", "UNIDAD", "unidades");
    private static final Map<String, String> PERIODOS = Map.of(
            "SEMANAL", "Semanal", "QUINCENAL", "Quincenal", "MENSUAL", "Mensual",
            "TRIMESTRAL", "Trimestral", "SEMESTRAL", "Semestral", "ANUAL", "Anual");
    private static final Map<String, String> ROLES = Map.of(
            "DONANTE", "Donante", "ENTIDAD", "Entidad beneficiaria", "ADMIN", "Administración");
    private static final Map<String, String> TONOS_CATEGORIA_INCENTIVO = Map.of(
            "Colaborador", "neutral", "Sostenedor", "info", "Transformador", "success");

    public String tipoJuridico(String valor) { return etiqueta(TIPOS_JURIDICOS, valor); }
    public String genero(String valor) { return etiqueta(GENEROS, valor); }
    public String tipoDocumento(String valor) { return etiqueta(DOCUMENTOS, valor); }
    public String tipoContacto(String valor) { return etiqueta(CONTACTOS, valor); }
    public String unidad(String valor) { return etiqueta(UNIDADES, valor); }
    public String tipoPeriodo(String valor) { return etiqueta(PERIODOS, valor); }
    public String rol(String valor) { return etiqueta(ROLES, valor); }

    /** Tono del badge de la categoría de incentivo (Colaborador, Sostenedor, Transformador). */
    public String tonoCategoriaIncentivo(String categoria) {
        return TONOS_CATEGORIA_INCENTIVO.getOrDefault(categoria, "neutral");
    }

    /** Ícono del fragment icon para cada tipo de contacto. */
    public String iconoContacto(String tipo) {
        return "MAIL".equals(tipo) ? "mail" : "phone";
    }

    /** Enlace accionable para un contacto: mailto:, tel: o WhatsApp. */
    public String enlaceContacto(String tipo, String detalle) {
        if (detalle == null) {
            return null;
        }
        String digitos = detalle.replaceAll("[^\\d+]", "");
        return switch (Objects.toString(tipo, "")) {
            case "MAIL" -> "mailto:" + detalle;
            case "WHATSAPP" -> "https://wa.me/" + digitos.replace("+", "");
            default -> "tel:" + digitos;
        };
    }

    /** 30 → "30"; 12.5 → "12,5". */
    public String cantidad(Number valor) {
        if (valor == null) {
            return "";
        }
        DecimalFormat formato = new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(ES_AR));
        return formato.format(new BigDecimal(valor.toString()));
    }

    /** 2847 → "2.847" (separador de miles es-AR). */
    public String miles(Number valor) {
        return cantidad(valor);
    }

    /** "30 sillas escolares", "120 kg de harina 000", "80 litros de leche entera". */
    public String cantidadBien(Number cantidad, String unidad, String bien) {
        String texto = bien == null ? "" : minusculaInicial(bien);
        if (unidad == null || "UNIDAD".equals(unidad)) {
            return cantidad(cantidad) + " " + texto;
        }
        return cantidad(cantidad) + " " + UNIDADES_CORTAS.getOrDefault(unidad, unidad.toLowerCase(ES_AR)) + " de " + texto;
    }

    /** "8 de 30 unidades" para las barras de progreso de necesidades. */
    public String progreso(Number cubierta, Number solicitada, String unidad) {
        return cantidad(cubierta) + " de " + cantidad(solicitada) + " " + UNIDADES_CORTAS.getOrDefault(unidad, "");
    }

    public String fecha(LocalDate fecha) {
        return fecha == null ? "" : FECHA.format(fecha);
    }

    /** "2026-11-10" → "10/11/2026" (fechas que llegan como texto ISO, por ejemplo en PuntoMapa). */
    public String fechaIso(String fechaIso) {
        try {
            return fechaIso == null ? "" : fecha(LocalDate.parse(fechaIso));
        } catch (java.time.format.DateTimeParseException e) {
            return fechaIso;
        }
    }

    /** "Ruta Provincial 25 4200, PB, Escobar, Buenos Aires (B1625), Argentina". */
    public String direccion(Direccion d) {
        if (d == null) {
            return "";
        }
        List<String> partes = new ArrayList<>();
        partes.add((Objects.toString(d.calle(), "") + " " + Objects.toString(d.numero(), "")).trim());
        if (d.departamento() != null && !d.departamento().isBlank()) {
            partes.add(d.departamento());
        }
        partes.add(d.ciudad());
        partes.add(d.provincia() + (d.codigoPostal() != null ? " (" + d.codigoPostal() + ")" : ""));
        partes.add(d.pais());
        return String.join(", ", partes.stream().filter(p -> p != null && !p.isBlank()).toList());
    }

    public List<Opcion> opcionesGenero() { return opciones(GENEROS, "FEMENINO", "MASCULINO", "OTRO"); }
    public List<Opcion> opcionesTipoJuridico() { return opciones(TIPOS_JURIDICOS, "ONG", "EMPRESA", "INSTITUCION", "GUBERNAMENTAL"); }
    public List<Opcion> opcionesDocumentoPersona() { return opciones(DOCUMENTOS, "DNI", "PASAPORTE"); }
    public List<Opcion> opcionesContacto() { return opciones(CONTACTOS, "MAIL", "SMS", "WHATSAPP"); }

    /** Etiquetas de tipo jurídico para el popup del mapa (se pasan como JSON a /js/publico/mapa.js). */
    public Map<String, String> tiposJuridicos() { return TIPOS_JURIDICOS; }

    private static List<Opcion> opciones(Map<String, String> etiquetas, String... orden) {
        List<Opcion> lista = new ArrayList<>();
        for (String valor : orden) {
            lista.add(new Opcion(valor, etiquetas.get(valor)));
        }
        return lista;
    }

    private static String etiqueta(Map<String, String> etiquetas, String valor) {
        return valor == null ? "" : etiquetas.getOrDefault(valor, valor);
    }

    private static String minusculaInicial(String texto) {
        if (texto.isEmpty() || (texto.length() > 1 && Character.isUpperCase(texto.charAt(1)))) {
            return texto;
        }
        return Character.toLowerCase(texto.charAt(0)) + texto.substring(1);
    }

}
