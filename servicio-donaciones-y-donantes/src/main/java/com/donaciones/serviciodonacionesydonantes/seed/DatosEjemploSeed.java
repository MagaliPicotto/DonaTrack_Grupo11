package com.donaciones.serviciodonacionesydonantes.seed;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.HttpClientErrorException;

import com.fasterxml.jackson.databind.JsonNode;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Seed: carga datos de ejemplo para probar el front y para que los endpoints de Swagger se puedan ejecutar con sus
 * ejemplos (ver {@code EjemplosSwaggerCustomizer}). Los da de alta por la propia API, así pasan por las mismas
 * validaciones que cualquier pedido. Carga solo lo que falta, así que se puede correr en cada arranque.
 *
 * Todas las fechas son relativas al día en que arranca el servicio: las donaciones del historial quedan repartidas en
 * los últimos meses y los vencimientos siempre caen en el futuro.
 *
 * Ana Pérez y el Comedor Los Amigos usan los emails de los usuarios de prueba del realm de Keycloak
 * (donante@donatrack.com y entidad@donatrack.com): {@link UsuariosDePruebaSeed} los vincula.
 *
 * Los datos no chocan con los del test de integración de estados, que usa nombres y documentos propios.
 */
@Component
public class DatosEjemploSeed {

    private static final Logger log = LoggerFactory.getLogger(DatosEjemploSeed.class);

    public static final String DNI_ANA = "40111222";
    public static final String CUIT_ALIMENTOS_DEL_SUR = "30712345678";
    public static final String CUIT_COMEDOR = "30555555555";
    public static final String CUIT_HOGAR_BAJA = "30777777777";

    public static final String EMAIL_DONANTE_PRUEBA = "donante@donatrack.com";
    public static final String EMAIL_ENTIDAD_PRUEBA = "entidad@donatrack.com";

    private final ApiLocal api;
    private final UsuariosDePruebaSeed usuariosDePrueba;
    private final TransactionTemplate transaccion;
    private final String schema;
    private final boolean habilitado;

    @PersistenceContext
    private EntityManager em;

