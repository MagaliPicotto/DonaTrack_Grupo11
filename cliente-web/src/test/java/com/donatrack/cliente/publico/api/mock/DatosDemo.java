package com.donatrack.cliente.publico.api.mock;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.donatrack.cliente.publico.api.dto.Contacto;
import com.donatrack.cliente.publico.api.dto.Direccion;
import com.donatrack.cliente.publico.api.dto.DonacionEntregada;
import com.donatrack.cliente.publico.api.dto.Documento;
import com.donatrack.cliente.publico.api.dto.Entidad;
import com.donatrack.cliente.publico.api.dto.Necesidad;

/**
 * Datos de ejemplo del área pública (AMBA), con UUID fijos para que los enlaces sean estables.
 * Los usan los mocks de las distintas APIs para que la información sea coherente entre pantallas.
 */
final class DatosDemo {

    private DatosDemo() {
    }

    static final UUID ESCUELA_RURAL = UUID.fromString("6f1c2a10-1d4e-4c51-9a10-000000000010");
    static final UUID ESCOBAR_SONRISAS = UUID.fromString("6f1c2a10-1d4e-4c51-9a10-000000000020");
    static final UUID HOGAR_GANDULFO = UUID.fromString("6f1c2a10-1d4e-4c51-9a10-000000000030");
    static final UUID LOS_PIBES = UUID.fromString("6f1c2a10-1d4e-4c51-9a10-000000000040");
    static final UUID BIBLIOTECA_VILLA_CRESPO = UUID.fromString("6f1c2a10-1d4e-4c51-9a10-000000000050");
    static final UUID ISLA_MACIEL = UUID.fromString("6f1c2a10-1d4e-4c51-9a10-000000000060");

    /** Coordenadas aproximadas de cada entidad: {latitud, longitud}. Solo front (pendiente de backend). */
    static final Map<UUID, double[]> COORDENADAS = Map.of(
            ESCUELA_RURAL, new double[] {-34.3512, -58.7928},
            ESCOBAR_SONRISAS, new double[] {-34.3467, -58.8183},
            HOGAR_GANDULFO, new double[] {-34.7612, -58.4012},
            LOS_PIBES, new double[] {-34.6812, -58.5612},
            BIBLIOTECA_VILLA_CRESPO, new double[] {-34.5991, -58.4401},
            ISLA_MACIEL, new double[] {-34.6462, -58.3551});

    static final List<Entidad> ENTIDADES = List.of(
            new Entidad(ESCUELA_RURAL, "Escuela Rural N°10", "INSTITUCION", "Educación primaria rural",
                    new Documento("CUIT", "30-71234567-1"),
                    new Direccion("Ruta Provincial 25", 4200, "Escobar", "Buenos Aires", "Argentina", null, "B1625"),
                    List.of(new Contacto("MAIL", "direccion@escuelarural10.edu.ar", true),
                            new Contacto("SMS", "+54 348 442-1010", false)),
                    3, 28),
            new Entidad(ESCOBAR_SONRISAS, "Comedor Infantil \"Escobar Sonrisas\"", "ONG", "Comedor comunitario",
                    new Documento("CUIT", "30-70987654-3"),
                    new Direccion("Tapia de Cruz", 650, "Escobar", "Buenos Aires", "Argentina", null, "B1625"),
                    List.of(new Contacto("WHATSAPP", "+54 9 348 455-2020", true),
                            new Contacto("MAIL", "contacto@escobarsonrisas.org.ar", false)),
                    3, 45),
            new Entidad(HOGAR_GANDULFO, "Hogar Gandulfo", "ONG", "Hogar de niñas y niños",
                    new Documento("CUIT", "30-68123456-9"),
                    new Direccion("Gorriti", 1100, "Lomas de Zamora", "Buenos Aires", "Argentina", null, "B1832"),
                    List.of(new Contacto("SMS", "+54 11 4244-3030", true),
                            new Contacto("MAIL", "info@hogargandulfo.org.ar", false)),
                    3, 62),
            new Entidad(LOS_PIBES, "Merendero Los Pibes", "ONG", "Merendero barrial",
                    new Documento("CUIT", "30-71555444-2"),
                    new Direccion("Almafuerte", 3200, "San Justo, La Matanza", "Buenos Aires", "Argentina", null, "B1754"),
                    List.of(new Contacto("WHATSAPP", "+54 9 11 5566-4040", true)),
                    2, 19),
            new Entidad(BIBLIOTECA_VILLA_CRESPO, "Biblioteca Popular Villa Crespo", "INSTITUCION", "Biblioteca popular",
                    new Documento("CUIT", "30-54321098-7"),
                    new Direccion("Serrano", 150, "CABA", "Ciudad Autónoma de Buenos Aires", "Argentina", "PB", "C1414"),
                    List.of(new Contacto("MAIL", "biblioteca@bpvillacrespo.org.ar", true),
                            new Contacto("SMS", "+54 11 4855-5050", false)),
                    2, 12),
            new Entidad(ISLA_MACIEL, "Centro Comunitario Isla Maciel", "ONG", "Centro comunitario",
                    new Documento("CUIT", "30-71888999-5"),
                    new Direccion("Montaña", 600, "Avellaneda", "Buenos Aires", "Argentina", null, "B1871"),
                    List.of(new Contacto("SMS", "+54 11 4201-6060", true),
                            new Contacto("MAIL", "centro@islamaciel.org.ar", false)),
                    3, 23));

