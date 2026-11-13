package com.donatrack.cliente.web.admin;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import com.donatrack.cliente.ui.Ui.Opcion;

/**
 * Datos de ejemplo del panel de administración. Son fijos (las fechas se calculan desde hoy para que
 * los vencimientos tengan sentido) y nada de lo que hace el usuario los modifica.
 * Cuando se conecten las APIs, cada método se reemplaza por la llamada al servicio correspondiente.
 */
public final class AdminDatos {

    static final Locale ES_AR = Locale.forLanguageTag("es-AR");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private AdminDatos() {
    }

    // ---------------------------------------------------------------- modelos

    public record Donacion(String codigo, String descripcion, String categoria, String subcategoria, String donante,
                    String idDonante, LocalDate ingreso, LocalDate vencimiento, EstadoDonacion estado,
                    String entidad, String camion, String justificacion) {

        public String vencimientoTexto() {
            return vencimiento == null ? "—" : vencimiento.format(FECHA);
        }

        public String ingresoTexto() {
            return ingreso.format(FECHA);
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

    public record Transicion(String estado, String tono, String fecha, String detalle) {
    }

    public record Representante(String nombre, String documento, String cargo, String correo) {
    }

    public record Donante(String id, String nombre, String tipo, boolean juridica, int puesto, int donaciones, int kilos,
                   String categoriaIncentivo, String documento, String direccion, String correo, String telefono,
                   String contactoPredeterminado, List<Representante> representantes) {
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
            return switch (tipoJuridico) {
                case "INSTITUCION" -> "Institución";
                case "GUBERNAMENTAL" -> "Gubernamental";
                case "EMPRESA" -> "Empresa";
                default -> "ONG";
            };
        }
    }

    public record Camion(String patente, double volumen, double altura, double peso, boolean disponible) {
    }

    public record PosicionRanking(int puesto, String donante, String tipo, int donaciones, int kilos) {
    }

    public record OpcionRanking(String entidad, String detalle) {
    }

    public record Propuesta(String entidad, String necesidad, String cantidad) {
    }

    public record Recomendacion(List<OpcionRanking> porNecesidad, List<OpcionRanking> porCercania,
                         List<String> enAmbos, Propuesta propuesta) {

        public static Recomendacion sinOpciones() {
            return new Recomendacion(List.of(), List.of(), List.of(), null);
        }

        public boolean tieneOpciones() {
            return !porNecesidad.isEmpty() || !porCercania.isEmpty();
        }
    }

    public record MesCantidad(String mes, int cantidad) {
    }

    public record FilaImportacion(int fila, String estado, String documento, String correo, String motivo) {

        public boolean rechazada() {
            return "Rechazado".equals(estado);
        }
    }

    // ---------------------------------------------------------------- donaciones

    static List<Donacion> donaciones() {
        LocalDate hoy = LocalDate.now();
        return List.of(
                new Donacion("DON-2048", "12 unidades · Kits de higiene", "Higiene", "Kits de higiene", "Escuela Técnica N°4",
                        "escuela-tecnica-4", hoy.minusDays(1), hoy.plusDays(200), EstadoDonacion.EN_DEPOSITO, null, null, null),
                new Donacion("DON-2047", "15 unidades · Frazadas", "Ropa", "Abrigo", "Lucas Fernández",
                        "lucas-fernandez", hoy.minusDays(2), null, EstadoDonacion.EN_DEPOSITO, null, null, null),
                new Donacion("DON-2046", "40 unidades · Leche larga vida", "Alimentos", "Lácteos", "Fundación Manos Abiertas",
                        "manos-abiertas", hoy.minusDays(20), hoy.minusDays(3), EstadoDonacion.EN_DEPOSITO, null, null, null),
                new Donacion("DON-2045", "60 unidades · Aceite vegetal", "Alimentos", "Aceite", "Almacén Don Raúl",
                        "don-raul", hoy.minusDays(4), hoy.plusDays(120), EstadoDonacion.EN_DEPOSITO, null, null, null),
                new Donacion("DON-2044", "20 unidades · Bancos escolares", "Mobiliario", "Bancos", "Arcos Plateados S.A.",
                        "arcos-plateados", hoy.minusDays(9), null, EstadoDonacion.LISTO_PARA_ENTREGAR, "Escuela Rural N°10", "EF 456 GH", null),
                new Donacion("DON-2042", "50 unidades · Conservas", "Alimentos", "Conservas", "Ana Pérez",
                        "ana-perez", hoy.minusDays(10), hoy.plusDays(50), EstadoDonacion.ASIGNADO, "Merendero Los Pibes", null, null),
                new Donacion("DON-2041", "100 paquetes · Fideos secos", "Alimentos", "Fideos", "Ana Pérez",
                        "ana-perez", hoy.minusDays(12), hoy.plusDays(60), EstadoDonacion.EN_TRASLADO, "Comedor Escolar Sonrisas", "AB 123 CD", null),
                new Donacion("DON-2037", "6 unidades · Sillas", "Mobiliario", "Sillas", "Ana Pérez",
                        "ana-perez", hoy.minusDays(25), null, EstadoDonacion.ENTREGADO, "Escuela Rural N°10", "EF 456 GH", null),
                new Donacion("DON-2031", "24 unidades · Camperas de abrigo", "Ropa", "Abrigo", "Ana Pérez",
                        "ana-perez", hoy.minusDays(23), null, EstadoDonacion.ENTREGA_FALLIDA, "Hogar de Niños Gandulfo", "EF 456 GH",
                        "Tocamos timbre pero nadie respondió. Se reprograma la entrega."),
                new Donacion("DON-2029", "50 kg · Arroz", "Alimentos", "Arroz", "Almacén Don Raúl",
                        "don-raul", hoy.minusDays(30), hoy.plusDays(40), EstadoDonacion.ENTREGADO, "Comedor Norte", "AB 123 CD", null),
                new Donacion("DON-2025", "30 kg · Conservas", "Alimentos", "Conservas", "Ana Pérez",
                        "ana-perez", hoy.minusDays(45), hoy.minusDays(12), EstadoDonacion.ENTREGA_FALLIDA, "Comedor Norte", "IJ 789 KL",
                        "La entidad estaba cerrada al momento de la entrega."));
    }

    static Optional<Donacion> donacion(String codigo) {
        return donaciones().stream().filter(d -> d.codigo().equalsIgnoreCase(codigo)).findFirst();
    }

    static List<Donacion> pendientesDeAsignar() {
        return donaciones().stream().filter(Donacion::pendienteDeAsignar).toList();
    }

    static List<Donacion> entregasFallidas() {
        return donaciones().stream().filter(d -> d.estado() == EstadoDonacion.ENTREGA_FALLIDA).toList();
    }

    static List<Donacion> deDonante(String idDonante) {
        return donaciones().stream().filter(d -> d.idDonante().equals(idDonante)).toList();
    }

    /** Historial de estados de una donación (en la API: GET /donaciones-independientes/{id}/historial). */
    static List<Transicion> historial(Donacion d) {
        List<Transicion> pasos = new ArrayList<>();
        LocalDate fecha = d.ingreso();
        pasos.add(paso(EstadoDonacion.EN_DEPOSITO, fecha, "Donación registrada y recibida en el depósito."));
        if (d.estado() == EstadoDonacion.EN_DEPOSITO) {
            return pasos;
        }
        if (d.estado() == EstadoDonacion.VENCIDO) {
            pasos.add(paso(EstadoDonacion.VENCIDO, d.vencimiento(), "La fecha de vencimiento pasó mientras estaba en el depósito."));
            return pasos;
        }
        fecha = fecha.plusDays(2);
        pasos.add(paso(EstadoDonacion.ASIGNADO, fecha, "Asignada a " + d.entidad() + "."));
        if (d.estado() == EstadoDonacion.ASIGNADO) {
            return pasos;
        }
        fecha = fecha.plusDays(2);
        pasos.add(paso(EstadoDonacion.LISTO_PARA_ENTREGAR, fecha, "Mercadería preparada y camión " + d.camion() + " asignado."));
        if (d.estado() == EstadoDonacion.LISTO_PARA_ENTREGAR) {
            return pasos;
        }
        fecha = fecha.plusDays(1);
        pasos.add(paso(EstadoDonacion.EN_TRASLADO, fecha, "Camión " + d.camion() + " en camino a la entidad."));
        if (d.estado() == EstadoDonacion.EN_TRASLADO) {
            return pasos;
        }
        fecha = fecha.plusDays(1);
        if (d.estado() == EstadoDonacion.ENTREGADO) {
            pasos.add(paso(EstadoDonacion.ENTREGADO, fecha, d.entidad() + " confirmó la recepción."));
        } else {
            pasos.add(paso(EstadoDonacion.ENTREGA_FALLIDA, fecha, "Motivo informado: «" + d.justificacion() + "»"));
        }
        return pasos;
    }

    private static Transicion paso(EstadoDonacion estado, LocalDate fecha, String detalle) {
        return new Transicion(estado.getEtiqueta(), estado.getTono(), fecha.format(FECHA), detalle);
    }

    // ---------------------------------------------------------------- catálogo

    /** Subcategorías con su categoría. La API las devuelve en GET /categorias y /categorias/{nombre}/subcategorias. */
    static final Map<String, List<String>> CATEGORIAS = Map.of(
            "Alimentos", List.of("Arroz", "Fideos", "Conservas", "Aceite", "Lácteos"),
            "Ropa", List.of("Abrigo", "Calzado"),
            "Mobiliario", List.of("Sillas", "Bancos", "Mesas"),
            "Higiene", List.of("Kits de higiene", "Pañales"));

    static List<Opcion> opcionesCategoria() {
        return CATEGORIAS.keySet().stream().sorted().map(c -> new Opcion(c, c)).toList();
    }

    /** Opciones "Categoría › Subcategoría" con valor "Categoría|Subcategoría". */
    static List<Opcion> opcionesSubcategoria() {
        return CATEGORIAS.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .flatMap(e -> e.getValue().stream().map(s -> new Opcion(e.getKey() + "|" + s, e.getKey() + " › " + s)))
                .toList();
    }

    static List<Opcion> opcionesEstado() {
        return java.util.Arrays.stream(EstadoDonacion.values()).map(e -> new Opcion(e.name(), e.getEtiqueta())).toList();
    }

    static List<Opcion> opcionesUnidad() {
        return List.of(new Opcion("UNIDAD", "Unidades"), new Opcion("KILOGRAMO", "Kilogramos"), new Opcion("GRAMO", "Gramos"),
                new Opcion("LITRO", "Litros"), new Opcion("MILILITRO", "Mililitros"), new Opcion("METRO", "Metros"),
                new Opcion("CENTIMETRO", "Centímetros"));
    }

    // ---------------------------------------------------------------- donantes

    static List<Donante> donantes() {
        return List.of(
                new Donante("arcos-plateados", "Arcos Plateados S.A.", "Empresa", true, 1, 18, 1240, "Transformador",
                        "CUIT 30-71234567-8", "Av. Corrientes 1200, CABA", "contacto@arcos-plateados.com.ar", "+54 11 4300-1000", "Mail",
                        List.of(new Representante("Laura Benítez", "DNI 28.456.123", "Responsable de donaciones", "donaciones@arcos-plateados.com.ar"),
                                new Representante("Martín Sosa", "DNI 31.222.987", "Logística", "logistica@arcos-plateados.com.ar"))),
                new Donante("ana-perez", "Ana Pérez", "Persona humana", false, 2, 14, 310, "Sostenedor",
                        "DNI 32.145.678", "Av. Rivadavia 4520, CABA", "ana.perez@mail.com", "+54 11 5555-1234", "WhatsApp", List.of()),
                new Donante("manos-abiertas", "Fundación Manos Abiertas", "ONG", true, 3, 11, 640, "Sostenedor",
                        "CUIT 30-70999888-1", "Mitre 850, Avellaneda", "info@manosabiertas.org", "+54 11 4201-2200", "Mail",
                        List.of(new Representante("Graciela Ortiz", "DNI 20.345.678", "Presidenta", "gortiz@manosabiertas.org"))),
                new Donante("don-raul", "Almacén Don Raúl", "Empresa", true, 4, 9, 450, "Colaborador",
                        "CUIT 20-25444333-6", "San Martín 233, Lanús", "almacendonraul@mail.com", "+54 11 4241-7788", "SMS",
                        List.of(new Representante("Raúl Medina", "DNI 25.444.333", "Titular", "almacendonraul@mail.com"))),
                new Donante("lucas-fernandez", "Lucas Fernández", "Persona humana", false, 5, 7, 95, "Colaborador",
                        "DNI 40.123.456", "Calle 12 nro. 845, La Plata", "lucas.fernandez@mail.com", "+54 221 455-6677", "Mail", List.of()),
                new Donante("escuela-tecnica-4", "Escuela Técnica N°4", "Institución", true, 6, 6, 210, "Colaborador",
                        "CUIT 30-68555444-2", "Belgrano 1500, Quilmes", "et4@escuelas.edu.ar", "+54 11 4253-0404", "Mail",
                        List.of(new Representante("Patricia Luna", "DNI 22.111.333", "Directora", "direccion@et4.edu.ar"))));
    }

    static Optional<Donante> donante(String id) {
        return donantes().stream().filter(d -> d.id().equals(id)).findFirst();
    }

    static List<Opcion> opcionesDonante() {
        return donantes().stream().map(d -> new Opcion(d.id(), d.nombre() + " (" + d.tipo() + ")")).toList();
    }

    static List<Opcion> opcionesTipoDocumento() {
        return List.of(new Opcion("DNI", "DNI"), new Opcion("CUIT", "CUIT"), new Opcion("PASAPORTE", "Pasaporte"));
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

    // ---------------------------------------------------------------- camiones

    static List<Camion> camiones() {
        return List.of(
                new Camion("AB 123 CD", 18, 2.4, 3500, false),
                new Camion("EF 456 GH", 14, 2.2, 2200, true),
                new Camion("IJ 789 KL", 11, 2.1, 1500, true));
    }

    static Optional<Camion> camion(String patente) {
        return camiones().stream().filter(c -> c.patente().equalsIgnoreCase(patente)).findFirst();
    }

    // ---------------------------------------------------------------- asignación

    static List<Opcion> opcionesEntidad() {
        return entidades().stream().map(e -> new Opcion(e.id(), e.razonSocial())).toList();
    }

    // ---------------------------------------------------------------- entidades beneficiarias

    static List<Entidad> entidades() {
        return List.of(
                new Entidad("comedor-sonrisas", "Comedor Escolar Sonrisas", "30-70987654-3", "ONG", "Comedor infantil",
                        "Av. Sarmiento 1450", "Belén de Escobar", "Buenos Aires", "+54 348 442-1100",
                        "contacto@comedorsonrisas.org.ar", null, 42,
                        List.of(new Representante("Marta Giménez", "DNI 23.456.789", "Coordinadora", "marta@comedorsonrisas.org.ar")),
                        List.of(new NecesidadEntidad("Leche en polvo", "Desayunos del comedor", "Recurrente", 120, 200, "kg"),
                                new NecesidadEntidad("Fideos secos", "Almuerzos de la semana", "Recurrente", 80, 100, "paquetes"))),
                new Entidad("escuela-rural-10", "Escuela Rural N°10", "30-71234567-1", "INSTITUCION", "Escuela rural",
                        "Ruta 6 km 82", "Zárate", "Buenos Aires", "+54 3487 42-1188",
                        "direccion@escuelarural10.edu.ar", "cooperadora@escuelarural10.edu.ar", 17,
                        List.of(new Representante("Laura Domínguez", "DNI 28.450.112", "Directora", "laura.dominguez@escuelarural10.edu.ar")),
                        List.of(new NecesidadEntidad("Bancos escolares", "Reposición tras inundación en un aula", "Extraordinaria", 20, 30, "unidades"),
                                new NecesidadEntidad("Sillas", "Reposición tras inundación en un aula", "Extraordinaria", 8, 30, "unidades"),
                                new NecesidadEntidad("Aceite vegetal", "Cocina del comedor escolar", "Recurrente", 12, 40, "unidades"))),
                new Entidad("hogar-gandulfo", "Hogar de Niños Gandulfo", "30-68123456-9", "ONG", "Hogar",
                        "Gandulfo 2350", "Lomas de Zamora", "Buenos Aires", "+54 11 4244-5566",
                        "hogar@gandulfo.org.ar", null, 9,
                        List.of(new Representante("Ramón Ibáñez", "DNI 20.111.222", "Presidente", "ramon@gandulfo.org.ar")),
                        List.of(new NecesidadEntidad("Abrigo para el invierno", "Camperas y frazadas", "Extraordinaria", 10, 40, "unidades"))),
                new Entidad("merendero-los-pibes", "Merendero Los Pibes", "30-71555444-2", "ONG", "Merendero",
                        "Perú 788", "San Telmo, CABA", "Ciudad Autónoma de Buenos Aires", "+54 11 4300-7788",
                        "merenderolospibes@gmail.com", null, 31,
                        List.of(new Representante("Gabriela Ruiz", "DNI 30.987.654", "Referente", "gabi.ruiz@gmail.com")),
                        List.of(new NecesidadEntidad("Preparación de viandas", "Aceite y conservas", "Recurrente", 5, 50, "unidades"))),
                new Entidad("comedor-norte", "Comedor Norte", "30-70111222-5", "ONG", "Comedor comunitario",
                        "Mitre 320", "Quilmes", "Buenos Aires", "+54 11 4253-9090",
                        "comedornorte@gmail.com", null, 5,
                        List.of(new Representante("Jorge Paz", "DNI 25.333.444", "Coordinador", "jorge.paz@gmail.com")),
                        List.of()));
    }

    static Optional<Entidad> entidad(String id) {
        return entidades().stream().filter(e -> e.id().equals(id)).findFirst();
    }

    /** Resultado de los dos algoritmos (en la API: GET /asignaciones/posibles/{idDonacion}). */
    static Recomendacion recomendacion(String codigo) {
        return switch (codigo) {
            case "DON-2045" -> new Recomendacion(
                    List.of(new OpcionRanking("Merendero Los Pibes", "faltan 45 unidades"),
                            new OpcionRanking("Escuela Rural N°10", "faltan 28 unidades")),
                    List.of(new OpcionRanking("Merendero Los Pibes", "7 km"),
                            new OpcionRanking("Escuela Rural N°10", "82 km")),
                    List.of("Merendero Los Pibes", "Escuela Rural N°10"),
                    new Propuesta("Merendero Los Pibes", "Preparación de viandas (recurrente) · 5/50 unidades",
                            "45 unidades (las 15 restantes quedan en depósito)"));
            case "DON-2047" -> new Recomendacion(
                    List.of(new OpcionRanking("Hogar de Niños Gandulfo", "faltan 30 unidades"),
                            new OpcionRanking("Merendero Los Pibes", "faltan 10 unidades")),
                    List.of(new OpcionRanking("Comedor Norte", "4 km"),
                            new OpcionRanking("Hogar de Niños Gandulfo", "9 km")),
                    List.of("Hogar de Niños Gandulfo"),
                    new Propuesta("Hogar de Niños Gandulfo", "Abrigo para el invierno (extraordinaria) · 10/40 unidades",
                            "15 unidades"));
            default -> Recomendacion.sinOpciones();
        };
    }

    // ---------------------------------------------------------------- ranking

    static List<PosicionRanking> ranking(YearMonth periodo) {
        YearMonth actual = YearMonth.now();
        if (periodo.equals(actual)) {
            return List.of(
                    new PosicionRanking(1, "Arcos Plateados S.A.", "Empresa", 18, 1240),
                    new PosicionRanking(2, "Ana Pérez", "Persona humana", 14, 310),
                    new PosicionRanking(3, "Fundación Manos Abiertas", "ONG", 11, 640),
                    new PosicionRanking(4, "Almacén Don Raúl", "Empresa", 9, 450),
                    new PosicionRanking(5, "Lucas Fernández", "Persona humana", 7, 95),
                    new PosicionRanking(6, "Escuela Técnica N°4", "Institución", 6, 210));
        }
        if (periodo.equals(actual.minusMonths(1)) || periodo.equals(actual.minusMonths(2))) {
            return List.of(
                    new PosicionRanking(1, "Arcos Plateados S.A.", "Empresa", 15, 1234),
                    new PosicionRanking(2, "Fundación Manos Abiertas", "ONG", 10, 602),
                    new PosicionRanking(3, "Almacén Don Raúl", "Empresa", 8, 295),
                    new PosicionRanking(4, "Ana Pérez", "Persona humana", 8, 207),
                    new PosicionRanking(5, "Escuela Técnica N°4", "Institución", 3, 117),
                    new PosicionRanking(6, "Lucas Fernández", "Persona humana", 3, 84));
        }
        return List.of();
    }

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

    // ---------------------------------------------------------------- panel

    /** Donaciones registradas por mes en los últimos seis meses (del más antiguo al actual). */
    static List<MesCantidad> donacionesPorMes() {
        return porMes(38, 45, 41, 56, 63, 58);
    }

    static List<MesCantidad> entregadasPorMes() {
        return porMes(31, 39, 37, 48, 55, 44);
    }

    private static List<MesCantidad> porMes(int... cantidades) {
        YearMonth actual = YearMonth.now();
        List<MesCantidad> lista = new ArrayList<>();
        for (int i = 0; i < cantidades.length; i++) {
            YearMonth mes = actual.minusMonths(cantidades.length - 1L - i);
            lista.add(new MesCantidad(nombrePeriodo(mes), cantidades[i]));
        }
        return lista;
    }

    // ---------------------------------------------------------------- importación

    /** Resultado de muestra de la importación (en la API: POST /donantes/importar). */
    static List<FilaImportacion> resultadoImportacion() {
        return List.of(
                new FilaImportacion(12, "Actualizado", "27123456", "sofia.ramirez@mail.com",
                        "El documento ya estaba registrado: se actualizaron el correo y el teléfono."),
                new FilaImportacion(14, "Rechazado", "30-71234567-8", "contacto@empresa",
                        "Formato de correo electrónico inválido."),
                new FilaImportacion(238, "Rechazado", "27123456", "sofia@mail.com",
                        "Registro duplicado: el documento ya figura en la fila 12 del mismo archivo."),
                new FilaImportacion(611, "Rechazado", "29444555", "lucas.f@mail.com",
                        "Valor de TipoPersona no reconocido: «HUMANO». Se admite HUMANA o JURIDICA."),
                new FilaImportacion(1021, "Rechazado", "—", "mario@mail.com",
                        "Campo obligatorio faltante: Documento."),
                new FilaImportacion(7550, "Rechazado", "30-98765432-1", "ventas@arcos.com",
                        "Documento inválido: CUIT con dígito verificador incorrecto."));
    }

}