    public DatosEjemploSeed(ApiLocal api, UsuariosDePruebaSeed usuariosDePrueba, TransactionTemplate transaccion,
            @Value("${db.schema.donaciones:donaciones}") String schema,
            @Value("${app.seed.datos-ejemplo:true}") boolean habilitado) {
        this.api = api;
        this.usuariosDePrueba = usuariosDePrueba;
        this.transaccion = transaccion;
        this.schema = schema;
        this.habilitado = habilitado;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void cargar() {
        if (!habilitado) {
            return;
        }
        try {
            cargarLoQueFalta();
            // Para que GET /asignaciones/posibles/{id} ya tenga opciones para las donaciones de ejemplo.
            api.post("/asignaciones/generar-posibles", "");
            log.info("Datos de ejemplo listos");
        } catch (RuntimeException e) {
            log.warn("No se pudieron cargar los datos de ejemplo: {}", e.getMessage());
        }
        // Aunque falle algo de lo anterior: si Ana y el comedor existen, que se pueda entrar con sus usuarios.
        usuariosDePrueba.vincularEnSegundoPlano();
    }

    /** Cada dato se carga solo si falta, así el seed se puede correr sobre una base con datos. */
    private void cargarLoQueFalta() {
        LocalDate hoy = LocalDate.now();

        cargarCategorias();
        DONANTES.forEach(d -> {
            if (api.idDonante(d.documento()).isEmpty()) {
                api.post("/donantes", d.json());
            }
        });
        ENTIDADES.forEach(e -> {
            if (api.idEntidad(e.documento()).isEmpty()) {
                try {
                    api.post("/entidades", e.json());
                } catch (HttpClientErrorException.Conflict dadaDeBaja) {
                    // Ya se la dio de baja (p. ej. Hogar Esperanza desde Swagger): su persona queda y no se puede volver
                    // a crear.
                }
            }
        });
        necesidades(hoy).forEach(n -> api.idEntidad(n.cuit()).ifPresent(idEntidad -> {
            if (api.idNecesidad(idEntidad, n.tipo(), n.subcategoria()).isEmpty()) {
                api.post("/necesidades/" + n.tipo().toLowerCase() + "/{id}", n.json(), idEntidad);
            }
        }));

        cargarDonacionesDeSwagger(hoy);
        historial(hoy).forEach(d -> api.idDonante(d.documentoDonante()).ifPresent(idDonante -> {
            if (!api.tieneDonacion(idDonante, d.subcategoriaClave())) {
                JsonNode registrada = api.postDonacion(d.json(), idDonante);
                retrotraer(UUID.fromString(registrada.path("id").asText()), hoy.minusDays(d.diasAtras()));
            }
        }));
    }

    private void cargarCategorias() {
        crearCategoria("Alimentos", "VENCIMIENTO",
            "Leche", "LITRO", "Arroz", "KILOGRAMO", "Fideos", "KILOGRAMO", "Aceite", "LITRO",
            "Harina", "KILOGRAMO", "Yerba", "KILOGRAMO", "Conservas", "UNIDAD");
        crearCategoria("Indumentaria", "ESTADO", "Ropa", "UNIDAD", "Calzado", "UNIDAD", "Frazadas", "UNIDAD");
        crearCategoria("Higiene", "NINGUNO", "Jabón", "UNIDAD", "Pañales", "UNIDAD", "Pasta dental", "UNIDAD");
        crearCategoria("Útiles escolares", "NINGUNO", "Cuadernos", "UNIDAD", "Lápices", "UNIDAD");
        crearCategoria("Útiles escolares", "ESTADO", "Mochilas", "UNIDAD");
    }

    /** Pares nombre / unidad de medida de las subcategorías; todas piden el mismo dato al donar (vencimiento, estado o ninguno). */
    private void crearCategoria(String categoria, String datoRequerido, String... subcategorias) {
        crearSiNoExiste("/categorias", "{\"nombre\":\"%s\"}".formatted(categoria));
        for (int i = 0; i < subcategorias.length; i += 2) {
            crearSiNoExiste("/categorias/{categoria}/subcategorias",
                "{\"nombre\":\"%s\",\"unidadMedida\":\"%s\",\"datoRequerido\":\"%s\"}".formatted(subcategorias[i], subcategorias[i + 1], datoRequerido),
                categoria);
        }
    }

    /** Las que usan los ejemplos de Swagger: Swagger las asigna y vence, así que si ya no están en depósito se cargan otras. */
    private void cargarDonacionesDeSwagger(LocalDate hoy) {
        UUID ana = api.idDonante(DNI_ANA).orElseThrow();
        UUID alimentosDelSur = api.idDonante(CUIT_ALIMENTOS_DEL_SUR).orElseThrow();

        if (api.idDonacion(ana, "Arroz", "EN_DEPOSITO").isEmpty()) {
            api.postDonacion(donacion("Arroz para el comedor", null,
                perecedero("Arroz", "KILOGRAMO", "Arroz largo fino", 5, hoy.plusMonths(6))), ana);
        }
        if (api.idDonacion(alimentosDelSur, "Leche", "EN_DEPOSITO").isEmpty()) {
            // La empresa dona leche y ropa, y la entrega Ana como representante.
            api.postDonacion(donacion("Donación de alimentos y ropa", DNI_ANA,
                perecedero("Leche", "LITRO", "Leche entera en tetra pack", 20, hoy.plusMonths(3)),
                usable("Ropa", "UNIDAD", "Abrigos de invierno", 10, false)), alimentosDelSur);
        }
    }

    /**
     * La API registra las donaciones con la fecha de hoy. Para que el historial tenga meses distintos (línea de tiempo,
     * rachas, filtros por fecha) se corre la fecha de la donación y de su ingreso al depósito.
     */
    private void retrotraer(UUID idDonacion, LocalDate fecha) {
        if (!fecha.isBefore(LocalDate.now())) {
            return;
        }
        transaccion.executeWithoutResult(estado -> {
            em.createNativeQuery("update " + schema + ".donacion set fecha = :fecha where id_donacion = :id")
                .setParameter("fecha", fecha).setParameter("id", idDonacion).executeUpdate();
            em.createNativeQuery("update " + schema + ".donacion_independiente set fecha_ultima_modificacion = :fecha"
                    + " where id_donacion = :id")
                .setParameter("fecha", fecha).setParameter("id", idDonacion).executeUpdate();
            em.createNativeQuery("update " + schema + ".historial_estado_donacion set fecha_cambio = :fecha"
                    + " where id_donacion_independiente in (select id_donacion_independiente from " + schema
                    + ".donacion_independiente where id_donacion = :id)")
                .setParameter("fecha", fecha.atTime(LocalTime.of(10, 30))).setParameter("id", idDonacion)
                .executeUpdate();
        });
    }

    /** Categorías y subcategorías: la API responde 409 si ya existen. */
    private void crearSiNoExiste(String uri, String cuerpo, Object... variables) {
        try {
            api.post(uri, cuerpo, variables);
        } catch (HttpClientErrorException.Conflict yaExiste) {
            // ya estaba cargada
        }
    }

    // — Datos —

    private record Alta(String documento, String json) { }

    private record NecesidadEjemplo(String cuit, String tipo, String subcategoria, String json) { }

    /** {@code subcategoriaClave}: la del primer bien; si el donante ya donó esa subcategoría, no se vuelve a cargar. */
    private record DonacionHistorial(String documentoDonante, int diasAtras, String subcategoriaClave, String json) { }

    private static final List<Alta> DONANTES = List.of(
        humana("Ana", "Pérez", "1995-04-12", "FEMENINO", DNI_ANA, EMAIL_DONANTE_PRUEBA, "+5491145551234",
            "Av. Corrientes", 1234, "3A", "CABA", "Buenos Aires", "C1043"),
        humana("Martín", "Rodríguez", "1988-11-02", "MASCULINO", "38222333", "martin.rodriguez@example.com",
            "+5493514442211", "Bv. San Juan", 560, null, "Córdoba", "Córdoba", "X5000"),
        humana("Lucía", "Fernández", "1999-07-21", "FEMENINO", "41333444", "lucia.fernandez@example.com",
            "+5492614556677", "Av. San Martín", 1820, "2B", "Mendoza", "Mendoza", "M5500"),
        humana("Joaquín", "Sosa", "1991-03-15", "MASCULINO", "35444555", "joaquin.sosa@example.com",
            "+5493814123456", "24 de Septiembre", 950, null, "San Miguel de Tucumán", "Tucumán", "T4000"),
        humana("Valentina", "Giménez", "2000-01-30", "FEMENINO", "42555666", "valentina.gimenez@example.com",
            "+5493874998877", "Caseros", 410, null, "Salta", "Salta", "A4400"),
        humana("Diego", "Romero", "1985-09-09", "MASCULINO", "33666777", "diego.romero@example.com",
            "+5492994332211", "Av. Argentina", 1200, "5C", "Neuquén", "Neuquén", "Q8300"),
        humana("Camila", "Torres", "2001-05-18", "FEMENINO", "43777888", "camila.torres@example.com",
            "+5493764221100", "Bolívar", 1650, null, "Posadas", "Misiones", "N3300"),
        humana("Federico", "Acosta", "1990-12-01", "MASCULINO", "36888999", "federico.acosta@example.com",
            "+5493434667788", "Urquiza", 780, null, "Paraná", "Entre Ríos", "E3100"),
        humana("Sofía", "Benítez", "2002-08-25", "FEMENINO", "44999000", "sofia.benitez@example.com",
            "+5492234889900", "Av. Colón", 2950, "1A", "Mar del Plata", "Buenos Aires", "B7600"),
        humana("Ale", "Ruiz", "1983-02-11", "OTRO", "31234567", "ale.ruiz@example.com",
            "+5492901445566", "San Martín", 320, null, "Ushuaia", "Tierra del Fuego", "V9410"),
        humana("Micaela", "Herrera", "1996-06-06", "FEMENINO", "39876543", "micaela.herrera@example.com",
            "+5493624112233", "Av. Sarmiento", 1400, null, "Resistencia", "Chaco", "H3500"),
        humana("Tomás", "Medina", "1993-10-14", "MASCULINO", "37654321", "tomas.medina@example.com",
            "+5492944778899", "Mitre", 600, "4D", "San Carlos de Bariloche", "Río Negro", "R8400"),

        juridica("Alimentos del Sur S.A.", "Luis", "Gómez", "1980-09-03", "MASCULINO", "EMPRESA", "Alimentación",
            CUIT_ALIMENTOS_DEL_SUR, "contacto@alimentossur.example.com", "Av. San Martín", 450, "Rosario", "Santa Fe",
            "S2000"),
        juridica("Textil Norte S.R.L.", "Paula", "Quiroga", "1977-04-22", "FEMENINO", "EMPRESA", "Textil",
            "30711222333", "ventas@textilnorte.example.com", "Av. Mate de Luna", 2300, "San Miguel de Tucumán",
            "Tucumán", "T4000"),
        juridica("Supermercados Patagonia S.A.", "Hernán", "Castro", "1975-12-19", "MASCULINO", "EMPRESA",
            "Supermercados", "30722333444", "rse@superpatagonia.example.com", "Av. Olascoaga", 800, "Neuquén",
            "Neuquén", "Q8300"),
        juridica("Fundación Manos Unidas", "Graciela", "Molina", "1968-03-08", "FEMENINO", "ONG", "Filantropía",
            "30733444555", "info@manosunidas.example.org", "Av. Colón", 1100, "Córdoba", "Córdoba", "X5000"),
        juridica("Municipalidad de Rafaela", "Jorge", "Peralta", "1972-07-07", "MASCULINO", "GUBERNAMENTAL",
            "Desarrollo social", "30744555666", "desarrollosocial@rafaela.example.gob.ar", "Moreno", 8, "Rafaela",
            "Santa Fe", "S2300"),
        juridica("Librería El Estudiante", "Carla", "Navarro", "1986-01-27", "FEMENINO", "EMPRESA", "Librería",
            "30755666777", "hola@elestudiante.example.com", "Calle 50", 742, "La Plata", "Buenos Aires", "B1900")
    );

    private static final List<Alta> ENTIDADES = List.of(
        entidad("Comedor Los Amigos", "ONG", "Asistencia alimentaria", CUIT_COMEDOR, EMAIL_ENTIDAD_PRUEBA,
            "Av. Rivadavia", 2100, "CABA", "Buenos Aires", "C1406"),
        entidad("Hogar Esperanza", "ONG", "Hogar de día", CUIT_HOGAR_BAJA, "contacto@hogaresperanza.example.org",
            "Calle 7", 800, "La Plata", "Buenos Aires", "B1900"),
        entidad("Merendero Rayito de Sol", "ONG", "Asistencia alimentaria", "30566666661",
            "rayitodesol@example.org", "Av. Fuerza Aérea", 3100, "Córdoba", "Córdoba", "X5010"),
        entidad("Escuela Rural N° 45", "INSTITUCION", "Educación", "30566666662", "escuela45@example.edu.ar",
            "Ruta Nacional 40", 1500, "Cafayate", "Salta", "A4427"),
        entidad("Fundación Abrigo Patagónico", "ONG", "Abrigo y vestimenta", "30566666663",
            "abrigopatagonico@example.org", "Belgrano", 455, "Neuquén", "Neuquén", "Q8300"),
        entidad("Hogar de Ancianos San José", "ONG", "Cuidado de adultos mayores", "30566666664",
            "hogarsanjose@example.org", "Paso de los Andes", 2600, "Godoy Cruz", "Mendoza", "M5501"),
        entidad("Comedor Barrio Norte", "ONG", "Asistencia alimentaria", "30566666665",
            "comedorbarrionorte@example.org", "Av. Avellaneda", 1300, "San Miguel de Tucumán", "Tucumán", "T4000"),
        entidad("Centro Comunitario El Puente", "ONG", "Desarrollo comunitario", "30566666666",
            "elpuente@example.org", "Bv. Oroño", 1900, "Rosario", "Santa Fe", "S2000"),
        entidad("Jardín Maternal Pequeños Pasos", "INSTITUCION", "Primera infancia", "30566666667",
            "pequenospasos@example.edu.ar", "Av. Uruguay", 2250, "Posadas", "Misiones", "N3300"),
        entidad("Hospital Regional Ushuaia", "GUBERNAMENTAL", "Salud", "30566666668",
            "hospitalregional@example.gob.ar", "12 de Octubre", 65, "Ushuaia", "Tierra del Fuego", "V9410")
    );

    /** Las recurrentes arrancan hoy o en los próximos días: la API no acepta inicios pasados. */
    private static List<NecesidadEjemplo> necesidades(LocalDate hoy) {
        return List.of(
            recurrente(CUIT_COMEDOR, "Leche", "Leche para el desayuno del comedor", 50, "MENSUAL", hoy),
            extraordinaria(CUIT_COMEDOR, "Ropa", "Abrigos por ola de frío", 30, "Emergencia climática"),
            recurrente(CUIT_COMEDOR, "Arroz", "Arroz para el almuerzo diario", 40, "QUINCENAL", hoy),
            recurrente(CUIT_COMEDOR, "Fideos", "Fideos para las viandas", 35, "MENSUAL", hoy.plusDays(3)),
            recurrente("30566666661", "Leche", "Leche para la merienda", 60, "SEMANAL", hoy),
            recurrente("30566666661", "Harina", "Harina para pan casero", 25, "MENSUAL", hoy.plusDays(1)),
            recurrente("30566666662", "Cuadernos", "Cuadernos para el ciclo lectivo", 120, "ANUAL", hoy),
            extraordinaria("30566666662", "Mochilas", "Mochilas para alumnos nuevos", 40, "Inicio de clases"),
            recurrente("30566666662", "Lápices", "Lápices para los grados", 200, "SEMESTRAL", hoy),
            extraordinaria("30566666663", "Frazadas", "Frazadas para familias", 80, "Nevadas en la región"),
            extraordinaria("30566666663", "Calzado", "Botas de invierno", 50, "Temporada invernal"),
            recurrente("30566666664", "Pañales", "Pañales para residentes", 300, "MENSUAL", hoy),
            recurrente("30566666664", "Jabón", "Jabón de tocador", 100, "TRIMESTRAL", hoy.plusDays(7)),
            recurrente("30566666665", "Aceite", "Aceite para la cocina", 30, "MENSUAL", hoy),
            recurrente("30566666665", "Conservas", "Conservas para las viandas", 150, "MENSUAL", hoy),
            extraordinaria("30566666666", "Ropa", "Ropa para familias evacuadas", 120, "Inundación en el barrio"),
            recurrente("30566666666", "Yerba", "Yerba para el merendero", 20, "MENSUAL", hoy.plusDays(2)),
            recurrente("30566666667", "Pañales", "Pañales para la sala de bebés", 250, "MENSUAL", hoy),
            recurrente("30566666667", "Leche", "Leche para los chicos", 80, "SEMANAL", hoy),
            extraordinaria("30566666668", "Pasta dental", "Kits de higiene para internados", 60, "Campaña de salud"),
            extraordinaria("30566666668", "Frazadas", "Frazadas para la guardia", 40, "Ola polar")
        );
    }

    /** Historial de donaciones repartido en los últimos ~6 meses. */
    private static List<DonacionHistorial> historial(LocalDate hoy) {
        return List.of(
            // Ana (la donante de prueba) dona seguido: le da racha y una línea de tiempo con varios meses.
            historial(DNI_ANA, 165, "Fideos", donacion("Fideos para el comedor", null,
                perecedero("Fideos", "KILOGRAMO", "Fideos secos tirabuzón", 6, hoy.plusMonths(10)))),
            historial(DNI_ANA, 130, "Frazadas", donacion("Frazadas para el invierno", null,
                usable("Frazadas", "UNIDAD", "Frazadas de polar dos plazas", 4, false))),
            historial(DNI_ANA, 95, "Pañales", donacion("Pañales para jardín maternal", null,
                usable("Pañales", "UNIDAD", "Pañales talle G", 60, false))),
            historial(DNI_ANA, 62, "Cuadernos", donacion("Útiles para la escuela", null,
                usable("Cuadernos", "UNIDAD", "Cuadernos tapa dura rayados", 15, false),
                usable("Lápices", "UNIDAD", "Lápices negros HB", 30, false))),
            historial(DNI_ANA, 30, "Leche", donacion("Leche para la merienda", null,
                perecedero("Leche", "LITRO", "Leche entera larga vida", 12, hoy.plusMonths(4)))),
            historial(DNI_ANA, 9, "Jabón", donacion("Kit de higiene", null,
                usable("Jabón", "UNIDAD", "Jabón de tocador", 20, false),
                usable("Pasta dental", "UNIDAD", "Pasta dental 90 g", 10, false))),

            historial("38222333", 150, "Harina", donacion("Harina para el merendero", null,
                perecedero("Harina", "KILOGRAMO", "Harina 000", 10, hoy.plusMonths(5)))),
            historial("38222333", 45, "Leche", donacion("Leche en polvo", null,
                perecedero("Leche", "LITRO", "Leche reconstituida", 15, hoy.plusMonths(8)))),
            historial("41333444", 120, "Pañales", donacion("Pañales para el hogar", null,
                usable("Pañales", "UNIDAD", "Pañales para adultos talle M", 40, false))),
            historial("41333444", 20, "Jabón", donacion("Jabones", null,
                usable("Jabón", "UNIDAD", "Jabón blanco", 24, false))),
            historial("35444555", 100, "Aceite", donacion("Aceite de girasol", null,
                perecedero("Aceite", "LITRO", "Aceite de girasol 1,5 L", 9, hoy.plusMonths(12)))),
            historial("35444555", 14, "Conservas", donacion("Latas para el comedor", null,
                perecedero("Conservas", "UNIDAD", "Arvejas y choclo en lata", 36, hoy.plusMonths(18)))),
            historial("42555666", 80, "Mochilas", donacion("Mochilas escolares", null,
                usable("Mochilas", "UNIDAD", "Mochilas con carrito", 5, true))),
            historial("42555666", 25, "Lápices", donacion("Lápices de colores", null,
                usable("Lápices", "UNIDAD", "Cajas de 12 colores", 20, false))),
            historial("33666777", 140, "Calzado", donacion("Botas de invierno", null,
                usable("Calzado", "UNIDAD", "Botas de lluvia varios talles", 12, true))),
            historial("33666777", 35, "Frazadas", donacion("Frazadas", null,
                usable("Frazadas", "UNIDAD", "Frazadas de lana", 6, true))),
            historial("43777888", 60, "Pañales", donacion("Pañales para bebés", null,
                usable("Pañales", "UNIDAD", "Pañales talle M", 48, false))),
            historial("36888999", 110, "Yerba", donacion("Yerba para el centro", null,
                perecedero("Yerba", "KILOGRAMO", "Yerba mate con palo", 8, hoy.plusMonths(14)))),
            historial("44999000", 70, "Ropa", donacion("Ropa de abrigo", null,
                usable("Ropa", "UNIDAD", "Camperas y buzos", 18, true))),
            historial("44999000", 4, "Fideos", donacion("Fideos", null,
                perecedero("Fideos", "KILOGRAMO", "Fideos guiseros", 5, hoy.plusMonths(9)))),
            historial("31234567", 55, "Frazadas", donacion("Frazadas para la guardia", null,
                usable("Frazadas", "UNIDAD", "Frazadas térmicas", 10, false))),
            historial("39876543", 90, "Arroz", donacion("Arroz", null,
                perecedero("Arroz", "KILOGRAMO", "Arroz doble carolina", 10, hoy.plusMonths(11)))),
            historial("37654321", 40, "Calzado", donacion("Zapatillas", null,
                usable("Calzado", "UNIDAD", "Zapatillas para chicos", 8, true))),

            historial(CUIT_ALIMENTOS_DEL_SUR, 175, "Conservas", donacion("Conservas para comedores", DNI_ANA,
                perecedero("Conservas", "UNIDAD", "Atún en lata", 120, hoy.plusMonths(20)))),
            historial(CUIT_ALIMENTOS_DEL_SUR, 85, "Arroz", donacion("Arroz y fideos", null,
                perecedero("Arroz", "KILOGRAMO", "Arroz largo fino", 50, hoy.plusMonths(12)),
                perecedero("Fideos", "KILOGRAMO", "Fideos spaghetti", 40, hoy.plusMonths(12)))),
            historial("30711222333", 125, "Ropa", donacion("Ropa nueva de temporada", null,
                usable("Ropa", "UNIDAD", "Remeras y pantalones", 150, false),
                usable("Frazadas", "UNIDAD", "Mantas de algodón", 40, false))),
            historial("30722333444", 105, "Aceite", donacion("Mercadería para comedores", null,
                perecedero("Aceite", "LITRO", "Aceite mezcla 900 ml", 60, hoy.plusMonths(10)),
                perecedero("Harina", "KILOGRAMO", "Harina 0000", 80, hoy.plusMonths(6)))),
            historial("30722333444", 18, "Leche", donacion("Leche para merenderos", null,
                perecedero("Leche", "LITRO", "Leche descremada", 100, hoy.plusMonths(3)))),
            historial("30733444555", 75, "Pañales", donacion("Campaña de higiene", null,
                usable("Pañales", "UNIDAD", "Pañales varios talles", 200, false),
                usable("Jabón", "UNIDAD", "Jabón líquido", 50, false))),
            historial("30744555666", 50, "Frazadas", donacion("Plan invierno municipal", "38222333",
                usable("Frazadas", "UNIDAD", "Frazadas una plaza", 100, false))),
            historial("30755666777", 135, "Cuadernos", donacion("Útiles para escuelas rurales", null,
                usable("Cuadernos", "UNIDAD", "Cuadernos espiralados", 300, false),
                usable("Mochilas", "UNIDAD", "Mochilas escolares", 30, false))),
            historial("30755666777", 7, "Lápices", donacion("Lápices y colores", null,
                usable("Lápices", "UNIDAD", "Lápices de grafito", 500, false)))
        );
    }

    // — Armado de los JSON —

    private static Alta humana(String nombre, String apellido, String nacimiento, String genero, String dni,
            String email, String telefono, String calle, int numero, String departamento, String ciudad,
            String provincia, String codigoPostal) {
        return new Alta(dni, """
            {"tipoPersona":"HUMANA",
             "personaHumana":{"nombre":"%s","apellido":"%s","fechaNacimiento":"%s","genero":"%s"},
             "personaJuridica":null,
             "personaGenerica":{
               "contactos":[{"tipo":"MAIL","detalle":"%s","esPredeterminado":true},
                            {"tipo":"WHATSAPP","detalle":"%s","esPredeterminado":false}],
               "direccion":%s,
               "documento":{"tipo":"DNI","detalle":"%s"}}}
            """.formatted(nombre, apellido, nacimiento, genero, email, telefono,
                direccion(calle, numero, departamento, ciudad, provincia, codigoPostal), dni));
    }

    private static Alta juridica(String razonSocial, String nombreRep, String apellidoRep, String nacimientoRep,
            String generoRep, String tipoJuridico, String rubro, String cuit, String email, String calle, int numero,
            String ciudad, String provincia, String codigoPostal) {
        return new Alta(cuit, """
            {"tipoPersona":"JURIDICA",
             "personaHumana":null,
             "personaJuridica":{"razonSocial":"%s",
               "representantes":[{"nombre":"%s","apellido":"%s","fechaNacimiento":"%s","genero":"%s"}],
               "tipoJuridico":"%s","rubro":"%s"},
             "personaGenerica":{
               "contactos":[{"tipo":"MAIL","detalle":"%s","esPredeterminado":true}],
               "direccion":%s,
               "documento":{"tipo":"CUIT","detalle":"%s"}}}
            """.formatted(razonSocial, nombreRep, apellidoRep, nacimientoRep, generoRep, tipoJuridico, rubro, email,
                direccion(calle, numero, null, ciudad, provincia, codigoPostal), cuit));
    }

    private static Alta entidad(String razonSocial, String tipoJuridico, String rubro, String cuit, String email,
            String calle, int numero, String ciudad, String provincia, String codigoPostal) {
        return new Alta(cuit, """
            {"razonSocial":"%s","tipoJuridico":"%s","rubro":"%s",
             "contactos":[{"tipo":"MAIL","detalle":"%s","esPredeterminado":true}],
             "direccion":%s,
             "documento":{"tipo":"CUIT","detalle":"%s"}}
            """.formatted(razonSocial, tipoJuridico, rubro, email,
                direccion(calle, numero, null, ciudad, provincia, codigoPostal), cuit));
    }

    private static String direccion(String calle, int numero, String departamento, String ciudad, String provincia,
            String codigoPostal) {
        return """
            {"calle":"%s","numero":%d,"ciudad":"%s","provincia":"%s","pais":"Argentina","departamento":%s,\
            "codigoPostal":"%s"}""".formatted(calle, numero, ciudad, provincia,
                departamento == null ? "null" : "\"" + departamento + "\"", codigoPostal);
    }

    private static NecesidadEjemplo recurrente(String cuit, String subcategoria, String descripcion, int cantidad,
            String periodo, LocalDate inicio) {
        return new NecesidadEjemplo(cuit, "RECURRENTE", subcategoria, """
            {"subcategoria":"%s","descripcion":"%s","cantidadSolicitada":%d,"tipoPeriodo":"%s","inicioPeriodo":"%s"}
            """.formatted(subcategoria, descripcion, cantidad, periodo, inicio));
    }

    private static NecesidadEjemplo extraordinaria(String cuit, String subcategoria, String descripcion, int cantidad,
            String situacion) {
        return new NecesidadEjemplo(cuit, "EXTRAORDINARIA", subcategoria, """
            {"subcategoria":"%s","descripcion":"%s","cantidadSolicitada":%d,"situacion":"%s"}
            """.formatted(subcategoria, descripcion, cantidad, situacion));
    }

    private static DonacionHistorial historial(String documento, int diasAtras, String subcategoriaClave, String json) {
        return new DonacionHistorial(documento, diasAtras, subcategoriaClave, json);
    }

    /** {@code dniRepresentante}: null si la entrega el mismo donante. */
    private static String donacion(String descripcion, String dniRepresentante, String... bienes) {
        String representante = dniRepresentante == null ? ""
            : ",\"representante\":{\"tipoDocumento\":\"DNI\",\"numeroDocumento\":\"%s\"}".formatted(dniRepresentante);
        return "{\"descripcion\":\"%s\"%s,\"bienes\":[%s]}".formatted(descripcion, representante,
            String.join(",", bienes));
    }

    private static String perecedero(String subcategoria, String unidad, String descripcion, int cantidad,
            LocalDate vencimiento) {
        return """
            {"tipoBien":"PERECEDERO","subcategoria":"%s","unidad":"%s","descripcion":"%s","cantidad":%d,\
            "fechaVencimiento":"%s","usado":null}""".formatted(subcategoria, unidad, descripcion, cantidad, vencimiento);
    }

    private static String usable(String subcategoria, String unidad, String descripcion, int cantidad, boolean usado) {
        return """
            {"tipoBien":"USABLE","subcategoria":"%s","unidad":"%s","descripcion":"%s","cantidad":%d,\
            "fechaVencimiento":null,"usado":%s}""".formatted(subcategoria, unidad, descripcion, cantidad, usado);
    }
}