    /** Necesidades vigentes (activas y no satisfechas) por entidad. */
    static final Map<UUID, List<Necesidad>> NECESIDADES = Map.of(
            ESCUELA_RURAL, List.of(
                    extraordinaria("a1000000-0000-4000-8000-000000000011", "Bancos", "UNIDAD",
                            "30 bancos para reponer el mobiliario del aula después de la inundación.", 30, 8, "Inundación"),
                    extraordinaria("a1000000-0000-4000-8000-000000000012", "Sillas", "UNIDAD",
                            "Necesitamos 60 sillas tras la inundación; ya recibimos 30.", 60, 30, "Inundación"),
                    recurrente("a1000000-0000-4000-8000-000000000013", "Cuadernos", "UNIDAD",
                            "Cuadernos para las y los 120 estudiantes.", 120, 45, "MENSUAL")),
            ESCOBAR_SONRISAS, List.of(
                    recurrente("a1000000-0000-4000-8000-000000000021", "Fideos", "UNIDAD",
                            "Paquetes de fideos para el almuerzo de lunes a viernes.", 150, 100, "SEMANAL"),
                    recurrente("a1000000-0000-4000-8000-000000000022", "Leche", "LITRO",
                            "Leche para la merienda de más de 200 chicas y chicos.", 200, 80, "MENSUAL"),
                    extraordinaria("a1000000-0000-4000-8000-000000000023", "Ollas", "UNIDAD",
                            "Ollas industriales para ampliar el comedor.", 4, 1, "Ampliación del comedor")),
            HOGAR_GANDULFO, List.of(
                    extraordinaria("a1000000-0000-4000-8000-000000000031", "Frazadas", "UNIDAD",
                            "Frazadas de una plaza para los dormitorios.", 60, 25, "Ola de frío"),
                    recurrente("a1000000-0000-4000-8000-000000000032", "Pañales", "UNIDAD",
                            "Pañales talles M y G.", 400, 120, "MENSUAL"),
                    recurrente("a1000000-0000-4000-8000-000000000033", "Leche", "LITRO",
                            "Leche entera larga vida.", 100, 30, "QUINCENAL")),
            LOS_PIBES, List.of(
                    recurrente("a1000000-0000-4000-8000-000000000041", "Harina", "KILOGRAMO",
                            "Harina 000 para el pan de la merienda.", 300, 120, "MENSUAL"),
                    extraordinaria("a1000000-0000-4000-8000-000000000042", "Camperas", "UNIDAD",
                            "Camperas de abrigo para chicas y chicos de 6 a 12 años.", 80, 40, "Invierno")),
            BIBLIOTECA_VILLA_CRESPO, List.of(
                    recurrente("a1000000-0000-4000-8000-000000000051", "Libros infantiles", "UNIDAD",
                            "Libros de lectura para el rincón infantil.", 150, 60, "TRIMESTRAL"),
                    extraordinaria("a1000000-0000-4000-8000-000000000052", "Estanterías", "UNIDAD",
                            "Estanterías metálicas para la nueva sala de lectura.", 6, 0, "Mudanza de la sala de lectura")),
            ISLA_MACIEL, List.of(
                    extraordinaria("a1000000-0000-4000-8000-000000000061", "Mesas", "UNIDAD",
                            "Mesas plegables para el salón de usos múltiples.", 20, 12, "Inundación del salón"),
                    recurrente("a1000000-0000-4000-8000-000000000062", "Calzado", "UNIDAD",
                            "Zapatillas talles 28 a 40.", 70, 35, "SEMESTRAL"),
                    recurrente("a1000000-0000-4000-8000-000000000063", "Arroz", "KILOGRAMO",
                            "Arroz largo fino para la olla popular.", 200, 90, "MENSUAL")));

