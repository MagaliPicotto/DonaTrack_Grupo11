package com.donatrack.cliente.web.admin;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.donatrack.cliente.ui.Ui.Opcion;

/**
 * Modelos de vista del panel de administración y opciones fijas de los formularios.
 * Los datos salen de los servicios por {@link AdminApi}; acá no hay datos de ejemplo.
 */
public final class AdminDatos {

    static final Locale ES_AR = Locale.forLanguageTag("es-AR");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private AdminDatos() {
    }

    // ---------------------------------------------------------------- modelos

    /** {@code id} es el de la donación independiente (va en las URLs); {@code codigo} es una versión corta para mostrar. */
    public record Donacion(String id, String codigo, String descripcion, String categoria, String subcategoria, String donante,
                    String idDonante, LocalDate ingreso, LocalDate vencimiento, EstadoDonacion estado,
                    String entidad, String camion, String justificacion) {

        public String vencimientoTexto() {
            return vencimiento == null ? "—" : vencimiento.format(FECHA);
        }

        public String ingresoTexto() {
            return ingreso == null ? "—" : ingreso.format(FECHA);
        }

        public boolean vencida() {
            return vencimiento != null && vencimiento.isBefore(LocalDate.now());
        }

        /** R16: una donación en depósito con fecha de vencimiento pasada se puede marcar como vencida. */
        public boolean puedeMarcarVencida() {
            return estado == EstadoDonacion.EN_DEPOSITO && vencida();
        }

        /** La entrega fallida se registra para donaciones listas para entregar o en traslado. */
        public boolean admiteEntregaFallida() {
            return estado == EstadoDonacion.LISTO_PARA_ENTREGAR || estado == EstadoDonacion.EN_TRASLADO;
        }

        public boolean pendienteDeAsignar() {
            return estado == EstadoDonacion.EN_DEPOSITO && !vencida();
        }

        /** Una entrega fallida vuelve al depósito salvo que sea un alimento ya vencido. */
        public boolean reasignable() {
            return estado == EstadoDonacion.ENTREGA_FALLIDA && !vencida();
        }
    }

    /** fecha: dd/MM/yyyy HH:mm. */
    public record Transicion(String estado, String tono, String fecha, String detalle) {

        /** Para la línea de tiempo (fragments/linea-tiempo). */
        public String titulo() {
            return estado;
        }
    }

    public record Representante(String nombre, String documento, String cargo, String correo) {
    }

    /** {@code categoriaIncentivo} y {@code puesto} no vienen del servicio de donaciones: quedan null / 0 y no se muestran. */
    public record Donante(String id, String nombre, String tipo, boolean juridica, int puesto, int donaciones, int kilos,
                   String categoriaIncentivo, String documento, String direccion, String correo, String telefono,
                   String contactoPredeterminado, List<Representante> representantes, LocalDate fechaBaja) {

        public Donante(String id, String nombre, String tipo, boolean juridica, int puesto, int donaciones, int kilos,
                       String categoriaIncentivo, String documento, String direccion, String correo, String telefono,
                       String contactoPredeterminado, List<Representante> representantes) {
            this(id, nombre, tipo, juridica, puesto, donaciones, kilos, categoriaIncentivo, documento, direccion, correo,
                    telefono, contactoPredeterminado, representantes, null);
        }

        public boolean dadoDeBaja() {
            return fechaBaja != null;
        }
    }

    public record NecesidadEntidad(String descripcion, String detalle, String tipo, int cubierta, int solicitada, String unidad) {

        public int porcentaje() {
            return solicitada == 0 ? 100 : Math.min(100, cubierta * 100 / solicitada);
        }
    }

    public record Entidad(String id, String razonSocial, String cuit, String tipoJuridico, String rubro, String calle,
                          String localidad, String provincia, String telefono, String correo, String correoAlternativo,
                          int recibidas, List<Representante> representantes, List<NecesidadEntidad> necesidades) {

        public String direccion() {
            return calle + ", " + localidad;
        }

        public String tipoJuridicoEtiqueta() {
            return switch (tipoJuridico == null ? "" : tipoJuridico) {
                case "INSTITUCION" -> "Institución";
                case "GUBERNAMENTAL" -> "Gubernamental";
                case "EMPRESA" -> "Empresa";
                default -> "ONG";
            };
        }
    }

