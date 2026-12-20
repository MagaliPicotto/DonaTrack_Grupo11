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

        /**
         * La entrega fallida se registra solo con la donación en traslado: es la que tiene una entrega en camino en
         * logística para marcar como no recibida (lista para entregar todavía no salió del depósito).
         */
        public boolean admiteEntregaFallida() {
            return estado == EstadoDonacion.EN_TRASLADO;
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

    /**
     * Representante de una persona jurídica. documento: "DNI 28111222" (tipo y número), fechaNacimiento: aaaa-mm-dd,
     * genero: FEMENINO, MASCULINO u OTRO. Todo puede faltar salvo el nombre.
     */
    public record Representante(String nombre, String apellido, String documento, String fechaNacimiento,
                                String genero) {

        public String nombreCompleto() {
            return apellido == null || apellido.isBlank() ? nombre : nombre + " " + apellido;
        }

        /** Documento, fecha de nacimiento y género, los que estén cargados, separados por « · ». */
        public String detalle() {
            List<String> partes = new java.util.ArrayList<>();
            partes.add(documento == null || documento.isBlank() ? "Sin documento cargado" : documento);
            if (fechaNacimiento != null && fechaNacimiento.matches("\\d{4}-\\d{2}-\\d{2}")) {
                partes.add("Nació el " + fechaNacimiento.substring(8) + "/" + fechaNacimiento.substring(5, 7) + "/"
                        + fechaNacimiento.substring(0, 4));
            }
            if (genero != null && !genero.isBlank()) {
                partes.add(switch (genero) {
                    case "FEMENINO" -> "Femenino";
                    case "MASCULINO" -> "Masculino";
                    default -> "Otro";
                });
            }
            return String.join(" · ", partes);
        }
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
                          int recibidas, List<Representante> representantes, List<NecesidadEntidad> necesidades,
                          LocalDate fechaBaja) {

        public Entidad(String id, String razonSocial, String cuit, String tipoJuridico, String rubro, String calle,
                       String localidad, String provincia, String telefono, String correo, String correoAlternativo,
                       int recibidas, List<Representante> representantes, List<NecesidadEntidad> necesidades) {
            this(id, razonSocial, cuit, tipoJuridico, rubro, calle, localidad, provincia, telefono, correo, correoAlternativo,
                    recibidas, representantes, necesidades, null);
        }

        public boolean dadaDeBaja() {
            return fechaBaja != null;
        }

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

    /**
     * idsChoferes: ids de usuario de los choferes habilitados para manejarlo. null = no se informa (por ejemplo, en la
     * acción rápida de disponibilidad): logística deja la lista como estaba.
     */
    public record Camion(String patente, double volumen, double altura, double peso, boolean disponible,
                         List<String> idsChoferes) {

        public Camion(String patente, double volumen, double altura, double peso, boolean disponible) {
            this(patente, volumen, altura, peso, disponible, null);
        }

        public List<String> choferes() {
            return idsChoferes == null ? List.of() : idsChoferes;
        }
    }

    /**
     * Usuario interno (autenticación: choferes y administradores). tipo: "choferes" o "admins", como en la URL de
     * autenticación. fechaAlta puede venir vacía.
     */
    public record UsuarioInterno(String tipo, String id, String nombre, String apellido, String email, LocalDate fechaAlta,
                                 boolean activo) {

        public String nombreCompleto() {
            String completo = ((nombre == null ? "" : nombre) + " " + (apellido == null ? "" : apellido)).trim();
            return completo.isBlank() ? email : completo;
        }

        public String fechaAltaTexto() {
            return fechaAlta == null ? "—" : fechaAlta.format(FECHA);
        }
    }

    /** Chofer (autenticación: GET /choferes). id: el mismo id de usuario que se guarda en el camión. */
    public record Chofer(String id, String nombre, String email, boolean activo) {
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
    /**
     * Una parada de una ruta, en el orden de recorrido. estado: PENDIENTE, EN_TRASLADO, ENTREGADA o NO_RECIBIDA
     * (logística). latitud/longitud: de la dirección de entrega (null si no se pudo geocodificar).
     */
    public record ParadaRuta(int orden, String direccion, String entidad, String estado, int donaciones,
                             Double latitud, Double longitud, List<String> idsDonaciones) {

        /** Sin los ids de las donaciones (las vistas que solo muestran la cantidad). */
        public ParadaRuta(int orden, String direccion, String entidad, String estado, int donaciones,
                          Double latitud, Double longitud) {
            this(orden, direccion, entidad, estado, donaciones, latitud, longitud, List.of());
        }

        public String estadoEtiqueta() {
            return switch (estado == null ? "" : estado) {
                case "ENTREGADA" -> "Entregada";
                case "NO_RECIBIDA" -> "No recibida";
                case "EN_TRASLADO" -> "En camino";
                default -> "Pendiente";
            };
        }

        public String tono() {
            return switch (estado == null ? "" : estado) {
                case "ENTREGADA" -> "success";
                case "NO_RECIBIDA" -> "danger";
                case "EN_TRASLADO" -> "orange";
                default -> "neutral";
            };
        }

        public boolean cerrada() {
            return "ENTREGADA".equals(estado) || "NO_RECIBIDA".equals(estado);
        }
    }

    /** Ruta de un camión para un día, con sus paradas en orden y la ubicación del camión (null si no se conoce). */
    /** idChofer y fechaInicio: quién inició la ruta y cuándo (null si todavía no se inició). */
    /**
     * paradaActual: número de la parada en la que está el camión (el chofer la marca con «Llegué a la parada N»); 0 si
     * todavía no llegó a ninguna (está saliendo del depósito). fechaFin: cuándo terminó el recorrido, null si todavía no. Las dos las guarda logística.
     */
    public record RutaDetalle(String patente, LocalDate fecha, List<ParadaRuta> paradas, Double latitud, Double longitud,
                              String idChofer, java.time.LocalDateTime fechaInicio, int paradaActual,
                              java.time.LocalDateTime fechaFin) {

        public RutaDetalle(String patente, LocalDate fecha, List<ParadaRuta> paradas, Double latitud, Double longitud,
                           String idChofer, java.time.LocalDateTime fechaInicio) {
            this(patente, fecha, paradas, latitud, longitud, idChofer, fechaInicio, 0, null);
        }

        public RutaDetalle(String patente, LocalDate fecha, List<ParadaRuta> paradas, Double latitud, Double longitud) {
            this(patente, fecha, paradas, latitud, longitud, null, null);
        }

        public boolean iniciada() {
            return fechaInicio != null;
        }

        /** Hora de inicio ("08:15"), o null si no se inició. */
        public String horaInicio() {
            return fechaInicio == null ? null : fechaInicio.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
        }

        public int total() {
            return paradas.size();
        }

        /** El chofer terminó el recorrido (las entidades pueden seguir confirmando). */
        public boolean finalizada() {
            return fechaFin != null;
        }

        /** Hora en que terminó el recorrido ("13:40"), o null. */
        public String horaFin() {
            return fechaFin == null ? null : fechaFin.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
        }

        /** Una parada por la que el chofer ya pasó y que la entidad todavía no confirmó (ni informó que no recibió). */
        public boolean pendienteDeConfirmar(ParadaRuta p) {
            return llego(p) && "EN_TRASLADO".equals(p.estado());
        }

        /**
         * Una parada que volvió a pendiente después de salir (la donación se devolvió al depósito): va a salir en otro
         * recorrido, no en este.
         */
        public boolean reprogramada(ParadaRuta p) {
            boolean yaPaso = llego(p) || (fecha != null && fecha.isBefore(LocalDate.now()));
            return yaPaso && "PENDIENTE".equals(p.estado());
        }

        /** Estado de la parada en la hoja del chofer. */
        public String etiquetaPara(ParadaRuta p) {
            if (pendienteDeConfirmar(p)) {
                return "Pendiente de confirmación de entrega";
            }
            return reprogramada(p) ? "Reprogramada" : p.estadoEtiqueta();
        }

        /** El camión ya está en la última parada: el botón pasa a ser «Finalizar recorrido». */
        public boolean enLaUltima() {
            return paradaActual >= paradas.size();
        }

        /**
         * La parada que se destaca en la hoja del chofer: la próxima a la que tiene que llegar (la primera si todavía no
         * llegó a ninguna) o, ya en la última, esa. Null si no hay paradas.
         */
        public ParadaRuta paradaEnFoco() {
            if (paradas.isEmpty()) {
                return null;
            }
            if (!iniciada() || paradaActual <= 0) {
                return paradas.get(0);
            }
            return paradas.get(Math.min(paradaActual, paradas.size()) - (enLaUltima() ? 1 : 0));
        }

        /** El camión ya llegó a la parada: el chofer la marcó (o una posterior) o terminó el recorrido. */
        public boolean llego(ParadaRuta p) {
            return finalizada() || (iniciada() && p.orden() <= paradaActual);
        }

        /** Paradas a las que el camión ya llegó: todas si terminó el recorrido; si no, hasta aquella en la que está. */
        public long recorridas() {
            return paradas.stream().filter(this::recorrida).count();
        }

        /** El camión ya llegó a la parada (o la dejó atrás), o la entidad ya respondió. */
        public boolean recorrida(ParadaRuta p) {
            return llego(p) || p.cerrada();
        }

        /**
         * Dónde se dibuja el camión: en la última parada a la que llegó (con coordenadas); si todavía no llegó a
         * ninguna, donde lo ubica logística (el depósito). {latitud, longitud}, o null si no se conoce.
         */
        public double[] posicionCamion() {
            ParadaRuta ultima = null;
            for (ParadaRuta p : paradas) {
                if (recorrida(p) && p.latitud() != null && p.longitud() != null
                        && (ultima == null || p.orden() > ultima.orden())) {
                    ultima = p;
                }
            }
            if (ultima != null) {
                return new double[] {ultima.latitud(), ultima.longitud()};
            }
            return latitud == null || longitud == null ? null : new double[] {latitud, longitud};
        }

        /** El camión ya está en alguna parada (no en el depósito): la línea del mapa sale de la primera parada. */
        public boolean camionEnUnaParada() {
            return paradas.stream().anyMatch(p -> recorrida(p) && p.latitud() != null && p.longitud() != null);
        }

        public long cerradas() {
            return paradas.stream().filter(ParadaRuta::cerrada).count();
        }

        public long entregadas() {
            return paradas.stream().filter(p -> "ENTREGADA".equals(p.estado())).count();
        }

        public long noRecibidas() {
            return paradas.stream().filter(p -> "NO_RECIBIDA".equals(p.estado())).count();
        }

        /**
         * Sin iniciar (ninguna salió), En curso, Esperando confirmaciones (el chofer terminó pero quedan paradas sin
         * cerrar) o Terminada (todas cerradas).
         */
        public String estado() {
            if (!paradas.isEmpty() && cerradas() == paradas.size()) {
                return "Terminada";
            }
            if (finalizada()) {
                return "Esperando confirmaciones";
            }
            boolean salio = paradas.stream().anyMatch(p -> !"PENDIENTE".equals(p.estado()) && p.estado() != null);
            return salio ? "En curso" : "Sin iniciar";
        }

        public String estadoTono() {
            return switch (estado()) {
                case "Terminada" -> "success";
                case "En curso" -> "orange";
                case "Esperando confirmaciones" -> "warning";
                default -> "neutral";
            };
        }

        /**
         * Próxima parada del camión, la misma que ve el chofer: a la que va si ya salió; si todavía no salió, la primera
         * sin cerrar. Null si terminó el recorrido.
         */
        public ParadaRuta proxima() {
            if (finalizada()) {
                return null;
            }
            if (iniciada() && paradaActual > 0) {
                return paradaActual <= paradas.size() ? paradas.get(paradaActual - 1) : null;
            }
            return paradas.stream().filter(p -> !p.cerrada()).findFirst().orElse(null);
        }

        /** Tono de la etiqueta de la parada: las que esperan la confirmación de la entidad van en amarillo. */
        public String tonoPara(ParadaRuta p) {
            if (pendienteDeConfirmar(p)) {
                return "warning";
            }
            return reprogramada(p) ? "info" : p.tono();
        }
    }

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

    /** Etiqueta corta de la unidad para mostrar junto a una cantidad (kg, l, unidades...). */
    static String unidadEtiqueta(String unidad) {
        return switch (unidad == null ? "" : unidad) {
            case "KILOGRAMO" -> "kg";
            case "GRAMO" -> "g";
            case "LITRO" -> "l";
            case "MILILITRO" -> "ml";
            case "METRO" -> "m";
            case "CENTIMETRO" -> "cm";
            default -> "unidades";
        };
    }

    /** Cantidad sin decimales de más (10.0 → 10, 2.5 → 2,5). */
    static String cantidad(String valor) {
        try {
            java.math.BigDecimal numero = new java.math.BigDecimal(valor).stripTrailingZeros();
            return numero.toPlainString().replace('.', ',');
        } catch (NumberFormatException e) {
            return valor;
        }
    }

    /** Opciones de los selects del formulario de donante y de entidad (admin y registro público). */
    public static void opcionesFormulario(org.springframework.ui.Model model) {
        model.addAttribute("opcionesTipoDocumento", opcionesTipoDocumento());
        model.addAttribute("opcionesGenero", opcionesGenero());
        model.addAttribute("opcionesTipoJuridico", opcionesTipoJuridico());
        model.addAttribute("opcionesContacto", opcionesContacto());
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