    /** Donaciones entregadas en el último mes, relativas a la fecha de hoy. Más recientes primero. */
    static List<DonacionEntregada> donacionesEntregadas() {
        LocalDate hoy = LocalDate.now();
        return List.of(
                entregada("d0000000-0000-4000-8000-000000000001", "Sillas escolares", "Mobiliario", "Sillas", 30f, "UNIDAD",
                        hoy.minusDays(2), ESCUELA_RURAL, "sillas.svg"),
                entregada("d0000000-0000-4000-8000-000000000002", "Paquetes de fideos", "Alimentos", "Fideos", 100f, "UNIDAD",
                        hoy.minusDays(4), ESCOBAR_SONRISAS, "alimentos.svg"),
                entregada("d0000000-0000-4000-8000-000000000003", "Frazadas", "Vestimenta", "Frazadas", 25f, "UNIDAD",
                        hoy.minusDays(5), HOGAR_GANDULFO, "ropa.svg"),
                entregada("d0000000-0000-4000-8000-000000000004", "Camperas de abrigo", "Vestimenta", "Camperas", 40f, "UNIDAD",
                        hoy.minusDays(8), LOS_PIBES, "ropa.svg"),
                entregada("d0000000-0000-4000-8000-000000000005", "Harina 000", "Alimentos", "Harina", 120f, "KILOGRAMO",
                        hoy.minusDays(10), LOS_PIBES, "alimentos.svg"),
                entregada("d0000000-0000-4000-8000-000000000006", "Libros de lectura infantil", "Útiles escolares", "Libros", 60f, "UNIDAD",
                        hoy.minusDays(12), BIBLIOTECA_VILLA_CRESPO, "caja.svg"),
                entregada("d0000000-0000-4000-8000-000000000007", "Leche entera", "Alimentos", "Leche", 80f, "LITRO",
                        hoy.minusDays(15), ESCOBAR_SONRISAS, "alimentos.svg"),
                entregada("d0000000-0000-4000-8000-000000000008", "Kits de útiles escolares", "Útiles escolares", "Kits escolares", 15f, "UNIDAD",
                        hoy.minusDays(18), ESCUELA_RURAL, "caja.svg"),
                entregada("d0000000-0000-4000-8000-000000000009", "Mesas plegables", "Mobiliario", "Mesas", 12f, "UNIDAD",
                        hoy.minusDays(21), ISLA_MACIEL, "sillas.svg"),
                entregada("d0000000-0000-4000-8000-000000000010", "Pares de zapatillas", "Vestimenta", "Calzado", 35f, "UNIDAD",
                        hoy.minusDays(26), ISLA_MACIEL, "ropa.svg"));
    }

    static String razonSocial(UUID idEntidad) {
        return ENTIDADES.stream().filter(e -> e.id().equals(idEntidad)).map(Entidad::razonSocial).findFirst().orElse("");
    }

    private static DonacionEntregada entregada(String id, String descripcion, String categoria, String subcategoria,
                                               Float cantidad, String unidad, LocalDate fecha, UUID idEntidad, String foto) {
        return new DonacionEntregada(UUID.fromString(id), descripcion, categoria, subcategoria, cantidad, unidad, fecha,
                idEntidad, razonSocial(idEntidad), foto);
    }

    private static Necesidad extraordinaria(String id, String subcategoria, String unidad, String descripcion,
                                            float solicitada, float cubierta, String situacion) {
        return new Necesidad(UUID.fromString(id), "EXTRAORDINARIA", subcategoria, unidad, descripcion,
                solicitada, cubierta, false, situacion, null);
    }

    private static Necesidad recurrente(String id, String subcategoria, String unidad, String descripcion,
                                        float solicitada, float cubierta, String tipoPeriodo) {
        return new Necesidad(UUID.fromString(id), "RECURRENTE", subcategoria, unidad, descripcion,
                solicitada, cubierta, false, null, tipoPeriodo);
    }

}