    public record Camion(String patente, double volumen, double altura, double peso, boolean disponible) {
    }

    /** {@code categoria} es la categoría de incentivos (Colaborador, Sostenedor, Transformador). */
    public record PosicionRanking(int puesto, String donante, String categoria, int misiones) {
    }

    /** Una opción de asignación: una necesidad abierta de una entidad que puede recibir la donación. */
    public record OpcionAsignacion(String idNecesidad, String entidad, String necesidad, String detalle) {
    }

    public record Recomendacion(List<OpcionAsignacion> opciones) {

        public static Recomendacion sinOpciones() {
            return new Recomendacion(List.of());
        }

        public boolean tieneOpciones() {
            return !opciones.isEmpty();
        }

        /** La primera opción que devuelve el servicio de asignaciones. */
        public OpcionAsignacion propuesta() {
            return opciones.isEmpty() ? null : opciones.get(0);
        }
    }

    public record MesCantidad(String mes, int cantidad) {
    }

    /** Ruta de un camión para una fecha (logística): las paradas son los ids de entrega. */
    public record RutaCamion(String patente, LocalDate fecha, int entregas) {

        public String fechaTexto() {
            return fecha == null ? "—" : fecha.format(FECHA);
        }
    }

    // ---------------------------------------------------------------- opciones de formularios

    static List<Opcion> opcionesEstado() {
        return java.util.Arrays.stream(EstadoDonacion.values()).map(e -> new Opcion(e.name(), e.getEtiqueta())).toList();
    }

    static List<Opcion> opcionesUnidad() {
        return List.of(new Opcion("UNIDAD", "Unidades"), new Opcion("KILOGRAMO", "Kilogramos"), new Opcion("GRAMO", "Gramos"),
                new Opcion("LITRO", "Litros"), new Opcion("MILILITRO", "Mililitros"), new Opcion("METRO", "Metros"),
                new Opcion("CENTIMETRO", "Centímetros"));
    }

    static List<Opcion> opcionesTipoDocumento() {
        return List.of(new Opcion("DNI", "DNI"), new Opcion("PASAPORTE", "Pasaporte"));
    }

    static List<Opcion> opcionesGenero() {
        return List.of(new Opcion("FEMENINO", "Femenino"), new Opcion("MASCULINO", "Masculino"), new Opcion("OTRO", "Otro"));
    }

    static List<Opcion> opcionesTipoJuridico() {
        return List.of(new Opcion("EMPRESA", "Empresa"), new Opcion("ONG", "ONG"),
                new Opcion("INSTITUCION", "Institución"), new Opcion("GUBERNAMENTAL", "Gubernamental"));
    }

    static List<Opcion> opcionesContacto() {
        return List.of(new Opcion("MAIL", "Mail"), new Opcion("WHATSAPP", "WhatsApp"), new Opcion("SMS", "SMS"));
    }

    // ---------------------------------------------------------------- períodos

    static String nombrePeriodo(YearMonth periodo) {
        String mes = periodo.getMonth().getDisplayName(TextStyle.FULL, ES_AR);
        return Character.toUpperCase(mes.charAt(0)) + mes.substring(1) + " " + periodo.getYear();
    }

    static List<Opcion> opcionesMes() {
        List<Opcion> meses = new ArrayList<>();
        for (java.time.Month m : java.time.Month.values()) {
            String nombre = m.getDisplayName(TextStyle.FULL, ES_AR);
            meses.add(new Opcion(String.valueOf(m.getValue()), Character.toUpperCase(nombre.charAt(0)) + nombre.substring(1)));
        }
        return meses;
    }

    static List<Opcion> opcionesAnio() {
        int anio = LocalDate.now().getYear();
        return List.of(new Opcion(String.valueOf(anio), String.valueOf(anio)),
                new Opcion(String.valueOf(anio - 1), String.valueOf(anio - 1)));
    }

}
